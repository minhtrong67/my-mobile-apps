package com.minhtrong67.wallie

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.ds by preferencesDataStore("wallie_settings")

/** Giao diện gốc luôn là M3 Expressive. materialYou: lấy màu từ hình nền hệ thống; frosted: kính mờ chỉ cho các lớp nổi (thanh điều hướng, bảng thao tác ảnh).
 *  season: 0 tắt · 1 tự động theo tháng · 2 Xuân · 3 Hạ · 4 Thu · 5 Đông */
data class Prefs(
    val theme: Int = 0,
    val materialYou: Boolean = true,
    val frosted: Boolean = false,
    val accent: Int = 0,
    val season: Int = 0,
    val seasonFx: Boolean = true,
    val amoled: Boolean = false,
    val systemFont: Boolean = false,
    val hideNav: Boolean = true,
    val lang: String = "system",
    val notif: Boolean = true,
    val fontSize: Int = 1,   // 0 nhỏ · 1 vừa · 2 lớn
)

object K {
    val THEME = intPreferencesKey("theme")
    val STYLE = intPreferencesKey("style")   // cũ, chỉ đọc để chuyển đổi
    val MATERIAL_YOU = booleanPreferencesKey("material_you")
    val FROSTED = booleanPreferencesKey("frosted")
    val ACCENT = intPreferencesKey("accent")
    val SEASON = intPreferencesKey("season")
    val SEASON_FX = booleanPreferencesKey("season_fx")
    val AMOLED = booleanPreferencesKey("amoled")
    val SYSTEM_FONT = booleanPreferencesKey("system_font")
    val HIDE_NAV = booleanPreferencesKey("hide_nav")
    val LANG = stringPreferencesKey("lang")
    val NOTIF = booleanPreferencesKey("notif")
    val FONT_SIZE = intPreferencesKey("font_size")
}

class PrefsStore(private val ctx: Context) {
    val flow = ctx.ds.data.map {
        Prefs(it[K.THEME] ?: 0, it[K.MATERIAL_YOU] ?: ((it[K.STYLE] ?: 0) == 0), it[K.FROSTED] ?: ((it[K.STYLE] ?: 0) == 3), it[K.ACCENT] ?: 0, it[K.SEASON] ?: 0, it[K.SEASON_FX] ?: true, it[K.AMOLED] ?: false,
            it[K.SYSTEM_FONT] ?: false, it[K.HIDE_NAV] ?: true, it[K.LANG] ?: "system", it[K.NOTIF] ?: true, it[K.FONT_SIZE] ?: 1)
    }
    suspend fun <T> set(key: Preferences.Key<T>, value: T) { ctx.ds.edit { it[key] = value } }
}
