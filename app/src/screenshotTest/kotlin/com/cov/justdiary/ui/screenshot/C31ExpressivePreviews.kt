package com.cov.justdiary.ui.screenshot

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.cov.justdiary.ui.root.AppTab
import com.cov.justdiary.ui.root.ExpressiveNavigationBar

/**
 * 3.1.0 Expressive 底部导航的静态基线。
 *
 * 使用真实 [ExpressiveNavigationBar] 与固定的选中入口；dark / 高对比 / 2× 字号
 * 分别检查容器描边、选中胶囊和标签在极端设置下的表现。
 */
@Composable
private fun NavPreviewContent(
    dark: Boolean,
    selected: AppTab,
    heightDp: Int,
    highContrast: Boolean = false,
) {
    PreviewFrame(
        dark = dark,
        widthDp = 360,
        heightDp = heightDp,
        highContrast = highContrast,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            ExpressiveNavigationBar(selected = selected, onSelect = {})
        }
    }
}

@PreviewTest
@Preview(
    name = "expressive_nav_light",
    group = "c31_expressive",
    widthDp = 360,
    heightDp = 132,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun ExpressiveNavLightPreview() {
    NavPreviewContent(dark = false, selected = AppTab.Home, heightDp = 132)
}

@PreviewTest
@Preview(
    name = "expressive_nav_dark",
    group = "c31_expressive",
    widthDp = 360,
    heightDp = 132,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
fun ExpressiveNavDarkPreview() {
    NavPreviewContent(dark = true, selected = AppTab.Settings, heightDp = 132)
}

@PreviewTest
@Preview(
    name = "expressive_nav_font_scale_2",
    group = "c31_expressive",
    widthDp = 360,
    heightDp = 160,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun ExpressiveNavFontScale2Preview() {
    NavPreviewContent(dark = false, selected = AppTab.Search, heightDp = 160)
}

@PreviewTest
@Preview(
    name = "expressive_nav_high_contrast",
    group = "c31_expressive",
    widthDp = 360,
    heightDp = 132,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun ExpressiveNavHighContrastPreview() {
    NavPreviewContent(dark = false, selected = AppTab.Footprint, heightDp = 132, highContrast = true)
}
