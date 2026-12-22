<div align="center">

# 📱 My Mobile Apps

**7 native Android apps · Kotlin + Jetpack Compose + Material 3 Expressive**

<img alt="Android 8+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white">
<img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white">
<img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white">
<img alt="Material 3" src="https://img.shields.io/badge/Material%203-Expressive-6750A4?logo=materialdesign&logoColor=white">

<a href="https://github.com/minhtrong67/my-mobile-apps/releases"><img alt="Download APKs" src="https://img.shields.io/badge/⬇_Download_APKs-Releases-2ea44f?style=for-the-badge"></a>

<table>
<tr>
<td align="center" width="200"><a href="./calendar-pro"><img src="./calendar-pro/branding/icon-512.png" width="72" alt=""><br><b>Calendar Pro</b></a><br><sub>Lunar-solar calendar</sub></td>
<td align="center" width="200"><a href="./expenser"><img src="./expenser/docs/logo.png" width="72" alt=""><br><b>Expenser</b></a><br><sub>Personal finance</sub></td>
<td align="center" width="200"><a href="./moody"><img src="./moody/docs/logo.png" width="72" alt=""><br><b>Moody</b></a><br><sub>Mood journal</sub></td>
<td align="center" width="200"><a href="./streak-logger"><img src="./streak-logger/app/ic_launcher-playstore.png" width="72" alt=""><br><b>Streak Logger</b></a><br><sub>Streak tracker</sub></td>
</tr>
<tr>
<td align="center" width="200"><a href="./theme-wall"><img src="./theme-wall/docs/logo.png" width="72" alt=""><br><b>ThemeWall</b></a><br><sub>Light/dark wallpaper</sub></td>
<td align="center" width="200"><a href="./wallie"><img src="./wallie/docs/logo.png" width="72" alt=""><br><b>Wallie</b></a><br><sub>Wallpaper gallery</sub></td>
<td align="center" width="200"><a href="./wifi-vault"><img src="./wifi-vault/store/ic_launcher-playstore.png" width="72" alt=""><br><b>Wifi Vault</b></a><br><sub>Wi-Fi password keeper</sub></td>
</tr>
</table>

</div>

## 🗂️ Where your data lives

| App | 💾 On device | ☁️ Firebase | 🖼️ ImgBB |
| :--- | :---: | :---: | :---: |
| Calendar Pro | ✅ | | |
| Expenser | | ✅ | ✅ |
| Moody | ✅ | optional | |
| Streak Logger | | ✅ | |
| ThemeWall | ✅ | | |
| Wallie | | ✅ | ✅ |
| Wifi Vault | | ✅ | |

## 📥 Install

```mermaid
flowchart LR
    A["📦 Open Releases"] --> B["⬇️ Download APK"] --> C["🔓 Allow unknown apps"] --> D["✅ Install"]
```

> [!NOTE]
> Requires Android 8.0+ (**Wallie: Android 10+**). These APKs are distributed outside Google Play, so only download them from this repository.

## 🛠️ Development

You need **Android Studio**, **JDK 17+** and the Android SDK.

```bash
git clone https://github.com/minhtrong67/my-mobile-apps.git
cd my-mobile-apps/calendar-pro   # or any app folder
./gradlew assembleDebug          # Windows: .\gradlew.bat assembleDebug
```

ThemeWall and Wallie have no wrapper script: open them in Android Studio, or run `gradle wrapper` first.

<details>
<summary><b>🔥 Firebase setup</b> (Expenser, Moody, Streak Logger, Wallie, Wifi Vault)</summary>

For Expenser, Moody, Streak Logger and Wifi Vault:

1. Copy `.env.example` to `.env` in the app folder (Streak Logger also accepts `app/google-services.json`).
2. Fill in the values from **Firebase console → Project settings → Your apps**.
3. Register your SHA-1 (`./gradlew signingReport`) so Google sign-in works.

**Wallie** is different: put `google-services.json` in `app/`, and copy `local.properties.example` to `local.properties`.

Moody runs in guest mode and Wallie in demo mode without Firebase. See each app's README for details.

</details>

<details>
<summary><b>🔏 Release signing</b></summary>

Configure `keystore.properties` (see `keystore.properties.example` where provided). Never commit keystores or credentials.

</details>

---

<div align="center">

Made by <a href="https://github.com/minhtrong67">minhtrong67</a> · See each app folder for its license

</div>
