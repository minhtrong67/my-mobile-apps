package com.gnort67.calendarpro.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gnort67.calendarpro.core.PersonalEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.store by preferencesDataStore(name = "calendar_pro")

data class AppSettings(
    val themeMode: String = "system", // light | dark | system
    val colorId: String = "blue",
    val dailyRotation: Boolean = false,
    val language: String = "system", // system | vi | en
    val fontSize: String = "vua", // nho | vua | lon
    val useSystemFont: Boolean = false, // mặc định dùng font M3E (Google Sans Flex)
    val frostedGlass: Boolean = true, // hiệu ứng kính mờ (Android 12+)
    val hideBarOnScroll: Boolean = false, // ẩn thanh điều hướng dưới khi cuộn xuống
    val dynamicColor: Boolean = true, // Material You (Android 12+)
    val notifyEnabled: Boolean = false,
    val notifyHour: Int = 7,
    val notifyMinute: Int = 0,
    val notifyDaily: Boolean = true, // tóm tắt âm lịch hằng ngày
    val notifyChay: Boolean = false, // mùng 1 / rằm
    val notifyMine: Boolean = true, // sự kiện cá nhân
    val notifyHolidays: Set<String> = emptySet() // id các ngày lễ người dùng chọn
) {
    val fontScale: Float get() = when (fontSize) { "nho" -> 0.9f; "lon" -> 1.1f; else -> 1f }
}

class SettingsStore(private val ctx: Context) {
    private object K {
        val mode = stringPreferencesKey("theme_mode")
        val color = stringPreferencesKey("color")
        val rotation = booleanPreferencesKey("daily_rotation")
        val lang = stringPreferencesKey("language")
        val size = stringPreferencesKey("font_size")
        val systemFont = booleanPreferencesKey("system_font")
        val glass = booleanPreferencesKey("frosted_glass")
        val hideBar = booleanPreferencesKey("hide_bar_on_scroll")
        val dynamic = booleanPreferencesKey("dynamic_color")
        val notify = booleanPreferencesKey("notify_enabled")
        val notifyHour = intPreferencesKey("notify_hour")
        val notifyMinute = intPreferencesKey("notify_minute")
        val notifyDaily = booleanPreferencesKey("notify_daily")
        val notifyChay = booleanPreferencesKey("notify_chay")
        val notifyMine = booleanPreferencesKey("notify_mine")
        val notifyHolidays = stringSetPreferencesKey("notify_holidays")
        val events = stringPreferencesKey("personal_events")
    }

    private fun Preferences.toSettings(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            themeMode = this[K.mode] ?: d.themeMode, colorId = this[K.color] ?: d.colorId,
            dailyRotation = this[K.rotation] ?: d.dailyRotation, language = this[K.lang] ?: d.language,
            fontSize = this[K.size] ?: d.fontSize, useSystemFont = this[K.systemFont] ?: d.useSystemFont, frostedGlass = this[K.glass] ?: d.frostedGlass, hideBarOnScroll = this[K.hideBar] ?: d.hideBarOnScroll, dynamicColor = this[K.dynamic] ?: d.dynamicColor,
            notifyEnabled = this[K.notify] ?: d.notifyEnabled, notifyHour = this[K.notifyHour] ?: d.notifyHour,
            notifyMinute = this[K.notifyMinute] ?: d.notifyMinute,
            notifyDaily = this[K.notifyDaily] ?: d.notifyDaily, notifyChay = this[K.notifyChay] ?: d.notifyChay,
            notifyMine = this[K.notifyMine] ?: d.notifyMine, notifyHolidays = this[K.notifyHolidays] ?: d.notifyHolidays
        )
    }

    val settings: Flow<AppSettings> = ctx.store.data.map { it.toSettings() }
    val events: Flow<List<PersonalEvent>> = ctx.store.data.map { decode(it[K.events]) }

    suspend fun update(block: (AppSettings) -> AppSettings) {
        ctx.store.edit { p ->
            val n = block(p.toSettings())
            p[K.mode] = n.themeMode; p[K.color] = n.colorId; p[K.rotation] = n.dailyRotation
            p[K.lang] = n.language; p[K.size] = n.fontSize; p[K.systemFont] = n.useSystemFont; p[K.hideBar] = n.hideBarOnScroll; p[K.glass] = n.frostedGlass; p[K.dynamic] = n.dynamicColor
            p[K.notify] = n.notifyEnabled; p[K.notifyHour] = n.notifyHour; p[K.notifyMinute] = n.notifyMinute
            p[K.notifyDaily] = n.notifyDaily; p[K.notifyChay] = n.notifyChay; p[K.notifyMine] = n.notifyMine; p[K.notifyHolidays] = n.notifyHolidays
        }
    }

    suspend fun reset() {
        ctx.store.edit { p ->
            p.remove(K.mode); p.remove(K.color); p.remove(K.size); p.remove(K.systemFont); p.remove(K.hideBar); p.remove(K.glass); p.remove(K.dynamic); p.remove(K.rotation)
        }
    }

    suspend fun updateEvents(block: (List<PersonalEvent>) -> List<PersonalEvent>) {
        ctx.store.edit { p -> p[K.events] = encode(block(decode(p[K.events]))) }
    }

    private fun encode(list: List<PersonalEvent>): String {
        val a = JSONArray()
        list.forEach { e ->
            a.put(JSONObject().put("id", e.id).put("name", e.name).put("type", e.type).put("day", e.day)
                .put("month", e.month).put("icon", e.icon).apply { e.year?.let { put("year", it) } })
        }
        return a.toString()
    }

    private fun decode(raw: String?): List<PersonalEvent> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).map { a.getJSONObject(it) }.map { o ->
                PersonalEvent(
                    id = o.getString("id"), name = o.getString("name"), type = o.getString("type"),
                    day = o.getInt("day"), month = o.getInt("month"),
                    year = if (o.has("year")) o.getInt("year") else null, icon = o.optString("icon", "CakeSlice")
                )
            }.filter { PersonalEvent.isValid(it) }.take(PersonalEvent.MAX_EVENTS)
        } catch (e: Exception) {
            emptyList()
        }
    }
}
