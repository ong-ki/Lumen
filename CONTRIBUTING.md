# Contributing to Lumen

Thanks for your interest in improving Lumen! Bug reports, ideas and pull requests are all welcome.

## Reporting bugs and suggesting features
Open an [issue](https://github.com/ong-ki/Lumen/issues). For bugs, please include:
- your phone model and Android version,
- the Lumen version (Settings, or the release you installed),
- steps to reproduce, what you expected and what happened,
- a screenshot or screen recording if it's visual.

## Development setup
Requirements: JDK 17 and the Android SDK (API 35). Android Studio works out of the box.

```sh
git clone https://github.com/ong-ki/Lumen.git
cd Lumen
./gradlew assembleDebug          # build
./gradlew testDebugUnitTest      # unit tests
./gradlew lintDebug              # lint
```

`./gradlew assembleDemo` builds **Lumen Demo**, a separate app (`com.habittrack.app.demo`) that installs
beside your real one and seeds a month of sample habits. Use it for screenshots so your own data
never appears in them.

## Pull requests
1. Fork the repo and create a branch from `main` (e.g. `fix/reminder-time`, `feat/new-graph`).
2. Keep each pull request focused on one change.
3. Make sure `assembleDebug`, `testDebugUnitTest` and `lintDebug` pass with no new errors.
4. Add or update unit tests for logic changes (progress math, rolling days, stats).
5. Add a line under **[Unreleased]** in [CHANGELOG.md](CHANGELOG.md).
6. For UI changes, include before/after screenshots in the pull request.

## Code guidelines
- **Kotlin + Jetpack Compose**, following the [official Kotlin style](https://kotlinlang.org/docs/coding-conventions.html).
- **Database changes:** bump the Room version in `HabitDatabase`, add a `Migration`, and commit the
  generated schema JSON in `app/schemas/`. Never break existing users' data.
- **Performance:** read animated values in draw or layout lambdas (`drawWithCache`, `graphicsLayer {}`,
  `offset {}`) rather than in composition, and build `Brush`/`Path` objects in `drawWithCache`
  instead of every frame.
- **Keep the main thread free:** database work goes through suspend functions or `Flow`.
- No new dependencies without discussing them in an issue first; the release APK is kept small.

## Licensing
By contributing, you agree that your contributions are licensed under the [MIT License](LICENSE).
