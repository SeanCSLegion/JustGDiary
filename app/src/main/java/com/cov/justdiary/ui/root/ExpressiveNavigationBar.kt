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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cov.justdiary.ui.components.FloatingDockDefaults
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
 * - 保留原先接近满宽、四个入口等宽分布的按钮位置，但作为覆盖层浮在页面底部，
 *   不放进 `Scaffold.bottomBar` 占位；容器用 `surfaceContainerHigh`；
 * - 选中项用 `primaryContainer` 的 pill 背景，指示器在四个等宽入口之间滑动；
 * - 入口仍然保留图标 + 标签，整项可点、语义角色为 Tab，48dp 以上触控高度；
 * - 按压不绘制 ripple / 状态层，也不改变阴影或形状；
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
    val shape = MaterialTheme.shapes.extraLargeIncreased
    // 单个入口的选中形状必须和选中胶囊一致；外层容器是 32dp，内部胶囊是 28dp。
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
            .padding(
                start = FloatingDockDefaults.HorizontalMargin,
                end = FloatingDockDefaults.HorizontalMargin,
                top = FloatingDockDefaults.TopGap,
                bottom = FloatingDockDefaults.BottomGap,
            ),
    ) {
        Surface(
            modifier = Modifier
                .testTag(ExpressiveNavigationBarTestTag)
                .fillMaxWidth()
                .height(FloatingDockDefaults.Height),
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
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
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
                                // 四个入口每格约 81dp；2× 字号时完整标签放不下。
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
