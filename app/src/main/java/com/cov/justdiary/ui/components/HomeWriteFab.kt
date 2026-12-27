package com.cov.justdiary.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cov.justdiary.ui.theme.JustDiaryElevation
import com.cov.justdiary.ui.theme.JustDiaryExpressiveType
import com.cov.justdiary.ui.theme.LocalIncreasedContrast
import com.cov.justdiary.ui.theme.LocalJustDiaryColors
import com.cov.justdiary.ui.theme.Spacing

/** 首页写作胶囊的测试定位标签；不进入无障碍朗读。 */
internal const val HomeWriteFabTestTag = "home_write_fab"

/**
 * 仅首页使用的 Expressive 写作胶囊。日记阅读/编辑路由不再渲染任何 FAB。
 *
 * 64dp 高、28dp 圆角、`primaryContainer` 外底 + 48dp `primary` 圆章（现有编辑图标）。
 * 标签沿用调用方传入的写日记/继续写日记文案；大字号或可用宽度不足时改为 64dp
 * 图标按钮，但标签仍通过 contentDescription 保留。按压时不改变形状，也不增加阴影。
 *
 * 标签由调用方按「空日 / 有内容」传入现有的 `index_write` / `index_continue_write`；
 * 这里不读业务状态、不接导航。
 */
@Composable
internal fun HomeWriteFab(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(28.dp)
    val ctaShapes = remember(shape) { staticButtonShapesFor(shape) }
    val density = LocalDensity.current
    val fontScale = density.fontScale
    val textStyle = JustDiaryExpressiveType.heroSupporting().copy(fontWeight = FontWeight.Bold)
    val colors = MaterialTheme.colorScheme
    val justDiaryColors = LocalJustDiaryColors.current
    val border = if (LocalIncreasedContrast.current) {
        BorderStroke(JustDiaryElevation.borderWidthStrong, justDiaryColors.contentBorderStrong)
    } else {
        BorderStroke(JustDiaryElevation.borderWidth, justDiaryColors.contentBorder)
    }
    // 用真实标签的测量宽度判断是否放得下：8 + 48 + 10 + label + 22 分别对应
    // 左内边距、圆章、间隔、标签和右内边距；放不下时整按钮退成 64dp 图标形态，
    // 不把标签裁成省略号。
    SubcomposeLayout(modifier = modifier) { constraints ->
        val labelWidthPx = subcompose("label-width") {
            Text(
                text = label,
                modifier = Modifier.clearAndSetSemantics {},
                style = textStyle,
                maxLines = 1,
                softWrap = false,
            )
        }.first().measure(Constraints()).width
        val requiredWidthPx = with(density) { 88.dp.roundToPx() } + labelWidthPx
        val showLabel = fontScale < 1.5f &&
            (!constraints.hasBoundedWidth || constraints.maxWidth >= requiredWidthPx)
        val button = subcompose(if (showLabel) "label" else "icon") {
            Button(
                onClick = onClick,
                modifier = Modifier
                    .height(64.dp)
                    .then(if (showLabel) Modifier else Modifier.width(64.dp))
                    .testTag(HomeWriteFabTestTag)
                    .then(
                        if (showLabel) {
                            Modifier
                        } else {
                            Modifier.semantics { contentDescription = label }
                        },
                    ),
                shapes = ctaShapes,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                ),
                contentPadding = PaddingValues(0.dp),
                border = border,
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = JustDiaryElevation.floating,
                    pressedElevation = JustDiaryElevation.floating,
                    focusedElevation = JustDiaryElevation.floating,
                    hoveredElevation = JustDiaryElevation.floating,
                    disabledElevation = JustDiaryElevation.floating,
                ),
            ) {
                if (showLabel) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(start = 8.dp, end = 22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        EditCoin()
                        Text(
                            text = label,
                            style = textStyle,
                            color = colors.onPrimaryContainer,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxHeight().fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        EditCoin()
                    }
                }
            }
        }.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
        layout(button.width, button.height) {
            button.placeRelative(0, 0)
        }
    }
}

@Composable
private fun EditCoin() {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(colors.primary),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = AppIcons.Edit,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = colors.onPrimary,
        )
    }
}

/**
 * 首页写作胶囊的间距约定（月流 / 当日面板 / Snackbar）。
 *
 * FAB 距容器底 [BottomMargin]、滚到底的最后一条内容再留 [ContentGap]，
 * 这样「最后一条内容」滚到底时完整落在 FAB 上方；底部悬浮导航覆盖层与系统栏的
 * 让位由调用方通过 [LocalBottomDockClearance] 和根 Scaffold 的 inset padding 负责。
 */
internal object HomeWriteFabDefaults {
    val HorizontalMargin: Dp = 16.dp
    val BottomMargin: Dp = 16.dp
    val ContentGap: Dp = 16.dp

    /** 容器底 → 滚动内容底至少要有这么高，FAB 不压最后一条内容。 */
    fun clearance(fabHeight: Dp): Dp = fabHeight + BottomMargin + ContentGap

    /** Snackbar 底部再抬到 FAB 上沿之上，避免两者互挡。 */
    fun snackbarBottomPadding(fabHeight: Dp): Dp = fabHeight + BottomMargin + Spacing.sm
}
