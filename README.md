<div align="center">

# 📱 My Mobile Apps

**Native Android apps built with Kotlin, Jetpack Compose and Material 3 Expressive.**

<p>
  <img src="https://skillicons.dev/icons?i=kotlin,androidstudio,firebase,gradle&perline=4" alt="Kotlin, Android Studio, Firebase, Gradle" />
</p>

[![Platform](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-Native-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Material%203-Expressive-6750A4?style=flat-square&logo=materialdesign&logoColor=white)](https://m3.material.io/)
[![Apps](https://img.shields.io/badge/Apps-7-success?style=flat-square)](#-apps)

[**Download APKs**](https://www.dropbox.com/scl/fo/9yxxfwig0z5puir0gyi53/AOXIFjM2KdmxREZaQQ8UViQ?rlkey=ntwupfo2udlh8o1trnnyndmpy&st=7d4fd86l&dl=0) ·
[Apps](#-apps) ·
[Tech Stack](#-tech-stack) ·
[Getting Started](#-getting-started) ·
[Structure](#-repository-structure)

</div>

---

## 📖 Overview

A monorepo of seven independent Android apps that share the same principles:

| | Principle | Details |
| :-: | --- | --- |
| 🧱 | **Fully native** | Kotlin and Jetpack Compose only, no cross-platform runtime |
| 🪶 | **Lightweight** | Few dependencies, small APKs, fast startup |
| 🎨 | **Modern design** | Material 3 Expressive, dynamic color (Material You), light and dark themes |
| 🌐 | **Bilingual** | English and Vietnamese, switchable in-app |
| 📦 | **Self-contained** | Each app has its own Gradle build and README |

Several apps are native ports of companion web apps. They use the same Firebase project and data model, so data stays in sync between web and mobile.

## 🗂️ Apps

| | App | Description | Data | Docs |
| :-: | --- | --- | :-: | :-: |
| 📅 | **Calendar Pro** | Lunar-solar calendar with Vietnamese holidays, personal events and daily notifications | 💾 Local | [📄](./calendar-pro) |
| 💸 | **Expenser** | Personal finance tracker with wallets, statistics, 9:16 report images and a cafe journal | ☁️ Firebase | [📄](./expenser) |
| 🙂 | **Moody** | Private daily mood journal with history, calendar, statistics and reminders | 💾 Local + ☁️ Optional sync | [📄](./moody) |
| 🔥 | **Streak Logger** | Time-streak tracker with a live counter, journal and statistics | ☁️ Firebase | [📄](./streak-logger) |
| 🖼️ | **ThemeWall** | Switches wallpapers automatically with light and dark mode, or on your own schedule | 💾 Local | [📄](./theme-wall) |
| 🌄 | **Wallie** | Private wallpaper gallery for small communities, with uploads and admin review | ☁️ Firebase + ImgBB | [📄](./wallie) |
| 🔐 | **Wifi Vault** | Stores Wi-Fi names and passwords by category, with real-time sync and PDF/PNG reports | ☁️ Firebase | [📄](./wifi-vault) |

## ⬇️ Download

<div align="center">

[![Download from Dropbox](https://img.shields.io/badge/Download%20all%20apps-Dropbox-0061FF?style=for-the-badge&logo=dropbox&logoColor=white)](https://www.dropbox.com/scl/fo/9yxxfwig0z5puir0gyi53/AOXIFjM2KdmxREZaQQ8UViQ?rlkey=ntwupfo2udlh8o1trnnyndmpy&st=7d4fd86l&dl=0)

</div>

1. Download the APK of the app you want.
2. When prompted, allow installation from unknown sources (**Settings → Apps → Special access → Install unknown apps**).
3. Open the APK and tap **Install**.

> [!WARNING]
> These APKs are distributed outside Google Play. Only download them from the link above.

## ✨ Highlights

| | Feature | Description |
| :-: | --- | --- |
| 🎭 | **Material 3 Expressive** | Spring-based motion, shape-morphing buttons, `MaterialShapes`, wavy progress indicators |
| 🌈 | **Dynamic color** | Material You on Android 12+, plus custom palettes in several apps |
| 📡 | **Offline-first** | Firestore caching with optimistic writes in the Firebase-backed apps |
| 👆 | **Gesture-driven** | Swipe between tabs, swipe list items to edit or delete, predictive back |
| 💾 | **Data portability** | Import and export through JSON and CSV |

## 🧰 Tech Stack

<div align="center">

<img src="https://skillicons.dev/icons?i=kotlin,androidstudio,firebase,gradle,sqlite&perline=5" alt="Core technologies" />

</div>

| Category | Technology |
| --- | --- |
| **Language** | ![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white) |
| **UI** | ![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white) ![Material 3](https://img.shields.io/badge/Material%203%20Expressive-6750A4?style=flat-square&logo=materialdesign&logoColor=white) ![Coil](https://img.shields.io/badge/Coil-Image%20Loading-1E88E5?style=flat-square) |
| **Architecture** | Single-activity · ViewModel + StateFlow · Repository layer |
| **Local storage** | ![DataStore](https://img.shields.io/badge/Jetpack%20DataStore-3DDC84?style=flat-square&logo=android&logoColor=white) ![Room](https://img.shields.io/badge/Room-3DDC84?style=flat-square&logo=sqlite&logoColor=white) |
| **Backend** | ![Firebase Auth](https://img.shields.io/badge/Firebase%20Auth-FFCA28?style=flat-square&logo=firebase&logoColor=black) ![Firestore](https://img.shields.io/badge/Cloud%20Firestore-FFCA28?style=flat-square&logo=firebase&logoColor=black) ![Credential Manager](https://img.shields.io/badge/Credential%20Manager-4285F4?style=flat-square&logo=google&logoColor=white) |
| **Build** | ![Gradle](https://img.shields.io/badge/Gradle%20(Kotlin%20DSL)-02303A?style=flat-square&logo=gradle&logoColor=white) ![R8](https://img.shields.io/badge/R8-Minify%20%26%20Shrink-3DDC84?style=flat-square&logo=android&logoColor=white) |
| **IDE** | ![Android Studio](https://img.shields.io/badge/Android%20Studio-3DDC84?style=flat-square&logo=androidstudio&logoColor=white) |

### Technologies by app

| App | Compose M3 | DataStore | Room | Firebase | Coil | ImgBB |
| --- | :-: | :-: | :-: | :-: | :-: | :-: |
| Calendar Pro | ✅ | ✅ | – | – | – | – |
| Expenser | ✅ | ✅ | – | ✅ | ✅ | ✅ |
| Moody | ✅ | ✅ | ✅ | ✅ | ✅ | – |
| Streak Logger | ✅ | ✅ | – | ✅ | – | – |
| ThemeWall | ✅ | – ¹ | – | – | – | – |
| Wallie | ✅ | ✅ | – | ✅ | ✅ | ✅ |
| Wifi Vault | ✅ | ✅ | – | ✅ | – | – |

> ¹ ThemeWall stores its settings with `SharedPreferences`.
>
> Minimum Android version is 8.0 (API 26) for all apps except Wallie, which requires Android 10 (API 29).

## 🚀 Getting Started

### Prerequisites

- [Android Studio](https://developer.android.com/studio), latest stable release
- JDK 17 or newer
- The Android SDK Platform required by the app (see its README for `compileSdk`)
- An Android device or emulator running Android 8.0+

### Clone and run

```bash
git clone https://github.com/minhtrong67/my-mobile-apps.git
cd my-mobile-apps
```

1. In Android Studio, choose **File → Open** and select an app folder, for example `calendar-pro`.
2. Wait for Gradle sync to finish.
3. Select a device or emulator and click **Run ▶**.

### Build from the command line

```bash
cd calendar-pro
./gradlew assembleDebug      # Windows: .\gradlew.bat assembleDebug
./gradlew assembleRelease
```

The debug APK is written to `app/build/outputs/apk/debug/`.

> [!NOTE]
> ThemeWall and Wallie do not include a Gradle wrapper script. Open them in Android Studio, or generate the wrapper first with `gradle wrapper`.

### 🔥 Firebase configuration

Expenser, Moody, Streak Logger, Wallie and Wifi Vault use Firebase. Credentials are **never committed**.

1. Copy `.env.example` to `.env` in the app folder (Streak Logger also accepts `app/google-services.json`).
2. Fill in the values from the Firebase console under **Project settings → Your apps → Android**.
3. Register your signing certificate's SHA-1 (`./gradlew signingReport`) so Google sign-in works.

Moody runs in guest mode without any Firebase configuration. Each app's README lists its exact variables and Firestore rules.

### 🔏 Release signing

Release signing is configured with `keystore.properties` (see `keystore.properties.example` in the apps that provide one).

> [!CAUTION]
> Keystores and credential files are git-ignored. Never commit them.

## 📁 Repository Structure

```text
my-mobile-apps/
├── 📅 calendar-pro/     Lunar-solar calendar
├── 💸 expenser/         Expense tracker
├── 🙂 moody/            Mood journal
├── 🔥 streak-logger/    Streak tracker
├── 🖼️ theme-wall/       Light/dark wallpaper switcher
├── 🌄 wallie/           Community wallpaper gallery
├── 🔐 wifi-vault/       Wi-Fi password manager
└── 📄 README.md
```

Each app follows the standard Android layout (`app/src/main/java/...`) with its own `build.gradle.kts`, `settings.gradle.kts` and README.

## 🤝 Contributing

Issues and pull requests are welcome.

1. Fork the repository
2. Create a branch: `git checkout -b feature/your-feature`
3. Commit your changes: `git commit -m "Add your feature"`
4. Push the branch: `git push origin feature/your-feature`
5. Open a pull request

## 📄 License

Wifi Vault is released under the [MIT License](./wifi-vault/LICENSE). Check each app folder for license information before reusing its code.

## 👤 Author

**minhtrong67** · [@minhtrong67](https://github.com/minhtrong67)

---

<div align="center">

⭐ If you find these apps useful, consider giving the repository a star.

</div>
