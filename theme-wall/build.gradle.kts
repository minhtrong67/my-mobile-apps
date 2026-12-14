plugins {
    id("com.android.application") version "9.5.1" apply false
    // AGP 9 has built-in Kotlin; the Compose plugin pins the Kotlin version used by the build.
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.0" apply false
}
