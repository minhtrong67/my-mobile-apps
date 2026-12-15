package com.minhtrong67.wallie

import android.app.NotificationChannel
import android.app.NotificationManager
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
import android.util.Base64
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object Net {
    val client: OkHttpClient by lazy { OkHttpClient() }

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
            val (bytes, w, h) = Img.compress(ctx, uri, maxSide, quality)
            val body = FormBody.Builder().add("image", Base64.encodeToString(bytes, Base64.NO_WRAP)).build()
            val req = Request.Builder().url("https://api.imgbb.com/1/upload?key=${BuildConfig.IMGBB_API_KEY}").post(body).build()
            Net.client.newCall(req).execute().use { r ->
                val txt = r.body?.string().orEmpty()
                if (!r.isSuccessful) error("imgbb ${r.code}: $txt")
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

    /** Trả về (jpeg bytes, width, height) đã thu nhỏ + xoay đúng hướng. */
    fun compress(ctx: Context, uri: Uri, maxSide: Int, quality: Int): Triple<ByteArray, Int, Int> {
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
        val out = java.io.ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return Triple(out.toByteArray(), bmp.width, bmp.height)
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

object Notifier {
    fun post(ctx: Context, channelName: String, text: String) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("wallie", channelName, NotificationManager.IMPORTANCE_DEFAULT))
        val n = NotificationCompat.Builder(ctx, "wallie").setSmallIcon(android.R.drawable.ic_menu_gallery)
            .setContentTitle("Wallie").setContentText(text).setAutoCancel(true).build()
        runCatching { nm.notify(System.currentTimeMillis().toInt(), n) }
    }
}
