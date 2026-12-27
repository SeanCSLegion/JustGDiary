package com.cov.justdiary.ui.footprint

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle as ComposeTextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cov.justdiary.R
import com.cov.justdiary.data.WritingStats
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.ui.components.AppIcons
import com.cov.justdiary.ui.components.DiaryCardShell
import com.cov.justdiary.ui.theme.JustDiaryExpressiveType
import com.cov.justdiary.ui.theme.DynamicTypeMetrics
import com.cov.justdiary.ui.theme.LocalJustDiaryExpressiveColors
import java.text.NumberFormat
import java.util.Locale

/** 大字号的单列适配阈值（设计 §3.1 / §9）。 */
internal const val FOOTPRINT_LARGE_TEXT_SCALE = 1.5f

/**
 * 固定 bento 的六张卡：顺序、列宽（4 列网格）与基准高度由设计固定。
 * 用户不能排序、缩放、隐藏或恢复默认；基准高度只在内容需要时增长。
 */
internal enum class FootprintCard(
    val span: Int,
    val baseHeight: Dp,
) {
    Overview(span = 4, baseHeight = 260.dp),
    Streak(span = 2, baseHeight = 252.dp),
    MonthlyBest(span = 2, baseHeight = 252.dp),
    TimeOfDay(span = 2, baseHeight = 286.dp),
    Weekday(span = 2, baseHeight = 286.dp),
    Monthly(span = 4, baseHeight = 280.dp),
}

@Composable
internal fun footprintCardTitle(card: FootprintCard): String = stringResource(
    when (card) {
        FootprintCard.Overview -> R.string.footprint_card_overview
        FootprintCard.Streak -> R.string.footprint_card_streak
        FootprintCard.TimeOfDay -> R.string.footprint_card_time_of_day
        FootprintCard.Weekday -> R.string.footprint_card_weekday
        FootprintCard.Monthly -> R.string.footprint_card_monthly
        FootprintCard.MonthlyBest -> R.string.footprint_card_monthly_best
    },
)

private fun footprintCardIcon(card: FootprintCard): ImageVector = when (card) {
    FootprintCard.Overview -> AppIcons.Insights
    FootprintCard.Streak -> AppIcons.LocalFireDepartment
    FootprintCard.MonthlyBest -> AppIcons.EmojiEvents
    FootprintCard.TimeOfDay -> AppIcons.Schedule
    FootprintCard.Weekday -> AppIcons.CalendarViewWeek
    FootprintCard.Monthly -> AppIcons.CalendarMonth
}

/**
 * 每张卡一个合并摘要，覆盖新设计里可见的数值与结论；图标、装饰圆、图柱和坐标不单独朗读。
 */
@Composable
internal fun footprintCardSummary(
    card: FootprintCard,
    stats: WritingStats,
    locale: Locale,
    weekStart: String,
): String = when (card) {
    FootprintCard.Overview -> {
        val avgChars = if (stats.totalDays > 0) stats.totalChars / stats.totalDays else 0
        stringResource(
            R.string.footprint_a11y_overview,
            stats.totalDays, stats.totalBlocks, stats.totalChars, stats.totalImages, stats.totalLocations,
        ) + stringResource(
            R.string.footprint_a11y_overview_extra,
            stats.distinctPlaces, stats.thisMonthBlocks, avgChars,
        )
    }

    FootprintCard.Streak -> stringResource(
        R.string.footprint_a11y_streak,
        stats.currentStreak, stats.longestStreak,
    ) + stringResource(
        R.string.footprint_a11y_streak_recent,
        stats.recent28.count { it },
    )

    FootprintCard.TimeOfDay -> {
        val buckets = timeOfDayBuckets(stats)
        if (buckets.none { it > 0 }) {
            stringResource(R.string.footprint_empty_chart)
        } else {
            val index = buckets.indexOf(buckets.max()).coerceAtLeast(0)
            stringResource(R.string.footprint_a11y_time, hourRange(index * 3, 3), buckets[index])
        }
    }

    FootprintCard.Weekday -> {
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

    FootprintCard.Monthly -> {
        val thisMonth = stats.byMonth.lastOrNull()?.days ?: 0
        val recentMax = stats.byMonth.takeLast(6).maxOfOrNull { it.days } ?: 0
        val base = stringResource(R.string.footprint_a11y_monthly, thisMonth, recentMax)
        if (stats.byMonth.none { it.days > 0 }) {
            base
        } else {
            val items = stats.byMonth.map {
                stringResource(
                    R.string.footprint_a11y_monthly_item,
                    monthLabel(it.month, locale),
                    it.days,
                )
            }.joinToString(", ")
            "$base $items"
        }
    }

    FootprintCard.MonthlyBest -> {
        val best = stats.monthlyBest
        if (best == null) {
            stringResource(R.string.footprint_empty_chart)
        } else {
            val coverage = if (best.insufficientSample) {
                stringResource(R.string.footprint_sample_insufficient)
            } else {
                stringResource(R.string.footprint_sample_years, best.yearsCovered)
            }
            stringResource(
                R.string.footprint_a11y_monthly_best,
                monthLabel(best.bestMonth, locale),
                formatNumber(best.bestValue, locale),
            ) + stringResource(
                R.string.footprint_a11y_monthly_best_detail,
                monthLabel(best.worstMonth, locale),
                formatNumber(best.worstValue, locale),
                coverage,
                formatNumber(best.averageDaysPerMonth, locale),
            )
        }
    }
}

/** 固定 8 个 3 小时桶；与旧 24 小时视图使用同一份 `byHour`。 */
internal fun timeOfDayBuckets(stats: WritingStats): List<Int> =
    List(8) { index -> stats.byHour.drop(index * 3).take(3).sum() }

/**
 * 固定卡片外壳：28dp 圆角、16dp 内边距、无点击/无动作，整卡合并为一个摘要。
 */
@Composable
internal fun FootprintCardSurface(
    card: FootprintCard,
    stats: WritingStats,
    weekStart: String,
    locale: Locale,
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val expressive = LocalJustDiaryExpressiveColors.current
    val scheme = MaterialTheme.colorScheme
    val summary = footprintCardSummary(card, stats, locale, weekStart)
    val quiet = card == FootprintCard.TimeOfDay ||
        card == FootprintCard.Weekday ||
        card == FootprintCard.Monthly
    val containerColor = when (card) {
        FootprintCard.Overview -> expressive.focusContainer
        FootprintCard.Streak -> scheme.tertiaryContainer
        FootprintCard.MonthlyBest -> scheme.secondaryContainer
        else -> expressive.quietCard
    }
    val contentColor = when (card) {
        FootprintCard.Overview -> expressive.onFocusContainer
        FootprintCard.Streak -> scheme.onTertiaryContainer
        FootprintCard.MonthlyBest -> scheme.onSecondaryContainer
        else -> scheme.onSurface
    }
    val domainContainer = when (card) {
        FootprintCard.TimeOfDay -> scheme.tertiaryContainer
        FootprintCard.Weekday -> scheme.secondaryContainer
        FootprintCard.Monthly -> scheme.primaryContainer
        else -> null
    }
    val largeText = LocalDensity.current.fontScale >= FOOTPRINT_LARGE_TEXT_SCALE
    DiaryCardShell(
        modifier = modifier
            .heightIn(min = card.baseHeight)
            .clearAndSetSemantics { contentDescription = summary },
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
        contentColor = contentColor,
        showBorder = quiet,
        contentPadding = PaddingValues(0.dp),
        shadowElevation = if (quiet) 1.dp else 0.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (!quiet) {
                CardDecorations(color = contentColor)
            }
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                FootprintCardHeader(
                    card = card,
                    foreground = contentColor,
                    quietDomainContainer = domainContainer,
                    trailing = if (card == FootprintCard.Monthly) {
                        {
                            FootprintMonthPill(
                                text = stringResource(
                                    R.string.footprint_this_month_days_value,
                                    stats.thisMonthDays,
                                ),
                            )
                        }
                    } else {
                        null
                    },
                    largeText = largeText,
                )
                Spacer(modifier = Modifier.height(12.dp))
                when (card) {
                    FootprintCard.Overview -> OverviewCardBody(stats, locale, contentColor, largeText)
                    FootprintCard.Streak -> StreakCardBody(stats, locale, contentColor, largeText)
                    FootprintCard.MonthlyBest -> MonthlyBestCardBody(stats, locale, contentColor)
                    FootprintCard.TimeOfDay -> TimeOfDayCardBody(
                        stats = stats,
                        quietCard = expressive.quietCard,
                        dark = expressive.dark,
                        contentColor = contentColor,
                        progress = progress,
                        largeText = largeText,
                    )

                    FootprintCard.Weekday -> WeekdayCardBody(
                        stats = stats,
                        weekStart = weekStart,
                        locale = locale,
                        quietCard = expressive.quietCard,
                        dark = expressive.dark,
                        contentColor = contentColor,
                        progress = progress,
                        largeText = largeText,
                    )

                    FootprintCard.Monthly -> MonthlyCardBody(
                        stats = stats,
                        locale = locale,
                        quietCard = expressive.quietCard,
                        dark = expressive.dark,
                        contentColor = contentColor,
                        progress = progress,
                        largeText = largeText,
                    )
                }
            }
        }
    }
}

/** 焦点/彩色卡上的两枚低透明度装饰圆，限制在卡片圆角内，不承载信息。 */
@Composable
private fun BoxScope.CardDecorations(color: Color) {
    Box(
        modifier = Modifier
            .size(150.dp)
            .align(Alignment.TopEnd)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.10f)),
    )
    Box(
        modifier = Modifier
            .size(190.dp)
            .align(Alignment.BottomStart)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.08f)),
    )
}

@Composable
private fun FootprintCardHeader(
    card: FootprintCard,
    foreground: Color,
    quietDomainContainer: Color?,
    trailing: (@Composable () -> Unit)?,
    largeText: Boolean,
) {
    val iconContainer = quietDomainContainer ?: foreground.copy(alpha = 0.14f)
    val iconTint = when (card) {
        FootprintCard.TimeOfDay -> MaterialTheme.colorScheme.onTertiaryContainer
        FootprintCard.Weekday -> MaterialTheme.colorScheme.onSecondaryContainer
        FootprintCard.Monthly -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> foreground
    }
    @Composable
    fun titleRow() {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(iconContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = footprintCardIcon(card),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = iconTint,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = footprintCardTitle(card),
                style = JustDiaryExpressiveType.optionTitle(),
                color = foreground,
                modifier = Modifier.weight(1f),
            )
        }
    }
    if (trailing == null) {
        titleRow()
    } else if (largeText) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            titleRow()
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { trailing() }
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.weight(1f)) { titleRow() }
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
private fun FootprintMonthPill(text: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

// ---------------------------------------------------------------------- Totals

private val FOOTPRINT_STAT_FIT_MIN_FONT_SIZE = 12.sp
private val FOOTPRINT_STAT_FIT_STEP = 0.5.sp

/**
 * 给 Overview 数值选字号：先量 titleLarge；溢出才以 0.5sp 步进缩小，直到完整放下。
 * 字号变小但 lineHeight 保持原值，所以该列高度与标签位置不变。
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
private fun OverviewCardBody(
    stats: WritingStats,
    locale: Locale,
    foreground: Color,
    largeText: Boolean,
) {
    val avgChars = if (stats.totalDays > 0) stats.totalChars / stats.totalDays else 0
    val primaryStats = listOf(
        stats.totalBlocks to stringResource(R.string.footprint_blocks),
        stats.totalChars to stringResource(R.string.footprint_chars),
        stats.totalImages to stringResource(R.string.footprint_images),
        stats.totalLocations to stringResource(R.string.footprint_locations),
    )
    val secondaryStats = listOf(
        stats.distinctPlaces to stringResource(R.string.footprint_stat_places),
        stats.thisMonthBlocks to stringResource(R.string.footprint_this_month_blocks),
        avgChars to stringResource(R.string.footprint_avg_chars),
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (largeText) 12.dp else 14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = formatNumber(stats.totalDays.toDouble(), locale),
                style = JustDiaryExpressiveType.metricDisplay(),
                color = foreground,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                text = stringResource(R.string.footprint_days),
                style = JustDiaryExpressiveType.listSupporting(),
                color = foreground,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        FootprintStatGroup(
            stats = primaryStats,
            locale = locale,
            foreground = foreground,
            largeText = largeText,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(foreground.copy(alpha = 0.16f)),
        )
        FootprintStatGroup(
            stats = secondaryStats,
            locale = locale,
            foreground = foreground,
            largeText = largeText,
        )
    }
}

@Composable
private fun FootprintStatGroup(
    stats: List<Pair<Int, String>>,
    locale: Locale,
    foreground: Color,
    largeText: Boolean,
) {
    if (!largeText) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            stats.forEach { (value, label) ->
                FootprintStatCell(value, label, locale, foreground, maxLabelLines = 2)
            }
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        stats.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { (value, label) ->
                    FootprintStatCell(value, label, locale, foreground, maxLabelLines = 2)
                }
                if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RowScope.FootprintStatCell(
    value: Int,
    label: String,
    locale: Locale,
    foreground: Color,
    maxLabelLines: Int,
) {
    val valueText = formatNumber(value.toDouble(), locale)
    val baseStyle = MaterialTheme.typography.titleLarge
    val measurer = rememberTextMeasurer()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.weight(1f),
    ) {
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
                color = foreground,
                maxLines = 1,
                softWrap = false,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = foreground,
            maxLines = maxLabelLines,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

// ---------------------------------------------------------------------- Streak

@Composable
private fun StreakCardBody(
    stats: WritingStats,
    locale: Locale,
    foreground: Color,
    largeText: Boolean,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatNumber(stats.currentStreak.toDouble(), locale),
                    style = JustDiaryExpressiveType.metricFocus(),
                    color = foreground,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = stringResource(R.string.footprint_current_streak),
                    style = MaterialTheme.typography.labelSmall,
                    color = foreground,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatNumber(stats.longestStreak.toDouble(), locale),
                    style = MaterialTheme.typography.headlineSmall,
                    color = foreground,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = stringResource(R.string.footprint_longest_streak),
                    style = MaterialTheme.typography.labelSmall,
                    color = foreground,
                )
            }
        }
        Spacer(modifier = Modifier.height(if (largeText) 14.dp else 10.dp))
        Text(
            text = stringResource(R.string.footprint_recent_28),
            style = MaterialTheme.typography.labelSmall,
            color = foreground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Recent28Grid(stats.recent28, foreground)
    }
}

@Composable
private fun Recent28Grid(
    recent28: List<Boolean>,
    foreground: Color,
) {
    val values = List(28) { recent28.getOrElse(it) { false } }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        values.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                week.forEach { active ->
                    val cell = Modifier.weight(1f).aspectRatio(1f)
                    if (active) {
                        Box(
                            modifier = cell
                                .clip(RoundedCornerShape(4.dp))
                                .background(foreground),
                        )
                    } else {
                        Box(
                            modifier = cell
                                .border(1.dp, foreground, RoundedCornerShape(4.dp)),
                        )
                    }
                }
                repeat(7 - week.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

// ---------------------------------------------------------------------- Best months

@Composable
private fun MonthlyBestCardBody(
    stats: WritingStats,
    locale: Locale,
    foreground: Color,
) {
    val best = stats.monthlyBest
    if (best == null) {
        FootprintEmptyChart(foreground, height = 132.dp)
        return
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BestMonthTile(
            label = stringResource(R.string.footprint_month_best),
            month = best.bestMonth,
            value = best.bestValue,
            locale = locale,
            total = best.insufficientSample,
            foreground = foreground,
        )
        BestMonthTile(
            label = stringResource(R.string.footprint_month_worst),
            month = best.worstMonth,
            value = best.worstValue,
            locale = locale,
            total = best.insufficientSample,
            foreground = foreground,
        )
        Text(
            text = if (best.insufficientSample) {
                stringResource(R.string.footprint_sample_insufficient)
            } else {
                stringResource(R.string.footprint_sample_years, best.yearsCovered)
            },
            style = MaterialTheme.typography.labelSmall,
            color = foreground,
        )
        Text(
            text = stringResource(
                R.string.footprint_avg_month_days,
                formatNumber(best.averageDaysPerMonth, locale),
            ),
            style = MaterialTheme.typography.labelSmall,
            color = foreground,
        )
    }
}

@Composable
private fun BestMonthTile(
    label: String,
    month: Int,
    value: Double,
    locale: Locale,
    total: Boolean,
    foreground: Color,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(foreground.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = foreground,
            )
            Text(
                text = stringResource(
                    if (total) R.string.footprint_month_total_format else R.string.footprint_month_avg_format,
                    monthLabel(month, locale),
                    formatNumber(value, locale),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = foreground,
            )
        }
    }
}

// ---------------------------------------------------------------------- Time of day

@Composable
private fun TimeOfDayCardBody(
    stats: WritingStats,
    quietCard: Color,
    dark: Boolean,
    contentColor: Color,
    progress: Float,
    largeText: Boolean,
) {
    val buckets = timeOfDayBuckets(stats)
    if (buckets.none { it > 0 }) {
        FootprintEmptyChart(contentColor, height = 166.dp)
        return
    }
    val scheme = MaterialTheme.colorScheme
    val max = buckets.max()
    val peak = buckets.indexOf(max)
    val chartHeight = if (largeText) 148.dp else 120.dp
    Column(modifier = Modifier.fillMaxWidth()) {
        FootprintBars(
            values = buckets,
            labels = List(8) { "" },
            modifier = Modifier.fillMaxWidth().height(chartHeight),
            progress = progress,
            highlighted = peak,
            peakColor = scheme.tertiary,
            otherColor = lerp(quietCard, scheme.tertiary, if (dark) 0.5f else 0.7f),
            trackColor = scheme.surfaceContainerHigh,
        )
        HourAxis()
        Spacer(modifier = Modifier.height(10.dp))
        PeakNote(
            text = stringResource(R.string.footprint_time_most, hourRange(peak * 3, 3)),
            contentColor = contentColor,
        )
    }
}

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
private fun PeakNote(
    text: String,
    contentColor: Color,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

// ---------------------------------------------------------------------- Weekday

@Composable
private fun WeekdayCardBody(
    stats: WritingStats,
    weekStart: String,
    locale: Locale,
    quietCard: Color,
    dark: Boolean,
    contentColor: Color,
    progress: Float,
    largeText: Boolean,
) {
    val labels = weekdayLabels(weekStart, locale)
    val values = stats.byWeekday
    val max = values.maxOrNull() ?: 0
    if (max <= 0) {
        FootprintEmptyChart(contentColor, height = 166.dp)
        return
    }
    val scheme = MaterialTheme.colorScheme
    val peak = values.indexOf(max).coerceAtLeast(0)
    val chartHeight = if (largeText) 168.dp else 140.dp
    Column(modifier = Modifier.fillMaxWidth()) {
        FootprintBars(
            values = values,
            labels = labels,
            modifier = Modifier.fillMaxWidth().height(chartHeight),
            progress = progress,
            highlighted = peak,
            peakColor = scheme.secondary,
            otherColor = lerp(quietCard, scheme.secondary, if (dark) 0.5f else 0.7f),
            trackColor = scheme.surfaceContainerHigh,
        )
        Spacer(modifier = Modifier.height(8.dp))
        PeakNote(
            text = stringResource(
                R.string.footprint_weekday_most,
                labels.getOrElse(peak) { "" },
                max,
            ),
            contentColor = contentColor,
        )
    }
}

// ---------------------------------------------------------------------- Last 12 months

@Composable
private fun MonthlyCardBody(
    stats: WritingStats,
    locale: Locale,
    quietCard: Color,
    dark: Boolean,
    contentColor: Color,
    progress: Float,
    largeText: Boolean,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val months = stats.byMonth
        if (months.none { it.days > 0 }) {
            FootprintEmptyChart(contentColor, height = if (largeText) 196.dp else 168.dp)
            return@BoxWithConstraints
        }
        val scheme = MaterialTheme.colorScheme
        // 360dp 卡片内容约 296dp：仍是月份短名；320dp 或大字号改用紧凑数字轴，避免 "May" 被裁。
        val compactLabels = largeText || maxWidth < 280.dp
        val labels = if (compactLabels) {
            months.map { it.month.toString() }
        } else {
            months.map { monthLabel(it.month, locale) }
        }
        val labelFontSize = if (largeText) {
            DynamicTypeMetrics.calendarSp(
                11.dp,
                LocalDensity.current.fontScale,
            )
        } else {
            null
        }
        val valueLabels = if (largeText) null else months.map { it.days.toString() }
        val current = months.lastIndex
        FootprintBars(
            values = months.map { it.days },
            labels = labels,
            modifier = Modifier.fillMaxWidth().height(if (largeText) 168.dp else 160.dp),
            progress = progress,
            highlighted = current,
            peakColor = scheme.primary,
            otherColor = lerp(quietCard, scheme.primary, if (dark) 0.5f else 0.7f),
            trackColor = scheme.surfaceContainerHigh,
            valueLabels = valueLabels,
            valueColors = if (valueLabels == null) null else months.mapIndexed { index, _ ->
                if (index == current) scheme.primary else scheme.onSurfaceVariant
            },
            labelFontSize = labelFontSize,
            spacing = 2.dp,
        )
    }
}

// ---------------------------------------------------------------------- Charts

@Composable
private fun FootprintBars(
    values: List<Int>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    progress: Float,
    highlighted: Int,
    peakColor: Color,
    otherColor: Color,
    trackColor: Color,
    valueLabels: List<String>? = null,
    valueColors: List<Color>? = null,
    labelFontSize: TextUnit? = null,
    spacing: Dp = 4.dp,
) {
    val max = values.maxOrNull()?.coerceAtLeast(1) ?: 1
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.Bottom,
        ) {
            values.forEachIndexed { index, value ->
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    if (valueLabels != null) {
                        Text(
                            text = valueLabels.getOrElse(index) { "" },
                            style = MaterialTheme.typography.labelSmall,
                            color = valueColors?.getOrNull(index)
                                ?: MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(trackColor),
                        ) {
                            val fraction = (value.toFloat() / max).coerceIn(0f, 1f) * progress
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .fillMaxHeight(fraction)
                                    .clip(CircleShape)
                                    .background(if (index == highlighted) peakColor else otherColor),
                            )
                        }
                    }
                }
            }
        }
        if (labels.any { it.isNotEmpty() }) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(spacing),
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

@Composable
private fun FootprintEmptyChart(
    color: Color,
    height: Dp,
) {
    Box(
        modifier = Modifier.fillMaxWidth().heightIn(min = height),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.footprint_empty_chart),
            style = MaterialTheme.typography.bodyMedium,
            color = color,
            textAlign = TextAlign.Center,
        )
    }
}

// ---------------------------------------------------------------------- formatting helpers

internal fun hourRange(start: Int, size: Int): String =
    String.format(Locale.US, "%02d–%02d", start, (start + size) % 24)

internal fun weekdayLabels(weekStart: String, locale: Locale): List<String> =
    DateFormats.weekdayNarrowNames(locale, weekStart)

internal fun monthLabel(month: Int, locale: Locale): String =
    DateFormats.monthShortName(month, locale)

internal fun formatNumber(value: Double, locale: Locale): String {
    val format = NumberFormat.getNumberInstance(locale)
    format.maximumFractionDigits = if (value == value.toLong().toDouble()) 0 else 1
    format.minimumFractionDigits = 0
    return format.format(value)
}
