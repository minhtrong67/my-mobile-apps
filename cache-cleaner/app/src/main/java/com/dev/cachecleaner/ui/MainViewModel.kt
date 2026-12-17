package com.dev.cachecleaner.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dev.cachecleaner.R
import com.dev.cachecleaner.auto.AutoCleaner
import com.dev.cachecleaner.auto.CleanOutcome
import com.dev.cachecleaner.auto.RunSummary
import com.dev.cachecleaner.data.AppCacheInfo
import com.dev.cachecleaner.data.CacheScanner
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

enum class Phase { Checking, NeedsPermission, Scanning, Ready }

enum class AppFilter(val labelRes: Int) {
    User(R.string.filter_user),
    System(R.string.filter_system),
    All(R.string.filter_all);

    fun matches(app: AppCacheInfo): Boolean = when (this) {
        User -> !app.isSystem
        System -> app.isSystem
        All -> true
    }
}

/** Hàng đợi dọn lần lượt: [index] là ứng dụng đang chờ người dùng xóa cache. */
data class GuidedClean(val queue: List<String>, val index: Int) {
    val current: String? get() = queue.getOrNull(index)
}

data class FailedApp(val packageName: String, val label: String, val reason: String)

/** Kết quả một lượt dọn tự động, hiện trong hộp thoại sau khi xong. */
data class CleanResult(
    val freedBytes: Long,
    val cleanedCount: Int,
    val failed: List<FailedApp>,
    val log: String,
)

data class HomeUiState(
    val phase: Phase = Phase.Checking,
    val apps: List<AppCacheInfo> = emptyList(),
    val filter: AppFilter = AppFilter.User,
    val selected: Set<String> = emptySet(),
    val guided: GuidedClean? = null,
    val messageRes: Int? = null,
    val a11yEnabled: Boolean = false,
    val overlayGranted: Boolean = false,
    val secureGranted: Boolean = false,
    val showSetup: Boolean = false,
    val result: CleanResult? = null,
) {
    /** Tự động dùng được khi có quyền overlay và (trợ năng đang bật hoặc app tự bật được trợ năng). */
    val autoReady: Boolean get() = overlayGranted && (a11yEnabled || secureGranted)
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val scanner = CacheScanner(application)
    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()
    private var scanJob: Job? = null

    init {
        // Khi một lượt dọn tự động kết thúc: quét lại, tính lượng đã giải phóng, báo kết quả.
        viewModelScope.launch {
            AutoCleaner.summary.filterNotNull().collect { summary ->
                AutoCleaner.consumeSummary()
                handleSummary(summary)
            }
        }
    }

    /** Gọi mỗi khi màn hình hiện lại (vd. sau khi người dùng xóa cache trong Cài đặt). */
    fun onResume() {
        val app = getApplication<Application>()
        val secure = AutoCleaner.canWriteSecureSettings(app)
        // Có quyền tự bật/tắt thì không để dịch vụ trợ năng bật khi app đang rảnh.
        if (secure && AutoCleaner.progress.value == null && AutoCleaner.isAccessibilityEnabled(app)) {
            AutoCleaner.setAccessibilityEnabled(app, false)
        }
        _state.update {
            it.copy(
                a11yEnabled = AutoCleaner.isAccessibilityEnabled(app),
                overlayGranted = AutoCleaner.canDrawOverlays(app),
                secureGranted = secure,
            )
        }
        refresh(silent = _state.value.phase == Phase.Ready)
    }

    /** Thay toàn bộ lựa chọn hiện tại (dùng cho nút "Gợi ý dọn nhanh"). */
    fun setSelection(packageNames: Collection<String>) =
        _state.update { it.copy(selected = packageNames.toSet()) }

    /** Bấm nút dọn: chạy tự động nếu đã thiết lập, nếu chưa thì hiện hộp thoại hướng dẫn. */
    fun onCleanClicked() {
        val s = _state.value
        val chosen = s.apps.filter { it.packageName in s.selected }
        if (chosen.isEmpty() || AutoCleaner.progress.value != null) return
        if (!s.autoReady) {
            _state.update { it.copy(showSetup = true) }
            return
        }
        viewModelScope.launch { startAuto(chosen) }
    }

    private suspend fun startAuto(chosen: List<AppCacheInfo>) {
        val app = getApplication<Application>()
        if (!AutoCleaner.connected.value) {
            // Có quyền WRITE_SECURE_SETTINGS thì tự bật dịch vụ ngay bây giờ (chỉ trong lúc dọn).
            AutoCleaner.setAccessibilityEnabled(app, true)
            val ok = withTimeoutOrNull(CONNECT_TIMEOUT_MS) {
                AutoCleaner.connected.first { it }
            } != null
            if (!ok) {
                _state.update { it.copy(showSetup = true, messageRes = R.string.auto_not_connected) }
                return
            }
        }
        AutoCleaner.startBytes = chosen.associate { it.packageName to it.cacheBytes }
        val started = AutoCleaner.start(chosen.map { it.packageName }, chosen.map { it.label })
        if (!started) {
            _state.update { it.copy(showSetup = true, messageRes = R.string.auto_not_connected) }
        }
    }

    fun stopAuto() = AutoCleaner.stop()

    fun showSetup() = _state.update { it.copy(showSetup = true) }

    fun dismissSetup() = _state.update { it.copy(showSetup = false) }

    fun dismissResult() = _state.update { it.copy(result = null) }

    /** Từ hộp thoại kết quả: dọn lại các app chưa được (đã được chọn sẵn). */
    fun retryFailed() {
        dismissResult()
        onCleanClicked()
    }

    /** Từ hộp thoại thiết lập: chuyển sang dọn thủ công. */
    fun startManualFromSetup(): String? {
        dismissSetup()
        return startGuided()
    }

    private suspend fun handleSummary(summary: RunSummary) {
        val app = getApplication<Application>()
        scanJob?.cancel()
        val apps = scanner.scan()
        val after = apps.associate { it.packageName to it.cacheBytes }
        val before = AutoCleaner.startBytes

        var freed = 0L
        var cleaned = 0
        val failed = ArrayList<FailedApp>()
        for (r in summary.results) {
            val was = before[r.packageName] ?: 0L
            val remaining = after[r.packageName] ?: 0L
            freed += (was - remaining).coerceAtLeast(0L)
            // Còn lại đáng kể sau khi dọn: app tạo lại ngay, hoặc nút xóa đã không thực sự chạy.
            val stillThere = was > 0L && remaining >= REMAINING_MIN_BYTES && remaining * 10 >= was * 3
            if (r.outcome == CleanOutcome.Failed) {
                failed.add(FailedApp(r.packageName, r.label, r.reason))
            } else if (stillThere) {
                val size = formatSize(app, remaining)
                val reason = if (r.outcome == CleanOutcome.Cleaned) {
                    app.getString(R.string.reason_regenerated, size)
                } else {
                    app.getString(R.string.reason_button_disabled, size)
                }
                failed.add(FailedApp(r.packageName, r.label, reason))
            } else {
                cleaned++
            }
        }

        val logText = buildString {
            append(summary.log)
            if (failed.isNotEmpty()) {
                appendLine()
                appendLine("Sau khi quet lai:")
                failed.forEach { appendLine("- ${it.label}: ${it.reason}") }
            }
        }

        _state.update { s ->
            s.copy(
                phase = Phase.Ready,
                apps = apps,
                // Chọn sẵn các app chưa dọn được để bấm "Thử lại" cho nhanh.
                selected = failed.map { it.packageName }.filterTo(HashSet()) { it in after },
                result = if (summary.cancelled) null else CleanResult(freed, cleaned, failed, logText),
                messageRes = if (summary.cancelled) R.string.auto_stopped else null,
            )
        }
    }

    fun refresh(silent: Boolean = false) {
        if (!scanner.hasUsageAccess()) {
            _state.update {
                it.copy(
                    phase = Phase.NeedsPermission,
                    apps = emptyList(),
                    selected = emptySet(),
                    guided = null,
                )
            }
            return
        }
        scanJob?.cancel()
        if (!silent) _state.update { it.copy(phase = Phase.Scanning) }
        scanJob = viewModelScope.launch {
            val apps = scanner.scan()
            _state.update { s ->
                val bytesByPackage = apps.associate { it.packageName to it.cacheBytes }
                advanceGuided(
                    s.copy(
                        phase = Phase.Ready,
                        apps = apps,
                        selected = s.selected.filterTo(HashSet()) { it in bytesByPackage },
                    ),
                    bytesByPackage,
                )
            }
        }
    }

    fun setFilter(filter: AppFilter) = _state.update { it.copy(filter = filter) }

    fun toggle(packageName: String) = _state.update {
        val next = if (packageName in it.selected) it.selected - packageName else it.selected + packageName
        it.copy(selected = next)
    }

    fun selectAll(packageNames: Collection<String>) = _state.update { it.copy(selected = it.selected + packageNames) }

    fun deselect(packageNames: Collection<String>) = _state.update { it.copy(selected = it.selected - packageNames.toSet()) }

    /** Bắt đầu dọn lần lượt các ứng dụng đã chọn; trả về gói đầu tiên cần mở cài đặt. */
    fun startGuided(): String? {
        val s = _state.value
        val queue = s.apps.filter { it.packageName in s.selected }.map { it.packageName }
        if (queue.isEmpty()) return null
        _state.update { it.copy(guided = GuidedClean(queue, 0)) }
        return queue.first()
    }

    fun skipGuided() = _state.update { s ->
        val g = s.guided ?: return@update s
        val next = g.copy(index = g.index + 1)
        if (next.index >= next.queue.size) finishGuided(s) else s.copy(guided = next)
    }

    fun stopGuided() = _state.update { it.copy(guided = null) }

    fun consumeMessage() = _state.update { it.copy(messageRes = null) }

    /**
     * Sau khi quét lại: bỏ qua các ứng dụng trong hàng đợi đã hết cache
     * (còn dưới [DONE_THRESHOLD_BYTES] được coi là đã sạch vì app tự tạo lại vài KB).
     */
    private fun advanceGuided(s: HomeUiState, bytesByPackage: Map<String, Long>): HomeUiState {
        val g = s.guided ?: return s
        var i = g.index
        while (i < g.queue.size && (bytesByPackage[g.queue[i]] ?: 0L) < DONE_THRESHOLD_BYTES) i++
        return if (i >= g.queue.size) finishGuided(s) else s.copy(guided = g.copy(index = i))
    }

    private fun finishGuided(s: HomeUiState) =
        s.copy(guided = null, selected = emptySet(), messageRes = R.string.guided_done)

    private companion object {
        const val DONE_THRESHOLD_BYTES = 64L * 1024
        const val REMAINING_MIN_BYTES = 10L * 1024 * 1024
        const val CONNECT_TIMEOUT_MS = 4000L
    }
}
