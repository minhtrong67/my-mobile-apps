package com.minhtrong67.wallie

data class Wallpaper(
    val id: String = "",
    val url: String = "",
    val thumbUrl: String = "",
    val title: String = "",
    val category: String = OTHER_ID,
    val subCategory: String = "",   // tuỳ chọn
    val uploaderId: String = "",
    val uploaderName: String = "",
    val status: String = Status.APPROVED,   // chỉ để truy vấn Firestore; không còn duyệt ảnh nên luôn là "approved"
    val createdAt: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
)

data class UserProfile(
    val uid: String,
    val name: String,
    val email: String,
    val photo: String? = null,
    val isAdmin: Boolean = false,
    val demo: Boolean = false,
    val seedVersion: Int = 0,
    /** false = hồ sơ dựng tạm từ tài khoản Google để vào app ngay; hồ sơ Firestore sẽ nạp nền rồi thay thế. */
    val loaded: Boolean = true,
)

/** Danh mục do admin quản lý (lưu ở Firestore: categories/{id}). */
data class Cat(val id: String = "", val vi: String = "", val en: String = "", val order: Long = 0L, val parent: String = "") {
    fun name(vi: Boolean) = if (vi) this.vi.ifBlank { en } else en.ifBlank { this.vi }
}

object Status { const val APPROVED = "approved" }

const val OTHER_ID = "other"

val DEFAULT_CATS: List<Cat> get() = SEED_CATS

/** Hình nền điện thoại: dọc, tỉ lệ cao/rộng trong khoảng này (9:16 = 1.78, 9:20 = 2.22). */
// 9:16 = 1.78 … 9:21 = 2.33; chừa biên rộng để làm tròn pixel không bao giờ đẩy ảnh ra ngoài khoảng cho phép
const val MIN_RATIO = 1.7f
const val MAX_RATIO = 2.45f
const val MIN_WIDTH = 720

fun List<Cat>.roots() = filter { it.parent.isBlank() }.sortedBy { it.order }
fun List<Cat>.childrenOf(id: String) = filter { it.parent == id }.sortedBy { it.order }
fun List<Cat>.byId(id: String) = firstOrNull { it.id == id }
/** "Cha › Con" nếu có danh mục con. */
fun List<Cat>.label(w: Wallpaper, vi: Boolean): String {
    val c = byId(w.category)?.name(vi) ?: "—"
    val sub = if (w.subCategory.isBlank()) null else byId(w.subCategory)?.name(vi)
    return if (sub == null) c else "$c › $sub"
}
