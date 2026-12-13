package com.cov.justdiary.data

/**
 * 足迹统计的一行输入：只包含聚合需要的三列。
 *
 * `dayKey` 是日记归属日（连续天数/天数统计以它为准）；`startTimeUtc` 是片段开始时刻
 * （时段/星期分桶以它为准）。
 */
data class StatsBlockRow(
    val dayKey: String,
    val startTimeUtc: Long,
    val contentJson: String,
)

/** 最近 12 个月里的一格。 */
data class MonthBucket(
    val year: Int,
    val month: Int,
    /** 当月有记录的天数。 */
    val days: Int,
    /** 当月片段数。 */
    val blocks: Int,
)

/**
 * 「月度之最」。
 *
 * - 覆盖年份 ≥ 2 时给出跨年平均；否则 [insufficientSample] 为 true，[bestValue] /
 *   [worstValue] 表示该月的**总天数**，而不是平均。
 */
data class MonthlyBest(
    val bestMonth: Int,
    val bestValue: Double,
    val worstMonth: Int,
    val worstValue: Double,
    val yearsCovered: Int,
    val insufficientSample: Boolean,
    val averageDaysPerMonth: Double,
)

/**
 * 足迹页的完整统计结果。所有字段由 [WritingStatsAggregator] 一次算出，页面只读。
 *
 * @param byWeekday 已按设置里的周起始旋转：索引 0 是那一周的第一天。
 * @param byMonth 最近 12 个月（含本月），按时间升序，缺失月份补 0。
 * @param recent28 最近 28 天是否有记录，**从旧到新**（最后一个是今天）。
 */
data class WritingStats(
    val totalDays: Int = 0,
    val totalBlocks: Int = 0,
    val totalChars: Int = 0,
    val totalImages: Int = 0,
    val totalLocations: Int = 0,
    val distinctPlaces: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val byHour: List<Int> = List(24) { 0 },
    val byWeekday: List<Int> = List(7) { 0 },
    val byMonth: List<MonthBucket> = emptyList(),
    val monthlyBest: MonthlyBest? = null,
    val thisMonthDays: Int = 0,
    val thisMonthBlocks: Int = 0,
    val recent28: List<Boolean> = List(28) { false },
) {
    /** 一天都没有写过。 */
    val isEmpty: Boolean get() = totalBlocks == 0

    /** 最常写作的小时（0–23）；没有数据时 -1。 */
    val busiestHour: Int
        get() {
            val max = byHour.maxOrNull() ?: 0
            return if (max <= 0) -1 else byHour.indexOf(max)
        }
}
