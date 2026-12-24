package com.example.device

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BatteryTelemetry(
    val levelPercent: Int = 0,
    val isCharging: Boolean = false,
    val temperatureC: Float = 0f,
    val healthLabel: String = "Unknown"
)

data class DeviceTelemetry(
    val manufacturer: String = Build.MANUFACTURER.replaceFirstChar { it.titlecase(Locale.US) },
    val model: String = Build.MODEL,
    val androidVersion: String = Build.VERSION.RELEASE ?: "Unknown",
    val sdkInt: Int = Build.VERSION.SDK_INT,
    val availableRamMb: Long = 0L,
    val totalRamMb: Long = 0L
)

data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val icon: Drawable?
)

data class AutomationResult(
    val success: Boolean,
    val message: String,
    val badge: String
)

class DeviceAutomationController(private val appContext: Context) {

    private val audioService: AudioManager? =
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val cameraService: CameraManager? =
        appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    private var cachedTorchId: String? = locateRearFlashId()
    var isTorchOn: Boolean = false
        private set

    private fun locateRearFlashId(): String? {
        val manager = cameraService ?: return null
        return runCatching {
            manager.cameraIdList.firstOrNull { cameraId ->
                val characteristics = manager.getCameraCharacteristics(cameraId)
                val flashSupported =
                    characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
                flashSupported && facing == CameraCharacteristics.LENS_FACING_BACK
            }
        }.getOrNull()
    }

    fun hasFlashlight(): Boolean = cachedTorchId != null

    fun setTorch(enabled: Boolean): AutomationResult {
        val manager = cameraService
            ?: return AutomationResult(false, "Camera torch service unavailable.", "NO FLASH")
        val cameraId = cachedTorchId ?: locateRearFlashId().also { cachedTorchId = it }
            ?: return AutomationResult(false, "No rear flashlight detected on this device.", "NO FLASH")
        return try {
            manager.setTorchMode(cameraId, enabled)
            isTorchOn = enabled
            val stateLabel = if (enabled) "activated" else "deactivated"
            val chip = if (enabled) "TORCH ON" else "TORCH OFF"
            AutomationResult(true, "Flashlight $stateLabel.", chip)
        } catch (err: Exception) {
            AutomationResult(false, err.localizedMessage ?: "Torch toggle failed.", "TORCH ERR")
        }
    }

    fun getMediaVolumePercent(): Int {
        val am = audioService ?: return 0
        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        return (curVol * 100) / maxVol
    }

    fun setMediaVolumePercent(percent: Int): AutomationResult {
        val am = audioService
            ?: return AutomationResult(false, "Audio service unavailable.", "AUDIO ERR")
        return try {
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val clamped = ((percent.coerceIn(0, 100) / 100f) * maxVol).toInt()
            am.setStreamVolume(AudioManager.STREAM_MUSIC, clamped, AudioManager.FLAG_SHOW_UI)
            val updated = getMediaVolumePercent()
            AutomationResult(true, "Media volume set to $updated%.", "VOL $updated%")
        } catch (_: Exception) {
            AutomationResult(false, "Volume change restricted by system settings.", "VOL ERR")
        }
    }

    fun adjustMediaVolume(increase: Boolean): AutomationResult {
        val am = audioService
            ?: return AutomationResult(false, "Audio service unavailable.", "AUDIO ERR")
        return try {
            val step = if (increase) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, step, AudioManager.FLAG_SHOW_UI)
            val updated = getMediaVolumePercent()
            val verb = if (increase) "increased" else "decreased"
            AutomationResult(true, "Volume $verb to $updated%.", "VOL $updated%")
        } catch (_: Exception) {
            AutomationResult(false, "Volume change blocked by device policy.", "VOL ERR")
        }
    }

    fun readBatteryTelemetry(): BatteryTelemetry {
        val batteryIntent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempRaw = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val healthText = when (batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over-Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Nominal"
        }
        return BatteryTelemetry(percent, charging, tempRaw / 10f, healthText)
    }

    fun readDeviceTelemetry(): DeviceTelemetry {
        val activityMgr = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityMgr?.getMemoryInfo(memoryInfo)
        val mb = 1024L * 1024L
        return DeviceTelemetry(
            availableRamMb = memoryInfo.availMem / mb,
            totalRamMb = memoryInfo.totalMem / mb
        )
    }

    fun formattedDate(): String =
        SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date())

    fun formattedTime(): String =
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())

    fun openCamera(): AutomationResult = startSafe(
        Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
        "Camera opened.",
        "CAMERA",
        "No camera application found."
    )

    fun openDialer(): AutomationResult = startSafe(
        Intent(Intent.ACTION_DIAL),
        "Phone dialer opened.",
        "DIALER",
        "No dialer application found."
    )

    fun openMessages(): AutomationResult = startSafe(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING),
        "Messaging app opened.",
        "MESSAGES",
        "No messaging application found."
    )

    fun openSettings(): AutomationResult = startSafe(
        Intent(Settings.ACTION_SETTINGS),
        "System settings opened.",
        "SETTINGS",
        "Could not open system settings."
    )

    fun openWifiSettings(): AutomationResult {
        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Settings.Panel.ACTION_WIFI
        } else {
            Settings.ACTION_WIFI_SETTINGS
        }
        return startSafe(Intent(action), "Wi-Fi panel opened.", "WI-FI", "Could not open Wi-Fi settings.")
    }

    fun openBluetoothSettings(): AutomationResult = startSafe(
        Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
        "Bluetooth settings opened.",
        "BLUETOOTH",
        "Could not open Bluetooth settings."
    )

    fun openAppSettings(): AutomationResult = startSafe(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", appContext.packageName, null)
        },
        "App info settings opened.",
        "APP INFO",
        "Could not open app permission settings."
    )

    fun setAlarm(hour: Int, minute: Int, label: String): AutomationResult {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, h)
            putExtra(AlarmClock.EXTRA_MINUTES, m)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        val formatted = String.format(Locale.US, "%02d:%02d", h, m)
        return startSafe(intent, "Alarm ready for $formatted ($label).", "ALARM $formatted", "No clock app available.")
    }

    fun createReminder(title: String): AutomationResult {
        val startMs = System.currentTimeMillis() + 3_600_000L
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMs + 1_800_000L)
        }
        return startSafe(intent, "Reminder created for \"$title\".", "REMINDER", "No calendar app available.")
    }

    fun launchPackage(packageName: String, displayName: String): AutomationResult {
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(packageName)
            ?: return AutomationResult(false, "$displayName cannot be opened.", "UNAVAILABLE")
        return startSafe(launchIntent, "Opening $displayName.", "APP LAUNCH", "Failed to open $displayName.")
    }

    fun findAndLaunchApp(query: String, catalog: List<InstalledAppItem>): AutomationResult {
        val lower = query.trim().lowercase(Locale.US)
        val known = mapOf(
            "whatsapp" to "com.whatsapp",
            "youtube" to "com.google.android.youtube",
            "chrome" to "com.android.chrome"
        )
        known[lower]?.let { pkg ->
            if (appContext.packageManager.getLaunchIntentForPackage(pkg) != null) {
                return launchPackage(pkg, query.replaceFirstChar { it.titlecase(Locale.US) })
            }
        }
        val target = catalog.firstOrNull { it.label.equals(query, ignoreCase = true) }
            ?: catalog.firstOrNull { it.label.lowercase(Locale.US).contains(lower) }
            ?: return AutomationResult(false, "\"$query\" was not found on this device.", "NOT FOUND")
        return launchPackage(target.packageName, target.label)
    }

    suspend fun loadInstalledApps(): List<InstalledAppItem> = withContext(Dispatchers.IO) {
        val pm = appContext.packageManager
        val filterIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val entries = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(filterIntent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(filterIntent, 0)
        }
        entries
            .asSequence()
            .filter { it.activityInfo.packageName != appContext.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { resolveInfo ->
                InstalledAppItem(
                    packageName = resolveInfo.activityInfo.packageName,
                    label = resolveInfo.loadLabel(pm).toString(),
                    icon = runCatching { resolveInfo.loadIcon(pm) }.getOrNull()
                )
            }
            .sortedBy { it.label.lowercase(Locale.US) }
            .toList()
    }

    private fun startSafe(
        intent: Intent,
        successText: String,
        badge: String,
        failureText: String
    ): AutomationResult = try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
        AutomationResult(true, successText, badge)
    } catch (_: Exception) {
        AutomationResult(false, failureText, "UNAVAILABLE")
    }
}
