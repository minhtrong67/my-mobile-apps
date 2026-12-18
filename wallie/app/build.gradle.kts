import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.gms.google-services") apply false
}
// Chỉ bật Firebase khi đã có app/google-services.json (chưa có -> app chạy chế độ Demo)
if (file("google-services.json").exists()) apply(plugin = "com.google.gms.google-services")

// Đọc qua providers.fileContents để Configuration Cache theo dõi: đổi local.properties / keystore.properties là cache tự làm mới
// (đọc bằng java.io thì sửa IMGBB_API_KEY mà build vẫn dùng giá trị cũ trong cache).
fun propsOf(name: String): Properties = Properties().apply {
    val text = providers.fileContents(rootProject.layout.projectDirectory.file(name)).asText.orElse("").get()
    if (text.isNotEmpty()) load(text.reader())
}
val keystoreProps = propsOf("keystore.properties")
val localProps = propsOf("local.properties")
// Khoá imgbb: ưu tiên local.properties; không có thì lấy từ ~/.gradle/gradle.properties / -PIMGBB_API_KEY / biến môi trường IMGBB_API_KEY
// (đặt ở ~/.gradle/gradle.properties thì giải nén đè project lên cũng không làm mất khoá)
val imgbbKey: String = localProps.getProperty("IMGBB_API_KEY")?.trim().takeUnless { it.isNullOrEmpty() }
    ?: providers.gradleProperty("IMGBB_API_KEY").orNull?.trim()
    ?: providers.environmentVariable("IMGBB_API_KEY").orNull?.trim()
    ?: ""
if (imgbbKey.isEmpty()) logger.warn("WARNING: IMGBB_API_KEY is empty - posting photos will fail. Add IMGBB_API_KEY=... to local.properties (or ~/.gradle/gradle.properties) and rebuild.")

android {
    namespace = "com.minhtrong67.wallie"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.minhtrong67.wallie"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        buildConfigField("String", "IMGBB_API_KEY", "\"$imgbbKey\"")
        buildConfigField("String", "ADMIN_EMAIL", "\"${localProps.getProperty("ADMIN_EMAIL", "nmtrong90@gmail.com")}\"")
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    // Release ký bằng keystore.properties nếu có; chưa có thì ký bằng debug keystore (SHA-1 đã đăng ký Firebase nên Google Sign-In vẫn chạy)
    signingConfigs {
        if (keystoreProps.isNotEmpty()) create("release") {
            storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
            storePassword = keystoreProps.getProperty("storePassword")
            keyAlias = keystoreProps.getProperty("keyAlias")
            keyPassword = keystoreProps.getProperty("keyPassword")
        }
    }
    // Giảm dung lượng: chỉ giữ ngôn ngữ vi/en, bỏ license trùng lặp
    androidResources { localeFilters += listOf("vi", "en") }
    packaging { resources.excludes += listOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/DEPENDENCIES", "/META-INF/*.version", "DebugProbesKt.bin", "kotlin-tooling-metadata.json") }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName(if (keystoreProps.isNotEmpty()) "release" else "debug")
        }
    }
    lint { abortOnError = false; checkReleaseBuilds = false }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        freeCompilerArgs.addAll(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
            "-opt-in=androidx.compose.foundation.layout.ExperimentalLayoutApi",
            "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi",
            "-opt-in=androidx.compose.ui.text.ExperimentalTextApi",
        )
    }
}

// Tên file APK (viết thường, kebab-case): app/build/outputs/apk/debug/wallie-debug.apk · app/build/outputs/apk/release/wallie-release.apk
base { archivesName.set("wallie") }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.00"))
    implementation("androidx.compose.material3:material3:1.5.0-alpha04")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.datastore:datastore-preferences:1.1.7")
    implementation("io.coil-kt.coil3:coil-compose:3.3.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.3.0")
    implementation("dev.chrisbanes.haze:haze:1.7.2")   // blur nội dung phía sau cho các lớp kính nổi
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2")

    implementation(platform("com.google.firebase:firebase-bom:34.4.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
}
