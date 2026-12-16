package com.dev.cachecleaner.data

import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.storage.StorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * Quét dung lượng cache của các ứng dụng đã cài.
 *
 * Đọc cache của ứng dụng khác cần quyền đặc biệt PACKAGE_USAGE_STATS
 * (người dùng bật trong Cài đặt → Truy cập dữ liệu sử dụng).
 */
class CacheScanner(private val context: Context) {

    fun hasUsageAccess(): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ops.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    suspend fun scan(): List<AppCacheInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val stats = context.getSystemService(StorageStatsManager::class.java)
        val user = Process.myUserHandle()

        val installed = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { it.packageName != context.packageName }

        coroutineScope {
            installed.map { info ->
                async {
                    val cache = try {
                        stats.queryStatsForPackage(
                            StorageManager.UUID_DEFAULT,
                            info.packageName,
                            user,
                        ).cacheBytes
                    } catch (e: Exception) {
                        0L
                    }
                    if (cache <= 0L) {
                        null
                    } else {
                        val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                            (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                        AppCacheInfo(
                            packageName = info.packageName,
                            label = pm.getApplicationLabel(info).toString(),
                            cacheBytes = cache,
                            isSystem = isSystem,
                        )
                    }
                }
            }.awaitAll().filterNotNull()
        }.sortedByDescending { it.cacheBytes }
    }
}
