package com.cov.justdiary.ui.footprint

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle as ComposeTextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import com.cov.justdiary.R
import com.cov.justdiary.ui.components.DiaryHorizontalDivider
import com.cov.justdiary.data.FootprintCardConfig
import com.cov.justdiary.data.FootprintCardId
import com.cov.justdiary.data.WritingStats
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.ui.theme.DynamicTypeMetrics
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
    val largeText = LocalDensity.current.fontScale >= FOOTPRINT_LARGE_TEXT_SCALE
    when (config.id) {
        FootprintCardId.Overview -> OverviewCard(config.height, stats, locale, largeText)
        FootprintCardId.Streak -> StreakCard(config.height, stats, progress, largeText)
        FootprintCardId.TimeOfDay -> TimeOfDayCard(config.height, config.width, stats, progress)
        FootprintCardId.Weekday -> WeekdayCard(
            config.height, config.width, stats, weekStart, locale, progress, largeText,
        )
        FootprintCardId.Monthly -> MonthlyCard(
            config.height, config.width, stats, locale, progress, largeText,
        )
        FootprintCardId.MonthlyBest -> MonthlyBestCard(config.height, stats, locale)
    }
}

/** C5：1.0× Overview 五列里数值放不下时，只把该数值逐步缩小；短数字保持 titleLarge 原样。 */
private val FOOTPRINT_STAT_FIT_MIN_FONT_SIZE = 12.sp
private val FOOTPRINT_STAT_FIT_STEP = 0.5.sp

/**
 * 给单个 Overview 数值选字号：先量 titleLarge；溢出才以 0.5sp 步进缩小，直到完整放下。
 * 字号变小但 lineHeight 保持原值，所以该列高度与标签位置不变；其它列仍是等宽 weight，
 * 不挤压/不重排。短数字（baseStyle 已 fit）原样返回 baseStyle，外观零变化。
 */
internal fun fitFootprintStatValueStyle(
    text: String,
    baseStyle: ComposeTextStyle,
    maxWidthPx: Int,
    measurer: TextMeasurer,
): ComposeTextStyle {
    if (maxWidthPx <= 0 || maxWidthPx == Constraints.Infinity) return baseStyle
    if (baseStyle.fontSize == TextUnit.Unspecified) return baseStyle
    fun fits(style: ComposeTextStyle): Boolean = !measurer.measure(
        text = text,
        style = style,
        overflow = TextOverflow.Clip,
        softWrap = false,
        maxLines = 1,
        constraints = Constraints(maxWidth = maxWidthPx),
    ).hasVisualOverflow
    if (fits(baseStyle)) return baseStyle
    val minSize = FOOTPRINT_STAT_FIT_MIN_FONT_SIZE.value
    var size = baseStyle.fontSize.value
    while (size - FOOTPRINT_STAT_FIT_STEP.value >= minSize) {
        size -= FOOTPRINT_STAT_FIT_STEP.value
        val candidate = baseStyle.copy(fontSize = size.sp)
        if (fits(candidate)) return candidate
    }
    return baseStyle.copy(fontSize = minSize.sp)
}

@Composable
private fun OverviewCard(
    heightUnits: Int,
    stats: WritingStats,
    locale: Locale,
    largeText: Boolean,
) {
    val primaryStats = listOf(
        stats.totalDays to stringResource(R.string.footprint_days),
        stats.totalBlocks to stringResource(R.string.footprint_blocks),
        stats.totalChars to stringResource(R.string.footprint_chars),
        stats.totalImages to stringResource(R.string.footprint_images),
        stats.totalLocations to stringResource(R.string.footprint_locations),
    )
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(if (largeText) 8.dp else 14.dp),
    ) {
        OverviewStatGroup(primaryStats, locale, largeText)
        if (heightUnits >= 4) {
            DiaryHorizontalDivider()
            OverviewStatGroup(
                stats = listOf(
                    stats.distinctPlaces to stringResource(R.string.footprint_stat_places),
                    stats.thisMonthDays to stringResource(R.string.footprint_this_month_days),
                    stats.thisMonthBlocks to stringResource(R.string.footprint_this_month_blocks),
                    (if (stats.totalDays > 0) stats.totalChars / stats.totalDays else 0) to
                        stringResource(R.string.footprint_avg_chars),
                ),
                locale = locale,
                largeText = largeText,
            )
        }
    }
}

@Composable
private fun OverviewStatGroup(
    stats: List<Pair<Int, String>>,
    locale: Locale,
    largeText: Boolean,
) {
    if (!largeText) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            stats.forEach { (value, label) -> StatCell(value, label, locale) }
        }
        return
    }
    // 2.0× 字号下五列等宽只剩 ~59dp：数值（如 86,420）会被裁掉。大字号改为两列，
    // 卡片高度同步由 footprintCardHeightFor 抬高；标签最多两行。
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        stats.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { (value, label) ->
                    StatCell(value, label, locale, maxLabelLines = 2)
                }
                if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RowScope.StatCell(
    value: Int,
    label: String,
    locale: Locale,
    maxLabelLines: Int = 1,
) {
    val valueText = formatNumber(value.toDouble(), locale)
    val baseStyle = MaterialTheme.typography.titleLarge
    val measurer = rememberTextMeasurer()
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            val fittedStyle = remember(valueText, baseStyle, constraints.maxWidth, measurer) {
                fitFootprintStatValueStyle(valueText, baseStyle, constraints.maxWidth, measurer)
            }
            Text(
                text = valueText,
                style = fittedStyle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = maxLabelLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StreakCard(
    heightUnits: Int,
    stats: WritingStats,
    progress: Float,
    largeText: Boolean,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        val currentLabel = stringResource(R.string.footprint_current_streak)
        val longestLabel = stringResource(R.string.footprint_longest_streak)
        if (largeText) {
            // 2 列并排时每列只有 ~58dp，Current streak / Longest streak 会被按词截断。
            // 大字号下改为上下排列，整行宽度给标签。
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StreakStat(stats.currentStreak, currentLabel, primary = true)
                StreakStat(stats.longestStreak, longestLabel, primary = false)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StreakStat(
                    stats.currentStreak,
                    currentLabel,
                    primary = true,
                    modifier = Modifier.weight(1f),
                )
                StreakStat(
                    stats.longestStreak,
                    longestLabel,
                    primary = false,
                    modifier = Modifier.weight(1f),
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
private fun StreakStat(
    value: Int,
    label: String,
    primary: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = formatNumber(value.toDouble(), Locale.getDefault()),
            style = if (primary) {
                // C5：Footprint 主连续记录数字用官方 emphasized 角色（36/44，medium）；
                // secondary 数字（headlineSmall）与标签不变。
                MaterialTheme.typography.displaySmallEmphasized
            } else {
                MaterialTheme.typography.headlineSmall
            },
            color = if (primary) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
    largeText: Boolean,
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
            showValues = heightUnits >= 4 && widthUnits >= 4 && !largeText,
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
    largeText: Boolean,
) {
    // 半宽只画最近 6 个月，标签不挤在一起；默认整宽仍是 12 个月。
    val months = if (heightUnits >= 4 && widthUnits >= 4) stats.byMonth else stats.byMonth.takeLast(6)
    // 12 根柱 + 12 个完整月份名在 2.0× 字号下会挤成 "1013" 这种连读甚至被截成 "O"/"Fe"；
    // 大字号下用半速的紧凑数字轴（10/11/12…）并隐藏逐柱数值（数值仍由合并语义摘要完整
    // 提供）。柱本身仍是 12 个月，正常字号保持原月份名。
    val chartLabels = if (largeText) {
        months.map { it.month.toString() }
    } else {
        months.map { monthLabel(it.month, locale) }
    }
    val chartLabelFontSize = if (largeText) {
        DynamicTypeMetrics.calendarSp(11.dp, LocalDensity.current.fontScale)
    } else {
        null
    }
    Column(modifier = Modifier.fillMaxSize()) {
        VerticalBars(
            values = months.map { it.days },
            labels = chartLabels,
            modifier = Modifier.weight(1f),
            progress = progress,
            showValues = heightUnits >= 4 && widthUnits >= 4 && !largeText,
            highlightIndex = months.lastIndex,
            labelFontSize = chartLabelFontSize,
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
    labelFontSize: TextUnit? = null,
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
                        style = if (labelFontSize != null) {
                            MaterialTheme.typography.labelSmall.copy(fontSize = labelFontSize)
                        } else {
                            MaterialTheme.typography.labelSmall
                        },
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
