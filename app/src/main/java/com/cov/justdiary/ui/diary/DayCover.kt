package com.cov.justdiary.ui.diary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.ui.components.AppIcons
import com.cov.justdiary.ui.components.DiaryTimeChip
import com.cov.justdiary.ui.theme.JustDiaryElevation
import com.cov.justdiary.ui.theme.JustDiaryExpressiveType
import com.cov.justdiary.ui.theme.LocalIncreasedContrast
import com.cov.justdiary.ui.theme.LocalJustDiaryColors
import com.cov.justdiary.ui.theme.LocalJustDiaryExpressiveColors

/** DayCover 的测试定位标签；整卡语义已合并。 */
internal const val DayCoverTestTag = "diary_day_cover"

/**
 * 日记阅读的日期封面：只展示当前日期的年月、日号、星期/农历、今日与首条时间/片段数。
 *
 * 28dp 圆角、三容器渐变由主题角色生成；高对比改为纯 `primaryContainer` 加 1.5dp 边界。
 * 大日号复用现有 `heroDisplay` 角色（`JustDiaryExpressiveType.heroTitle`），不新增字号。
 * 整卡作为一个读屏节点，大日号、月份、星期、农历、今日与元信息只通过合并后的
 * contentDescription 朗读，不在子节点重复。
 */
@Composable
internal fun DayCover(
    dayTitle: String,
    monthLabel: String,
    dayNumber: String,
    weekdayLabel: String,
    lunarLabel: String,
    isToday: Boolean,
    firstTimeLabel: String,
    segmentCount: Int,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val justDiaryColors = LocalJustDiaryColors.current
    val expressiveColors = LocalJustDiaryExpressiveColors.current
    val increasedContrast = LocalIncreasedContrast.current
    val shape = MaterialTheme.shapes.extraLarge
    val contentColor = scheme.onPrimaryContainer
    val todayLabel = stringResource(R.string.index_today)
    val segmentsLabel = stringResource(R.string.read_hero_segments, segmentCount)
    val metaLabel = listOfNotNull(
        firstTimeLabel.takeIf { it.isNotEmpty() },
        segmentsLabel,
    ).joinToString(" · ")
    val a11yLabel = buildList {
        add(dayTitle)
        if (isToday) add(todayLabel)
        add(metaLabel)
        if (lunarLabel.isNotEmpty()) add(lunarLabel)
    }.joinToString(" · ")
    val border = if (increasedContrast) {
        BorderStroke(JustDiaryElevation.borderWidthStrong, justDiaryColors.contentBorderStrong)
    } else {
        BorderStroke(JustDiaryElevation.borderWidth, justDiaryColors.contentBorder)
    }
    val baseModifier = modifier
        .fillMaxWidth()
        .clip(shape)
        .then(
            if (increasedContrast) {
                Modifier.background(scheme.primaryContainer)
            } else {
                Modifier
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                scheme.primaryContainer,
                                scheme.secondaryContainer,
                                scheme.tertiaryContainer,
                            ),
                        ),
                    )
                    .drawBehind {
                        // 设计源里的柔和圆形只是主题前景的低透明派生，不是品牌图形。
                        val ornamentAlpha = if (expressiveColors.dark) 0.10f else 0.07f
                        val accent = contentColor.copy(alpha = ornamentAlpha)
                        drawCircle(
                            color = accent,
                            radius = 115.dp.toPx(),
                            center = Offset(size.width - 7.dp.toPx(), -5.dp.toPx()),
                        )
                        drawCircle(
                            color = accent.copy(alpha = ornamentAlpha * 0.85f),
                            radius = 71.dp.toPx(),
                            center = Offset(size.width - 29.dp.toPx(), size.height + 11.dp.toPx()),
                            style = Stroke(width = 22.dp.toPx()),
                        )
                    }
            },
        )
        .border(border, shape)
        .testTag(DayCoverTestTag)
        .clearAndSetSemantics {
            contentDescription = a11yLabel
            heading()
        }
    Box(modifier = baseModifier) {
        Column(
            modifier = Modifier.padding(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = monthLabel,
                    modifier = Modifier.weight(1f),
                    style = JustDiaryExpressiveType.overline(),
                    color = contentColor.copy(alpha = 0.82f),
                )
                if (isToday) {
                    Text(
                        text = todayLabel,
                        style = JustDiaryExpressiveType.valueLabel(),
                        color = scheme.onPrimary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(scheme.primary)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = dayNumber,
                    style = JustDiaryExpressiveType.heroTitle(),
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = weekdayLabel,
                        style = JustDiaryExpressiveType.listTitle(),
                        color = contentColor,
                    )
                    if (lunarLabel.isNotEmpty()) {
                        Text(
                            text = lunarLabel,
                            modifier = Modifier.padding(top = 1.dp),
                            style = JustDiaryExpressiveType.listSupporting(),
                            color = contentColor.copy(alpha = 0.78f),
                        )
                    }
                }
            }
            DiaryTimeChip(
                label = metaLabel,
                leadingIcon = if (firstTimeLabel.isNotEmpty()) AppIcons.Schedule else null,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}
