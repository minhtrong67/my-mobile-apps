<div align="center">

<img src="docs/logo.png" width="112" alt="Moody logo" />

# Moody

**A fast, private mood journal for Android.**
Check in once a day, look back, understand yourself.

[![Android](https://img.shields.io/badge/Android_8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#-getting-started)
[![Kotlin](https://img.shields.io/badge/Kotlin_2.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack_Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Material 3](https://img.shields.io/badge/Material_3_Expressive-757575?style=for-the-badge&logo=materialdesign&logoColor=white)](https://m3.material.io)
[![Firebase](https://img.shields.io/badge/Firebase-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)](https://firebase.google.com)
[![Open Source](https://img.shields.io/badge/Open_Source-100%25-2ea44f?style=for-the-badge&logo=opensourceinitiative&logoColor=white)](LICENSE)

</div>

---

## ✨ Features

| | Feature | Details |
|:-:|---|---|
| 🌤️ | **Today** | Greeting, today's check-in, streak, weekly average, week strip, recent entries |
| ✍️ | **Check-in** | Five moods, activity chips, note, date & time picker. Saving or updating never asks to confirm |
| 🗓️ | **History** | Search, filters, sorting, swipe to edit / delete, month calendar |
| 📊 | **Statistics** | Week · month · year views, mood & activity charts, average mood by weekday, animated wavy progress bars — tap one to list its entries |
| 🖼️ | **Report image** | One-tap 1080 × 1920 PNG saved to *Pictures/Moody*, colored to match your light / dark theme |
| 🔔 | **Reminders** | Daily check-in, weekly and monthly reports — you choose the day and time of each; they work with the app closed |
| ☁️ | **Sync** | Guest mode (on-device) or Google sign-in with Firestore sync |
| 📦 | **Data** | Export / import everything as JSON or CSV |

## 🎨 Design

| | |
|---|---|
| **Material 3 Expressive** | Expressive shapes, springs and typography, tonal surfaces, wavy progress |
| **Frosted glass** | Translucent blur on the top bar, navigation bar, side menu, dialogs and sheets (Android 12+). Can be switched off in Settings |
| **Color** | 19 Material palettes or **Material You** (follows your wallpaper) |
| **Theme** | Light · Dark · System |
| **Font** | Roboto Flex (default) · Google Sans Flex · Inter · Roboto · system default |
| **Text size** | Small · Medium · Large |
| **Language** | English · Tiếng Việt · System — switches instantly |

## 🧰 Tech stack

| | Technology | Used for |
|:-:|---|---|
| <img src="https://skillicons.dev/icons?i=kotlin" width="32" /> | **Kotlin 2.0** | Language, coroutines, Flow |
| <img src="https://skillicons.dev/icons?i=androidstudio" width="32" /> | **Jetpack Compose + Material 3** | UI, theming, animation |
| <img src="https://skillicons.dev/icons?i=firebase" width="32" /> | **Firebase Auth + Firestore** | Google sign-in, cloud sync |
| <img src="https://skillicons.dev/icons?i=gradle" width="32" /> | **Gradle (Kotlin DSL)** | Version catalog, KSP, R8 shrinking |
| 🗄️ | **Room · DataStore** | Guest data · settings |
| ⏰ | **AlarmManager** | Exact reminders, restored after reboot |
| 🖼️ | **Coil · Reorderable** | Avatars · drag-and-drop lists |

Min SDK **26** (Android 8.0) · Target / compile SDK **35**

## 🚀 Getting started

**Requirements:** Android Studio Ladybug (2024.2)+ · JDK 17 · a device or emulator (API 26+)

```bash
git clone <repo-url> moody
cd moody
./gradlew installDebug        # Windows: .\gradlew.bat installDebug
```

The app runs in **guest mode** without any setup — data stays on the device.

### ☁️ Enable Google sign-in & sync

Firebase settings live in a git-ignored `.env` file (no `google-services.json`).

1. Copy `.env.example` to `.env`
2. Fill in the values from *Firebase console → Project settings → Your apps → Android*

| Key | Meaning |
|---|---|
| `FIREBASE_PROJECT_ID` | Project ID |
| `FIREBASE_PROJECT_NUMBER` | Project number |
| `FIREBASE_STORAGE_BUCKET` | Storage bucket (optional) |
| `FIREBASE_APP_ID` | Android app ID |
| `FIREBASE_API_KEY` | Web API key |
| `GOOGLE_WEB_CLIENT_ID` | OAuth **web** client ID |

3. Register `com.minhtrong67.moody` in Firebase and add your **SHA-1** (`./gradlew signingReport`)
4. Turn on the **Google** provider under *Authentication*, then rebuild

> 🔒 The API key ships inside the APK (normal for Firebase). Restrict it to your package + SHA-1 and protect data with Firestore rules: `users/{uid}/…` readable only by its owner.

## 📦 Build the APK

```bash
./gradlew assembleRelease
```

Output: `app/build/outputs/apk/release/moody.apk`

- **Signing** — copy `keystore.properties.example` to `keystore.properties` and fill it in. Without it the APK is signed with the debug key (fine for sideloading).
- **Version** — change `appVersionName` / `appVersionCode` at the top of `app/build.gradle.kts`.
- **Smoother first run** — compile ahead of time once:
  `adb shell cmd package compile -m speed-profile -f com.minhtrong67.moody`

## 🔔 Reminders

- **Android 13+** asks for the notification permission when you turn a reminder on.
- **Android 12+** — allow *Alarms & reminders* (Settings → Reminders) for exact timing.
- **Samsung / Xiaomi / Oppo** — set Moody to *Unrestricted* in battery settings.
- Alarms are restored after reboot, app update and time or time-zone changes.
- The daily reminder is skipped if you already checked in today.

## 🗂️ Data import / export

| Format | Export | Import |
|---|---|---|
| **JSON** | One file with entries, activities and moods | The same file |
| **CSV** | A `.zip` with `entries.csv`, `activities.csv`, `moods.csv` | The `.zip`, or one `.csv` |

Imports merge into existing data and never delete anything.

## 🏗️ Project structure

```
app/src/main/java/com/minhtrong67/moody/
├── data/        models · repository (Room ⇄ Firestore) · local / remote / auth
├── transfer/    JSON & CSV import / export
├── notify/      reminders (AlarmManager, receivers, notifications)
├── ui/
│   ├── theme/       palettes · Material 3 theme · Material You · fonts
│   ├── components/  cards · dialogs · frosted glass · skeletons · charts
│   ├── screens/     Login · Today · Check-in · History · Stats · Settings · Manage
│   └── MoodyRoot.kt app shell: pager, drawer, bars
└── util/        dates · statistics · report renderer
```

Single activity, unidirectional data flow: `MainViewModel` exposes `StateFlow`s from `DataRepository`, which reads Room (guest) or Firestore (signed in) behind one API.

## 🩺 Troubleshooting

| Problem | Fix |
|---|---|
| Google sign-in fails | Check SHA-1 + package name in Firebase, the Google provider, and `GOOGLE_WEB_CLIENT_ID` in `.env` |
| Sign-in button missing | `.env` is missing or incomplete |
| No reminders | Settings → Reminders → *Not receiving notifications?* and fix what is flagged |
| App closed unexpectedly | Next launch shows the error — tap **Copy** and share it |
| Choppy animations | Use a release build and run the `compile -m speed-profile` command |

## 🤝 Contributing

Moody is **100% open source**. Issues and pull requests are welcome.

## 👤 Credits

| | |
|---|---|
| **Author** | GitHub: `minhtrong67` |
| **AI support** | `Claude Sonnet 5.5` by [Anthropic](https://www.anthropic.com) |

Released under the [MIT License](LICENSE). Bundled fonts (Roboto, Roboto Flex, Inter, Google Sans Flex) are licensed under the [SIL Open Font License](https://openfontlicense.org).
