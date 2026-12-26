import com.android.build.api.artifact.SingleArtifact
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

// Module trong monorepo: plugin lấy từ catalog gốc (libs), thư viện lấy từ catalog riêng (streakLibs).
// Bảo mật khóa Firebase: giữ giá trị trong streak-logger/.env (không commit). Nếu chưa có google-services.json,
// sinh nó từ .env trước khi plugin google-services chạy.
val googleServicesFile = file("google-services.json")
val envFile = file(".env")
if (!googleServicesFile.exists() && envFile.exists()) {
    val env = envFile.readLines().map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") && "=" in it }
        .associate { it.substringBefore("=").trim() to it.substringAfter("=").trim().trim('"') }
    fun req(key: String) = env[key]?.takeIf { it.isNotEmpty() } ?: error("Thiếu $key trong .env")
    googleServicesFile.writeText(
        """
        {
          "project_info": {
            "project_number": "${req("FIREBASE_PROJECT_NUMBER")}",
            "project_id": "${req("FIREBASE_PROJECT_ID")}",
            "storage_bucket": "${req("FIREBASE_STORAGE_BUCKET")}"
          },
          "client": [{
            "client_info": {
              "mobilesdk_app_id": "${req("FIREBASE_ANDROID_APP_ID")}",
              "android_client_info": { "package_name": "com.minhtrong67.streaklogger" }
            },
            "oauth_client": [{ "client_id": "${req("FIREBASE_WEB_CLIENT_ID")}", "client_type": 3 }],
            "api_key": [{ "current_key": "${req("FIREBASE_API_KEY")}" }],
            "services": { "appinvite_service": { "other_platform_oauth_client": [{ "client_id": "${req("FIREBASE_WEB_CLIENT_ID")}", "client_type": 3 }] } }
          }],
          "configuration_version": "1"
        }
        """.trimIndent(),
    )
}

// Ký bản release: nếu có keystore.properties (không commit) thì ký bằng keystore riêng của bạn;
// nếu chưa có thì ký bằng debug keystore để APK luôn cài được lên điện thoại (dùng cho thử nghiệm cá nhân).
val keystoreProps = Properties().apply {
    val f = file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val hasReleaseKeystore = keystoreProps.getProperty("storeFile") != null

android {
    namespace = "com.minhtrong67.streaklogger"
    // Compose BOM 2026.11 (Compose 1.13, Material 3 1.5.0) yêu cầu compileSdk 37.1.
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.minhtrong67.streaklogger"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
    }

    signingConfigs {
        create("release") {
            if (hasReleaseKeystore) {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = if (hasReleaseKeystore) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // Chỉ giữ ngôn ngữ app hỗ trợ để APK gọn hơn.
    androidResources {
        localeFilters += listOf("en", "vi")
    }
}

// Đặt tên APK theo tên app: dist/StreakLogger.apk (release) và dist/StreakLogger-debug.apk (debug).
androidComponents {
    onVariants { variant ->
        val cap = variant.name.replaceFirstChar { it.uppercase() }
        val apkName = if (variant.buildType == "release") "StreakLogger.apk" else "StreakLogger-${variant.name}.apk"
        val copyApk = tasks.register<Copy>("copy${cap}Apk") {
            from(variant.artifacts.get(SingleArtifact.APK))
            include("*.apk")
            rename { apkName }
            into(layout.projectDirectory.dir("dist"))
        }
        tasks.matching { it.name == "assemble$cap" }.configureEach { finalizedBy(copyApk) }
    }
}

dependencies {
    implementation(platform(streakLibs.androidx.compose.bom))
    implementation(platform(streakLibs.firebase.bom))

    implementation(streakLibs.androidx.core.ktx)
    implementation(streakLibs.androidx.appcompat)
    implementation(streakLibs.androidx.activity.compose)
    implementation(streakLibs.androidx.lifecycle.runtime.compose)
    implementation(streakLibs.androidx.lifecycle.viewmodel.compose)
    implementation(streakLibs.androidx.datastore.preferences)
    implementation(streakLibs.androidx.core.splashscreen)
    implementation(streakLibs.kotlinx.coroutines.android)

    implementation(streakLibs.androidx.compose.ui)
    implementation(streakLibs.androidx.compose.ui.graphics)
    implementation(streakLibs.androidx.compose.ui.tooling.preview)
    implementation(streakLibs.androidx.compose.foundation)
    implementation(streakLibs.androidx.compose.animation)
    implementation(streakLibs.androidx.compose.material3)

    implementation(streakLibs.androidx.credentials)
    implementation(streakLibs.androidx.credentials.play)
    implementation(streakLibs.google.googleid)

    implementation(streakLibs.firebase.auth)
    implementation(streakLibs.firebase.firestore)

    debugImplementation(streakLibs.androidx.compose.ui.tooling)

    testImplementation(streakLibs.junit)
}
