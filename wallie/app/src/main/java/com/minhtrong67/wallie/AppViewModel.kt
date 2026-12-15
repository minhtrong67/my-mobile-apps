package com.minhtrong67.wallie

import android.app.Activity
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale

data class DetailState(val list: List<Wallpaper>, val index: Int)
/** edit == null → đăng ảnh mới; ngược lại sửa ảnh đã đăng. */
data class EditorTarget(val edit: Wallpaper?)
sealed interface UploadState {
    data object Idle : UploadState
    data object Busy : UploadState
    data class Done(val msg: String) : UploadState
    data class Error(val msg: String) : UploadState
}

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(private val app: Application) : AndroidViewModel(app) {
    private val store = PrefsStore(app)
    val prefs = store.flow.stateIn(viewModelScope, SharingStarted.Eagerly, Prefs())
    fun <T> setPref(key: androidx.datastore.preferences.core.Preferences.Key<T>, v: T) = viewModelScope.launch { store.set(key, v) }

    private val fb: FirebaseRepo? = runCatching { if (FirebaseApp.getApps(app).isNotEmpty()) FirebaseRepo() else null }.getOrNull()
    private val demo = DemoRepo()
    val firebaseAvailable = fb != null

    val ready: StateFlow<Boolean> = (fb?.ready ?: flowOf(true)).stateIn(viewModelScope, SharingStarted.Eagerly, fb == null)
    private val repo: StateFlow<Repo> = combine(fb?.user ?: flowOf(null), demo.user) { _, d -> if (d != null) demo else fb ?: demo }
        .stateIn(viewModelScope, SharingStarted.Eagerly, fb ?: demo)
    val me: StateFlow<UserProfile?> = repo.flatMapLatest { it.user }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** initial: khi chưa đăng nhập / đang tải; fallback: khi lỗi (vd. thiếu quyền). */
    private fun <T> data(initial: T, fallback: T = initial, f: (Repo, UserProfile) -> Flow<T>): StateFlow<T> =
        combine(repo, me) { r, u -> r to u }.flatMapLatest { (r, u) -> if (u == null) flowOf(initial) else f(r, u).catch { emit(fallback) } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, initial)

    /** null = đang tải (hiện LoadingIndicator). */
    val approved = data<List<Wallpaper>?>(null, emptyList()) { r, _ -> r.approved() }
    val favIds = data(emptySet<String>()) { r, u -> r.favoriteIds(u.uid) }
    val mine = data<List<Wallpaper>?>(null, emptyList()) { r, u -> r.mine(u.uid) }
    val pending = data(emptyList<Wallpaper>()) { r, u -> if (u.isAdmin) r.pending() else flowOf(emptyList()) }
    val allWalls = data(emptyList<Wallpaper>()) { r, u -> if (u.isAdmin) r.all() else flowOf(emptyList()) }
    private val rawCats = data<List<Cat>?>(null, emptyList()) { r, _ -> r.categories() }
    val cats: StateFlow<List<Cat>> = rawCats.map { it?.takeIf { l -> l.isNotEmpty() } ?: DEFAULT_CATS }
        .stateIn(viewModelScope, SharingStarted.Eagerly, DEFAULT_CATS)

    val messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val detail = MutableStateFlow<DetailState?>(null)
    val editor = MutableStateFlow<EditorTarget?>(null)
    val upload = MutableStateFlow<UploadState>(UploadState.Idle)
    val myUploads = MutableStateFlow(false)
    val signingIn = MutableStateFlow(false)

    fun str() = S(prefs.value.lang == "vi" || (prefs.value.lang == "system" && Locale.getDefault().language == "vi"))
    /** Toast ngắn gọn: cắt tối đa ~90 ký tự. */
    fun toast(msg: String) { messages.tryEmit(if (msg.length > 90) msg.take(87) + "…" else msg) }

    private fun friendly(e: Throwable, str: S): String = when {
        e is IllegalStateException && e.message == str.errKey -> str.errKey
        e is java.io.IOException -> str.networkError
        else -> str.uploadFailed
    }

    init {
        // Thông báo: kết quả duyệt ảnh của tôi / ảnh mới chờ duyệt (admin) khi app đang chạy
        var prev: Map<String, String>? = null
        viewModelScope.launch {
            mine.collect { l ->
                val now = l.orEmpty().associate { it.id to it.status }
                if (l != null) prev?.let { p -> l.forEach { w ->
                    if (p[w.id] == Status.PENDING && w.status != Status.PENDING && prefs.value.notif)
                        Notifier.post(app, str().channel, str().notifResult(w.title, w.status == Status.APPROVED))
                } }
                prev = if (me.value == null || l == null) null else now
            }
        }
        var prevCount: Int? = null
        viewModelScope.launch {
            pending.collect { l ->
                prevCount?.let { if (l.size > it && prefs.value.notif && me.value?.isAdmin == true) Notifier.post(app, str().channel, str().notifPending) }
                prevCount = if (me.value?.isAdmin == true) l.size else null
            }
        }
        // Admin đăng nhập: nạp dữ liệu mẫu (danh mục, danh mục con, ảnh Unsplash) nếu chưa nạp phiên bản này
        viewModelScope.launch { me.collect { u -> if (u != null && u.isAdmin && !u.demo && u.seedVersion < SEED_VERSION) seedSample() } }
        // Nạp trước thumbnail của màn hình đầu tiên (6 ảnh ≈ phần nhìn thấy). Trước đây nạp 36 ảnh cùng lúc → ảnh đang hiển thị bị xếp hàng phía sau.
        // distinctUntilChanged: Firestore phát lại danh sách khi có thay đổi bất kỳ, không nạp lại nếu 6 ảnh đầu không đổi.
        viewModelScope.launch {
            approved.map { l -> l?.take(6)?.map { w -> w.thumbUrl.ifEmpty { w.url } } }.distinctUntilChanged().collect { urls ->
                val loader = SingletonImageLoader.get(app)
                urls?.forEach { u -> loader.enqueue(ImageRequest.Builder(app).data(u).build()) }
            }
        }
    }

    private var seeding = false
    fun seedSample() = viewModelScope.launch {
        val u = me.value ?: return@launch
        if (!u.isAdmin || u.demo || seeding) return@launch
        seeding = true
        val now = System.currentTimeMillis()
        val walls = SEED_WALLS.mapIndexed { i, sd -> sd.toWallpaper(u.uid, now - i * 1000L) }
        runCatching { repo.value.seed(SEED_CATS, walls); repo.value.markSeeded(u.uid, SEED_VERSION) }
            .onSuccess { toast(str().seeded) }.onFailure { toast(str().failed) }
        seeding = false
    }

    // ───── tài khoản ─────
    fun signInGoogle(activity: Activity) = viewModelScope.launch {
        val f = fb ?: return@launch
        signingIn.value = true
        f.signInWithGoogle(activity).onFailure { if (it !is androidx.credentials.exceptions.GetCredentialCancellationException) toast(str().signInFailed) }
        signingIn.value = false
    }
    fun signInDemo() = demo.signIn()
    fun signOut() { detail.value = null; editor.value = null; myUploads.value = false; fb?.signOut(); demo.signOut() }

    fun updateProfile(name: String, photo: Uri?, onDone: () -> Unit) = viewModelScope.launch {
        val u = me.value ?: return@launch
        val str = str()
        if (u.demo) { toast(str.demoProfile); return@launch }
        if (name.isBlank()) { toast(str.nameRequired); return@launch }
        if (name.trim().length > 30) { toast(str.nameTooLong); return@launch }
        var url: String? = null
        if (photo != null) {
            val up = if (BuildConfig.IMGBB_API_KEY.isBlank()) Result.failure(IllegalStateException(str.errKey)) else ImgBB.upload(app, photo, 512, 88)
            url = up.getOrElse { toast(friendly(it, str)); return@launch }.url
        }
        runCatching { repo.value.updateProfile(u.uid, name.trim(), url) }
            .onSuccess { toast(str.profileSaved); onDone() }.onFailure { toast(str.failed) }
    }

    // ───── điều hướng overlay ─────
    fun open(list: List<Wallpaper>, index: Int) { detail.value = DetailState(list, index) }
    fun closeDetail() { detail.value = null }
    fun openMyUploads() { myUploads.value = true }
    fun closeMyUploads() { myUploads.value = false }
    fun openEditor(w: Wallpaper?) { upload.value = UploadState.Idle; editor.value = EditorTarget(w) }
    fun closeEditor() { editor.value = null; upload.value = UploadState.Idle }

    private fun patchDetail(id: String, f: (Wallpaper) -> Wallpaper) =
        detail.update { d -> d?.copy(list = d.list.map { if (it.id == id) f(it) else it }) }

    // ───── hình nền ─────
    fun toggleFav(id: String) = viewModelScope.launch { me.value?.let { u -> runCatching { repo.value.toggleFavorite(u.uid, id) } } }

    fun approve(w: Wallpaper) = viewModelScope.launch {
        runCatching { repo.value.update(w.id, mapOf("status" to Status.APPROVED, "note" to "")) }
            .onSuccess { patchDetail(w.id) { it.copy(status = Status.APPROVED, note = "") } }
            .onFailure { toast(str().failed) }
    }
    fun reject(w: Wallpaper, note: String) = viewModelScope.launch {
        runCatching { repo.value.update(w.id, mapOf("status" to Status.REJECTED, "note" to note.trim())) }
            .onSuccess { patchDetail(w.id) { it.copy(status = Status.REJECTED, note = note.trim()) } }
            .onFailure { toast(str().failed) }
    }
    fun delete(id: String) = viewModelScope.launch {
        runCatching { repo.value.delete(id) }.onSuccess { toast(str().deleted) }.onFailure { toast(str().failed) }
        detail.update { d -> d?.let { DetailState(it.list.filter { w -> w.id != id }, it.index) }?.takeIf { it.list.isNotEmpty() } }
    }

    fun saveEdit(w: Wallpaper, title: String, category: String, sub: String) = viewModelScope.launch {
        val u = me.value ?: return@launch
        validateTitle(str(), title)?.let { toast(it); return@launch }
        val newTitle = title.trim().replace(Regex("\\s+"), " ")
        val resubmit = w.status == Status.REJECTED && !u.isAdmin
        val fields = buildMap<String, Any?> {
            put("title", newTitle); put("category", category); put("subCategory", sub)
            if (resubmit) put("status", Status.PENDING)
        }
        runCatching { repo.value.update(w.id, fields) }.onSuccess {
            patchDetail(w.id) { it.copy(title = newTitle, category = category, subCategory = sub, status = if (resubmit) Status.PENDING else it.status) }
            closeEditor(); toast(str().savedOk)
        }.onFailure { toast(str().failed) }
    }

    fun resetUpload() { upload.value = UploadState.Idle }

    fun submit(uri: Uri, title: String, category: String, sub: String) {
        val u = me.value ?: return
        val str = str()
        validateTitle(str, title)?.let { upload.value = UploadState.Error(it); return }
        val (w, h) = Img.size(app, uri) ?: run { upload.value = UploadState.Error(str.failed); return }
        if (w < MIN_WIDTH) { upload.value = UploadState.Error(str.errSmall); return }
        if (h.toFloat() / w !in MIN_RATIO..MAX_RATIO) { upload.value = UploadState.Error(str.errRatio); return }
        upload.value = UploadState.Busy
        viewModelScope.launch {
            val up = if (u.demo) Result.success(Uploaded(uri.toString(), uri.toString(), w, h))
            else if (BuildConfig.IMGBB_API_KEY.isBlank()) Result.failure(IllegalStateException(str.errKey))
            else ImgBB.upload(app, uri)
            up.onSuccess {
                val status = if (u.isAdmin) Status.APPROVED else Status.PENDING
                runCatching {
                    repo.value.add(Wallpaper("", it.url, it.thumb, title.trim().ifEmpty { "Wallpaper" }, category, sub, u.uid, u.name, status, System.currentTimeMillis(), it.w, it.h))
                }.onSuccess { upload.value = UploadState.Done(if (u.isAdmin) str.uploadedAdmin else str.uploadedPending) }
                 .onFailure { e -> upload.value = UploadState.Error(friendly(e, str)) }
            }.onFailure { upload.value = UploadState.Error(friendly(it, str)) }
        }
    }

    // ───── danh mục (admin) ─────
    fun saveCategory(existing: Cat?, vi: String, en: String, parent: String) = viewModelScope.launch {
        val order = existing?.order ?: ((cats.value.filter { it.id != OTHER_ID }.maxOfOrNull { it.order } ?: 0L) + 1)
        val c = Cat(existing?.id ?: "c${System.currentTimeMillis()}", vi.trim(), en.trim(), order, parent)
        runCatching { repo.value.saveCategory(c) }.onFailure { toast(str().failed) }
    }
    fun deleteCategory(id: String) = viewModelScope.launch {
        if (id == OTHER_ID) return@launch
        val kids = cats.value.childrenOf(id).map { it.id }
        runCatching { repo.value.deleteCategory(id, kids) }.onFailure { toast(str().failed) }
    }
}
