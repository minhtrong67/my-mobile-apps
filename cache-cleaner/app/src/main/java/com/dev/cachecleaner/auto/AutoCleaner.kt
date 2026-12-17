package com.dev.cachecleaner.auto

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class CleanOutcome { Cleaned, AlreadyEmpty, Failed }

data class AppResult(
    val packageName: String,
    val label: String,
    val outcome: CleanOutcome,
    val reason: String = "",
)

/** Tiến độ dọn tự động: [index] là vị trí app đang xử lý trong [queue]. */
data class AutoProgress(
    val queue: List<String>,
    val labels: List<String>,
    val index: Int,
)

data class RunSummary(
    val results: List<AppResult>,
    val log: String,
    val cancelled: Boolean,
)

/**
 * Cầu nối giữa UI và [CacheCleanService].
 *
 * Để app ngân hàng không cảnh báo, dịch vụ trợ năng chỉ nên bật trong lúc dọn.
 * Nếu người dùng cấp quyền WRITE_SECURE_SETTINGS (một lần, qua adb) thì app tự bật dịch vụ
 * ngay trước khi dọn và tự tắt ngay khi xong.
 */
object AutoCleaner {
    private val _progress = MutableStateFlow<AutoProgress?>(null)
    val progress: StateFlow<AutoProgress?> = _progress.asStateFlow()

    private val _summary = MutableStateFlow<RunSummary?>(null)
    val summary: StateFlow<RunSummary?> = _summary.asStateFlow()

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    /** Dung lượng cache của từng app lúc bắt đầu dọn, dùng để tính lượng đã giải phóng. */
    @Volatile
    var startBytes: Map<String, Long> = emptyMap()

    @Volatile
    private var service: CacheCleanService? = null

    // ---- Trạng thái quyền -------------------------------------------------------------

    private fun component(context: Context) = ComponentName(context, CacheCleanService::class.java)

    private fun splitEnabled(value: String?): List<String> =
        value.orEmpty().split(':').filter { it.isNotBlank() }

    private fun isOurs(context: Context, entry: String): Boolean {
        val c = component(context)
        return entry.equals(c.flattenToString(), ignoreCase = true) ||
            entry.equals(c.flattenToShortString(), ignoreCase = true)
    }

    fun isAccessibilityEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        )
        return splitEnabled(enabled).any { isOurs(context, it) }
    }

    /** Cần để service được phép mở màn hình Cài đặt khi chạy nền (Android chặn nếu thiếu). */
    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    /** Quyền cấp qua adb một lần: cho phép app tự bật/tắt dịch vụ trợ năng của chính nó. */
    fun canWriteSecureSettings(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    fun adbGrantCommand(context: Context): String =
        "adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS"

    /** Bật/tắt dịch vụ trợ năng của app. Trả về false nếu chưa có quyền WRITE_SECURE_SETTINGS. */
    fun setAccessibilityEnabled(context: Context, enable: Boolean): Boolean {
        if (!canWriteSecureSettings(context)) return false
        return try {
            val resolver = context.contentResolver
            val current = Settings.Secure.getString(
                resolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            )
            val others = splitEnabled(current).filterNot { isOurs(context, it) }
            val next = if (enable) others + component(context).flattenToString() else others
            Settings.Secure.putString(
                resolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                next.joinToString(":"),
            )
            if (enable) {
                Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
            } else if (others.isEmpty()) {
                // Trả cờ tổng về 0 như khi người dùng tự tắt, một số app ngân hàng đọc cờ này.
                Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0)
            }
            true
        } catch (_: SecurityException) {
            false
        }
    }

    // ---- Điều khiển phiên dọn --------------------------------------------------------

    /** Trả về false nếu service chưa kết nối hoặc hàng đợi rỗng. */
    fun start(queue: List<String>, labels: List<String>): Boolean {
        val svc = service ?: return false
        if (queue.isEmpty()) return false
        _summary.value = null
        _progress.value = AutoProgress(queue, labels, 0)
        svc.beginRun()
        return true
    }

    fun stop() {
        val svc = service
        if (svc != null) svc.abortRun() else _progress.value = null
    }

    fun consumeSummary() {
        _summary.value = null
    }

    // ---- Dành cho service -------------------------------------------------------------

    internal fun setService(s: CacheCleanService?) {
        service = s
        _connected.value = s != null
    }

    internal fun update(progress: AutoProgress?) {
        _progress.value = progress
    }

    internal fun publish(summary: RunSummary) {
        _progress.value = null
        _summary.value = summary
    }

    internal fun abort() {
        _progress.value = null
    }
}
