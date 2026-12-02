package com.pilldev.zenith.domain.model

data class StorageStats(
    val videoBytes: Long,
    val posterBytes: Long,
    val coilCacheBytes: Long,
    val freeBytes: Long,
    val totalBytes: Long,
)
