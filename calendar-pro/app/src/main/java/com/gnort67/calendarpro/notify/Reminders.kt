package com.gnort67.calendarpro.notify

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.gnort67.calendarpro.MainActivity
import com.gnort67.calendarpro.R
import com.gnort67.calendarpro.core.DateUtils
import com.gnort67.calendarpro.core.HolidayLogic
import com.gnort67.calendarpro.core.LunarCalendar
import com.gnort67.calendarpro.core.PersonalEvent
import com.gnort67.calendarpro.data.AppSettings
import com.gnort67.calendarpro.data.HolidayCatalog
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.Locale

/** Thông báo theo lịch: lên lịch bằng AlarmManager, tự đặt lại sau mỗi lần phát và sau khi khởi động máy. */
object Reminders {
    const val ACTION = "com.gnort67.calendarpro.DAILY_REMINDER"
    private const val CHANNEL = "daily_reminder"
    private const val REQUEST_CODE = 1001
    private const val ID_DAILY = 1
    private const val ID_TEST = 2

    fun canNotify(ctx: Context) = NotificationManagerCompat.from(ctx).areNotificationsEnabled()

    private fun pending(ctx: Context): PendingIntent = PendingIntent.getBroadcast(
        ctx, REQUEST_CODE, Intent(ctx, ReminderReceiver::class.java).setAction(ACTION),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /** Đặt báo thức cho lần kế tiếp lúc [hour]:[minute] (hôm nay nếu chưa qua, ngược lại là ngày mai). */
    fun schedule(ctx: Context, hour: Int, minute: Int) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val now = ZonedDateTime.now()
        var t = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        if (!t.isAfter(now)) t = t.plusDays(1)
        // Không cần quyền báo thức chính xác: sai lệch vài phút là chấp nhận được cho lời nhắc hằng ngày.
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.toInstant().toEpochMilli(), pending(ctx))
    }

    fun cancel(ctx: Context) {
        ctx.getSystemService(AlarmManager::class.java)?.cancel(pending(ctx))
    }

    private fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL) != null) return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, ctx.getString(R.string.notif_channel_name), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = ctx.getString(R.string.notif_channel_desc)
            }
        )
    }

    private fun localized(ctx: Context, lang: String): Context {
        val cfg = Configuration(ctx.resources.configuration)
        cfg.setLocale(Locale.forLanguageTag(lang))
        return ctx.createConfigurationContext(cfg)
    }

    /**
     * Hiện thông báo hôm nay theo các lựa chọn trong [s]. Trả về false nếu hệ thống đang chặn thông báo.
     * Không có gì để báo (không bật mục nào khớp hôm nay) thì bỏ qua và vẫn trả về true.
     */
    @SuppressLint("MissingPermission")
    fun show(ctx: Context, s: AppSettings, catalog: HolidayCatalog, events: List<PersonalEvent>, test: Boolean = false): Boolean {
        if (!canNotify(ctx)) return false
        ensureChannel(ctx)
        // "system" -> theo ngôn ngữ của máy: tiếng Việt nếu máy dùng tiếng Việt, ngược lại tiếng Anh.
        val code = when (s.language) {
            "vi", "en" -> s.language
            else -> if (Locale.getDefault().language == "vi") "vi" else "en"
        }
        val lc = localized(ctx, code)
        val (title, body) = if (test) {
            lc.getString(R.string.notif_test_title) to lc.getString(R.string.notif_test_body)
        } else compose(lc, code, s, catalog, events, LocalDate.now()) ?: return true

        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_calendar)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(ctx).notify(if (test) ID_TEST else ID_DAILY, n)
        return true
    }

    /**
     * Ghép nội dung ngắn gọn. Tiêu đề lấy mục quan trọng nhất: ngày lễ đã chọn > sự kiện của tôi > ngày chay > âm lịch hôm nay.
     * Phần thân gồm các mục còn lại, sao ngày và ngày lễ của ngày mai. Trả về null nếu hôm nay không có gì để báo.
     */
    private fun compose(lc: Context, lang: String, s: AppSettings, catalog: HolidayCatalog, events: List<PersonalEvent>, date: LocalDate): Pair<String, String>? {
        val l = DateUtils.getLunarInfo(date)
        val holidays = HolidayLogic.getHolidaysOnDate(catalog.holidays, date, l).filter { it.id in s.notifyHolidays }.map { catalog.name(it, lang) }
        val mine = if (s.notifyMine) events.filter { it.isOn(date, l) }.map { it.name } else emptyList()
        val chay = if (s.notifyChay && l.day in HolidayLogic.NGAY_CHAY_NHI_TRAI)
            lc.getString(if (l.day == 1) R.string.notif_chay_first else R.string.notif_chay_full) else null
        val next = date.plusDays(1)
        val nl = DateUtils.getLunarInfo(next)
        val tomorrow = HolidayLogic.getHolidaysOnDate(catalog.holidays, next, nl).filter { it.id in s.notifyHolidays }.map { catalog.name(it, lang) }
        val lunarTitle = lc.getString(R.string.notif_title_lunar, l.day, l.month)
        val tomorrowLine = tomorrow.firstOrNull()?.let { lc.getString(R.string.notif_tomorrow, it) }

        val main = ArrayList<String>()
        if (holidays.isNotEmpty()) main += holidays.joinToString(", ")
        if (mine.isNotEmpty()) main += mine.joinToString(", ")
        if (chay != null) main += chay
        if (main.isEmpty() && !s.notifyDaily && tomorrowLine == null) return null

        val title = main.firstOrNull() ?: if (s.notifyDaily) lunarTitle else tomorrowLine!!
        val body = ArrayList<String>()
        body += main.drop(1)
        if (s.notifyDaily) {
            if (title != lunarTitle) body += lunarTitle
            val sao = LunarCalendar.saoNgay(date.dayOfMonth, date.monthValue, date.year, l.month)
            body += lc.getString(if (sao.good) R.string.notif_star_good else R.string.notif_star_bad, sao.name)
        }
        if (tomorrowLine != null && title != tomorrowLine) body += tomorrowLine
        return title to body.joinToString(" · ").ifBlank { lunarTitle }
    }
}
