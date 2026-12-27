package com.cov.justdiary.ui.root

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cov.justdiary.ui.components.ShapedPressFeedback
import com.cov.justdiary.ui.theme.JustDiaryElevation
import com.cov.justdiary.ui.theme.LocalIncreasedContrast
import com.cov.justdiary.ui.theme.LocalJustDiaryColors
import com.cov.justdiary.ui.theme.rememberReduceMotion

/** 悬浮导航胶囊的定位标签；仅用于测试，不进入无障碍朗读。 */
internal const val ExpressiveNavigationBarTestTag = "expressive_navigation_bar"

/**
 * Expressive 主导航：悬浮胶囊容器 + 可滑动的选中项胶囊。
 *
 * 与 M3 `NavigationBar` 的区别：
 * - 不再是接近铺满整行的长条，而是内容宽度的居中悬浮 dock（最宽 300dp），
 *   两侧保留明显的页面可见空间；容器用 `surfaceContainerHigh`；
 * - 选中项用 `primaryContainer` 的 pill 背景，指示器在四个等宽入口之间滑动；
 * - 入口仍然保留图标 + 标签，整项可点、语义角色为 Tab，48dp 以上触控高度；
 * - reduce-motion 下指示器直接落位，不滑动。
 *
 * 设计：`.refactor/expressive-design-system.md` 与
 * `design-proposal/settings-expressive-navbar.png`。
 */
@Composable
internal fun ExpressiveNavigationBar(
    selected: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = AppTab.entries
    val reduceMotion = rememberReduceMotion()
    val fontScale = LocalDensity.current.fontScale
    // 正常字号保持紧凑悬浮；放大字号时给四个标签更多横向空间，避免 2.0× 标签互相挤压。
    val maxDockWidth = if (fontScale >= 1.3f) 336.dp else 300.dp
    val shape = MaterialTheme.shapes.extraLargeIncreased
    // 单个入口的按压/选中形状必须和选中胶囊一致；外层容器是 32dp，内部胶囊是 28dp。
    val itemShape = MaterialTheme.shapes.extraLarge
    val increasedContrast = LocalIncreasedContrast.current
    val border = if (increasedContrast) {
        BorderStroke(JustDiaryElevation.borderWidthStrong, LocalJustDiaryColors.current.contentBorderStrong)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .28f))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .testTag(ExpressiveNavigationBarTestTag)
                .widthIn(max = maxDockWidth)
                .fillMaxWidth()
                .height(72.dp),
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 1.dp,
            shadowElevation = JustDiaryElevation.modal,
            border = border,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
            ) {
                val itemWidth = maxWidth / tabs.size
                val selectedIndex = tabs.indexOf(selected).coerceAtLeast(0)
                val indicatorOffset by animateDpAsState(
                    targetValue = itemWidth * selectedIndex,
                    animationSpec = if (reduceMotion) {
                        snap()
                    } else {
                        spring(dampingRatio = 0.76f, stiffness = 300f)
                    },
                    label = "nav-indicator",
                )
                // 指示器在入口图标/标签的下层；选中项仍由入口自己的语义负责。
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(itemWidth)
                        .fillMaxHeight()
                        .clip(itemShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                )
                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEach { tab ->
                        val isSelected = tab == selected
                        val contentColor = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val interactionSource = remember(tab) { MutableInteractionSource() }
                        // 用覆盖层画 ripple，而不是直接 clip 内容：2× 标签会贴近
                        // 入口矩形边缘，直接 clip 会把字形抗锯齿一起裁掉。
                        ShapedPressFeedback(
                            interactionSource = interactionSource,
                            shape = itemShape,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .selectable(
                                        selected = isSelected,
                                        interactionSource = interactionSource,
                                        indication = null,
                                        onClick = { onSelect(tab) },
                                        role = Role.Tab,
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(24.dp),
                                )
                                Spacer(Modifier.height(2.dp))
                                BasicText(
                                    text = stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = contentColor,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    // 四个入口在 360dp 宽度下每格约 81dp；2× 字号时完整标签放不下。
                                    // 用 autoSize 保持完整可读，而不是裁掉 "Footprint" / "Settings"。
                                    autoSize = TextAutoSize.StepBased(
                                        minFontSize = 7.sp,
                                        maxFontSize = MaterialTheme.typography.labelSmall.fontSize,
                                        stepSize = 0.5.sp,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
