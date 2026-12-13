package com.cov.justdiary.service

/**
 * 定位缓存点的年龄规则（纯函数）。
 *
 * 写日记时取一次位置：2 分钟内的缓存点足以代表"此刻"；实时定位失败时允许用
 * 30 分钟内的点兜底，但绝不用更旧的点（那已经不是写这条日记时所在的地方）。
 */
object LocationFreshness {

    const val FRESH_FIX_MAX_AGE_MS: Long = 2 * 60 * 1000
    const val STALE_FIX_MAX_AGE_MS: Long = 30 * 60 * 1000

    fun ageMillisOf(elapsedRealtimeNanos: Long, nowNanos: Long): Long =
        ((nowNanos - elapsedRealtimeNanos) / 1_000_000L).coerceAtLeast(0L)

    fun isFreshFix(ageMillis: Long): Boolean = ageMillis in 0..FRESH_FIX_MAX_AGE_MS

    fun isUsableStaleFix(ageMillis: Long): Boolean = ageMillis in 0..STALE_FIX_MAX_AGE_MS
}
