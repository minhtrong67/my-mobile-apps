package com.dev.cachecleaner.auto

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Path
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.dev.cachecleaner.MainActivity
import com.dev.cachecleaner.R
import java.text.Normalizer

/**
 * Tự động hóa trang Cài đặt của Samsung/Android:
 *   Thông tin ứng dụng → Lưu trữ → Xóa bộ nhớ đệm.
 *
 * Thiết kế để bền với One UI:
 * - Thăm dò (poll) màn hình mỗi ~0,4 giây thay vì chờ sự kiện, nên không bị "đứng" khi hệ thống
 *   không bắn sự kiện sau khi cuộn hoặc chuyển trang.
 * - Tự duyệt cây giao diện, so khớp chữ đã chuẩn hóa Unicode (NFC) và không phân biệt hoa thường.
 * - Cuộn bằng danh sách cuộn lớn nhất trên màn hình, nếu không được thì vuốt bằng cử chỉ.
 * - Chờ nút bị khóa khi trang còn đang tính dung lượng, xử lý hộp thoại xác nhận nếu có.
 * - Giữ sáng màn hình trong lúc chạy; nhấn Home/Back để dừng.
 *
 * Chỉ nhấn nút có chữ "xóa/clear" + "bộ nhớ đệm/cache", tuyệt đối không nhấn "Xóa dữ liệu".
 */
class CacheCleanService : AccessibilityService() {

    private enum class Step { Idle, FindStorage, ClearCache, Verify }
    private enum class ClickResult { Clicked, Disabled, NotFound }
    private class Snap(val node: AccessibilityNodeInfo, val label: String)

    private val handler = Handler(Looper.getMainLooper())
    private val tickRunnable = Runnable { tick() }

    private var step = Step.Idle
    private var wakeLock: PowerManager.WakeLock? = null

    private var appStartedAt = 0L
    private var stepStartedAt = 0L
    private var clickedAt = 0L
    private var scrollCount = 0
    private var disabledSeen = 0
    private var confirmClicked = false

    private val results = ArrayList<AppResult>()
    private val log = StringBuilder()

    private val homePackage: String? by lazy {
        packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            PackageManager.MATCH_DEFAULT_ONLY,
        )?.activityInfo?.packageName
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        AutoCleaner.setService(this)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        handler.removeCallbacksAndMessages(null)
        step = Step.Idle
        releaseWake()
        AutoCleaner.setService(null)
        if (AutoCleaner.progress.value != null) AutoCleaner.abort()
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    // ---- Vòng đời một phiên dọn ------------------------------------------------------------

    fun beginRun() {
        results.clear()
        log.setLength(0)
        acquireWake()
        launchCurrent()
    }

    fun abortRun() {
        if (AutoCleaner.progress.value != null) {
            finishRun(cancelled = true)
        } else {
            step = Step.Idle
            handler.removeCallbacksAndMessages(null)
            releaseWake()
        }
    }

    private fun launchCurrent() {
        val p = AutoCleaner.progress.value
        val pkg = if (p != null) p.queue.getOrNull(p.index) else null
        if (p == null || pkg == null) {
            finishRun(cancelled = false)
            return
        }
        handler.removeCallbacksAndMessages(null)
        val now = SystemClock.uptimeMillis()
        step = Step.FindStorage
        appStartedAt = now
        stepStartedAt = now
        scrollCount = 0
        disabledSeen = 0
        confirmClicked = false

        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", pkg, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        try {
            startActivity(intent)
        } catch (_: Exception) {
            completeApp(CleanOutcome.Failed, getString(R.string.reason_launch))
            return
        }
        scheduleTick(FIRST_TICK_DELAY_MS)
    }

    /** Ghi kết quả app hiện tại rồi chuyển sang app kế tiếp (hoặc kết thúc). */
    private fun completeApp(outcome: CleanOutcome, reason: String = "", dump: String = "") {
        step = Step.Idle
        handler.removeCallbacks(tickRunnable)
        val p = AutoCleaner.progress.value ?: return
        val pkg = p.queue.getOrNull(p.index) ?: return
        val label = p.labels.getOrNull(p.index) ?: pkg
        results.add(AppResult(pkg, label, outcome, reason))
        if (outcome == CleanOutcome.Failed) {
            log.appendLine("x $label ($pkg): $reason")
            if (dump.isNotEmpty()) log.appendLine("    man hinh: $dump")
        }
        val next = p.copy(index = p.index + 1)
        if (next.index >= p.queue.size) {
            finishRun(cancelled = false)
        } else {
            AutoCleaner.update(next)
            handler.post { launchCurrent() }
        }
    }

    private fun finishRun(cancelled: Boolean) {
        step = Step.Idle
        handler.removeCallbacksAndMessages(null)
        releaseWake()
        val summary = RunSummary(results.toList(), buildLog(), cancelled)
        if (!cancelled) bringAppToFront()
        AutoCleaner.publish(summary)
        // Nếu app tự bật được dịch vụ thì cũng tự tắt ngay: app ngân hàng không thấy trợ năng bật.
        if (AutoCleaner.canWriteSecureSettings(this)) {
            handler.postDelayed({
                disableSelf()
                AutoCleaner.setAccessibilityEnabled(applicationContext, false)
            }, DISABLE_DELAY_MS)
        }
    }

    private fun bringAppToFront() {
        try {
            startActivity(
                Intent(this, MainActivity::class.java).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            )
        } catch (_: Exception) {
        }
    }

    // ---- Vòng thăm dò -----------------------------------------------------------------

    private fun scheduleTick(delayMs: Long = TICK_MS) {
        handler.removeCallbacks(tickRunnable)
        handler.postDelayed(tickRunnable, delayMs)
    }

    private fun tick() {
        if (step == Step.Idle) return
        val now = SystemClock.uptimeMillis()
        if (now - appStartedAt > APP_TIMEOUT_MS) {
            completeApp(CleanOutcome.Failed, getString(R.string.reason_timeout), dumpVisible())
            return
        }
        val root = rootInActiveWindow
        val pkg = root?.packageName?.toString()
        if (pkg != null && (pkg == packageName || pkg == homePackage)) {
            // Người dùng nhấn Home/Back để thoát: dừng phiên dọn.
            if (now - appStartedAt > USER_LEFT_GRACE_MS) {
                finishRun(cancelled = true)
            } else {
                scheduleTick()
            }
            return
        }
        if (root == null || pkg == null || pkg !in SETTINGS_PACKAGES) {
            scheduleTick()
            return
        }
        when (step) {
            Step.FindStorage -> findStorage(root, now)
            Step.ClearCache -> clearCache(root, now)
            Step.Verify -> verify(root, now)
            Step.Idle -> Unit
        }
    }

    private fun findStorage(root: AccessibilityNodeInfo, now: Long) {
        val snap = snapshot(root)
        // Một số máy hiện thẳng nút xóa cache ngay ở trang đầu.
        if (snap.any { isClearCache(it.label) }) {
            enterClearStep(now)
            clearCache(root, now)
            return
        }
        val row = snap.firstOrNull { isStorageRow(it.label) }
        if (row != null && click(row.node) == ClickResult.Clicked) {
            enterClearStep(now)
            scheduleTick(NAV_DELAY_MS)
            return
        }
        if (scrollCount >= MAX_SCROLLS) {
            completeApp(CleanOutcome.Failed, getString(R.string.reason_no_storage), labelsDump(snap))
            return
        }
        scrollCount++
        scrollDown(root)
        scheduleTick(SCROLL_SETTLE_MS)
    }

    private fun enterClearStep(now: Long) {
        step = Step.ClearCache
        stepStartedAt = now
        scrollCount = 0
        disabledSeen = 0
    }

    private fun clearCache(root: AccessibilityNodeInfo, now: Long) {
        val snap = snapshot(root)
        val clear = snap.firstOrNull { isClearCache(it.label) }
        if (clear == null) {
            val waited = now - stepStartedAt
            val onStoragePage = snap.any { "đệm" in it.label || "cache" in it.label }
            // Vẫn ở trang thông tin ứng dụng (lần bấm "Lưu trữ" không ăn): quay lại bước tìm.
            if (waited > RETRY_STORAGE_MS && !onStoragePage && snap.any { isStorageRow(it.label) }) {
                step = Step.FindStorage
                stepStartedAt = now
                scheduleTick(0L)
                return
            }
            if (waited > NO_BUTTON_TIMEOUT_MS) {
                completeApp(CleanOutcome.Failed, getString(R.string.reason_no_clear), labelsDump(snap))
                return
            }
            if (waited > 1500 && scrollCount < 3) {
                scrollCount++
                scrollDown(root)
            }
            scheduleTick()
            return
        }
        when (click(clear.node)) {
            ClickResult.Clicked -> {
                step = Step.Verify
                clickedAt = now
                confirmClicked = false
                scheduleTick(VERIFY_DELAY_MS)
            }

            ClickResult.Disabled -> {
                // Nút khóa: hoặc cache đã rỗng, hoặc trang còn đang tính dung lượng.
                val calculating = snap.any { "đang tính" in it.label || "calculating" in it.label }
                if (calculating) disabledSeen = 0 else disabledSeen++
                if (disabledSeen >= DISABLED_RETRIES) {
                    completeApp(CleanOutcome.AlreadyEmpty)
                } else {
                    scheduleTick()
                }
            }

            ClickResult.NotFound ->
                completeApp(CleanOutcome.Failed, getString(R.string.reason_not_clickable), labelsDump(snap))
        }
    }

    private fun verify(root: AccessibilityNodeInfo, now: Long) {
        val snap = snapshot(root)
        if (!confirmClicked) {
            val touchesData = snap.any { "dữ liệu" in it.label || "data" in it.label }
            val confirm = snap.firstOrNull { it.label in CONFIRM_LABELS }
            if (!touchesData && confirm != null && click(confirm.node) == ClickResult.Clicked) {
                confirmClicked = true
                scheduleTick(VERIFY_DELAY_MS)
                return
            }
        }
        val clear = snap.firstOrNull { isClearCache(it.label) }
        val button = clear?.let { clickable(it.node) }
        val done = button == null || !button.isEnabled
        if (done || now - clickedAt > VERIFY_TIMEOUT_MS) {
            completeApp(CleanOutcome.Cleaned)
            return
        }
        scheduleTick()
    }

    // ---- Duyệt cây giao diện và so khớp chữ ----------------------------------------------

    private fun snapshot(root: AccessibilityNodeInfo): List<Snap> {
        val out = ArrayList<Snap>()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val n = queue.removeFirst()
            visited++
            val raw = n.text ?: n.contentDescription
            if (!raw.isNullOrBlank()) out.add(Snap(n, norm(raw.toString())))
            for (i in 0 until n.childCount) {
                n.getChild(i)?.let { queue.add(it) }
            }
        }
        return out
    }

    private fun norm(s: String): String =
        Normalizer.normalize(s.trim(), Normalizer.Form.NFC).lowercase()

    private fun isClearCache(l: String): Boolean {
        if (l.length > 40) return false
        val starts = l.startsWith("xóa") || l.startsWith("xoá") ||
            l.startsWith("clear") || l.startsWith("delete")
        val mentionsCache = "bộ nhớ đệm" in l || "cache" in l
        val mentionsData = "dữ liệu" in l || "data" in l
        return starts && mentionsCache && !mentionsData
    }

    private fun isStorageRow(l: String): Boolean {
        if (l.length > 32 || isClearCache(l)) return false
        if (l.startsWith("bộ nhớ đệm") || l.startsWith("cache")) return false
        return l.startsWith("lưu trữ") || l.startsWith("bộ nhớ") || l.startsWith("storage")
    }

    private fun labelsDump(snap: List<Snap>): String =
        snap.map { it.label.take(28) }.distinct().take(40).joinToString(" | ")

    private fun dumpVisible(): String {
        val root = rootInActiveWindow ?: return "root=null"
        return "pkg=${root.packageName}: ${labelsDump(snapshot(root))}"
    }

    private fun buildLog(): String = buildString {
        appendLine("Cache Cleaner - ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        append(log)
    }

    // ---- Thao tác: bấm, cuộn, vuốt ----------------------------------------------------------

    private fun clickable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (current != null && depth < 6) {
            if (current.isClickable) return current
            current = current.parent
            depth++
        }
        return null
    }

    private fun click(node: AccessibilityNodeInfo): ClickResult {
        val target = clickable(node) ?: return ClickResult.NotFound
        if (!target.isEnabled) return ClickResult.Disabled
        if (target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return ClickResult.Clicked
        return if (tap(target)) ClickResult.Clicked else ClickResult.NotFound
    }

    private fun tap(node: AccessibilityNodeInfo): Boolean {
        val r = Rect()
        node.getBoundsInScreen(r)
        if (r.isEmpty()) return false
        val path = Path().apply { moveTo(r.exactCenterX(), r.exactCenterY()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 60L))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    private fun scrollDown(root: AccessibilityNodeInfo) {
        val target = largestScrollable(root)
        if (target != null && target.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)) return
        swipeUp()
    }

    /** Chọn danh sách cuộn có diện tích lớn nhất, tránh nhầm với các dải cuộn ngang nhỏ. */
    private fun largestScrollable(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var best: AccessibilityNodeInfo? = null
        var bestArea = 0L
        val rect = Rect()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val n = queue.removeFirst()
            visited++
            if (n.isScrollable) {
                n.getBoundsInScreen(rect)
                val area = rect.width().toLong() * rect.height().toLong()
                if (area > bestArea) {
                    bestArea = area
                    best = n
                }
            }
            for (i in 0 until n.childCount) {
                n.getChild(i)?.let { queue.add(it) }
            }
        }
        return best
    }

    private fun swipeUp(): Boolean {
        val dm = resources.displayMetrics
        val x = dm.widthPixels / 2f
        val path = Path().apply {
            moveTo(x, dm.heightPixels * 0.72f)
            lineTo(x, dm.heightPixels * 0.32f)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 280L))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    // ---- Giữ sáng màn hình ------------------------------------------------------------------

    @Suppress("DEPRECATION")
    private fun acquireWake() {
        releaseWake()
        val pm = getSystemService(PowerManager::class.java) ?: return
        wakeLock = pm.newWakeLock(PowerManager.SCREEN_DIM_WAKE_LOCK, "cachecleaner:auto").apply {
            acquire(WAKE_TIMEOUT_MS)
        }
    }

    private fun releaseWake() {
        try {
            val lock = wakeLock
            if (lock != null && lock.isHeld) lock.release()
        } catch (_: Exception) {
        }
        wakeLock = null
    }

    private companion object {
        val SETTINGS_PACKAGES = setOf("com.android.settings", "com.samsung.android.settings")
        val CONFIRM_LABELS = setOf(
            "xóa", "xoá", "ok", "đồng ý", "xác nhận", "clear", "delete", "confirm",
        )

        const val TICK_MS = 400L
        const val FIRST_TICK_DELAY_MS = 900L
        const val NAV_DELAY_MS = 700L
        const val SCROLL_SETTLE_MS = 650L
        const val VERIFY_DELAY_MS = 600L
        const val VERIFY_TIMEOUT_MS = 3500L
        const val RETRY_STORAGE_MS = 2500L
        const val NO_BUTTON_TIMEOUT_MS = 7000L
        const val APP_TIMEOUT_MS = 28_000L
        const val USER_LEFT_GRACE_MS = 3500L
        const val DISABLE_DELAY_MS = 600L
        const val WAKE_TIMEOUT_MS = 20L * 60L * 1000L
        const val DISABLED_RETRIES = 8
        const val MAX_SCROLLS = 8
        const val MAX_NODES = 500
    }
}
