package com.example.engine

import com.example.data.local.QuickShortcutEntity
import java.util.Locale

sealed interface UltronCommand {
    data object WakeAck : UltronCommand
    data class OpenApp(val appQuery: String) : UltronCommand
    data object TellDate : UltronCommand
    data object TellTime : UltronCommand
    data class Calculate(val result: MathResult) : UltronCommand
    data class Flashlight(val enable: Boolean) : UltronCommand
    data class SetAlarm(val hour: Int, val minute: Int, val label: String) : UltronCommand
    data class CreateReminder(val title: String) : UltronCommand
    data class AdjustVolume(val direction: VolumeDirection) : UltronCommand
    data object OpenCamera : UltronCommand
    data object OpenDialer : UltronCommand
    data object OpenMessages : UltronCommand
    data object OpenSettings : UltronCommand
    data object OpenWifiSettings : UltronCommand
    data object OpenBluetoothSettings : UltronCommand
    data object BatteryInfo : UltronCommand
    data object DeviceInfo : UltronCommand
    data class RunShortcut(val shortcut: QuickShortcutEntity) : UltronCommand
    data class AskAi(val prompt: String) : UltronCommand
}

enum class VolumeDirection { UP, DOWN, MUTE, MAX }

object CommandRouter {

    private val alarmTimeRegex = Regex("""(\d{1,2})(?::(\d{2}))?\s*(am|pm)?""")

    fun parse(
        rawInput: String,
        shortcuts: List<QuickShortcutEntity> = emptyList()
    ): UltronCommand {
        val original = rawInput.trim()
        val lower = original.lowercase(Locale.US)
            .removePrefix("hey ultron")
            .removePrefix("ultron")
            .trim()
            .trimStart(',', ':', ' ')

        if (lower.isBlank() || lower in listOf("hey", "hello", "hi", "wake up", "are you there", "online")) {
            return UltronCommand.WakeAck
        }

        // Custom voice shortcuts take priority
        shortcuts.firstOrNull { shortcut ->
            val trigger = shortcut.voiceTrigger.trim().lowercase(Locale.US)
            trigger.isNotEmpty() && (lower == trigger || lower.contains(trigger))
        }?.let { return UltronCommand.RunShortcut(it) }

        // Flashlight
        if (lower.contains("flashlight") || lower.contains("torch")) {
            return if (lower.contains("off") || lower.contains("disable") || lower.contains("stop")) {
                UltronCommand.Flashlight(false)
            } else {
                UltronCommand.Flashlight(true)
            }
        }

        // Volume
        if (lower.contains("volume") || lower.contains("sound")) {
            return when {
                lower.contains("mute") || lower.contains("silent") || lower.contains("zero") ->
                    UltronCommand.AdjustVolume(VolumeDirection.MUTE)
                lower.contains("max") || lower.contains("full") ->
                    UltronCommand.AdjustVolume(VolumeDirection.MAX)
                lower.contains("decrease") || lower.contains("down") || lower.contains("lower") || lower.contains("reduce") ->
                    UltronCommand.AdjustVolume(VolumeDirection.DOWN)
                else -> UltronCommand.AdjustVolume(VolumeDirection.UP)
            }
        }

        // Date & Time
        if (lower.contains("today's date") || lower.contains("todays date") ||
            lower.contains("what date") || lower == "date" || lower.contains("current date")
        ) {
            return UltronCommand.TellDate
        }
        if (lower.contains("what time") || lower.contains("current time") || lower == "time") {
            return UltronCommand.TellTime
        }

        // Battery & Device telemetry
        if (lower.contains("battery") || lower.contains("charge level")) {
            return UltronCommand.BatteryInfo
        }
        if (lower.contains("device info") || lower.contains("phone info") ||
            lower.contains("system specs") || lower.contains("hardware info")
        ) {
            return UltronCommand.DeviceInfo
        }

        // Alarm
        if (lower.contains("alarm")) {
            val match = alarmTimeRegex.find(lower)
            var hour = 7
            var minute = 0
            if (match != null) {
                val parsedH = match.groupValues[1].toIntOrNull() ?: 7
                val parsedM = match.groupValues[2].toIntOrNull() ?: 0
                val meridiem = match.groupValues[3]
                hour = when {
                    meridiem == "pm" && parsedH in 1..11 -> parsedH + 12
                    meridiem == "am" && parsedH == 12 -> 0
                    parsedH in 0..23 -> parsedH
                    else -> 7
                }
                minute = if (parsedM in 0..59) parsedM else 0
            }
            return UltronCommand.SetAlarm(hour, minute, "Ultron Alarm")
        }

        // Reminder
        if (lower.contains("reminder") || lower.startsWith("remind me")) {
            val title = lower
                .removePrefix("create a reminder to")
                .removePrefix("create reminder to")
                .removePrefix("create reminder")
                .removePrefix("set a reminder to")
                .removePrefix("set reminder")
                .removePrefix("remind me to")
                .removePrefix("remind me")
                .trim()
                .ifBlank { "Ultron Reminder" }
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
            return UltronCommand.CreateReminder(title)
        }

        // Direct system settings / hardware apps
        if (lower.contains("wi-fi") || lower.contains("wifi")) return UltronCommand.OpenWifiSettings
        if (lower.contains("bluetooth")) return UltronCommand.OpenBluetoothSettings
        if (lower.contains("open settings") || lower == "settings") return UltronCommand.OpenSettings
        if (lower.contains("open camera") || lower == "camera" || lower.contains("take a photo")) {
            return UltronCommand.OpenCamera
        }
        if (lower.contains("open dialer") || lower.contains("open phone") || lower == "dialer") {
            return UltronCommand.OpenDialer
        }
        if (lower.contains("open messages") || lower.contains("open messaging") || lower.contains("open sms")) {
            return UltronCommand.OpenMessages
        }

        // Open installed app
        val openPrefixes = listOf("open ", "launch ", "start ")
        for (prefix in openPrefixes) {
            if (lower.startsWith(prefix)) {
                val target = lower.removePrefix(prefix).trim().trimEnd('.')
                if (target.isNotEmpty()) {
                    return UltronCommand.OpenApp(target)
                }
            }
        }

        // Math evaluator
        MathEvaluator.tryEvaluate(original)?.let { return UltronCommand.Calculate(it) }

        // Default to AI brain
        return UltronCommand.AskAi(original)
    }
}
