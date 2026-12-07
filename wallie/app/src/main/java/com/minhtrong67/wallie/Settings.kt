package com.minhtrong67.wallie

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.ds by preferencesDataStore("wallie_settings")

/** style: 0 Material You · 1 Expressive · 2 Liquid Glass · 3 Frosted Glass
 *  season: 0 tắt · 1 tự động theo tháng · 2 Xuân · 3 Hạ · 4 Thu · 5 Đông */
data class Prefs(
    val theme: Int = 0,
    val style: Int = 0,
    val accent: Int = 0,
    val season: Int = 0,
    val seasonFx: Boolean = true,
    val amoled: Boolean = false,
    val systemFont: Boolean = false,
    val hideNav: Boolean = true,
    val lang: String = "system",
    val notif: Boolean = true,
)

object K {
    val THEME = intPreferencesKey("theme")
    val STYLE = intPreferencesKey("style")
    val ACCENT = intPreferencesKey("accent")
    val SEASON = intPreferencesKey("season")
    val SEASON_FX = booleanPreferencesKey("season_fx")
    val AMOLED = booleanPreferencesKey("amoled")
    val SYSTEM_FONT = booleanPreferencesKey("system_font")
    val HIDE_NAV = booleanPreferencesKey("hide_nav")
    val LANG = stringPreferencesKey("lang")
    val NOTIF = booleanPreferencesKey("notif")
}

class PrefsStore(private val ctx: Context) {
    val flow = ctx.ds.data.map {
        Prefs(it[K.THEME] ?: 0, it[K.STYLE] ?: 0, it[K.ACCENT] ?: 0, it[K.SEASON] ?: 0, it[K.SEASON_FX] ?: true, it[K.AMOLED] ?: false,
            it[K.SYSTEM_FONT] ?: false, it[K.HIDE_NAV] ?: true, it[K.LANG] ?: "system", it[K.NOTIF] ?: true)
    }
    suspend fun <T> set(key: Preferences.Key<T>, value: T) { ctx.ds.edit { it[key] = value } }
}
