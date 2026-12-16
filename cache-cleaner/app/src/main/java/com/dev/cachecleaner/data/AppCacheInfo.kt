package com.dev.cachecleaner.data

data class AppCacheInfo(
    val packageName: String,
    val label: String,
    val cacheBytes: Long,
    val isSystem: Boolean,
)
