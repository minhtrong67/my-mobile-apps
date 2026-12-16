package com.dev.cachecleaner.auto

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.dev.cachecleaner.MainActivity

/**
 * Tự động hóa trang Cài đặt của Samsung/Android:
 *   Thông tin ứng dụng → Lưu trữ → Xóa bộ nhớ đệm.
 *
 * Chỉ hoạt động khi người dùng bấm dọn trong app (đang có hàng đợi), và chỉ nhấn nút có chữ
 * "xóa/clear" + "cache/bộ nhớ đệm", tuyệt đối không nhấn "Xóa dữ liệu".
 */
class CacheCleanService : AccessibilityService() {

    private enum class Step { Idle, FindStorage, ClearCache }
    private enum class ClickResult { Clicked, Disabled, NotFound }

    private val handler = Handler(Looper.getMainLooper())
    private var step = Step.Idle
    private var scrollTries = 0

    private val tick = Runnable { process() }
    private val onTimeout = Runnable { advance() }

    override fun onServiceConnected() {
        super.onServiceConnected()
        AutoCleaner.service = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        cancel()
        AutoCleaner.update(null)
        AutoCleaner.service = null
        return super.onUnbind(intent)
    }

    override fun onInterrupt() = Unit

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (step == Step.Idle || event == null) return
        if (event.packageName?.toString() !in SETTINGS_PACKAGES) return
        // Gom nhiều sự kiện liên tiếp thành một lần xử lý.
        handler.removeCallbacks(tick)
        handler.postDelayed(tick, 200)
    }

    /** Mở trang thông tin của app hiện tại trong hàng đợi. */
    fun runCurrent() {
        val p = AutoCleaner.progress.value ?: return
        val pkg = p.queue.getOrNull(p.index)
        if (pkg == null) {
            finish()
            return
        }
        step = Step.FindStorage
        scrollTries = 0
        handler.removeCallbacksAndMessages(null)
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", pkg, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        try {
            startActivity(intent)
        } catch (_: Exception) {
            advance()
            return
        }
        handler.postDelayed(onTimeout, PER_APP_TIMEOUT_MS)
    }

    fun cancel() {
        step = Step.Idle
        handler.removeCallbacksAndMessages(null)
    }

    private fun process() {
        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() !in SETTINGS_PACKAGES) return
        when (step) {
            Step.FindStorage -> {
                // Một số máy hiện thẳng nút xóa cache ngay trang đầu.
                if (handleClearCache(root)) return
                val row = findStorageRow(root)
                if (row != null && clickNodeOrParent(row) == ClickResult.Clicked) {
                    step = Step.ClearCache
                    scrollTries = 0
                } else {
                    scrollForward(root)
                }
            }

            Step.ClearCache -> if (!handleClearCache(root)) scrollForward(root)
            Step.Idle -> Unit
        }
    }

    /** Trả về true nếu đã xử lý xong app hiện tại (đã bấm xóa hoặc nút bị khóa vì cache rỗng). */
    private fun handleClearCache(root: AccessibilityNodeInfo): Boolean {
        val node = CLEAR_LABELS.asSequence()
            .flatMap { root.findAccessibilityNodeInfosByText(it).asSequence() }
            .firstOrNull { isClearCacheText(it.text) } ?: return false
        return when (clickNodeOrParent(node)) {
            ClickResult.Clicked -> {
                step = Step.Idle
                handler.removeCallbacks(onTimeout)
                handler.postDelayed({ advance() }, AFTER_CLICK_DELAY_MS)
                true
            }

            ClickResult.Disabled -> {
                advance()
                true
            }

            ClickResult.NotFound -> false
        }
    }

    private fun findStorageRow(root: AccessibilityNodeInfo): AccessibilityNodeInfo? =
        STORAGE_LABELS.asSequence()
            .flatMap { root.findAccessibilityNodeInfosByText(it).asSequence() }
            .firstOrNull { node ->
                val t = node.text?.toString()?.lowercase().orEmpty()
                t.isNotEmpty() && t.length <= 30 && "đệm" !in t && "cache" !in t
            }

    private fun isClearCacheText(text: CharSequence?): Boolean {
        val s = text?.toString()?.trim()?.lowercase() ?: return false
        val starts = s.startsWith("xóa") || s.startsWith("xoá") ||
            s.startsWith("clear") || s.startsWith("delete")
        val mentionsCache = "cache" in s || "đệm" in s
        val mentionsData = "dữ liệu" in s || "data" in s
        return starts && mentionsCache && !mentionsData
    }

    private fun clickNodeOrParent(node: AccessibilityNodeInfo): ClickResult {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (current != null && depth < 6) {
            if (current.isClickable) {
                return if (current.isEnabled && current.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    ClickResult.Clicked
                } else {
                    ClickResult.Disabled
                }
            }
            current = current.parent
            depth++
        }
        return ClickResult.NotFound
    }

    private fun scrollForward(root: AccessibilityNodeInfo) {
        if (scrollTries >= MAX_SCROLLS) return
        scrollTries++
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val n = queue.removeFirst()
            if (n.isScrollable) {
                n.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
                return
            }
            for (i in 0 until n.childCount) n.getChild(i)?.let(queue::add)
        }
    }

    /** Chuyển sang app kế tiếp, hoặc kết thúc nếu hết hàng đợi. */
    private fun advance() {
        handler.removeCallbacksAndMessages(null)
        val p = AutoCleaner.progress.value
        if (p == null) {
            step = Step.Idle
            return
        }
        val next = p.copy(index = p.index + 1)
        if (next.index >= next.queue.size) {
            finish()
        } else {
            AutoCleaner.update(next)
            runCurrent()
        }
    }

    private fun finish() {
        step = Step.Idle
        handler.removeCallbacksAndMessages(null)
        // Đưa người dùng về app (được phép nhờ quyền "hiển thị trên ứng dụng khác").
        try {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
        } catch (_: Exception) {
        }
        AutoCleaner.markFinished()
    }

    private companion object {
        val SETTINGS_PACKAGES = setOf("com.android.settings", "com.samsung.android.settings")

        // Nhãn dòng "Lưu trữ" ở trang Thông tin ứng dụng (Samsung/AOSP, tiếng Việt + tiếng Anh).
        val STORAGE_LABELS = listOf("Lưu trữ", "Bộ nhớ", "Storage")

        // Nhãn nút xóa cache.
        val CLEAR_LABELS = listOf("Xóa bộ nhớ đệm", "Xoá bộ nhớ đệm", "Xóa cache", "Xóa bộ nhớ cache", "Clear cache")

        const val PER_APP_TIMEOUT_MS = 12_000L
        const val AFTER_CLICK_DELAY_MS = 700L
        const val MAX_SCROLLS = 3
    }
}
