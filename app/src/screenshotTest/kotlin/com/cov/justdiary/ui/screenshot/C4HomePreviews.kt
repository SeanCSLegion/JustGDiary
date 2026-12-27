package com.cov.justdiary.ui.screenshot

import android.content.res.Configuration
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.ui.home.HomeScreen
import com.cov.justdiary.ui.home.HomeViewMode

/**
 * C4 Home 月态静态基线：真实 HomeScreen（真实月流 / 顶栏 / 月历 / DayPanel），
 * 固定 `today = previewDay`（2026-09-28）与内存假数据；不依赖 ViewModel / 磁盘 / 当前时间。
 * 分栏由 `LocalAdaptiveLayout(840, 420)` 触发；HighContrast / reduce 走 PreviewFrame 的测试注入。
 *
 * 首页非分栏的月态按现有实现只呈现顶栏 + 连续月流（当日面板仅在周态或分栏出现）；
 * 月/周/分栏的写作入口只有 HomeWriteFab；年态没有 FAB，也没有 DayPanel 底部 CTA。
 */

// 与 D2 的 2026-09 截图一致的三天有日记标记；2026-09-28 也有内容（previewDayBlocks）。
private val previewHomeFlags = setOf(
    "2026-09-03",
    "2026-09-11",
    "2026-09-25",
    "2026-09-28",
)

@Composable
private fun HomePreviewContent(
    dark: Boolean,
    heightDp: Int = 800,
    highContrast: Boolean = false,
    wide: Boolean = false,
    mode: HomeViewMode = HomeViewMode.MONTH,
    reduceMotion: Boolean = false,
) {
    val context = LocalContext.current
    val dateFormats = remember {
        DateFormats.forContext(context, AppSettings.LANGUAGE_EN)
    }
    PreviewFrame(
        dark = dark,
        widthDp = if (wide) 840 else 360,
        heightDp = if (wide) 420 else heightDp,
        highContrast = highContrast,
        reduceMotion = reduceMotion,
    ) {
        HomeScreen(
            modifier = Modifier.fillMaxSize(),
            today = previewDay,
            initialMode = mode,
            initialSelectedDate = previewDay,
            flags = previewHomeFlags,
            showLunar = true,
            dateFormats = dateFormats,
            dayBlocks = previewDayBlocks(),
            showTime = true,
            imageLoader = { null },
        )
    }
}

@PreviewTest
@Preview(
    name = "home_month_light",
    group = "c4_home_pilot",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun HomeMonthLightPreview() {
    HomePreviewContent(dark = false)
}

@PreviewTest
@Preview(
    name = "home_month_dark",
    group = "c4_home_pilot",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
fun HomeMonthDarkPreview() {
    HomePreviewContent(dark = true)
}

@PreviewTest
@Preview(
    name = "home_month_font_scale_2",
    group = "c4_home_pilot",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun HomeMonthFontScale2Preview() {
    HomePreviewContent(dark = false)
}

@PreviewTest
@Preview(
    name = "home_month_high_contrast",
    group = "c4_home_pilot",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun HomeMonthHighContrastPreview() {
    HomePreviewContent(dark = false, highContrast = true)
}

@PreviewTest
@Preview(
    name = "home_split_wide",
    group = "c4_home_pilot",
    widthDp = 840,
    heightDp = 420,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun HomeSplitWidePreview() {
    HomePreviewContent(dark = false, wide = true)
}

@PreviewTest
@Preview(
    name = "home_month_reduce_motion",
    group = "c4_home_pilot",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun HomeMonthReduceMotionPreview() {
    HomePreviewContent(dark = false, reduceMotion = true)
}

@PreviewTest
@Preview(
    name = "home_year_light",
    group = "c4_home_pilot",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun HomeYearLightPreview() {
    HomePreviewContent(dark = false, mode = HomeViewMode.YEAR)
}
