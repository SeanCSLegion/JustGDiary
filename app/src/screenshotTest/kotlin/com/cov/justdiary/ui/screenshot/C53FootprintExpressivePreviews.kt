package com.cov.justdiary.ui.screenshot

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.cov.justdiary.ui.footprint.FootprintViewModel

/**
 * 足迹 Expressive 的完整页、宽屏、空数据、320dp、reduce-motion 预览。
 * 首屏浅/深、2.0× 与高对比在 B2 / B6 的既有预览中更新。
 */
@PreviewTest
@Preview(
    name = "footprint_full_light",
    group = "c53_footprint_expressive",
    widthDp = 360,
    heightDp = 1500,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun FootprintFullLightPreview() {
    FootprintPreviewContent(dark = false, heightDp = 1500)
}

@PreviewTest
@Preview(
    name = "footprint_full_dark",
    group = "c53_footprint_expressive",
    widthDp = 360,
    heightDp = 1500,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
fun FootprintFullDarkPreview() {
    FootprintPreviewContent(dark = true, heightDp = 1500)
}

@PreviewTest
@Preview(
    name = "footprint_wide_light",
    group = "c53_footprint_expressive",
    widthDp = 840,
    heightDp = 1500,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun FootprintWideLightPreview() {
    FootprintPreviewContent(dark = false, heightDp = 1500, widthDp = 840)
}

@PreviewTest
@Preview(
    name = "footprint_empty_light",
    group = "c53_footprint_expressive",
    widthDp = 360,
    heightDp = 1500,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun FootprintEmptyLightPreview() {
    FootprintPreviewContent(
        dark = false,
        heightDp = 1500,
        stats = FootprintViewModel.EMPTY_STATS,
    )
}

@PreviewTest
@Preview(
    name = "footprint_320_light",
    group = "c53_footprint_expressive",
    widthDp = 320,
    heightDp = 2300,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun FootprintNarrow320Preview() {
    FootprintPreviewContent(dark = false, heightDp = 2300, widthDp = 320)
}

@PreviewTest
@Preview(
    name = "footprint_reduce_motion_light",
    group = "c53_footprint_expressive",
    widthDp = 360,
    heightDp = 1500,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun FootprintReduceMotionLightPreview() {
    FootprintPreviewContent(dark = false, heightDp = 1500, reduceMotion = true)
}
