package com.minhtrong67.moody.data.local

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.minhtrong67.moody.data.ActivitiesState
import com.minhtrong67.moody.data.MoodOverride
import com.minhtrong67.moody.ui.theme.Palettes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

private val Context.moodyDataStore by preferencesDataStore(name = "moody_settings")

/** Start pages the user can pick (web: START_PAGES). */
val START_PAGES = listOf("today", "history", "stats", "checkin", "activities", "moods", "settings")

data class Settings(
    val themeMode: String = "system",              // system | light | dark
    val themeColor: String = Palettes.DEFAULT_ID,  // palette id (teal, blue, ...)
    val dynamicColor: Boolean = false,             // Material You: follow the wallpaper (Android 12+)
    val fontScale: Float = 1f,                     // 0.9 | 1 | 1.15
    val fontFamily: String = "roboto_flex",        // roboto_flex | google_sans_flex | inter | roboto | system
    val frost: Boolean = true,                     // frosted glass (translucent blur) on bars, drawer, dialogs
    val language: String = "auto",                 // auto | vi | en
    val startPage: String = "today",
    val guest: Boolean = false,
    val dailyEnabled: Boolean = false,
    val dailyTime: String = "20:00",
    val weeklyEnabled: Boolean = false,
    val weeklyDay: Int = 1,                        // 1 = Monday … 7 = Sunday
    val weeklyTime: String = "09:00",
    val monthlyEnabled: Boolean = false,
    val monthlyDay: Int = 1,                       // 1..28
    val monthlyTime: String = "09:00",
    val checkedInDate: String = "",                // yyyy-MM-dd of the last known check-in "today" (skips the daily nudge)
)

class SettingsStore(private val context: Context) {
    private val ds get() = context.moodyDataStore
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val moodsSerializer = MapSerializer(String.serializer(), MoodOverride.serializer())

    private object K {
        val themeMode = stringPreferencesKey("theme_mode")
        val themeColor = stringPreferencesKey("theme_color")
        val dynamicColor = booleanPreferencesKey("dynamic_color")
        val fontScale = stringPreferencesKey("font_scale")
        val fontFamily = stringPreferencesKey("font_family")
        val frost = booleanPreferencesKey("frost_glass")
        val language = stringPreferencesKey("language")
        val startPage = stringPreferencesKey("start_page")
        val guest = booleanPreferencesKey("guest")
        val dailyEnabled = booleanPreferencesKey("notif_daily_enabled")
        val dailyTime = stringPreferencesKey("notif_daily_time")
        val weeklyEnabled = booleanPreferencesKey("notif_weekly_enabled")
        val weeklyDay = intPreferencesKey("notif_weekly_day")
        val weeklyTime = stringPreferencesKey("notif_weekly_time")
        val monthlyEnabled = booleanPreferencesKey("notif_monthly_enabled")
        val monthlyDay = intPreferencesKey("notif_monthly_day")
        val monthlyTime = stringPreferencesKey("notif_monthly_time")
        val checkedInDate = stringPreferencesKey("checked_in_date")
        val localActivities = stringPreferencesKey("local_activities")
        val localMoods = stringPreferencesKey("local_moods")
    }

    val settings: Flow<Settings> = ds.data.map { p: Preferences ->
        Settings(
            themeMode = p[K.themeMode] ?: "system",
            themeColor = p[K.themeColor] ?: Palettes.DEFAULT_ID,
            dynamicColor = p[K.dynamicColor] ?: false,
            fontScale = p[K.fontScale]?.toFloatOrNull() ?: 1f,
            fontFamily = p[K.fontFamily] ?: "roboto_flex",
            frost = p[K.frost] ?: true,
            language = p[K.language] ?: "auto",
            startPage = p[K.startPage]?.takeIf { it in START_PAGES } ?: "today",
            guest = p[K.guest] ?: false,
            dailyEnabled = p[K.dailyEnabled] ?: false,
            dailyTime = p[K.dailyTime] ?: "20:00",
            weeklyEnabled = p[K.weeklyEnabled] ?: false,
            weeklyDay = (p[K.weeklyDay] ?: 1).coerceIn(1, 7),
            weeklyTime = p[K.weeklyTime] ?: "09:00",
            monthlyEnabled = p[K.monthlyEnabled] ?: false,
            monthlyDay = (p[K.monthlyDay] ?: 1).coerceIn(1, 28),
            monthlyTime = p[K.monthlyTime] ?: "09:00",
            checkedInDate = p[K.checkedInDate] ?: "",
        )
    }

    suspend fun setThemeMode(v: String) { ds.edit { it[K.themeMode] = v } }
    suspend fun setThemeColor(v: String) { ds.edit { it[K.themeColor] = v } }
    suspend fun setDynamicColor(v: Boolean) { ds.edit { it[K.dynamicColor] = v } }
    suspend fun setFontScale(v: Float) { ds.edit { it[K.fontScale] = v.toString() } }
    suspend fun setFontFamily(v: String) { ds.edit { it[K.fontFamily] = v } }
    suspend fun setFrost(v: Boolean) { ds.edit { it[K.frost] = v } }
    suspend fun setWeeklyDay(v: Int) { ds.edit { it[K.weeklyDay] = v } }
    suspend fun setWeeklyTime(v: String) { ds.edit { it[K.weeklyTime] = v } }
    suspend fun setMonthlyDay(v: Int) { ds.edit { it[K.monthlyDay] = v } }
    suspend fun setMonthlyTime(v: String) { ds.edit { it[K.monthlyTime] = v } }
    suspend fun setLanguage(v: String) { ds.edit { it[K.language] = v } }
    suspend fun setStartPage(v: String) { ds.edit { it[K.startPage] = v } }
    suspend fun setGuest(v: Boolean) { ds.edit { it[K.guest] = v } }
    suspend fun setDailyEnabled(v: Boolean) { ds.edit { it[K.dailyEnabled] = v } }
    suspend fun setDailyTime(v: String) { ds.edit { it[K.dailyTime] = v } }
    suspend fun setWeeklyEnabled(v: Boolean) { ds.edit { it[K.weeklyEnabled] = v } }
    suspend fun setMonthlyEnabled(v: Boolean) { ds.edit { it[K.monthlyEnabled] = v } }
    suspend fun setCheckedInDate(v: String) { ds.edit { it[K.checkedInDate] = v } }

    // ---- Guest-mode copies of the "meta" documents (activities, mood overrides) ----
    val localActivities: Flow<ActivitiesState> = ds.data.map { p ->
        p[K.localActivities]?.let { runCatching { json.decodeFromString(ActivitiesState.serializer(), it) }.getOrNull() }
            ?: ActivitiesState()
    }

    suspend fun setLocalActivities(state: ActivitiesState) {
        ds.edit { it[K.localActivities] = json.encodeToString(ActivitiesState.serializer(), state) }
    }

    val localMoods: Flow<Map<String, MoodOverride>> = ds.data.map { p ->
        p[K.localMoods]?.let { runCatching { json.decodeFromString(moodsSerializer, it) }.getOrNull() } ?: emptyMap()
    }

    suspend fun setLocalMoods(map: Map<String, MoodOverride>) {
        ds.edit { it[K.localMoods] = json.encodeToString(moodsSerializer, map) }
    }
}
