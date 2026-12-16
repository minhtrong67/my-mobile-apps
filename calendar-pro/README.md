<div align="center">

<img src="branding/icon-512.png" width="128" alt="Calendar Pro app icon" />

# Calendar Pro

**Vietnamese lunar-solar calendar, almanac and holiday countdown — native Android.**
Built with Kotlin, Jetpack Compose and Material 3 Expressive. 100% open source, 100% offline.

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%203-Expressive-6750A4?style=for-the-badge&logo=materialdesign&logoColor=white)

![Gradle](https://img.shields.io/badge/Gradle-8.9-02303A?logo=gradle&logoColor=white)
![JDK](https://img.shields.io/badge/JDK-21-ED8B00?logo=openjdk&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-green)
![Open Source](https://img.shields.io/badge/Open%20Source-%E2%9D%A4-red)
![PRs welcome](https://img.shields.io/badge/PRs-welcome-brightgreen)

</div>

---

## ✨ Highlights

| | Feature | What you get |
|---|---|---|
| 🏠 | **Home** | Week strip, today's lunar date, can-chi, day star, travel directions, lucky hours, upcoming events |
| 📅 | **Calendar** | Swipeable month grid with lunar dates, holidays, vegetarian days and your own events |
| 📖 | **Almanac** | Convert solar ⇄ lunar dates and read the full almanac for any day (1900–2100) |
| ⏳ | **Countdown** | Live countdown to holidays and personal events, plus year-progress (solar / lunar) |
| 🔔 | **Reminders** | One short notification at your chosen time: daily summary, vegetarian days, holidays you pick, your own events |
| 🎨 | **Material You** | Dynamic color from your wallpaper, or pick one of 19 Material accent colors |
| 🧊 | **Frosted glass** | Blurred, translucent bottom bar, side drawer and sheets, with solid fallbacks |
| 🌗 | **Appearance** | Light / dark / system, 3 text sizes, Google Sans Flex by default (switch to the system font anytime) |
| 🌐 | **Languages** | Tiếng Việt, English or follow the system |
| 📲 | **Adaptive** | Portrait and landscape layouts, edge-to-edge, predictive back |

## 🧱 Tech stack

<p>
  <img src="https://skillicons.dev/icons?i=kotlin,androidstudio,gradle,java,git,github&perline=6" alt="Tech stack icons" />
</p>

| Layer | Technology |
|---|---|
| Language | Kotlin 2.1 |
| UI | Jetpack Compose (BOM 2025.01), Material 3, custom Expressive shapes |
| State | `ViewModel` + `StateFlow` |
| Storage | Jetpack DataStore (settings, personal events) |
| Notifications | `AlarmManager` + `BroadcastReceiver` (re-scheduled after reboot) |
| Build | Gradle 8.9, AGP 8.7, R8, baseline profile |
| Data | Bundled JSON assets (holidays EN/VI), no network |

## 🚀 Getting started

**Requirements:** Android Studio (latest), JDK 21, Android SDK Platform 35.

```bash
git clone https://github.com/minhtrong67/calendar-pro.git
cd calendar-pro
./gradlew assembleDebug        # debug APK
./gradlew assembleRelease      # release APK (signed with the debug key)
./gradlew testDebugUnitTest    # lunar calendar & holiday unit tests
```

Open the folder in Android Studio, set **Settings → Build Tools → Gradle → Gradle JDK** to 21, then press ▶.

### Build output

| Variant | File |
|---|---|
| Debug | `app/build/outputs/apk/debug/calendar-pro-1.2.3-debug.apk` |
| Release | `app/build/outputs/apk/release/calendar-pro-1.2.3-release.apk` |

> The release build is signed with the debug key so it installs right away. Use your own keystore before publishing to Google Play.

## ⚙️ Settings reference

| Setting | Options |
|---|---|
| Appearance | Light · Dark · System |
| Language | Tiếng Việt · English · System |
| System font | Off = Google Sans Flex (M3E, default) · On = your device font |
| Frosted glass | On/off (Android 12+) — blur behind the bottom bar, side drawer and sheets |
| Hide bottom bar on scroll | On/off — the dock hides when scrolling down and returns when scrolling up (portrait) |
| Text size | Small · Medium · Large |
| Theme color *(accordion)* | Material You (Android 12+) · 19 accent colors · daily rotation · random |
| Notifications | On/off · time · daily summary · vegetarian days · my events · pick holidays · test |

## 🗂️ Project structure

```text
calendar-pro/
├── app/src/main/
│   ├── java/com/gnort67/calendarpro/
│   │   ├── core/      Lunar calendar, holidays, year progress (pure Kotlin)
│   │   ├── data/      Asset loader, DataStore settings & events
│   │   ├── notify/    Reminders (alarm + receivers)
│   │   ├── ui/        Theme, components, screens, sheets
│   │   └── util/      Add-to-calendar, share image
│   ├── assets/data/   Holiday data (JSON)
│   └── res/           Strings (vi/en), icons, fonts
├── branding/          App icon, Windows .ico and Store logo assets
└── gradle/            Gradle wrapper
```

## 🔒 Privacy

No account, no ads, no analytics and **no internet permission**. Settings and personal events stay on your device.

## 🧪 Accuracy

The lunar-calendar core (Hồ Ngọc Đức's algorithm, GMT+7) was ported from the original web app and cross-checked against it on **2,169 dates and holiday calculations** with identical results.

## 🤝 Contributing

Issues and pull requests are welcome. Please keep changes small and focused, and run `./gradlew testDebugUnitTest` before opening a PR.

## 📄 License

Released under the [MIT License](LICENSE).

## 👥 Credits

| | |
|---|---|
| **Author** | [`minhtrong67`](https://github.com/minhtrong67) — design & development |
| **AI support** | `Claude Sonnet 5.5` by Anthropic — design & code partner |
