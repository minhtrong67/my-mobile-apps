package com.minhtrong67.wallie

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object Net {
    /** Upload ảnh + tải ảnh gốc để đặt hình nền. Mặc định OkHttp chỉ đợi phản hồi 10s – imgbb xử lý ảnh lớn có thể lâu hơn nên hay báo lỗi mạng giả. */
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).writeTimeout(60, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build()
    }

    /**
     * Client riêng cho Coil tải ảnh. Mặc định OkHttp chỉ cho 5 request song song tới MỖI host; mọi ảnh imgbb đều ở i.ibb.co
     * nên các ảnh đang hiển thị phải xếp hàng sau cả chục ảnh nạp trước → hơn 10 giây mới thấy ảnh. Ở đây nâng lên 16 (HTTP/2 ghép kênh trên 1 kết nối).
     * Ảnh imgbb có URL cố định cho từng ảnh nên ép cache dài hạn để không phải hỏi lại server.
     */
    val imageClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dispatcher(Dispatcher().apply { maxRequests = 64; maxRequestsPerHost = 16 })
            .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectTimeout(10, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS)
            .addNetworkInterceptor { chain ->
                val res = chain.proceed(chain.request())
                if (res.isSuccessful && chain.request().url.host.endsWith("ibb.co"))
                    res.newBuilder().removeHeader("Pragma").removeHeader("Expires").header("Cache-Control", "public, max-age=31536000, immutable").build()
                else res
            }
            .build()
    }
}

data class Uploaded(val url: String, val thumb: String, val w: Int, val h: Int)

object ImgBB {
    /**
     * Upload ảnh lên imgbb (https://api.imgbb.com/). Ảnh được thu nhỏ (cạnh dài tối đa [maxSide]) và nén JPEG
     * trước khi gửi → tải lên nhanh hơn và ảnh hiển thị nhanh hơn. Key lấy từ BuildConfig.IMGBB_API_KEY.
     */
    suspend fun upload(ctx: Context, uri: Uri, maxSide: Int = 2560, quality: Int = 90): Result<Uploaded> = withContext(Dispatchers.IO) {
        runCatching {
            val (bytes, w, h) = Img.prepare(ctx, uri, maxSide, quality)
            // multipart gửi thẳng nhị phân: nhẹ hơn ~25% và không tốn CPU/RAM mã hoá base64 như trước
            val body = MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("image", "wallie.jpg", bytes.toRequestBody("image/jpeg".toMediaType())).build()
            val req = Request.Builder().url("https://api.imgbb.com/1/upload?key=${BuildConfig.IMGBB_API_KEY}").post(body).build()
            Net.client.newCall(req).execute().use { r ->
                val txt = r.body?.string().orEmpty()
                if (!r.isSuccessful) {
                    // imgbb trả {"error":{"message":"Invalid API v1 key.",...}} → hiển thị đúng lý do cho người dùng
                    val why = runCatching { JSONObject(txt).optJSONObject("error")?.optString("message") }.getOrNull().orEmpty()
                    error("ImgBB ${r.code}" + if (why.isNotEmpty()) ": $why" else "")
                }
                val d = JSONObject(txt).getJSONObject("data")
                val thumb = d.optJSONObject("medium")?.optString("url").takeUnless { it.isNullOrEmpty() }
                    ?: d.optJSONObject("thumb")?.optString("url").orEmpty()
                Uploaded(d.getString("url"), thumb.ifEmpty { d.getString("url") }, w, h)
            }
        }
    }
}

object Img {
    private fun orientation(ctx: Context, uri: Uri): Int = runCatching {
        ctx.contentResolver.openInputStream(uri)!!.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    /** Kích thước sau khi áp dụng hướng EXIF (ảnh chụp xoay ngang/dọc). */
    fun size(ctx: Context, uri: Uri): Pair<Int, Int>? = runCatching {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, o) }
        if (o.outWidth <= 0) return@runCatching null
        val rot = orientation(ctx, uri)
        if (rot == ExifInterface.ORIENTATION_ROTATE_90 || rot == ExifInterface.ORIENTATION_ROTATE_270 || rot == ExifInterface.ORIENTATION_TRANSPOSE || rot == ExifInterface.ORIENTATION_TRANSVERSE) o.outHeight to o.outWidth
        else o.outWidth to o.outHeight
    }.getOrNull()

    /** Giải mã ảnh, xoay đúng hướng EXIF, thu nhỏ để cạnh dài tối đa [maxSide]. */
    fun decode(ctx: Context, uri: Uri, maxSide: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        var bmp = ctx.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, opts) } ?: error("decode")
        val m = Matrix()
        when (orientation(ctx, uri)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
        }
        val longest = maxOf(bmp.width, bmp.height)
        if (longest > maxSide) { val k = maxSide.toFloat() / longest; m.postScale(k, k) }
        if (!m.isIdentity) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        return bmp
    }

    /** Trả về (jpeg bytes, width, height) đã thu nhỏ + xoay đúng hướng. */
    fun compress(ctx: Context, uri: Uri, maxSide: Int, quality: Int): Triple<ByteArray, Int, Int> {
        val bmp = decode(ctx, uri, maxSide)
        val out = java.io.ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return Triple(out.toByteArray(), bmp.width, bmp.height)
    }

    /**
     * Chuẩn bị byte để upload. Ảnh vừa cắt xong (file trong cache của app, đã đúng kích thước + đã nén JPEG) gửi thẳng,
     * không giải mã + nén lại lần nữa (nhanh hơn và không mất thêm chất lượng).
     */
    fun prepare(ctx: Context, uri: Uri, maxSide: Int, quality: Int): Triple<ByteArray, Int, Int> {
        if (uri.scheme == "file") {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val bytes = java.io.File(uri.path!!).readBytes()
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
            if (o.outWidth > 0 && maxOf(o.outWidth, o.outHeight) <= maxSide) return Triple(bytes, o.outWidth, o.outHeight)
        }
        return compress(ctx, uri, maxSide, quality)
    }

    /**
     * Tự cắt GIỮA ảnh theo tỉ lệ điện thoại [ratio] (cao/rộng): lấy phần lớn nhất có thể, cạnh dài tối đa 2560px, lưu JPEG vào cache.
     * Đây là mặc định khi admin chọn ảnh; muốn tự chọn vùng cắt thì mở màn hình cắt.
     */
    fun autoCrop(ctx: Context, uri: Uri, ratio: Float): Uri {
        val b = decode(ctx, uri, 2560)
        // Lấy khung lớn nhất đúng tỉ lệ. Chọn cạnh "chặt" trước rồi làm tròn cạnh kia → sai lệch tối đa 1px (không bao giờ ra khỏi khoảng cho phép)
        var w = b.width
        var h = Math.round(w * ratio)
        if (h > b.height) { h = b.height; w = Math.round(h / ratio) }
        w = w.coerceIn(1, b.width); h = h.coerceIn(1, b.height)
        var out = Bitmap.createBitmap(b, (b.width - w) / 2, (b.height - h) / 2, w, h)
        val longest = maxOf(w, h)
        if (longest > 2560) {
            val k = 2560f / longest
            out = Bitmap.createScaledBitmap(out, (w * k).toInt().coerceAtLeast(1), (h * k).toInt().coerceAtLeast(1), true)
        }
        return saveCrop(ctx, out)
    }

    /** Lưu ảnh đã cắt vào cache của app (JPEG) và trả về Uri file. Xoá các ảnh cắt cũ. */
    fun saveCrop(ctx: Context, bmp: Bitmap, quality: Int = 90): Uri {
        ctx.cacheDir.listFiles { f -> f.name.startsWith("crop_") }?.forEach { it.delete() }
        val f = java.io.File(ctx.cacheDir, "crop_${System.currentTimeMillis()}.jpg")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, quality, it) }
        return Uri.fromFile(f)
    }

    suspend fun bitmap(ctx: Context, src: String): Bitmap = withContext(Dispatchers.IO) {
        val bytes = if (src.startsWith("content:")) ctx.contentResolver.openInputStream(Uri.parse(src))!!.use { it.readBytes() }
        else Net.client.newCall(Request.Builder().url(src).build()).execute().use { it.body!!.bytes() }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    /** which: WallpaperManager.FLAG_SYSTEM, FLAG_LOCK hoặc cả hai (or). */
    suspend fun setWallpaper(ctx: Context, src: String, which: Int) {
        val bmp = bitmap(ctx, src)
        withContext(Dispatchers.IO) { WallpaperManager.getInstance(ctx).setBitmap(bmp, null, true, which) }
    }

    suspend fun saveToGallery(ctx: Context, src: String) {
        val bmp = bitmap(ctx, src)
        withContext(Dispatchers.IO) {
            val v = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "wallie_${System.currentTimeMillis()}.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Wallie")
            }
            val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v)!!
            ctx.contentResolver.openOutputStream(uri)!!.use { bmp.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        }
    }

    fun share(ctx: Context, w: Wallpaper) {
        val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "${w.title}\n${w.url}") }
        ctx.startActivity(Intent.createChooser(i, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
