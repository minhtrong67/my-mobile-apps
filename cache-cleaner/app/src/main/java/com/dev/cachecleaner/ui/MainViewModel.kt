package com.dev.cachecleaner.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dev.cachecleaner.R
import com.dev.cachecleaner.auto.AutoCleaner
import com.dev.cachecleaner.data.AppCacheInfo
import com.dev.cachecleaner.data.CacheScanner
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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

data class HomeUiState(
    val phase: Phase = Phase.Checking,
    val apps: List<AppCacheInfo> = emptyList(),
    val filter: AppFilter = AppFilter.User,
    val selected: Set<String> = emptySet(),
    val guided: GuidedClean? = null,
    val messageRes: Int? = null,
    val a11yEnabled: Boolean = false,
    val overlayGranted: Boolean = false,
    val showSetup: Boolean = false,
) {
    val autoReady: Boolean get() = a11yEnabled && overlayGranted
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val scanner = CacheScanner(application)
    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()
    private var scanJob: Job? = null

    init {
        // Khi một lượt dọn tự động kết thúc: bỏ chọn và báo cho người dùng.
        viewModelScope.launch {
            AutoCleaner.finishedCount.drop(1).collect {
                _state.update { s -> s.copy(selected = emptySet(), messageRes = R.string.guided_done) }
                refresh(silent = true)
            }
        }
    }

    /** Gọi mỗi khi màn hình hiện lại (vd. sau khi người dùng xóa cache trong Cài đặt). */
    fun onResume() {
        val app = getApplication<Application>()
        _state.update {
            it.copy(
                a11yEnabled = AutoCleaner.isAccessibilityEnabled(app),
                overlayGranted = AutoCleaner.canDrawOverlays(app),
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
        if (s.autoReady && startAuto()) return
        _state.update { it.copy(showSetup = true) }
    }

    private fun startAuto(): Boolean {
        val s = _state.value
        val chosen = s.apps.filter { it.packageName in s.selected }
        return AutoCleaner.start(chosen.map { it.packageName }, chosen.map { it.label })
    }

    fun stopAuto() = AutoCleaner.stop()

    fun dismissSetup() = _state.update { it.copy(showSetup = false) }

    /** Từ hộp thoại thiết lập: chuyển sang dọn thủ công. */
    fun startManualFromSetup(): String? {
        dismissSetup()
        return startGuided()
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
    }
}
