package com.minhtrong67.wallie

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.crossfade

/** Bộ tải ảnh dùng chung: cache RAM 25%, cache đĩa 256MB → mở lại app/cuộn lại gần như tức thì. */
class WallieApp : Application(), SingletonImageLoader.Factory {
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.25).build() }
            .diskCache { DiskCache.Builder().directory(context.cacheDir.resolve("image_cache")).maxSizeBytes(256L * 1024 * 1024).build() }
            .crossfade(180)
            .build()
}
