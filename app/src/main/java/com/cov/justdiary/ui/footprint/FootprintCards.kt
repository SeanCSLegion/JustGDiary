package com.cov.justdiary.ui.footprint

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.data.FootprintCardConfig
import com.cov.justdiary.data.FootprintCardId
import com.cov.justdiary.data.WritingStats
import com.cov.justdiary.model.AppSettings
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun footprintCardTitle(id: FootprintCardId): String = stringResource(
    when (id) {
        FootprintCardId.Overview -> R.string.footprint_card_overview
        FootprintCardId.Streak -> R.string.footprint_card_streak
        FootprintCardId.TimeOfDay -> R.string.footprint_card_time_of_day
        FootprintCardId.Weekday -> R.string.footprint_card_weekday
        FootprintCardId.Monthly -> R.string.footprint_card_monthly
        FootprintCardId.MonthlyBest -> R.string.footprint_card_monthly_best
    },
)

@Composable
internal fun footprintCardSummary(
    config: FootprintCardConfig,
    stats: WritingStats,
    locale: Locale,
    weekStart: String,
): String = when (config.id) {
    FootprintCardId.Overview -> stringResource(
        R.string.footprint_a11y_overview,
        stats.totalDays, stats.totalBlocks, stats.totalChars, stats.totalImages, stats.totalLocations,
    )

    FootprintCardId.Streak -> stringResource(
        R.string.footprint_a11y_streak,
        stats.currentStreak, stats.longestStreak,
    )

    FootprintCardId.TimeOfDay -> {
        if (stats.byHour.none { it > 0 }) {
            stringResource(R.string.footprint_empty_chart)
        } else {
            val index = stats.busiestHour
            val size = if (config.width >= 4 && config.height >= 4) 1 else 3
            val start = (index.coerceAtLeast(0) / size) * size
            val count = stats.byHour.drop(start).take(size).sum()
            stringResource(R.string.footprint_a11y_time, hourRange(start, size), count)
        }
    }

    FootprintCardId.Weekday -> {
        val max = stats.byWeekday.maxOrNull() ?: 0
        if (max <= 0) {
            stringResource(R.string.footprint_empty_chart)
        } else {
            val index = stats.byWeekday.indexOf(max).coerceAtLeast(0)
            stringResource(
                R.string.footprint_a11y_weekday,
                weekdayLabels(weekStart, locale).getOrElse(index) { "" },
                max,
            )
        }
    }

    FootprintCardId.Monthly -> {
        val thisMonth = stats.byMonth.lastOrNull()
        stringResource(
            R.string.footprint_a11y_monthly,
            thisMonth?.days ?: 0,
            stats.byMonth.takeLast(6).maxOfOrNull { it.days } ?: 0,
        )
    }

    FootprintCardId.MonthlyBest -> {
        val best = stats.monthlyBest
        if (best == null) {
            stringResource(R.string.footprint_empty_chart)
        } else {
            stringResource(
                R.string.footprint_a11y_monthly_best,
                monthLabel(best.bestMonth, locale),
                formatNumber(best.bestValue, locale),
            )
        }
    }
}

@Composable
internal fun FootprintCardBody(
    config: FootprintCardConfig,
    stats: WritingStats,
    weekStart: String,
    locale: Locale,
    progress: Float,
) {
    when (config.id) {
        FootprintCardId.Overview -> OverviewCard(config.height, stats, locale)
        FootprintCardId.Streak -> StreakCard(config.height, stats, progress)
        FootprintCardId.TimeOfDay -> TimeOfDayCard(config.height, config.width, stats, progress)
        FootprintCardId.Weekday -> WeekdayCard(config.height, config.width, stats, weekStart, locale, progress)
        FootprintCardId.Monthly -> MonthlyCard(config.height, config.width, stats, locale, progress)
        FootprintCardId.MonthlyBest -> MonthlyBestCard(config.height, stats, locale)
    }
}

@Composable
private fun OverviewCard(heightUnits: Int, stats: WritingStats, locale: Locale) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            StatCell(stats.totalDays, stringResource(R.string.footprint_days), locale)
            StatCell(stats.totalBlocks, stringResource(R.string.footprint_blocks), locale)
            StatCell(stats.totalChars, stringResource(R.string.footprint_chars), locale)
            StatCell(stats.totalImages, stringResource(R.string.footprint_images), locale)
            StatCell(stats.totalLocations, stringResource(R.string.footprint_locations), locale)
        }
        if (heightUnits >= 4) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatCell(stats.distinctPlaces, stringResource(R.string.footprint_stat_places), locale)
                StatCell(stats.thisMonthDays, stringResource(R.string.footprint_this_month_days), locale)
                StatCell(stats.thisMonthBlocks, stringResource(R.string.footprint_this_month_blocks), locale)
                StatCell(
                    if (stats.totalDays > 0) stats.totalChars / stats.totalDays else 0,
                    stringResource(R.string.footprint_avg_chars),
                    locale,
                )
            }
        }
    }
}

@Composable
private fun RowScope.StatCell(value: Int, label: String, locale: Locale) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
        Text(
            text = formatNumber(value.toDouble(), locale),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StreakCard(heightUnits: Int, stats: WritingStats, progress: Float) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatNumber(stats.currentStreak.toDouble(), Locale.getDefault()),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(R.string.footprint_current_streak),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatNumber(stats.longestStreak.toDouble(), Locale.getDefault()),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(R.string.footprint_longest_streak),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (heightUnits >= 4) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.footprint_recent_28),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                stats.recent28.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        week.forEach { active ->
                            val alpha = if (active) 1f else 0.16f
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(18.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha * progress)),
                            )
                        }
                        repeat(7 - week.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeOfDayCard(heightUnits: Int, widthUnits: Int, stats: WritingStats, progress: Float) {
    if (widthUnits >= 4 && heightUnits >= 4) {
        Column(modifier = Modifier.fillMaxSize()) {
            VerticalBars(
                values = stats.byHour,
                labels = List(24) { "" },
                modifier = Modifier.weight(1f),
                progress = progress,
                showValues = false,
            )
            HourAxis()
        }
    } else if (heightUnits >= 4) {
        val buckets = stats.byHour.chunked(3).map { it.sum() }
        Column(modifier = Modifier.fillMaxSize()) {
            VerticalBars(
                values = buckets,
                labels = List(8) { "" },
                modifier = Modifier.weight(1f),
                progress = progress,
                showValues = false,
            )
            HourAxis()
        }
    } else {
        val buckets = stats.byHour.chunked(6).map { it.sum() }
        val max = buckets.maxOrNull()?.coerceAtLeast(1) ?: 1
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            buckets.forEachIndexed { index, value ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = hourRange(index * 6, 6),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(58.dp),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((value.toFloat() / max) * progress)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekdayCard(
    heightUnits: Int,
    widthUnits: Int,
    stats: WritingStats,
    weekStart: String,
    locale: Locale,
    progress: Float,
) {
    val labels = weekdayLabels(weekStart, locale)
    val max = stats.byWeekday.maxOrNull() ?: 0
    Column(modifier = Modifier.fillMaxSize()) {
        VerticalBars(
            values = stats.byWeekday,
            labels = if (heightUnits >= 3) labels else List(7) { "" },
            modifier = Modifier.weight(1f),
            progress = progress,
            // 半宽卡（2 列）在放大字号下 7 组「数值 + 星期」会互相挤压；
            // 只留图形与标签，数值仍由合并语义摘要提供。
            showValues = heightUnits >= 4 && widthUnits >= 4,
            highlightMax = true,
        )
        if (heightUnits >= 4) {
            val index = stats.byWeekday.indexOf(max).coerceAtLeast(0)
            Text(
                text = if (max <= 0) {
                    stringResource(R.string.footprint_empty_chart)
                } else {
                    stringResource(R.string.footprint_weekday_most, labels.getOrElse(index) { "" }, max)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun MonthlyCard(
    heightUnits: Int,
    widthUnits: Int,
    stats: WritingStats,
    locale: Locale,
    progress: Float,
) {
    // 半宽只画最近 6 个月，标签不挤在一起；默认整宽仍是 12 个月。
    val months = if (heightUnits >= 4 && widthUnits >= 4) stats.byMonth else stats.byMonth.takeLast(6)
    Column(modifier = Modifier.fillMaxSize()) {
        VerticalBars(
            values = months.map { it.days },
            labels = months.map { monthLabel(it.month, locale) },
            modifier = Modifier.weight(1f),
            progress = progress,
            showValues = heightUnits >= 4 && widthUnits >= 4,
            highlightIndex = months.lastIndex,
        )
        if (heightUnits >= 4) {
            Text(
                text = stringResource(R.string.footprint_this_month_days_value, months.lastOrNull()?.days ?: 0),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun MonthlyBestCard(heightUnits: Int, stats: WritingStats, locale: Locale) {
    val best = stats.monthlyBest
    if (best == null) {
        Text(
            text = stringResource(R.string.footprint_empty_chart),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BestRow(
            label = stringResource(R.string.footprint_month_best),
            month = best.bestMonth,
            value = best.bestValue,
            locale = locale,
            total = best.insufficientSample,
        )
        BestRow(
            label = stringResource(R.string.footprint_month_worst),
            month = best.worstMonth,
            value = best.worstValue,
            locale = locale,
            total = best.insufficientSample,
        )
        if (heightUnits >= 4) {
            Text(
                text = if (best.insufficientSample) {
                    stringResource(R.string.footprint_sample_insufficient)
                } else {
                    stringResource(R.string.footprint_sample_years, best.yearsCovered)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    R.string.footprint_avg_month_days,
                    formatNumber(best.averageDaysPerMonth, locale),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BestRow(label: String, month: Int, value: Double, locale: Locale, total: Boolean) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(
                if (total) R.string.footprint_month_total_format else R.string.footprint_month_avg_format,
                monthLabel(month, locale),
                formatNumber(value, locale),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * 24 小时轴的 5 个刻度（0/6/12/18/24）。
 *
 * 不把刻度塞进每根柱子的下方：2×4 / 4×4 在 2.0× 字号下会把 "12" 截成 "1"。
 */
@Composable
private fun HourAxis() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        listOf("0", "6", "12", "18", "24").forEach { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun VerticalBars(
    values: List<Int>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    progress: Float,
    showValues: Boolean,
    highlightMax: Boolean = false,
    highlightIndex: Int? = null,
) {
    val max = values.maxOrNull() ?: 0
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            values.forEachIndexed { index, value ->
                val highlighted = highlightIndex == index || (highlightMax && max > 0 && value == max)
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    if (showValues) {
                        Text(
                            text = if (value > 0) value.toString() else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        val fraction = if (max > 0) value.toFloat() / max else 0f
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.62f)
                                .fillMaxHeight(fraction * progress)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(
                                    if (highlighted) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                    },
                                ),
                        )
                    }
                }
            }
        }
        if (labels.any { it.isNotEmpty() }) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                labels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

internal fun hourRange(start: Int, size: Int): String =
    String.format(Locale.US, "%02d–%02d", start, (start + size) % 24)

internal fun weekdayLabels(weekStart: String, locale: Locale): List<String> {
    val mondayFirst = listOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
        DayOfWeek.SATURDAY,
        DayOfWeek.SUNDAY,
    )
    val order = if (weekStart == AppSettings.WEEK_START_SUNDAY) {
        listOf(mondayFirst.last()) + mondayFirst.dropLast(1)
    } else {
        mondayFirst
    }
    return order.map { it.getDisplayName(TextStyle.NARROW, locale) }
}

internal fun monthLabel(month: Int, locale: Locale): String =
    Month.of(month.coerceIn(1, 12)).getDisplayName(TextStyle.SHORT, locale)

internal fun formatNumber(value: Double, locale: Locale): String {
    val format = NumberFormat.getNumberInstance(locale)
    format.maximumFractionDigits = if (value == value.toLong().toDouble()) 0 else 1
    format.minimumFractionDigits = 0
    return format.format(value)
}
