plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Single source of truth. versionCode = MAJOR*10000 + MINOR*100 + PATCH (1.6.1 -> 10601).
val appVersion = "1.6.1"
val versionParts = appVersion.split(".").map { it.toInt() }

base { archivesName.set("theme-wall") }

android {
    namespace = "com.gnort67.wallpaperswitcher"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "com.gnort67.wallpaperswitcher"
        minSdk = 26
        targetSdk = 35
        versionCode = versionParts[0] * 10_000 + versionParts[1] * 100 + versionParts[2]
        versionName = appVersion
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("debug") // personal use: installable without a keystore
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    buildFeatures { compose = true }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

// Deliverable named after the app, kebab-case: build/outputs/apk/<buildType>/theme-wall.apk
afterEvaluate {
    listOf("Debug", "Release").forEach { variant ->
        tasks.findByName("assemble$variant")?.doLast {
            val dir = layout.buildDirectory.dir("outputs/apk/${variant.lowercase()}").get().asFile
            dir.listFiles { f -> f.extension == "apk" && f.name != "theme-wall.apk" }
                ?.firstOrNull()?.copyTo(File(dir, "theme-wall.apk"), overwrite = true)
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2026.11.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    // Backdrop blur for the frosted-glass bars (isolated in Glass.kt)
    implementation("dev.chrisbanes.haze:haze:2.0.0")
    implementation("dev.chrisbanes.haze:haze-blur:2.0.0")
}
