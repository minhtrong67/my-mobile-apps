package com.expenser.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class AppSettings(
    val themeMode: String = "system", // light | dark | system
    val accent: String = "", // "" = default Material 3 blue, otherwise #RRGGBB
    val dynamicColor: Boolean = false, // Material You wallpaper colours (Android 12+)
    val systemFont: Boolean = false, // false = Roboto Flex (M3 Expressive)
    val hideDockOnScroll: Boolean = true,
    val glass: Boolean = false, // frosted glass (translucent blur) on bars, drawer, dialogs
    val reminderEnabled: Boolean = false,
    val reminderTime: String = "06:00",
    val reportWeekly: Boolean = false,
    val reportMonthly: Boolean = false,
    val reportWeeklyTime: String = "08:00", // Mondays
    val reportMonthlyTime: String = "08:00", // 1st of the month
    val seeded: Boolean = false,
)

class SettingsStore(private val context: Context) {
    private object K {
        val themeMode = stringPreferencesKey("themeMode")
        val accent = stringPreferencesKey("accent")
        val dynamic = booleanPreferencesKey("dynamicColor")
        val systemFont = booleanPreferencesKey("systemFont")
        val hideDock = booleanPreferencesKey("hideDockOnScroll")
        val glass = booleanPreferencesKey("glass")
        val reminderEnabled = booleanPreferencesKey("reminderEnabled")
        val reminderTime = stringPreferencesKey("reminderTime")
        val reportWeekly = booleanPreferencesKey("reportWeekly")
        val reportMonthly = booleanPreferencesKey("reportMonthly")
        val reportWeeklyTime = stringPreferencesKey("reportWeeklyTime")
        val reportMonthlyTime = stringPreferencesKey("reportMonthlyTime")
        val seeded = booleanPreferencesKey("seeded")
    }

    val flow: Flow<AppSettings> = context.dataStore.data.map { p ->
        val d = AppSettings()
        AppSettings(
            themeMode = p[K.themeMode] ?: d.themeMode,
            accent = p[K.accent] ?: d.accent,
            dynamicColor = p[K.dynamic] ?: d.dynamicColor,
            systemFont = p[K.systemFont] ?: d.systemFont,
            hideDockOnScroll = p[K.hideDock] ?: d.hideDockOnScroll,
            glass = p[K.glass] ?: d.glass,
            reminderEnabled = p[K.reminderEnabled] ?: d.reminderEnabled,
            reminderTime = p[K.reminderTime] ?: d.reminderTime,
            reportWeekly = p[K.reportWeekly] ?: d.reportWeekly,
            reportMonthly = p[K.reportMonthly] ?: d.reportMonthly,
            reportWeeklyTime = p[K.reportWeeklyTime] ?: d.reportWeeklyTime,
            reportMonthlyTime = p[K.reportMonthlyTime] ?: d.reportMonthlyTime,
            seeded = p[K.seeded] ?: d.seeded,
        )
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.dataStore.edit { block(it) }
    }

    suspend fun setThemeMode(v: String) = edit { it[K.themeMode] = v }
    suspend fun setAccent(v: String) = edit { it[K.accent] = v }
    suspend fun setDynamicColor(v: Boolean) = edit { it[K.dynamic] = v }
    suspend fun setSystemFont(v: Boolean) = edit { it[K.systemFont] = v }
    suspend fun setHideDock(v: Boolean) = edit { it[K.hideDock] = v }
    suspend fun setGlass(v: Boolean) = edit { it[K.glass] = v }
    suspend fun setReminder(enabled: Boolean, time: String) = edit {
        it[K.reminderEnabled] = enabled
        it[K.reminderTime] = time
    }
    suspend fun setReports(weekly: Boolean, monthly: Boolean) = edit {
        it[K.reportWeekly] = weekly
        it[K.reportMonthly] = monthly
    }
    suspend fun setReportTimes(weekly: String, monthly: String) = edit {
        it[K.reportWeeklyTime] = weekly
        it[K.reportMonthlyTime] = monthly
    }
    suspend fun markSeeded() = edit { it[K.seeded] = true }

    /** Resets appearance only (data, language and reminders are kept), like the web app's "Restore settings". */
    suspend fun resetAppearance() = edit {
        it.remove(K.themeMode); it.remove(K.accent); it.remove(K.dynamic); it.remove(K.systemFont); it.remove(K.hideDock); it.remove(K.glass)
    }
}
