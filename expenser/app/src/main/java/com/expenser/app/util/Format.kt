package com.expenser.app.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Locale-aware helpers. `lang` is set from the active app language (see MainActivity). */
object Format {
    @Volatile var lang: String = "vi"

    val locale: Locale get() = if (lang == "en") Locale.UK else Locale.forLanguageTag("vi-VN")

    /** Digits grouped by thousands with a dot, in every language: 1500000 -> "1.500.000". */
    fun number(n: Long): String {
        val digits = kotlin.math.abs(n).toString()
        val sb = StringBuilder()
        digits.forEachIndexed { i, ch ->
            if (i > 0 && (digits.length - i) % 3 == 0) sb.append('.')
            sb.append(ch)
        }
        return sb.toString()
    }

    /** The one money format used everywhere (except the quick-pick chips): 10000 -> "10.000đ", -2500 -> "-2.500đ". */
    fun money(amount: Long): String = (if (amount < 0) "-" else "") + number(amount) + "đ"

    /** Short form for the quick-pick chips only: 20000 -> "20k", 2000000 -> "2tr" (vi) / "2M" (en). */
    fun quick(n: Long): String {
        fun trim(v: Double): String {
            val s = if (v == v.toLong().toDouble()) v.toLong().toString() else String.format(Locale.US, "%.1f", v)
            return if (lang == "en") s else s.replace('.', ',')
        }
        return when {
            n >= 1_000_000_000 -> trim(n / 1_000_000_000.0) + if (lang == "en") "B" else " tỷ"
            n >= 1_000_000 -> trim(n / 1_000_000.0) + if (lang == "en") "M" else "tr"
            n >= 1_000 -> trim(n / 1_000.0) + "k"
            else -> n.toString()
        }
    }

    private fun fmt(pattern: String, ms: Long) = SimpleDateFormat(pattern, locale).format(Date(ms))

    fun date(ms: Long) = fmt("dd/MM/yyyy", ms)
    fun dateShort(ms: Long) = fmt("dd/MM", ms)
    fun time(ms: Long) = fmt("HH:mm", ms)
    fun dayHeader(ms: Long) = "${fmt("EEEE", ms).replaceFirstChar { it.titlecase(locale) }}, ${date(ms)}"

    fun monthYear(ms: Long): String =
        if (lang == "vi") {
            val c = Calendar.getInstance().apply { timeInMillis = ms }
            "Tháng ${c.get(Calendar.MONTH) + 1}/${c.get(Calendar.YEAR)}"
        } else fmt("MMMM yyyy", ms)

    /** "1.500.000" -> 1500000 */
    fun parseMoney(s: String): Long = s.filter { it.isDigit() }.take(15).toLongOrNull() ?: 0L

    /**
     * Quick-pick amounts for a short typed number: "2" offers 2.000 / 20.000 / 200.000 / 2.000.000.
     * Only offered while the number is still short (< 1.000).
     */
    fun amountSuggestions(value: Long): List<Long> {
        if (value <= 0 || value >= 1000) return emptyList()
        return listOf(1_000L, 10_000L, 100_000L, 1_000_000L).map { it * value }
    }
}
