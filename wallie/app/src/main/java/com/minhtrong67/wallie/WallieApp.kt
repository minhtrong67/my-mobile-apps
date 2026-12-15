package com.minhtrong67.wallie

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import okhttp3.Request
import okio.Path.Companion.toOkioPath

/** Bộ tải ảnh dùng chung: cache RAM 25%, cache đĩa 256MB → mở lại app/cuộn lại gần như tức thì. */
class WallieApp : Application(), SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        // Làm nóng kết nối tới CDN imgbb (DNS + TLS) ngay khi mở app, song song với lúc Firestore trả danh sách → ảnh đầu tiên không phải chờ bắt tay kết nối
        Thread { runCatching { Net.imageClient.newCall(Request.Builder().url("https://i.ibb.co/").head().build()).execute().close() } }.start()
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { Net.imageClient })) }
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.25).build() }
            .diskCache { DiskCache.Builder().directory(context.cacheDir.resolve("image_cache").toOkioPath()).maxSizeBytes(256L * 1024 * 1024).build() }
            .crossfade(180)
            .build()
}
