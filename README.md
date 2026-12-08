<p align="center"><img src="docs/icon.png" width="128" alt="Lumen app icon"></p>

<h1 align="center">Lumen</h1>

<p align="center">
  <a href="https://github.com/ong-ki/Lumen/releases/latest/download/Lumen-v1.0.0.apk"><img src="https://img.shields.io/badge/Download-APK-2EA44F?style=for-the-badge&logo=android&logoColor=white" alt="Download APK"></a>
  <a href="https://github.com/ong-ki/Lumen/releases/latest"><img src="https://img.shields.io/github/v/release/ong-ki/Lumen?style=for-the-badge" alt="Latest release"></a>
</p>

A habit tracker for Android with a HyperOS-style Liquid Glass design, built with Jetpack Compose.

## Screenshots
| Wave Mesh | Glass Tubes | Light theme | Settings |
|---|---|---|---|
| ![Today screen, dark theme, Wave Mesh graph](docs/screenshots/today-dark.png) | ![Today screen, dark theme, Glass Tubes graph](docs/screenshots/tubes-dark.png) | ![Today screen, light theme](docs/screenshots/today-light.png) | ![Settings screen](docs/screenshots/settings-light.png) |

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

`./gradlew assembleDemo` builds a separate **Lumen Demo** app (`com.habittrack.app.demo`) that installs beside the real one and seeds a month of sample habits, for screenshots.

Package: `com.habittrack.app` · minSdk 26 · Room for storage.

## License
Released under the [MIT License](LICENSE).
