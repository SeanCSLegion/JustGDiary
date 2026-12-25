package com.cov.justdiary.service

data class Release(
    val tag: String,
    val versionName: String,
    val notes: String,
    val downloadUrls: List<String>,
    val expectedSize: Long,
    val sha256: String?,
    val source: UpdateSource,
    val versionCode: Long? = null,
)

internal const val MAX_APK_BYTES = 100L * 1024 * 1024
