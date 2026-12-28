package com.minhtrong67.wifivault.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode { LIGHT, DARK, SYSTEM }
enum class StartPage(val route: String) {
    HOME("home"), WIFI("wifi"), CATEGORIES("categories"), SETTINGS("settings")
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val seedIndex: Int = 0,
    val dynamicColor: Boolean = false,
    val systemFont: Boolean = false,
    val hideDock: Boolean = true,
    val glass: Boolean = true,
    val startPage: StartPage = StartPage.HOME,
)

private val Context.dataStore by preferencesDataStore("wifi_vault_settings")

private object Keys {
    val theme = stringPreferencesKey("theme")
    val seed = intPreferencesKey("seed")
    val dynamic = booleanPreferencesKey("dynamic")
    val systemFont = booleanPreferencesKey("system_font")
    val hideDock = booleanPreferencesKey("hide_dock")
    val glass = booleanPreferencesKey("glass")
    val start = stringPreferencesKey("start")
}

private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: default

/** Cài đặt giao diện lưu bằng DataStore (tương đương localStorage của bản web) */
class SettingsRepository(private val context: Context) {

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            themeMode = enumOr(p[Keys.theme], ThemeMode.SYSTEM),
            seedIndex = p[Keys.seed] ?: 0,
            dynamicColor = p[Keys.dynamic] ?: false,
            systemFont = p[Keys.systemFont] ?: false,
            hideDock = p[Keys.hideDock] ?: true,
            glass = p[Keys.glass] ?: true,
            startPage = enumOr(p[Keys.start], StartPage.HOME),
        )
    }

    suspend fun setTheme(v: ThemeMode) { context.dataStore.edit { it[Keys.theme] = v.name } }
    suspend fun setSeed(v: Int) { context.dataStore.edit { it[Keys.seed] = v; it[Keys.dynamic] = false } }
    suspend fun setDynamic(v: Boolean) { context.dataStore.edit { it[Keys.dynamic] = v } }
    suspend fun setSystemFont(v: Boolean) { context.dataStore.edit { it[Keys.systemFont] = v } }
    suspend fun setHideDock(v: Boolean) { context.dataStore.edit { it[Keys.hideDock] = v } }
    suspend fun setGlass(v: Boolean) { context.dataStore.edit { it[Keys.glass] = v } }
    suspend fun setStartPage(v: StartPage) { context.dataStore.edit { it[Keys.start] = v.name } }
    suspend fun reset() { context.dataStore.edit { it.clear() } }
}
