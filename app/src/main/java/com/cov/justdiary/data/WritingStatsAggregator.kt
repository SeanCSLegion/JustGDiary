package com.cov.justdiary.data

import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ContentPartStyle
import com.cov.justdiary.service.LocationCardRules
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * 足迹统计的纯函数聚合器。
 *
 * 输入只有 [StatsBlockRow]（`day_key` / `start_time_utc` / `content_json`），
 * 因此可以在 JVM 上逐条断言口径；ViewModel 负责把读库与聚合放到后台线程。
 *
 * ## 口径
 *
 * | 指标 | 规则 |
 * | --- | --- |
 * | 天 | `distinct day_key`（当天至少一个片段） |
 * | 段 | `edit_block` 行数 |
 * | 字 | 正文纯文本的非空白 Unicode 码点数（不含地点/图片/列表标记） |
 * | 图片 / 地点 | `style=image` / `style=location` 的段数 |
 * | 去重地点 | 地区优先，其次地点名/街道，最后坐标（4 位小数） |
 * | 连续 | 今天或昨天向前连续；最后记录早于昨天 → 0 |
 * | 时段 | 片段开始时刻的本地小时 |
 * | 星期 | 按本地日期的星期**按天数**计 |
 * | 月度 | 最近 12 个月（含本月）的记录天数 |
 */
object WritingStatsAggregator {

    fun aggregate(
        rows: List<StatsBlockRow>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        weekStart: String = AppSettings.WEEK_START_MONDAY,
    ): WritingStats {
        if (rows.isEmpty()) {
            return WritingStats(
                byMonth = emptyMonths(today),
                recent28 = List(28) { false },
            )
        }

        val dayKeys = LinkedHashSet<String>()
        val dates = LinkedHashMap<String, LocalDate>()
        val byHour = IntArray(24)
        var totalChars = 0
        var totalImages = 0
        var totalLocations = 0
        val places = mutableSetOf<String>()
        var thisMonthBlocks = 0
        val monthDays = HashMap<String, MutableSet<String>>()
        val monthBlocks = HashMap<String, Int>()

        for (row in rows) {
            if (row.dayKey.isNotEmpty()) dayKeys += row.dayKey
            val date = dates.getOrPut(row.dayKey) {
                runCatching { LocalDate.parse(row.dayKey) }.getOrElse { LocalDate.MIN }
            }.takeUnless { it == LocalDate.MIN }
            val instant = runCatching { Instant.ofEpochMilli(row.startTimeUtc).atZone(zoneId) }.getOrNull()
            if (instant != null) byHour[instant.hour] += 1

            val parts = ContentFlatten.parseContent(row.contentJson)
            for (part in parts) {
                when (part.style) {
                    ContentPartStyle.image -> totalImages += 1
                    ContentPartStyle.location -> {
                        val card = part.location
                        if (card != null) {
                            totalLocations += 1
                            places += LocationCardRules.dedupeKey(card)
                        }
                    }

                    else -> totalChars += countChars(ContentFlatten.flattenPart(part))
                }
            }

            if (date != null) {
                val monthKey = "%04d-%02d".format(date.year, date.monthValue)
                monthDays.getOrPut(monthKey) { mutableSetOf() }.add(row.dayKey)
                monthBlocks[monthKey] = (monthBlocks[monthKey] ?: 0) + 1
                if (date.year == today.year && date.monthValue == today.monthValue) {
                    thisMonthBlocks += 1
                }
            }
        }

        val sortedDates = dates.values.filter { it != LocalDate.MIN && !it.isAfter(today) }.sorted()
        val distinctDates = sortedDates.distinct()
        val daySet = distinctDates.toHashSet()
        // 星期按**天数**计：同一天写三段不能把那一天算三次。
        val byWeekdayDayOfWeek = IntArray(8)
        distinctDates.forEach { byWeekdayDayOfWeek[it.dayOfWeek.value] += 1 }

        val byWeekday = rotateWeekday(byWeekdayDayOfWeek, weekStart)
        val byMonth = (11 downTo 0).map { offset ->
            val month = today.minusMonths(offset.toLong()).withDayOfMonth(1)
            val key = "%04d-%02d".format(month.year, month.monthValue)
            MonthBucket(
                year = month.year,
                month = month.monthValue,
                days = monthDays[key]?.size ?: 0,
                blocks = monthBlocks[key] ?: 0,
            )
        }

        return WritingStats(
            totalDays = dayKeys.size,
            totalBlocks = rows.size,
            totalChars = totalChars,
            totalImages = totalImages,
            totalLocations = totalLocations,
            distinctPlaces = places.size,
            currentStreak = currentStreak(daySet, today),
            longestStreak = longestStreak(distinctDates),
            byHour = byHour.toList(),
            byWeekday = byWeekday,
            byMonth = byMonth,
            monthlyBest = monthlyBest(distinctDates),
            thisMonthDays = distinctDates.count { it.year == today.year && it.monthValue == today.monthValue },
            thisMonthBlocks = thisMonthBlocks,
            recent28 = (27 downTo 0).map { offset -> today.minusDays(offset.toLong()) in daySet },
        )
    }

    /** 非空白 Unicode 码点数；零宽空格也排除。 */
    fun countChars(text: String): Int {
        if (text.isEmpty()) return 0
        var count = 0
        val iterator = text.codePoints().iterator()
        while (iterator.hasNext()) {
            val cp = iterator.nextInt()
            if (!Character.isWhitespace(cp) && !Character.isSpaceChar(cp) && cp != 0x200B) count += 1
        }
        return count
    }

    /** 今天写了就从今天算；今天没写但昨天写了就从昨天算；否则 0。 */
    fun currentStreak(days: Set<LocalDate>, today: LocalDate): Int {
        var cursor = when {
            today in days -> today
            today.minusDays(1) in days -> today.minusDays(1)
            else -> return 0
        }
        var streak = 0
        while (cursor in days) {
            streak += 1
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    /** 最长连续；未来日期已被过滤。 */
    fun longestStreak(sortedDates: List<LocalDate>): Int {
        if (sortedDates.isEmpty()) return 0
        var best = 1
        var run = 1
        for (index in 1 until sortedDates.size) {
            val gap = ChronoUnit.DAYS.between(sortedDates[index - 1], sortedDates[index])
            run = if (gap == 1L) run + 1 else 1
            if (run > best) best = run
        }
        return best
    }

    /** 按周起始旋转 7 个桶：[IntArray] 的索引是 `DayOfWeek.value`。 */
    private fun rotateWeekday(counts: IntArray, weekStart: String): List<Int> {
        val order = if (weekStart == AppSettings.WEEK_START_SUNDAY) {
            listOf(7, 1, 2, 3, 4, 5, 6)
        } else {
            listOf(1, 2, 3, 4, 5, 6, 7)
        }
        return order.map { counts[it] }
    }

    private fun emptyMonths(today: LocalDate): List<MonthBucket> =
        (11 downTo 0).map { offset ->
            val month = today.minusMonths(offset.toLong()).withDayOfMonth(1)
            MonthBucket(year = month.year, month = month.monthValue, days = 0, blocks = 0)
        }

    /**
     * 月度之最：对 1–12 月求"有记录天数"的跨年平均。
     *
     * 覆盖年份不足 2 年时标记 `insufficientSample`，值改为总天数，避免"只写过一年
     * 却出现平均值"的误导。分母固定为全部覆盖年份（没有记录的月份按 0 计入）。
     */
    private fun monthlyBest(dates: List<LocalDate>): MonthlyBest? {
        if (dates.isEmpty()) return null
        val years = dates.map { it.year }.distinct()
        val coveredYears = years.size
        val totals = IntArray(13)
        for (date in dates) totals[date.monthValue] += 1
        val values = (1..12).map { month ->
            if (coveredYears >= 2) totals[month].toDouble() / coveredYears else totals[month].toDouble()
        }
        var bestMonth = 1
        var worstMonth = 1
        for (month in 2..12) {
            if (values[month - 1] > values[bestMonth - 1]) bestMonth = month
            if (values[month - 1] < values[worstMonth - 1]) worstMonth = month
        }
        val totalDays = dates.distinct().size
        return MonthlyBest(
            bestMonth = bestMonth,
            bestValue = values[bestMonth - 1],
            worstMonth = worstMonth,
            worstValue = values[worstMonth - 1],
            yearsCovered = coveredYears,
            insufficientSample = coveredYears < 2,
            averageDaysPerMonth = if (coveredYears > 0) {
                totalDays.toDouble() / (coveredYears * 12)
            } else {
                0.0
            },
        )
    }
}
