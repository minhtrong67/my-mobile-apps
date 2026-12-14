<div align="center">

<img src="docs/logo.png" width="128" alt="Expenser logo" />

# Expenser

**Simple, fast personal expense tracker for Android.**

Material 3 Expressive · Kotlin · Jetpack Compose · Firebase

![Open Source](https://img.shields.io/badge/open%20source-100%25-2ea44f?style=for-the-badge)
![License](https://img.shields.io/badge/license-MIT-0B57D0?style=for-the-badge)
![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)

<img src="https://skillicons.dev/icons?i=kotlin,androidstudio,firebase,gradle,github&perline=5" alt="Tech stack" />

</div>

---

## Open source

Expenser is **fully open source**. Read it, fork it, change it, ship it. See [LICENSE](LICENSE).

## Features

| | |
|---|---|
| 💸 **Transactions** | Income and expenses with wallets, categories, notes and photos. Swipe to edit or delete. |
| 📊 **Statistics** | Donut charts by category, period navigator, shareable 9:16 report image that follows your light or dark theme. |
| 👛 **Wallets and categories** | Drag to reorder. Balances update instantly, even offline. |
| ☕ **Cafe log** | Track shops, drinks and ratings. |
| 🔔 **Reminders** | Daily reminder plus weekly and monthly report reminders, each with its own time. Exact-minute when Android allows it. |
| 📥 **Import / export** | JSON and CSV. |
| 🔐 **Sync** | Google sign-in, Firestore with offline-first writes. |

Amounts are shown in one format everywhere: `10.000đ`. Only the quick-input chips use short forms such as `20k`.

### Settings

- **Language** – English, Vietnamese or System
- **Theme** – Light, Dark or System
- **Colour** – 20 Material colours, or Material You dynamic colour
- **Font size** – Small, Medium or Large
- **Font** – System (default), Roboto Flex, Roboto, Inter or Google Sans Flex
- **Frosted glass** – translucent blur on bars, drawer, dialogs and sheets. Off by default. Real blur needs Android 12+; older phones get a more opaque tint.

## Tech stack

| Layer | Tools |
|---|---|
| Language | Kotlin 2.2 |
| UI | Jetpack Compose, Material 3 1.4 (Expressive motion, shapes, type) |
| Navigation | Navigation Compose |
| Data | Firebase Auth, Cloud Firestore, DataStore |
| Images | Coil |
| Build | Gradle (Kotlin DSL), AGP 8.13, R8 shrink |

## Getting started

```bash
git clone https://github.com/minhtrong67/my-kotlin-apps.git
cd my-kotlin-apps/expenser
```

1. Create an Android app in your Firebase project with package `com.expenser.app`, add your SHA-1 (`./gradlew signingReport`) and enable **Google** sign-in.
2. Put `google-services.json` in `app/`, or convert it into `.env` with `powershell -File scripts\make-env.ps1`.
3. Copy `.env.example` to `.env` and fill it in (below).
4. Open in Android Studio, sync Gradle, run.

| `.env` key | Purpose |
|---|---|
| `GOOGLE_SERVICES_JSON_BASE64` | `google-services.json` as Base64 |
| `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` | Release signing (debug key if unset) |
| `IMGBB_API_KEY` | Photo upload ([imgbb](https://api.imgbb.com/)) |

Never commit `.env`, keystores or `google-services.json`. They are already in `.gitignore`.

## Build

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat assembleRelease
```

The APK is named after the app: `app/build/outputs/apk/release/expenser.apk` (debug: `expenser-debug.apk`). Test performance on the release build.

## Project layout

```
app/src/main/
├─ java/com/expenser/app/
│  ├─ data/       Firestore repository, settings, import/export
│  ├─ reminder/   Alarm scheduler and receivers
│  ├─ ui/         App root, theme (incl. glass), components, screens
│  └─ util/       Formatting, periods, report image
└─ res/           Strings (en, vi), fonts, adaptive icon
scripts/          make-env.ps1, make-keystore.ps1
docs/             Logo
```

## Credits

- **Author:** [minhtrong67](https://github.com/minhtrong67)
- **AI support:** Claude Sonnet 5.5
- **Fonts:** Roboto, Roboto Flex, Inter and Google Sans Flex, all under the SIL Open Font License 1.1 (Roboto: Apache 2.0)

## License

[MIT](LICENSE) © minhtrong67
