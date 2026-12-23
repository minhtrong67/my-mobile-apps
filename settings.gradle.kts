pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs {
        create("moodyLibs") { from(files("moody/libs.versions.toml")) }
        create("streakLibs") { from(files("streak-logger/libs.versions.toml")) }
    }
}

rootProject.name = "mobile"

include(
    ":calendar-pro",
    ":expenser",
    ":moody",
    ":streak-logger",
    ":theme-wall",
    ":wallie",
    ":wifi-vault",
)

// Chạy bằng dòng lệnh (gradlew.bat) mà chưa có sdk.dir trong local.properties và chưa đặt ANDROID_HOME:
// tự tìm Android SDK ở nơi cài mặc định rồi ghi sdk.dir vào local.properties (giống việc Android Studio vẫn làm khi mở project).
run {
    val lp = file("local.properties")
    val props = java.util.Properties().also { p -> if (lp.exists()) lp.inputStream().use { p.load(it) } }
    val envSdk = System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")
    if (props.getProperty("sdk.dir").isNullOrBlank() && envSdk.isNullOrBlank()) {
        val home = System.getProperty("user.home")
        val found = listOfNotNull(System.getenv("LOCALAPPDATA")?.let { "$it/Android/Sdk" }, "$home/AppData/Local/Android/Sdk", "$home/Library/Android/sdk", "$home/Android/Sdk")
            .map { File(it) }.firstOrNull { File(it, "platforms").isDirectory }
        if (found != null) {
            val out = java.io.StringWriter().also { w -> java.util.Properties().apply { setProperty("sdk.dir", found.absolutePath) }.store(w, null) }
            val line = out.toString().lines().first { it.startsWith("sdk.dir") }
            val old = if (lp.exists()) lp.readText() else ""
            lp.writeText(old + (if (old.isNotEmpty() && !old.endsWith("\n")) "\n" else "") + line + "\n")
        }
    }
}
