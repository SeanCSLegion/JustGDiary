package com.cov.justdiary.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

/**
 * 底部悬浮主导航的几何。
 *
 * 主导航是根页面上的**覆盖层**，不再放进 `Scaffold.bottomBar` 占位。页面内容因此可以
 * 从导航胶囊下方经过；可滚动内容只在末端额外留出 [Clearance]，让最后一项仍能完整
 * 滚到导航上方。导航自己消费 `navigationBars` 安全区，[Clearance] 只计算安全区以上的
 * 遮挡高度。
 */
internal object FloatingDockDefaults {
    val Height = 72.dp
    val TopGap = 4.dp
    val BottomGap = 10.dp
    val HorizontalMargin = 12.dp

    /** 页面底边（系统导航栏安全区上方）到导航胶囊上沿的距离。 */
    val Clearance = Height + TopGap + BottomGap
}

/**
 * 根悬浮导航覆盖在页面底部的高度；由 `RootScreen` 下发，独立预览 / 测试默认 0dp。
 * 只用于滚动末端留白和固定底部控件（FAB / Snackbar）避让，不缩小页面视口。
 */
val LocalBottomDockClearance = staticCompositionLocalOf { 0.dp }
