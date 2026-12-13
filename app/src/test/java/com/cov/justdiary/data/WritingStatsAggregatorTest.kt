package com.cov.justdiary.data

import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ContentLocation
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.ContentPartStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

/** 足迹统计口径。 */
class WritingStatsAggregatorTest {

    private val today = LocalDate.of(2026, 3, 15)

    private fun utc(day: String, hour: Int, minute: Int = 0): Long =
        LocalDateTime.parse("${day}T%02d:%02d:00".format(hour, minute))
            .toInstant(ZoneOffset.UTC)
            .toEpochMilli()

    private fun location(place: String, region2: String = "深圳市"): ContentLocation = ContentLocation(
        country = "中国",
        displayPrecision = "city",
        recordedPrecision = "exact",
        recordedText = "$place · $region2 · 中国",
        region1 = "广东省",
        region2 = region2,
        placeName = place,
    )

    private fun row(
        day: String,
        hour: Int,
        minute: Int = 0,
        text: String = "",
        withImage: Boolean = false,
        locations: List<ContentLocation> = emptyList(),
    ): StatsBlockRow {
        val parts = buildList {
            if (text.isNotEmpty()) add(ContentPart(style = ContentPartStyle.body, text = text))
            locations.forEach { add(ContentPart(style = ContentPartStyle.location, location = it)) }
            if (withImage) add(ContentPart(style = ContentPartStyle.image, src = "images/a.jpg"))
        }
        return StatsBlockRow(day, utc(day, hour, minute), ContentFlatten.serializeContent(parts))
    }

    @Test
    fun `empty data still produces twelve zero months`() {
        val stats = WritingStatsAggregator.aggregate(emptyList(), today, ZoneOffset.UTC)
        assertEquals(0, stats.totalDays)
        assertEquals(12, stats.byMonth.size)
        assertTrue(stats.byMonth.all { it.days == 0 && it.blocks == 0 })
        assertNull(stats.monthlyBest)
        assertFalse(stats.recent28.any { it })
    }

    @Test
    fun `counts days blocks chars images and locations`() {
        val rows = listOf(
            row(
                "2026-03-14", 9, text = "你好 world", withImage = true,
                locations = listOf(location("深圳湾公园"), location("深圳湾公园")),
            ),
            row("2026-03-15", 10, text = "第二段"),
        )
        val stats = WritingStatsAggregator.aggregate(rows, today, ZoneOffset.UTC)
        assertEquals(2, stats.totalDays)
        assertEquals(2, stats.totalBlocks)
        assertEquals("你好world第二段".length, stats.totalChars)
        assertEquals(1, stats.totalImages)
        assertEquals(2, stats.totalLocations)
        assertEquals("重复地点只算一处", 1, stats.distinctPlaces)
        assertEquals(2, stats.thisMonthDays)
        assertEquals(2, stats.thisMonthBlocks)
    }

    @Test
    fun `char count ignores whitespace zero width and location text`() {
        assertEquals(3, WritingStatsAggregator.countChars("a b\n中\u200B"))
        val rows = listOf(
            row(
                "2026-03-15", 9, text = " 中 文 ",
                locations = listOf(location("很长的地点名")),
            ),
        )
        assertEquals(2, WritingStatsAggregator.aggregate(rows, today, ZoneOffset.UTC).totalChars)
    }

    @Test
    fun `current streak counts backward from today or yesterday`() {
        val days = setOf(
            today,
            today.minusDays(1),
            today.minusDays(2),
            today.minusDays(4),
        )
        assertEquals(3, WritingStatsAggregator.currentStreak(days, today))
        assertEquals(
            "今天没写、昨天写了：从昨天算",
            2,
            WritingStatsAggregator.currentStreak(days - today, today),
        )
        assertEquals(
            "最后记录早于昨天：0",
            0,
            WritingStatsAggregator.currentStreak(setOf(today.minusDays(3)), today),
        )
        assertEquals(0, WritingStatsAggregator.currentStreak(emptySet(), today))
    }

    @Test
    fun `longest streak scans sorted distinct days`() {
        assertEquals(3, WritingStatsAggregator.longestStreak(
            listOf(today.minusDays(10), today.minusDays(9), today.minusDays(8), today.minusDays(3)),
        ))
        assertEquals(1, WritingStatsAggregator.longestStreak(listOf(today.minusDays(10))))
        assertEquals(0, WritingStatsAggregator.longestStreak(emptyList()))
    }

    @Test
    fun `hour buckets use the configured zone`() {
        val rows = listOf(
            row("2026-03-15", 5, minute = 59),
            row("2026-03-15", 6, minute = 0),
            row("2026-03-15", 23, minute = 59),
        )
        val stats = WritingStatsAggregator.aggregate(rows, today, ZoneOffset.UTC)
        assertEquals(1, stats.byHour[5])
        assertEquals(1, stats.byHour[6])
        assertEquals(1, stats.byHour[23])
        assertEquals(5, stats.busiestHour)
    }

    @Test
    fun `weekday buckets are counted by day and rotated by week start`() {
        // 2026-03-15 是周日，2026-03-14 是周六。
        val rows = listOf(
            row("2026-03-14", 9),
            row("2026-03-14", 10),
            row("2026-03-15", 11),
        )
        val monday = WritingStatsAggregator.aggregate(
            rows, today, ZoneOffset.UTC, AppSettings.WEEK_START_MONDAY,
        )
        assertEquals("周一起始：周六=5、周日=6", listOf(0, 0, 0, 0, 0, 1, 1), monday.byWeekday)

        val sunday = WritingStatsAggregator.aggregate(
            rows, today, ZoneOffset.UTC, AppSettings.WEEK_START_SUNDAY,
        )
        assertEquals("周日起始：周日=0、周六=6", listOf(1, 0, 0, 0, 0, 0, 1), sunday.byWeekday)
    }

    @Test
    fun `monthly buckets cover the last twelve months including empty ones`() {
        val rows = listOf(
            row("2025-04-01", 9),
            row("2026-03-01", 9),
            row("2026-03-15", 9),
        )
        val stats = WritingStatsAggregator.aggregate(rows, today, ZoneOffset.UTC)
        assertEquals(12, stats.byMonth.size)
        assertEquals(2025, stats.byMonth.first().year)
        assertEquals(4, stats.byMonth.first().month)
        assertEquals(1, stats.byMonth.first().days)
        assertEquals(0, stats.byMonth[1].days)
        assertEquals(2026, stats.byMonth.last().year)
        assertEquals(3, stats.byMonth.last().month)
        assertEquals(2, stats.byMonth.last().days)
    }

    @Test
    fun `monthly best uses cross-year average when two years are covered`() {
        val rows = listOf(
            row("2025-01-01", 9), row("2025-01-02", 9), row("2025-01-03", 9),
            row("2026-01-01", 9),
            row("2025-12-01", 9),
        )
        val stats = WritingStatsAggregator.aggregate(rows, today, ZoneOffset.UTC)
        val best = stats.monthlyBest!!
        assertEquals(2, best.yearsCovered)
        assertFalse(best.insufficientSample)
        assertEquals("一月平均 2 天最高", 1, best.bestMonth)
        assertEquals(2.0, best.bestValue, 1e-9)
        // 没有记录的月份按 0 计入；并列最低时取最早的月份（二月）。
        assertEquals("最早的最低月份（没有记录的月份按 0 计）", 2, best.worstMonth)
        assertEquals(0.0, best.worstValue, 1e-9)
        assertEquals("5 天 / 2 年 / 12 月", 5.0 / 24.0, best.averageDaysPerMonth, 1e-9)
    }

    @Test
    fun `monthly best marks insufficient sample under two years`() {
        val rows = listOf(row("2026-01-01", 9), row("2026-01-02", 9))
        val best = WritingStatsAggregator.aggregate(rows, today, ZoneOffset.UTC).monthlyBest!!
        assertTrue(best.insufficientSample)
        assertEquals(1, best.yearsCovered)
        assertEquals("样本不足时给总天数", 2.0, best.bestValue, 1e-9)
    }

    @Test
    fun `recent 28 days highlights the last entry`() {
        val rows = listOf(row("2026-03-15", 9), row("2026-03-01", 9))
        val stats = WritingStatsAggregator.aggregate(rows, today, ZoneOffset.UTC)
        assertEquals(28, stats.recent28.size)
        assertTrue("最后一个是今天", stats.recent28.last())
        assertTrue("3 月 1 日也在窗口里", stats.recent28[27 - 14])
        assertFalse(stats.recent28[0])
    }

    @Test
    fun `future rows count in totals but not in streaks`() {
        val rows = listOf(row("2026-03-15", 9), row("2026-03-16", 9))
        val stats = WritingStatsAggregator.aggregate(rows, today, ZoneOffset.UTC)
        assertEquals(2, stats.totalDays)
        assertEquals(1, stats.currentStreak)
        assertEquals(1, stats.longestStreak)
    }
}
