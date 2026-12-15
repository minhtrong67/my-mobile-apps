package com.minhtrong67.wallie

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await

interface Repo {
    val user: StateFlow<UserProfile?>
    fun approved(): Flow<List<Wallpaper>>
    fun pending(): Flow<List<Wallpaper>>
    fun mine(uid: String): Flow<List<Wallpaper>>
    fun all(): Flow<List<Wallpaper>>              // chỉ admin
    fun categories(): Flow<List<Cat>>
    fun favoriteIds(uid: String): Flow<Set<String>>
    suspend fun toggleFavorite(uid: String, id: String)
    suspend fun add(w: Wallpaper)
    suspend fun update(id: String, fields: Map<String, Any?>)
    suspend fun delete(id: String)
    suspend fun saveCategory(c: Cat)
    suspend fun deleteCategory(id: String, childIds: List<String>)
    suspend fun updateProfile(uid: String, name: String, photo: String?)
    suspend fun seed(cats: List<Cat>, walls: List<Wallpaper>)
    suspend fun markSeeded(uid: String, version: Int)
    fun signOut()
}

/* ───────────────────────── Firebase ───────────────────────── */

class FirebaseRepo : Repo {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _user = MutableStateFlow<UserProfile?>(null)
    override val user = _user.asStateFlow()
    val ready = MutableStateFlow(false)

    private var profileJob: Job? = null

    init {
        auth.addAuthStateListener { fa ->
            val u = fa.currentUser
            profileJob?.cancel()
            if (u == null) { _user.value = null; ready.value = true; return@addAuthStateListener }
            // Vào app NGAY bằng dữ liệu tài khoản Google (không chờ mạng). Trước đây màn hình chờ đứng đến khi xong 2 lượt gọi Firestore
            // (đọc hồ sơ + ghi lastLogin, đều chờ server xác nhận) nên mạng chậm là chờ hàng chục giây.
            _user.value = quickProfile(u)
            ready.value = true
            profileJob = scope.launch {
                // 1) bản lưu cục bộ (tức thì)  2) bản từ server (nền) – tên/ảnh tuỳ chỉnh, seedVersion
                val ref = db.collection("users").document(u.uid)
                runCatching { ref.get(Source.CACHE).await() }.getOrNull()?.takeIf { it.exists() }
                    ?.let { _user.value = profileFrom(u, it) }
                runCatching { loadProfile(u) }.getOrNull()?.let { _user.value = it }
            }
        }
    }

    private fun isAdminEmail(email: String) = email.equals(BuildConfig.ADMIN_EMAIL, ignoreCase = true)

    private fun quickProfile(u: FirebaseUser): UserProfile {
        val email = u.email ?: ""
        return UserProfile(u.uid, u.displayName ?: email.substringBefore('@').ifEmpty { "User" }, email, u.photoUrl?.toString(), isAdminEmail(email), loaded = false)
    }

    private fun profileFrom(u: FirebaseUser, doc: com.google.firebase.firestore.DocumentSnapshot): UserProfile {
        val email = u.email ?: ""
        val gName = u.displayName ?: email.substringBefore('@').ifEmpty { "User" }
        return UserProfile(u.uid, doc.getString("name") ?: gName, email, doc.getString("photo") ?: u.photoUrl?.toString(), isAdminEmail(email), seedVersion = doc.getLong("seedVersion")?.toInt() ?: 0)
    }

    /**
     * Admin = email trùng BuildConfig.ADMIN_EMAIL; quyền thật do firestore.rules ép theo token email
     * (isAdmin của mọi tài khoản khác luôn bị ép = false). Tên/ảnh chỉ lấy từ Google khi tạo hồ sơ lần đầu.
     */
    private suspend fun loadProfile(u: FirebaseUser): UserProfile {
        val email = u.email ?: ""
        val admin = isAdminEmail(email)
        val ref = db.collection("users").document(u.uid)
        val gName = u.displayName ?: email.substringBefore('@').ifEmpty { "User" }
        val gPhoto = u.photoUrl?.toString()
        val doc = runCatching { ref.get().await() }.getOrNull()
        if (doc != null && doc.exists()) {
            ref.update(mapOf("isAdmin" to admin, "lastLogin" to System.currentTimeMillis()))   // không chờ server xác nhận
            return profileFrom(u, doc)
        }
        runCatching { ref.set(mapOf("name" to gName, "email" to email, "photo" to gPhoto, "isAdmin" to admin, "createdAt" to System.currentTimeMillis(), "lastLogin" to System.currentTimeMillis())).await() }
        return UserProfile(u.uid, gName, email, gPhoto, admin)
    }

    suspend fun signInWithGoogle(activity: Activity): Result<Unit> = runCatching {
        val id = activity.resources.getIdentifier("default_web_client_id", "string", activity.packageName)
        val option = GetSignInWithGoogleOption.Builder(activity.getString(id)).build()
        val req = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val res = CredentialManager.create(activity).getCredential(activity, req)
        val token = GoogleIdTokenCredential.createFrom(res.credential.data).idToken
        auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        Unit
    }

    private fun Query.wallFlow(): Flow<List<Wallpaper>> = callbackFlow {
        val reg = this@wallFlow.addSnapshotListener { s, e ->
            if (e != null) close(e)
            else trySend(s!!.documents.mapNotNull { d -> d.toObject(Wallpaper::class.java)?.copy(id = d.id) }.sortedByDescending { it.createdAt })
        }
        awaitClose { reg.remove() }
    }

    private val walls get() = db.collection("wallpapers")
    override fun approved() = walls.whereEqualTo("status", Status.APPROVED).wallFlow()
    override fun pending() = walls.whereEqualTo("status", Status.PENDING).wallFlow()
    override fun mine(uid: String) = walls.whereEqualTo("uploaderId", uid).wallFlow()

    override fun favoriteIds(uid: String): Flow<Set<String>> = callbackFlow {
        val reg = db.collection("users").document(uid).collection("favorites").addSnapshotListener { s, e ->
            if (e != null) close(e) else trySend(s!!.documents.map { it.id }.toSet())
        }
        awaitClose { reg.remove() }
    }

    override suspend fun toggleFavorite(uid: String, id: String) {
        val ref = db.collection("users").document(uid).collection("favorites").document(id)
        if (ref.get().await().exists()) ref.delete().await() else ref.set(mapOf("at" to System.currentTimeMillis())).await()
    }

    override fun all() = walls.wallFlow()

    override fun categories(): Flow<List<Cat>> = callbackFlow {
        val reg = db.collection("categories").addSnapshotListener { s, e ->
            if (e != null) close(e)
            else trySend(s!!.documents.mapNotNull { d -> d.toObject(Cat::class.java)?.copy(id = d.id) }.sortedBy { it.order })
        }
        awaitClose { reg.remove() }
    }

    override suspend fun add(w: Wallpaper) { walls.add(w.copy(id = "")).await() }
    override suspend fun update(id: String, fields: Map<String, Any?>) { walls.document(id).update(fields).await() }
    override suspend fun delete(id: String) { walls.document(id).delete().await() }

    override suspend fun saveCategory(c: Cat) {
        db.collection("categories").document(c.id).set(mapOf("vi" to c.vi, "en" to c.en, "order" to c.order, "parent" to c.parent)).await()
    }

    override suspend fun updateProfile(uid: String, name: String, photo: String?) {
        val f = mutableMapOf<String, Any?>("name" to name)
        if (photo != null) f["photo"] = photo
        db.collection("users").document(uid).update(f).await()
        _user.value = _user.value?.copy(name = name, photo = photo ?: _user.value?.photo)
    }

    /** Nạp dữ liệu mẫu (admin): danh mục + ảnh, ghi theo id cố định nên chạy lại không bị trùng. */
    override suspend fun seed(cats: List<Cat>, walls: List<Wallpaper>) {
        val ops = cats.map { c -> db.collection("categories").document(c.id) to (mapOf("vi" to c.vi, "en" to c.en, "order" to c.order, "parent" to c.parent) as Any) } +
            walls.map { w -> this.walls.document(w.id) to (w.copy(id = "") as Any) }
        ops.chunked(400).forEach { chunk ->
            val b = db.batch()
            chunk.forEach { (ref, data) -> b.set(ref, data) }
            b.commit().await()
        }
    }

    override suspend fun markSeeded(uid: String, version: Int) {
        db.collection("users").document(uid).update("seedVersion", version).await()
        _user.value = _user.value?.copy(seedVersion = version)
    }

    /**
     * Xóa danh mục (và các danh mục con của nó): ảnh thuộc danh mục chuyển sang "other",
     * ảnh dùng danh mục con bị xóa thì bỏ danh mục con.
     */
    override suspend fun deleteCategory(id: String, childIds: List<String>) {
        val ids = listOf(id) + childIds
        val batch = db.batch()
        walls.whereEqualTo("category", id).get().await().documents.forEach {
            batch.update(it.reference, mapOf("category" to OTHER_ID, "subCategory" to ""))
        }
        ids.chunked(30).forEach { chunk ->
            walls.whereIn("subCategory", chunk).get().await().documents.forEach { batch.update(it.reference, "subCategory", "") }
        }
        ids.forEach { batch.delete(db.collection("categories").document(it)) }
        batch.commit().await()
    }

    override fun signOut() { auth.signOut() }
}

/* ───────────────────────── Demo (không cần Firebase) ───────────────────────── */

class DemoRepo : Repo {
    private val _user = MutableStateFlow<UserProfile?>(null)
    override val user = _user.asStateFlow()

    private val seed: List<Wallpaper> = SEED_WALLS.mapIndexed { i, sd -> sd.toWallpaper("demo_admin", 1_700_000_000_000 + i * 1000L) } +
        SEED_WALLS.take(2).mapIndexed { i, sd ->
            sd.toWallpaper("demo_user", 1_700_000_100_000 + i * 1000L).copy(id = "p$i", title = "${sd.title} (draft)", status = Status.PENDING, uploaderName = "Demo User")
        }
    private val cats = MutableStateFlow(DEFAULT_CATS)
    private val allFlow = MutableStateFlow(seed)
    private val favs = MutableStateFlow(setOf("d0", "d4"))

    /** Demo chỉ có quyền người dùng thường – không bao giờ là admin. */
    fun signIn() { _user.value = UserProfile("demo_user", "Demo User", "user@demo.app", null, false, true) }
    override fun approved() = allFlow.map { l -> l.filter { it.status == Status.APPROVED }.sortedByDescending { it.createdAt } }
    override fun pending() = allFlow.map { l -> l.filter { it.status == Status.PENDING }.sortedByDescending { it.createdAt } }
    override fun mine(uid: String) = allFlow.map { l -> l.filter { it.uploaderId == uid }.sortedByDescending { it.createdAt } }
    override fun favoriteIds(uid: String) = favs
    override suspend fun toggleFavorite(uid: String, id: String) { favs.update { if (id in it) it - id else it + id } }
    override fun all() = allFlow.map { l -> l.sortedByDescending { it.createdAt } }
    override fun categories() = cats
    override suspend fun add(w: Wallpaper) { allFlow.update { it + w.copy(id = "u${System.nanoTime()}") } }
    override suspend fun update(id: String, fields: Map<String, Any?>) {
        allFlow.update { l -> l.map { w ->
            if (w.id != id) w else w.copy(
                title = fields["title"] as? String ?: w.title, category = fields["category"] as? String ?: w.category,
                subCategory = fields["subCategory"] as? String ?: w.subCategory,
                status = fields["status"] as? String ?: w.status, note = fields["note"] as? String ?: w.note)
        } }
    }
    override suspend fun delete(id: String) { allFlow.update { l -> l.filter { it.id != id } } }
    override suspend fun saveCategory(c: Cat) { cats.update { l -> (l.filter { it.id != c.id } + c).sortedBy { it.order } } }
    override suspend fun deleteCategory(id: String, childIds: List<String>) {
        val ids = listOf(id) + childIds
        allFlow.update { l -> l.map { w ->
            var x = w
            if (x.category == id) x = x.copy(category = OTHER_ID, subCategory = "")
            if (x.subCategory in ids) x = x.copy(subCategory = "")
            x
        } }
        cats.update { l -> l.filter { it.id !in ids } }
    }
    override suspend fun updateProfile(uid: String, name: String, photo: String?) {}
    override suspend fun seed(cats: List<Cat>, walls: List<Wallpaper>) {}
    override suspend fun markSeeded(uid: String, version: Int) {}
    override fun signOut() { _user.value = null }
}
