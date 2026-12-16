// AGP 9 đã tích hợp sẵn Kotlin, không khai báo plugin org.jetbrains.kotlin.android nữa.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val appVersionName = "1.1.0"
val appVersionCode = 2

// Tên file APK: cache-cleaner-<phiên-bản>-release.apk (cùng quy ước với calendar-pro)
base.archivesName.set("cache-cleaner-$appVersionName")

android {
    namespace = "com.dev.cachecleaner"
    // material3 1.5.0 / Compose 1.12 yêu cầu compile với Android API 37
    // (cài "Android SDK Platform 37" trong SDK Manager). targetSdk giữ ở 36 cho ổn định.
    compileSdk = 37

    defaultConfig {
        applicationId = "com.dev.cachecleaner"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Ký bằng debug key để APK release cài được ngay khi dùng cá nhân.
            // Khi phát hành thật, thay bằng keystore riêng.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

// Các API Material 3 Expressive (MaterialExpressiveTheme, LargeFlexibleTopAppBar, ToggleButton,
// LinearWavyProgressIndicator, MaterialShapes...) chỉ công khai từ material3 1.5.0.
// Bản 1.4.0 vẫn để chúng ở dạng internal nên không biên dịch được.
// Không dùng Compose BOM ở đây để tránh BOM cũ kéo material3 xuống bản thấp hơn.
dependencies {
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.icons.core)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
}
