package com.dev.cachecleaner.auto

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Tiến độ dọn tự động: [index] là vị trí app đang xử lý trong [queue]. */
data class AutoProgress(
    val queue: List<String>,
    val labels: List<String>,
    val index: Int,
)

/**
 * Cầu nối giữa UI và [CacheCleanService]. Service tự bấm "Lưu trữ → Xóa bộ nhớ đệm"
 * trong Cài đặt Samsung cho từng app trong hàng đợi.
 */
object AutoCleaner {
    private val _progress = MutableStateFlow<AutoProgress?>(null)
    val progress: StateFlow<AutoProgress?> = _progress.asStateFlow()

    /** Tăng mỗi khi một lượt dọn tự động kết thúc, để UI hiện thông báo. */
    private val _finishedCount = MutableStateFlow(0)
    val finishedCount: StateFlow<Int> = _finishedCount.asStateFlow()

    @Volatile
    internal var service: CacheCleanService? = null

    fun isAccessibilityEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val component = ComponentName(context, CacheCleanService::class.java)
        return enabled.split(':').any {
            it.equals(component.flattenToString(), ignoreCase = true) ||
                it.equals(component.flattenToShortString(), ignoreCase = true)
        }
    }

    /** Cần để service được phép mở màn hình Cài đặt khi đang chạy nền (Android chặn nếu thiếu). */
    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun isReady(context: Context): Boolean =
        isAccessibilityEnabled(context) && canDrawOverlays(context)

    /** Trả về false nếu service chưa kết nối (chưa bật trợ năng hoặc đang khởi động lại). */
    fun start(queue: List<String>, labels: List<String>): Boolean {
        val svc = service ?: return false
        if (queue.isEmpty()) return false
        _progress.value = AutoProgress(queue, labels, 0)
        svc.runCurrent()
        return true
    }

    fun stop() {
        service?.cancel()
        _progress.value = null
    }

    internal fun update(progress: AutoProgress?) {
        _progress.value = progress
    }

    internal fun markFinished() {
        _progress.value = null
        _finishedCount.value += 1
    }
}
