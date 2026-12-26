<div align="center">

<img src="docs/app-icon-preview.png" alt="Streak Logger logo" width="128" />

# Streak Logger

**Track a time milestone, keep a daily streak journal and see your stats.**
A native Android app built with Material 3 Expressive. 100% open source.

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-1.13-4285F4?logo=jetpackcompose&logoColor=white)
![Material 3 Expressive](https://img.shields.io/badge/Material%203-Expressive-6750A4?logo=materialdesign&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%2B%20Firestore-FFCA28?logo=firebase&logoColor=black)
![MIT License](https://img.shields.io/badge/License-MIT-green)
![Open Source](https://img.shields.io/badge/Open%20Source-100%25-brightgreen)

[Features](#features) · [Tech stack](#tech-stack) · [Getting started](#getting-started) · [Build](#build-the-apk) · [Structure](#project-structure) · [License](#license)

</div>

---

## Features

| | Screen | What you get |
|---|---|---|
| ⏱️ | **Streak** | Big day counter with live seconds, countdown for future dates, copy, edit and reset |
| 📓 | **Journal** | Entries grouped by day, search, filters, 4 sort modes, swipe to edit or delete, CSV/JSON import and export |
| 📊 | **Stats** | Year picker, key numbers (including the most active month), donut charts by month and by time of day. Tap a row to see its entries |
| ⚙️ | **Settings** | Language (English, Vietnamese, System), theme (Light, Dark, System), Material You switch, system font switch, About |

**Design and behavior**

- Material 3 Expressive: standard purple by default, or wallpaper colors with Material You (Android 12+).
- Roboto Flex, the Material 3 Expressive font, by default; switch to the system font anytime.
- Frosted glass on the bottom navigation bar and dialogs only (real blur on Android 12+, solid fallback below).
- Offline first: changes are saved locally and sync when you reconnect.
- Short toasts, tooltips that stay on screen at every edge, adaptive and themed app icon.

## Tech stack

<p align="center">
  <img src="https://skillicons.dev/icons?i=kotlin,androidstudio,gradle,firebase,androidstudio&perline=8" alt="Kotlin, Android Studio, Gradle, Firebase" />
</p>

| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 Expressive, Roboto Flex |
| Backend | Firebase Authentication (Google), Cloud Firestore with offline cache |
| Local data | Jetpack DataStore |
| Build | Gradle (Kotlin DSL), Android Gradle Plugin 9.5, R8 |
| Tests | JUnit on the pure Kotlin core logic |

## Getting started

`streak-logger` is a Gradle module of a multi-module monorepo (`:streak-logger`). Requires the latest Android Studio (JDK 17+) and Android SDK 37.1.

1. Open the monorepo root in Android Studio and wait for Gradle sync.
2. In [Firebase Console](https://console.firebase.google.com), add an Android app with package `com.minhtrong67.streaklogger` and your debug SHA-1 (`./gradlew :streak-logger:signingReport`).
3. Turn on **Authentication > Sign-in method > Google**.
4. Add your Firebase config inside the `streak-logger/` folder, either way:
   - put `google-services.json` there, or
   - copy `.env.example` to `.env` and fill it in; Gradle generates the file.

   Both are git-ignored. Never commit them.
5. Run the `streak-logger` configuration. Firestore rules are in `firebase/firestore.rules`.

## Build the APK

From the monorepo root:

```bash
./gradlew :streak-logger:assembleRelease
```

The APK is saved as **`streak-logger/dist/StreakLogger.apk`** (debug builds: `StreakLogger-debug.apk`).
Without `keystore.properties` it is signed with the debug key. To use your own key, copy `keystore.properties.example`, fill it in and add its SHA-1 to Firebase.

Run the tests with `./gradlew :streak-logger:testDebugUnitTest`.

## Project structure

```
src/main/java/com/minhtrong67/streaklogger/
├─ core/   Pure Kotlin logic: dates, validation, stats, filters, CSV, import (unit tested)
├─ data/   Firebase Auth, Firestore, DataStore, file import/export, connectivity
└─ ui/     Theme, components (glass, tooltips, forms), screens, ViewModels
libs.versions.toml   Module dependency catalog (streakLibs)
firebase/  Firestore rules
scripts/   Generators for icons and the app icon
fonts/     Roboto Flex license (OFL)
```

Firestore data: `users/{uid}/streakPosts/{id}` and `users/{uid}/timeStreaks/current`.

## License

Streak Logger is fully open source under the [MIT License](LICENSE). Issues and pull requests are welcome.
Roboto Flex is licensed under the SIL Open Font License ([fonts/OFL-RobotoFlex.txt](fonts/OFL-RobotoFlex.txt)).

## Credits

| Role | Name |
|---|---|
| Author | [`minhtrong67`](https://github.com/minhtrong67) |
| AI support | `Claude Sonnet 5.6` |
