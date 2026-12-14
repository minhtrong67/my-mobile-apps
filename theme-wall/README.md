<div align="center">

<img src="docs/logo.png" alt="ThemeWall logo" width="128" height="128" />

# ThemeWall

**Wallpapers that follow your theme.**
A lightweight, native Android app that swaps your home and lock screen wallpaper when the system, or your own schedule, switches between light and dark.

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.3-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-1.13-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Material 3 Expressive](https://img.shields.io/badge/Material%203-Expressive-6750A4?style=for-the-badge&logo=materialdesign&logoColor=white)

![Open Source](https://img.shields.io/badge/Open%20Source-100%25-brightgreen?style=for-the-badge&logo=opensourceinitiative&logoColor=white)
![License: MIT](https://img.shields.io/badge/License-MIT-blue?style=for-the-badge)
![No ads or tracking](https://img.shields.io/badge/No%20ads%20%7C%20No%20tracking-informational?style=for-the-badge)

</div>

---

## ✨ Highlights

| | Feature | What it does |
|---|---|---|
| 🌗 | **Auto switch** | One light and one dark image per set, applied the moment the mode changes. |
| 🕒 | **Custom times** | Ignore the system theme and switch by clock (for example light from 06:00, dark from 18:00). |
| 🗂️ | **Wallpaper sets** | Create, rename, delete and select multiple sets. Tap a set to apply it. |
| 🌅 | **Time of day** | Optional Morning / Afternoon / Evening / Night images for each mode. |
| ✂️ | **Built-in cropper** | Pan and zoom (pinch or double-tap) in a frame that matches your screen. EXIF rotation is respected. |
| 🪟 | **Frosted glass** | Translucent, blurred bars and dialogs in the Android 17 style (Android 12+, can be turned off). |
| 🎨 | **Material You and palettes** | Dynamic color, or ten Material 3 Expressive palettes (Expressive variant, 2025 color spec), in light or dark. |
| 🔤 | **Text options** | Small / Medium / Large text and five fonts: Roboto Flex (default), Google Sans Flex, Inter, Roboto, or the system font. |
| 🌍 | **Languages** | English, Tiếng Việt, or follow the system. |

## 🧭 App tour

| Tab | Purpose |
|-----|---------|
| **Home** | Auto-switch toggle, service status, light/dark previews, apply target (home, lock, both). |
| **Sets** | All wallpaper sets. Tap to use, long menu to rename or delete, button to add. |
| **Schedule** | Custom light/dark times and time-of-day images for the active set. |
| **Settings** | Theme, color, frosted glass, text size and font, language, dimming, background behavior, About. |

Swipe left and right to move between tabs.

## 🛠️ Tech stack

| Layer | Technology |
|-------|------------|
| Language | ![Kotlin](https://img.shields.io/badge/-Kotlin-7F52FF?logo=kotlin&logoColor=white) |
| UI | ![Jetpack Compose](https://img.shields.io/badge/-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white) ![Material 3](https://img.shields.io/badge/-Material%203%20Expressive-6750A4?logo=materialdesign&logoColor=white) |
| Blur | [Haze](https://github.com/chrisbanes/haze) 2.0 (backdrop blur), platform window blur for dialogs |
| Typography | Roboto Flex (default), Google Sans Flex, Inter, Roboto: bundled OFL subsets with Vietnamese |
| Build | ![Gradle](https://img.shields.io/badge/-Gradle%209.6-02303A?logo=gradle&logoColor=white) ![AGP](https://img.shields.io/badge/-AGP%209.5-3DDC84?logo=android&logoColor=white) ![Android Studio](https://img.shields.io/badge/-Android%20Studio-3DDC84?logo=androidstudio&logoColor=white) |
| Platform | ![Android](https://img.shields.io/badge/-Android%208.0%2B-3DDC84?logo=android&logoColor=white) targeting API 35, compiled against 37.1 |

## ⚙️ How it works

Android does not deliver the "dark mode changed" broadcast to manifest receivers, so ThemeWall runs a small foreground service (`specialUse`) that registers a receiver at runtime.

```mermaid
flowchart LR
    A[System event<br/>theme · time · time zone] --> B[Debounce 300 ms]
    C[Alarm<br/>custom times · time-of-day edges] --> B
    B --> D{State key changed?<br/>mode + slot}
    D -- no --> E[Do nothing]
    D -- yes --> F[Resolve image<br/>active set → slot → main]
    F --> G[WallpaperManager.setStream]
    G --> H[Re-check once after 1.5 s]
```

- Images are streamed from disk; a bitmap is created only when dimming is on.
- One inexact `setAndAllowWhileIdle` alarm at a time covers custom times and time-of-day edges (no exact-alarm permission).
- No polling. The service wakes only for system events and its own alarm.

> Apps cannot change the **system** theme without a special permission. Custom times switch the *wallpaper mode*. To make the whole UI follow a schedule, use your device's own scheduled dark mode; ThemeWall follows it automatically.

## 🚀 Getting started

### Requirements

| Item | Version |
|------|---------|
| Android Studio | Recent stable release that supports AGP 9.5 |
| JDK | 17 or newer (tested with OpenJDK 21) |
| Android SDK | Platform **37.1** (SDK Manager) |
| Gradle / AGP | 9.6.0 / 9.5.1 (Kotlin 2.3 is aligned by the Compose plugin) |

### Build

```bash
git clone https://github.com/minhtrong67/my-kotlin-apps.git
cd my-kotlin-apps/theme-wall

gradle wrapper --gradle-version 9.6.0     # only if gradlew is missing
./gradlew assembleRelease                 # Windows: .\gradlew.bat assembleRelease
```

Output: `app/build/outputs/apk/release/theme-wall.apk` (kebab-case, named after the app).
The release build is signed with the debug keystore so it installs without setup. Use your own `signingConfig` for wider distribution.
Always judge performance on the **release** build; debug builds of Compose apps are noticeably slower.

Versioning: edit `appVersion` in `app/build.gradle.kts`; `versionCode = MAJOR·10000 + MINOR·100 + PATCH`.

## 🔐 Permissions

| Permission | Why |
|------------|-----|
| `SET_WALLPAPER` | Change home and lock screen wallpaper |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` | Keep the theme watcher alive |
| `POST_NOTIFICATIONS` | Show the minimal service notification on Android 13+ |
| `RECEIVE_BOOT_COMPLETED` | Resume watching after reboot or app update |

No network access, analytics or ads. Images stay in private app storage and backups are disabled. Links open in your browser.

## 📱 Samsung / One UI tips

1. **Settings → Apps → ThemeWall → Battery → Unrestricted**.
2. Remove ThemeWall from **Settings → Battery → Background usage limits → Sleeping apps**.
3. Use a static lock screen; Samsung dynamic lock screen services can override the lock wallpaper.

To hide the notification, long-press it and turn off the "Theme watcher" channel. The service keeps running.

## 🗂️ Project structure

```
theme-wall/
├── app/src/main/java/com/gnort67/wallpaperswitcher/
│   ├── MainActivity.kt          Entry point, service start, kill detection
│   ├── App.kt                   Scaffold, pager, navigation, actions
│   ├── HomeScreen.kt            Status, previews, apply target
│   ├── Sets.kt                  Wallpaper sets list and dialogs
│   ├── Schedule.kt              Custom times and time-of-day slots
│   ├── SettingsScreen.kt        Appearance, text, language, about
│   ├── Components.kt            Shared UI blocks, dialogs, tooltips, preview cache
│   ├── Theme.kt / Palettes.kt   Expressive theme, typography, generated palettes
│   ├── Glass.kt                 Frosted-glass helpers (Haze + window blur)
│   ├── Crop.kt / ImageTools.kt  Cropper, decoding, EXIF, JPEG export
│   ├── Prefs.kt                 Settings and wallpaper sets
│   ├── WallpaperApplier.kt      File layout, slots, custom times, applying
│   └── ThemeWatcherService.kt   Foreground service, alarms, boot receiver
├── app/src/main/res/font/       Bundled font subsets (4 families)
├── docs/                        Logo and third-party licenses
└── LICENSE
```

Images live in `filesDir` as `wp_<setId>_<l|d>_<slot>.jpg` (`slot` 0 is the main image, 1 to 4 are morning to night).

## 🗺️ Roadmap

- [ ] Quick Settings tile for auto switch
- [ ] Separate images for home and lock screen
- [ ] Editable time-of-day boundaries

## 🤝 Contributing

ThemeWall is fully open source. Issues and pull requests are welcome:

1. Fork the repository and create a branch.
2. Keep changes focused and match the existing Kotlin style.
3. Test a **release** build on a real device.
4. Open a pull request describing what and why.

## 📄 License

Released under the [MIT License](LICENSE). The bundled fonts (Roboto Flex, Google Sans Flex, Inter, Roboto) are licensed under the SIL Open Font License 1.1; see [docs/licenses](docs/licenses).

## 💙 Credits

- **Author:** [minhtrong67](https://github.com/minhtrong67)
- **AI support:** Claude Sonnet 5.5 (Anthropic)
- Built on Jetpack Compose, Material 3 Expressive, [Haze](https://github.com/chrisbanes/haze) and the Roboto Flex, Google Sans Flex, Inter and Roboto fonts.

<div align="center">

![Made with Claude](https://img.shields.io/badge/AI%20support-Claude%20Sonnet%205.5-D97757?style=flat-square&logo=claude&logoColor=white)
![Author](https://img.shields.io/badge/Author-minhtrong67-181717?style=flat-square&logo=github&logoColor=white)

</div>
