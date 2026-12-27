package com.cov.justdiary.ui.footprint

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.data.WritingStats
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.ui.components.AppIcons
import com.cov.justdiary.ui.components.ExpressivePageHero
import com.cov.justdiary.ui.components.LocalBottomDockClearance
import com.cov.justdiary.ui.theme.JustDiaryEasing
import com.cov.justdiary.ui.theme.JustDiaryMotion
import com.cov.justdiary.ui.theme.LocalJustDiaryExpressiveColors
import com.cov.justdiary.ui.theme.Spacing
import com.cov.justdiary.ui.theme.rememberReduceMotion
import java.util.Locale

/**
 * 足迹页：固定的写作旅程数据页。
 *
 * Hero → 固定六卡 bento（累计、连续记录、月度之最、写作时段、星期分布、最近 12 个月）。
 * 顺序、列宽、基准高度都由设计固定；没有自定义、编辑态、排序、缩放、隐藏/显示或恢复默认，
 * 卡片不可点击。统计口径、格式化、周起始与语言设置全部沿用 `WritingStats*` / `DateFormats`。
 */
@Composable
fun FootprintScreen(
    stats: WritingStats,
    modifier: Modifier = Modifier,
    rebuilding: Boolean = false,
    appLanguage: String = AppSettings.LANGUAGE_SYSTEM,
    weekStart: String = AppSettings.WEEK_START_MONDAY,
) {
    val locale = remember(appLanguage) { DateFormats.localeFor(appLanguage) }
    val expressive = LocalJustDiaryExpressiveColors.current
    val reduceMotion = rememberReduceMotion()
    val topInset = androidx.compose.foundation.layout.WindowInsets.safeDrawing
        .only(androidx.compose.foundation.layout.WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()
    var appeared by remember { mutableStateOf(false) }
    val bottomDockClearance = LocalBottomDockClearance.current
    LaunchedEffect(Unit) { appeared = true }
    val progress by animateFloatAsState(
        targetValue = if (appeared || reduceMotion) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else JustDiaryMotion.SlowMs,
            easing = JustDiaryEasing.Standard,
        ),
        label = "footprint-charts",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(expressive.page),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("footprint_scroll"),
            contentPadding = PaddingValues(bottom = bottomDockClearance + 28.dp),
        ) {
            item(key = "footprint-hero") {
                FootprintHero(topInset = topInset)
            }
            // 重新聚合时保留旧值，只用固定 3dp 槽位里的细线提示，不让卡片位移。
            item(key = "footprint-progress") {
                Box(modifier = Modifier.fillMaxWidth().height(3.dp)) {
                    if (rebuilding) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(3.dp),
                            color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                            trackColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                    }
                }
            }
            item(key = "footprint-bento") {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = 13.dp),
                    ) {
                        val largeText = LocalDensity.current.fontScale >= FOOTPRINT_LARGE_TEXT_SCALE
                        FootprintBento(
                            stats = stats,
                            weekStart = weekStart,
                            locale = locale,
                            progress = progress,
                            singleColumn = largeText || maxWidth < 320.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun FootprintHero(
    topInset: Dp,
    modifier: Modifier = Modifier,
) {
    val largeText = LocalDensity.current.fontScale >= FOOTPRINT_LARGE_TEXT_SCALE
    ExpressivePageHero(
        title = stringResource(R.string.footprint_title),
        tagline = stringResource(R.string.footprint_tagline),
        brandIcon = AppIcons.DirectionsWalk,
        topInset = topInset,
        // 大字号下 Hero 文字优先：装饰图形让位，标题/支持句获得整行宽度。
        showPageSun = !largeText,
        titleWidthFraction = if (largeText) 1f else 0.56f,
        contentPaddingEnd = if (largeText) 24.dp else 0.dp,
        modifier = modifier,
    )
}

@Composable
private fun FootprintBento(
    stats: WritingStats,
    weekStart: String,
    locale: Locale,
    progress: Float,
    singleColumn: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        if (singleColumn) {
            FootprintCard.entries.forEach { card ->
                FootprintCardSurface(
                    card = card,
                    stats = stats,
                    weekStart = weekStart,
                    locale = locale,
                    progress = progress,
                    modifier = Modifier.fillMaxWidth().testTag(footprintCardTestTag(card)),
                )
            }
            return@Column
        }
        FootprintCardSurface(
            card = FootprintCard.Overview,
            stats = stats,
            weekStart = weekStart,
            locale = locale,
            progress = progress,
            modifier = Modifier.fillMaxWidth().testTag(footprintCardTestTag(FootprintCard.Overview)),
        )
        FootprintCardPair(
            first = FootprintCard.Streak,
            second = FootprintCard.MonthlyBest,
            stats = stats,
            weekStart = weekStart,
            locale = locale,
            progress = progress,
        )
        FootprintCardPair(
            first = FootprintCard.TimeOfDay,
            second = FootprintCard.Weekday,
            stats = stats,
            weekStart = weekStart,
            locale = locale,
            progress = progress,
        )
        FootprintCardSurface(
            card = FootprintCard.Monthly,
            stats = stats,
            weekStart = weekStart,
            locale = locale,
            progress = progress,
            modifier = Modifier.fillMaxWidth().testTag(footprintCardTestTag(FootprintCard.Monthly)),
        )
    }
}

@Composable
private fun FootprintCardPair(
    first: FootprintCard,
    second: FootprintCard,
    stats: WritingStats,
    weekStart: String,
    locale: Locale,
    progress: Float,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        FootprintCardSurface(
            card = first,
            stats = stats,
            weekStart = weekStart,
            locale = locale,
            progress = progress,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag(footprintCardTestTag(first)),
        )
        FootprintCardSurface(
            card = second,
            stats = stats,
            weekStart = weekStart,
            locale = locale,
            progress = progress,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag(footprintCardTestTag(second)),
        )
    }
}

internal fun footprintCardTestTag(card: FootprintCard): String = "footprint_card_${card.name}"
