# Ultron AI — Android Personal AI Assistant

Futuristic Android personal AI assistant built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room Database**, **Android SpeechRecognizer**, and **Text-to-Speech**.

## Features

- **Core HUD**: Animated crimson reactor with molten orange HUD rings, RMS-reactive sound waves, central microphone button, optional continuous hands-free loop, and conversational chat timeline.
- **Voice & Text Command Engine**: Supports commands such as `"Hey Ultron"`, `"Open YouTube"`, `"Open Chrome"`, `"Open WhatsApp"`, `"Tell me today's date"`, `"Calculate 25 multiplied by 45"`, `"Turn on flashlight"`, `"Set an alarm"`, `"Increase volume"`, `"Battery status"`, and `"Device info"`.
- **One-Touch Device Automation**: Official Android APIs and intents for flashlight (`CameraManager`), media volume (`AudioManager`), camera, dialer, messaging, alarms, calendar reminders, Wi-Fi/Bluetooth/System settings, and live battery/RAM telemetry.
- **Study Assistant**: Dedicated Study Mode covering Java, Python, PHP & Laravel, DBMS, and Mathematics with modes for Tutor, MCQ Quiz (interactive graded cards), Short/Long Answers, Exam Prep, Interview Prep, Notes, Code Explain, and Step-by-Step Solver.
- **Installed App Launcher**: Play-policy compliant `<queries>` package discovery with real app icons, instant search, favorites pinning, and custom voice shortcuts stored in Room.
- **Security & Local Memory Vault**: Room-backed conversation history, user preferences with explicit consent toggle, master automation kill-switch, runtime permission manager with plain-language rationales, saved study notes, and optional custom backend URL.
- **GitHub Actions CI**: Builds the app, runs unit tests, compiles `app-debug.apk`, and uploads it as a workflow artifact on pushes to `main`, pull requests, and manual triggers.

## AI Backend Notes

- Powered by **Firebase AI Logic** (`gemini-4-hydrogen` with automatic failover to `gemini-3.5-flash-lite`) and **Firebase App Check** — no client-side Gemini API key required.
- Optionally, users can configure a self-hosted HTTP(S) POST backend URL (returning `{"reply": "..."}`) inside **Security → Optional AI Backend**.
- Device automation, app launching, date/time, and math evaluation execute directly on-device.

## Local Build Instructions

1. Open the repository in **Android Studio** (Ladybug or newer).
2. Let Gradle sync dependencies.
3. Run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```
4. Build the debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
   Output: `app/build/outputs/apk/debug/app-debug.apk`

## GitHub Actions APK Artifact

1. Push this project to `https://github.com/<your-user>/ultron-ai-assistant` on branch `main`.
2. Open the **Actions** tab → select **Android CI — Build Debug APK**.
3. Download the `ultron-ai-debug-apk` artifact containing `app-debug.apk`.
