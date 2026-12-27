package com.cov.justdiary.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cov.justdiary.ui.theme.JustDiaryElevation
import com.cov.justdiary.ui.theme.Spacing

/** QuickWriteFab 的测试定位标签；不进入无障碍朗读。 */
internal const val QuickWriteFabTestTag = "quick_write_fab"

/**
 * 首页月/周视图与日记阅读模式共享的快速写日记入口（C6.6）。
 *
 * Extended FAB 风格：编辑图标（装饰性，`contentDescription = null`）+ 短标签。
 * 颜色只用主题的 `primaryContainer / onPrimaryContainer`；形状走 `JustDiaryShapes.large`；
 * 阴影用现有 [JustDiaryElevation.floating]（2dp），不新增颜色族/强动效。
 * 触控目标由 M3 ExtendedFAB 的最小高度保证（≥48dp）。
 *
 * 标签由调用方按「空日 / 有内容」传入现有的 `index_write` / `index_continue_write`；
 * 这里不读业务状态、不接导航。
 */
@Composable
internal fun QuickWriteFab(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier.testTag(QuickWriteFabTestTag),
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = JustDiaryElevation.floating,
            pressedElevation = JustDiaryElevation.floating,
            focusedElevation = JustDiaryElevation.floating,
            hoveredElevation = JustDiaryElevation.floating,
        ),
    ) {
        Icon(imageVector = AppIcons.Edit, contentDescription = null)
        Spacer(Modifier.width(Spacing.sm))
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * QuickWriteFab 的间距约定（首页月流 / 当日面板 / 阅读列表 / Snackbar 共用）。
 *
 * FAB 距容器底 [BottomMargin]、滚到底的最后一条内容再留 [ContentGap]，
 * 这样「最后一条内容」滚到底时完整落在 FAB 上方；底部导航/系统栏的让位仍由各页面父层负责。
 */
internal object QuickWriteFabDefaults {
    val HorizontalMargin: Dp = 16.dp
    val BottomMargin: Dp = 16.dp
    val ContentGap: Dp = 16.dp

    /** 容器底 → 滚动内容底至少要有这么高，FAB 不压最后一条内容。 */
    fun clearance(fabHeight: Dp): Dp = fabHeight + BottomMargin + ContentGap

    /** Snackbar 底部再抬到 FAB 上沿之上，避免两者互挡。 */
    fun snackbarBottomPadding(fabHeight: Dp): Dp = fabHeight + BottomMargin + Spacing.sm
}
