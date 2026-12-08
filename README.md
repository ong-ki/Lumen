# Lumen

A habit tracker for Android with a HyperOS-style Liquid Glass design, built with Jetpack Compose.

## Features
- **24-hour rolling habit cycles:** each habit's days count from when you started it, not from midnight.
- **Swipeable graphs:** swipe the Today header to switch between Wave Mesh, Glass Tubes, Trend Line and Layered Area views of your habit history.
- **Customizable Daily Reminder:** your own phrases, typeface, size and color in the Today header, plus per-habit notification reminders.
- **Haptics:** five styles (Off, Whisper, Crisp, Pulse, Strong).
- **Themes:** System, Light or Dark, synced with the splash screen.

## Build
Requirements: JDK 17 and the Android SDK (API 35).

```sh
./gradlew assembleDebug
```

Package: `com.habittrack.app` · minSdk 26 · Room for storage.
