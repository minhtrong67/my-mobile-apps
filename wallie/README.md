<div align="center">

# Wallie

**Curated phone wallpapers for a small group of friends — native Android, Material 3 Expressive.**

Kotlin · Jetpack Compose · Firebase (Auth + Firestore) · ImgBB · Coil 3

</div>

---

## Overview

Wallie is a private wallpaper gallery. Members sign in with Google, browse portrait-only wallpapers, favorite them and set them
as their home or lock screen in one tap. Anyone can upload; a single administrator reviews submissions before they go live.
It is designed for small communities (a handful of users), so it stays simple to run: no backend of your own —
Firebase handles identity and data, ImgBB stores the images.

## Features

**For everyone**
- Google sign-in (Credential Manager + Firebase Auth) and a read-only demo mode
- Explore with search, sorting, category and optional **subcategory** filters
- **Categories** tab with a tile grid; open a category to drill into its subcategories
- Favorites, swipe between photos in the viewer, download to gallery, share, set as home / lock / both
- Upload wallpapers (portrait-ratio validation, EXIF-aware resize + JPEG compression before upload)
- Edit your own uploads (title, category, subcategory) and re-submit rejected ones
- Tap the upload preview to open a **pinch-to-zoom** viewer
- Editable profile (display name, avatar) and a dedicated **My uploads** screen under *Settings → Profile*
- Swipe list items: **right = edit / approve**, **left = delete / reject**

**For the administrator**
- Review queue with approve / reject (optional reason shown to the uploader)
- Manage every photo regardless of status
- Manage categories and subcategories (add, rename, reorder by creation, delete with safe re-assignment)
- Admin uploads are published immediately

**Look & feel**
- Material 3 Expressive: springy motion scheme, cookie shapes, `LoadingIndicator`, floating pill dock
- Theme styles: **Material You**, **Expressive** (12 M3 theme colors), **Liquid Glass**, **Frosted Glass**
- **Seasonal themes** (Auto / Spring / Summer / Autumn / Winter) with optional falling petals, leaves, snow
- Light / dark / system, AMOLED black, Roboto Flex (M3E font) or the **system font** (toggle)
- Optional **hide dock on scroll**, scroll-to-top button, Vietnamese & English, notifications for review results

## Tech stack

| Area | Choice |
| --- | --- |
| Language / UI | Kotlin 2.2, Jetpack Compose, Material 3 `1.5.0-alpha04` (Expressive APIs) |
| Auth / data | Firebase Authentication, Cloud Firestore, Credential Manager (Google ID) |
| Images | ImgBB API (upload), Coil 3 (OkHttp, 256 MB disk cache, 25 % memory cache) |
| State | `AndroidViewModel` + `StateFlow`, DataStore (preferences) |
| Build | AGP 8.13, Gradle 8.13, R8 + resource shrinking, JDK 17+ (tested with JBR 21) |

## Sample data
On the first sign-in of the administrator account the app seeds Firestore with 12 categories, ~25 subcategories and ~50 portrait
wallpapers hosted on Unsplash (cropped to 1080×2160 through image-CDN parameters). Seeding is idempotent (fixed document ids) and tracked by
`seedVersion` on the admin's profile; run it again from *Settings → Manage → Load sample data*. Photos are © their Unsplash authors, used under the Unsplash License.

## Project structure

```
app/src/main/java/com/minhtrong67/wallie/
├── MainActivity.kt / WallieApp.kt   entry point, Coil image loader
├── AppViewModel.kt                  app state, use-cases, notifications
├── Repo.kt                          Repo interface · FirebaseRepo · DemoRepo
├── Net.kt                           ImgBB upload, image compression, wallpaper/gallery helpers
├── Models.kt / Strings.kt           data classes · VI/EN strings
├── Theme.kt / Kit.kt                palettes, glass styles, seasons · shared UI (dock, swipe rows, zoom…)
└── App.kt, Browse.kt, Admin.kt, Editor.kt, DetailScreen.kt, MyUploads.kt, SettingsScreen.kt, LoginScreen.kt
firestore.rules                      security rules (deploy these!)
```

## Getting started

### 1. Prerequisites
Android Studio (recent), JDK 17 or newer, an Android device/emulator with API 29+.

### 2. Firebase
1. Create a Firebase project and add an Android app with package `com.minhtrong67.wallie`.
2. **Authentication → Sign-in method → Google**: enable.
3. Add the **SHA-1 / SHA-256** of every keystore you build with (`gradlew signingReport`), then download
   `google-services.json` into `app/`.
4. Create a **Firestore** database and paste `firestore.rules` into *Rules → Publish*.

### 3. ImgBB
Create an API key at <https://api.imgbb.com/>.

### 4. Local configuration
Create `local.properties` in the project root (it is git-ignored):

```properties
IMGBB_API_KEY=your_imgbb_key
ADMIN_EMAIL=you@gmail.com
```

> The admin e-mail must also be set in `firestore.rules` (`isAdminEmail()`); the rules are what actually enforce it.

### 5. Run / build
```bash
./gradlew installDebug          # debug build on a connected device
./gradlew assembleRelease       # → app/build/outputs/apk/release/wallie-release.apk (copied to /release)
```
Without `google-services.json` the app starts in demo mode only. Release builds are signed with the debug keystore unless a
`keystore.properties` file is present (see `keystore.properties.example`); remember to register that keystore's SHA-1 in Firebase.

## Security model

- **Exactly one administrator.** Admin = the verified Google e-mail equal to `ADMIN_EMAIL`. Firestore rules compute this from the
  auth token, and every user document must satisfy `isAdmin == isAdminEmail()`, so no other account can ever be (or write itself as) admin.
- Regular users can only create wallpapers in `pending` state and can only edit `title`, `category`, `subCategory` or re-submit (`status → pending`) on their own items.
- Only the admin can write categories, approve/reject and edit others' photos. Users can read only their own profile document.
- Secrets (`local.properties`, `google-services.json`, keystores) are git-ignored. Note that the ImgBB key is compiled into the APK
  (client-side upload) — acceptable for a small private group, but do not distribute the APK publicly.

## Performance & size

- Grid cards load ImgBB *medium* thumbnails; the viewer stacks the thumbnail under the full image and pre-fetches neighbours.
- Uploads are resized to ≤ 2560 px and recompressed (JPEG 90) after applying EXIF orientation.
- Release builds enable R8 minification + resource shrinking, keep only `vi`/`en` locales and bundle a ~100 KB subset of Roboto Flex.

## Configuration reference

| Key | Where | Purpose |
| --- | --- | --- |
| `IMGBB_API_KEY` | `local.properties` | image hosting key |
| `ADMIN_EMAIL` | `local.properties` + `firestore.rules` | the only administrator |
| `MIN_RATIO`, `MAX_RATIO`, `MIN_WIDTH` | `Models.kt` | accepted wallpaper geometry (portrait 1.6–2.4, ≥ 720 px wide) |

## Roadmap ideas
Push notifications through FCM · per-user collections · report/flag flow · tablet layouts.

## Credits

Designed and built by **minhtrong67** with **Claude Sonnet 5.5** (AI pair-programming).

## License

No license has been chosen yet. Add a `LICENSE` file before publishing the source.
