<div align="center">

<img src="docs/logo.png" width="128" alt="Wallie logo"/>

# Wallie

**A private, curated phone-wallpaper gallery — native Android, built with Material 3 Expressive.**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203%20Expressive-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Firebase](https://img.shields.io/badge/Firebase-Auth%20%2B%20Firestore-FFCA28?logo=firebase&logoColor=black)](https://firebase.google.com)
[![Android](https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Gradle](https://img.shields.io/badge/Gradle-8.13-02303A?logo=gradle&logoColor=white)](https://gradle.org)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
![Open Source](https://img.shields.io/badge/open%20source-100%25-brightgreen)

<a href="https://skillicons.dev"><img src="https://skillicons.dev/icons?i=kotlin,androidstudio,firebase,gradle,github&perline=5" alt="Tech stack"/></a>

</div>

---

## ✨ Overview

Wallie lets a small group of friends share portrait wallpapers. Members sign in with Google, browse by category, favorite
photos and set them as the **home / lock screen** in one tap. Anyone can upload; one administrator reviews submissions
before they go live. There is **no custom backend** — Firebase handles identity and data, ImgBB hosts the images.

> 100 % open source under the MIT license. Fork it, run your own gallery, and make it yours.

## 🧩 Highlights

| | |
|---|---|
| 🎨 **Material 3 Expressive** | Springy motion, cookie / burst shapes, floating pill dock, `LoadingIndicator`, Roboto Flex |
| 🌗 **Personalization** | Light / dark / system · 12 M3 theme colors · Material You · Frosted Glass · seasonal themes · text size · language (EN / VI) |
| 🗂️ **Categories** | Two-level categories with a searchable cover-photo grid and sub-category filters |
| 🖼️ **Wallpapers** | Portrait-ratio validation, pinch-to-zoom preview, set as home / lock / both, download, share |
| 🛡️ **Moderation** | Review queue with reasons, swipe-to-approve / reject, manage everything from one place |
| ⚡ **Fast** | Thumbnail-first loading, pre-fetching, 256 MB disk cache, EXIF-aware resize + compression before upload |

## 🏗️ Architecture

```mermaid
flowchart LR
    UI["Jetpack Compose UI<br/>(M3 Expressive)"] --> VM["AppViewModel<br/>StateFlow"]
    VM --> Repo{{"Repo interface"}}
    Repo --> FB["FirebaseRepo<br/>Auth · Firestore"]
    Repo --> Demo["DemoRepo<br/>(offline demo)"]
    VM --> Img["ImgBB upload<br/>(resize + JPEG)"]
    UI --> Coil["Coil 3<br/>memory + disk cache"]
    FB -. security rules .-> Rules[("firestore.rules")]
```

## 🛠️ Tech stack

<p>
<img src="https://skillicons.dev/icons?i=kotlin,androidstudio,firebase,gradle" height="44" alt=""/>
</p>

| Area | Choice |
| --- | --- |
| Language / UI | Kotlin 2.2 · Jetpack Compose · Material 3 `1.5.0-alpha04` (Expressive APIs) |
| Auth / data | Firebase Authentication · Cloud Firestore · Credential Manager (Google ID) |
| Images | ImgBB API (upload) · Coil 3 + OkHttp (loading, caching) |
| State / storage | `AndroidViewModel` + `StateFlow` · Jetpack DataStore |
| Build | AGP 8.13 · Gradle 8.13 · R8 + resource shrinking · JDK 17+ (tested with JBR 21) |

## 🚀 Getting started

**Prerequisites:** Android Studio (recent), JDK 17+, a device or emulator running Android 10 (API 29) or newer.

1. **Clone** the repository and open it in Android Studio.
2. **Firebase** — create a project and add an Android app with package `com.minhtrong67.wallie`.
   - *Authentication → Sign-in method → Google*: enable.
   - Register the **SHA-1 / SHA-256** of every keystore you build with (`./gradlew signingReport`), then download
     `google-services.json` into `app/`.
   - Create a **Firestore** database and publish [`firestore.rules`](firestore.rules).
3. **ImgBB** — create an API key at <https://api.imgbb.com/>.
4. **Local config** — create `local.properties` (git-ignored):

   ```properties
   IMGBB_API_KEY=your_imgbb_key
   ADMIN_EMAIL=you@gmail.com
   ```

   Also replace the e-mail in `firestore.rules` (`isAdminEmail()`) — the rules are what actually enforce it.
5. **Run**

   ```bash
   ./gradlew installDebug        # debug build on a connected device
   ./gradlew assembleRelease     # → app/build/outputs/apk/release/Wallie-release.apk  (copy: release/Wallie.apk)
   ```

Without `google-services.json` the app starts in demo mode. Release builds are signed with the debug keystore unless a
`keystore.properties` file exists (see `keystore.properties.example`).

## 🔐 Security model

- **Exactly one administrator** — the verified Google e-mail equal to `ADMIN_EMAIL`. Firestore rules compute this from the auth
  token and force `isAdmin == isAdminEmail()` on every user document, so no other account can become admin.
- Regular users can only create wallpapers in `pending` state and edit `title`, `category`, `subCategory` (or re-submit) on their own items.
- Only the admin writes categories, moderates, and edits others' photos. Users can read only their own profile.
- Field length limits (title ≤ 60, category name ≤ 30) are enforced both in the app and in the rules.
- Secrets (`local.properties`, `google-services.json`, keystores) are git-ignored. The ImgBB key is compiled into the APK
  (client-side upload) — fine for a small private group, but don't distribute the APK publicly.

## 🌱 Sample data

On the administrator's first sign-in the app seeds Firestore with 12 categories, ~25 subcategories and ~50 portrait wallpapers
from Unsplash (cropped to 1080×2160 through image-CDN parameters). Seeding is idempotent and tracked by `seedVersion` on the
admin profile. Photos belong to their authors and are used under the [Unsplash License](https://unsplash.com/license).

## 📁 Project structure

```
app/src/main/java/com/minhtrong67/wallie/
├── MainActivity.kt · WallieApp.kt       entry point, Coil image loader
├── AppViewModel.kt                      state, use-cases, notifications
├── Repo.kt                              Repo interface · FirebaseRepo · DemoRepo
├── Net.kt · SeedData.kt                 ImgBB, image processing · sample content
├── Models.kt · Strings.kt · Settings.kt data, EN/VI strings, preferences
├── Theme.kt · Kit.kt                    palettes, frosted glass, seasons · shared UI components
└── App · Browse · Admin · Editor · DetailScreen · MyUploads · SettingsScreen · LoginScreen
firestore.rules                          security rules — deploy these
docs/logo.png                            app logo
```

## 🗺️ Roadmap

- [ ] Push notifications through FCM
- [ ] Report / flag flow
- [ ] Tablet and landscape layouts
- [ ] Baseline profile for even faster cold starts

## 🤝 Contributing

Issues and pull requests are welcome. Please keep code style consistent (Kotlin official), keep UI strings in `Strings.kt`
(both languages) and never commit secrets.

## 👤 Credits

Created by **[minhtrong67](https://github.com/minhtrong67)** with AI support from **Claude Sonnet 5.5**.

## 📄 License

Released under the [MIT License](LICENSE).
