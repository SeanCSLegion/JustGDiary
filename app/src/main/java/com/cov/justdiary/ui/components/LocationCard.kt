package com.cov.justdiary.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.model.ContentLocation
import com.cov.justdiary.service.LocationCardRules
import com.cov.justdiary.ui.theme.DynamicTypeMetrics
import com.cov.justdiary.ui.theme.JustDiaryElevation
import com.cov.justdiary.ui.theme.LocalIncreasedContrast
import com.cov.justdiary.ui.theme.LocalJustDiaryColors
import com.cov.justdiary.ui.theme.Radius

/**
 * 地点卡在阅读 / 首页 / 编辑器 / 分享图共用的视觉基线。
 *
 * 固定最小高度由正文的 M3 `bodyMedium` 动态字号倍率推导，编辑器的 Canvas span 用同一批
 * 值（见 `EditorScreen.rememberLocationCardStyle`），因此单行、多行、无精度标签以及
 * 1.0x / 2.0x 字号下，图钉与地址块始终以同一基准居中。
 */
object LocationCardMetrics {
    val minHeight: Dp = 76.dp
    val horizontalPadding: Dp = 12.dp
    val verticalPadding: Dp = 10.dp
    val iconSize: Dp = 18.dp
    val iconTextGap: Dp = 8.dp

    /** 卡片高度跟随 `bodyMedium`（14sp）的动态字号上限，与 Compose 排版同一倍率。 */
    fun minHeightDp(fontScale: Float): Dp =
        minHeight * DynamicTypeMetrics.effectiveMultiplier(14f, fontScale)
}

/**
 * 地点卡的只读渲染（阅读页）。
 *
 * 与编辑器里 `LocationCardSpan` 画的是同一张卡：12dp 圆角、`surfaceContainerLow`
 * 底、18dp 图钉、两行地址 + 精度标签。整张卡合并成一个语义节点。
 */
@Composable
fun LocationCard(
    location: ContentLocation,
    modifier: Modifier = Modifier,
) {
    val address = LocationCardRules.displayText(location)
    val precision = LocationCardRules.effectiveDisplayPrecision(location)
    val precisionText = locPrecisionLabel(precision)
    val description = stringResource(R.string.location_card_a11y, address, precisionText)
    val fontScale = LocalDensity.current.fontScale
    val increasedContrast = LocalIncreasedContrast.current
    val justDiaryColors = LocalJustDiaryColors.current
    DiaryCardShell(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = LocationCardMetrics.minHeightDp(fontScale))
            .clearAndSetSemantics { contentDescription = description },
        shape = RoundedCornerShape(Radius.field),
        // 地点卡沿用既有高对比规则：宽度加粗到 1.5dp，但保留 contentBorder 色。
        border = BorderStroke(
            width = if (increasedContrast) {
                JustDiaryElevation.borderWidthStrong
            } else {
                JustDiaryElevation.borderWidth
            },
            color = justDiaryColors.contentBorder,
        ),
        contentPadding = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = LocationCardMetrics.horizontalPadding,
                vertical = LocationCardMetrics.verticalPadding,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LocationCardMetrics.iconTextGap),
        ) {
            Icon(
                imageVector = AppIcons.Place,
                contentDescription = null,
                modifier = Modifier.size(LocationCardMetrics.iconSize),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = precisionText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
