package com.cov.justdiary.data

import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ContentLocation
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.ContentPartStyle
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * 10k 片段的聚合预算回归（基准机 Default 线程）。
 *
 * 计划预算 150ms；CI 机器差异较大，这里只守住"不会退化成秒级/二次方"的上限，
 * 并把实测值打印到测试输出里供发布前复核。
 */
class WritingStatsPerformanceTest {

    @Test
    fun `ten thousand blocks aggregate well under the regression ceiling`() {
        val rows = (0 until 10_000).map { index ->
            val day = LocalDate.of(2020, 1, 1).plusDays((index / 5).toLong())
            val parts = listOf(
                ContentPart(
                    style = ContentPartStyle.body,
                    text = "今天走了很久，脚有点酸，但心情是好的。第 $index 段。",
                ),
                ContentPart(
                    style = ContentPartStyle.location,
                    location = ContentLocation(
                        country = "中国",
                        displayPrecision = "city",
                        recordedPrecision = "exact",
                        recordedText = "深圳湾公园 · 深圳市 · 中国",
                        region1 = "广东省",
                        region2 = "深圳市",
                    ),
                ),
                ContentPart(style = ContentPartStyle.image, src = "images/a.jpg"),
            )
            StatsBlockRow(
                dayKey = day.toString(),
                startTimeUtc = day.atTime(9, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
                contentJson = ContentFlatten.serializeContent(parts),
            )
        }

        val started = System.nanoTime()
        val stats = WritingStatsAggregator.aggregate(rows, LocalDate.of(2026, 3, 15), ZoneOffset.UTC)
        val elapsedMs = (System.nanoTime() - started) / 1_000_000
        println("WritingStatsAggregator 10k blocks: ${elapsedMs}ms")
        assertTrue("10k 聚合不应超过 2s（实测 ${elapsedMs}ms）", elapsedMs < 2_000)
        assertTrue(stats.totalChars > 100_000)
        assertTrue(stats.totalBlocks == 10_000)
    }
}
