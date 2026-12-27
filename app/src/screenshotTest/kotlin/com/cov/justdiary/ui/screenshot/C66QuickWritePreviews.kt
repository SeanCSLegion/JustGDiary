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
 * C6.6：首页周视图 + QuickWriteFab 的静态基线（此前只有月/分栏的 Home 全屏基线）。
 *
 * 真实 HomeScreen：`initialMode = WEEK` 让首次组合直接落在周态端点（`weekMorphing=false`，
 * 不经过 morph）；固定 `today = 2026-09-28`（已选中，有内容 → “Continue writing”）。
 */
@PreviewTest
@Preview(
    name = "home_week_light",
    group = "c66_quick_write",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun HomeWeekLightPreview() {
    val context = LocalContext.current
    val dateFormats = remember(context) {
        DateFormats.forContext(context, AppSettings.LANGUAGE_EN)
    }
    PreviewFrame(dark = false, widthDp = 360, heightDp = 800) {
        HomeScreen(
            modifier = Modifier.fillMaxSize(),
            today = previewDay,
            initialMode = HomeViewMode.WEEK,
            initialSelectedDate = previewDay,
            flags = setOf("2026-09-03", "2026-09-11", "2026-09-25", "2026-09-28"),
            showLunar = true,
            dateFormats = dateFormats,
            dayBlocks = previewDayBlocks(),
            showTime = true,
            imageLoader = { null },
        )
    }
}
