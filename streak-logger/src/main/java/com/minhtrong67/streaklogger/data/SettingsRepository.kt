package com.minhtrong67.streaklogger.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode { LIGHT, DARK, SYSTEM }


/** Cài đặt giao diện, lưu theo từng thiết bị (giống bản web lưu trong localStorage). */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** true: lấy màu từ hình nền (Material You, Android 12+); false: tím chuẩn của Material 3. */
    val useDynamicColor: Boolean = false,
    /** false: dùng phông Roboto Flex của M3E (mặc định); true: dùng phông hệ thống. */
    val useSystemFont: Boolean = false,
)

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    private val kTheme = stringPreferencesKey("theme_mode")
    private val kDynamic = booleanPreferencesKey("dynamic_color")
    private val kSystemFont = booleanPreferencesKey("system_font")

    private inline fun <reified E : Enum<E>> Preferences.enum(key: Preferences.Key<String>, default: E): E =
        this[key]?.let { v -> enumValues<E>().firstOrNull { it.name == v } } ?: default

    val settings: Flow<AppSettings> = context.settingsStore.data.map { p ->
        AppSettings(
            themeMode = p.enum(kTheme, ThemeMode.SYSTEM),
            useDynamicColor = p[kDynamic] ?: false,
            useSystemFont = p[kSystemFont] ?: false,
        )
    }

    suspend fun setThemeMode(v: ThemeMode) = context.settingsStore.edit { it[kTheme] = v.name }
    suspend fun setUseDynamicColor(v: Boolean) = context.settingsStore.edit { it[kDynamic] = v }
    suspend fun setUseSystemFont(v: Boolean) = context.settingsStore.edit { it[kSystemFont] = v }

    /** Đặt lại giao diện về mặc định (không đụng tới ngôn ngữ và dữ liệu). */
    suspend fun resetAppearance() = context.settingsStore.edit {
        it.remove(kTheme); it.remove(kDynamic); it.remove(kSystemFont)
    }
}
