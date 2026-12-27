package com.cov.justdiary.ui.screenshot

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.tools.screenshot.PreviewTest
import com.cov.justdiary.data.SearchFilterItem
import com.cov.justdiary.data.SearchUiState
import com.cov.justdiary.ui.components.DateRangeSheet

/**
 * 搜索页 Expressive 的状态覆盖：展开 Hero、紧凑聚焦、加载、错误、索引准备与日期面板。
 * 结果浅/深、空态、宽屏、2.0×、高对比、reduce-motion 在既有的 B2 / C3 / B6 预览中更新。
 */
private val previewKeywordFilter = listOf(SearchFilterItem(SearchFilterItem.Kind.Keyword, "morning"))

@PreviewTest
@Preview(
    name = "search_hero_light",
    group = "c33_search_expressive",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SearchHeroLightPreview() {
    SearchPreviewContent(
        dark = false,
        state = SearchUiState(),
        filterItems = emptyList(),
        history = listOf("walk", "morning"),
    )
}

@PreviewTest
@Preview(
    name = "search_hero_dark",
    group = "c33_search_expressive",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
fun SearchHeroDarkPreview() {
    SearchPreviewContent(
        dark = true,
        state = SearchUiState(),
        filterItems = emptyList(),
        history = listOf("walk", "morning"),
    )
}

@PreviewTest
@Preview(
    name = "search_compact_focus_light",
    group = "c33_search_expressive",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SearchCompactFocusLightPreview() {
    SearchPreviewContent(
        dark = false,
        state = SearchUiState(keyword = "morning", timeKind = com.cov.justdiary.data.TimeRangeKind.All),
        filterItems = emptyList(),
        history = listOf("walk"),
        focusOnStart = true,
    )
}

@PreviewTest
@Preview(
    name = "search_loading_light",
    group = "c33_search_expressive",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SearchLoadingLightPreview() {
    SearchPreviewContent(
        dark = false,
        state = SearchUiState(
            keywords = listOf("morning"),
            loading = true,
            total = -1,
        ),
        filterItems = previewKeywordFilter,
    )
}

@PreviewTest
@Preview(
    name = "search_error_light",
    group = "c33_search_expressive",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SearchErrorLightPreview() {
    SearchPreviewContent(
        dark = false,
        state = SearchUiState(
            keywords = listOf("morning"),
            error = "Database is temporarily unavailable.",
            total = -1,
        ),
        filterItems = previewKeywordFilter,
    )
}

@PreviewTest
@Preview(
    name = "search_preparing_light",
    group = "c33_search_expressive",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SearchPreparingLightPreview() {
    SearchPreviewContent(
        dark = false,
        state = SearchUiState(
            keywords = listOf("morning"),
            indexing = true,
            total = -1,
        ),
        filterItems = previewKeywordFilter,
    )
}

@PreviewTest
@Preview(
    name = "search_date_sheet_light",
    group = "c33_search_expressive",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SearchDateSheetLightPreview() {
    PreviewFrame(dark = false, widthDp = 360, heightDp = 720) {
        DateRangeSheet(
            initialFrom = "2026-09-01",
            initialTo = "2026-09-30",
            onQuickPick = {},
            onApply = { _, _ -> },
            onClear = {},
            onDismiss = {},
        )
    }
}

@PreviewTest
@Preview(
    name = "search_date_sheet_dark",
    group = "c33_search_expressive",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
fun SearchDateSheetDarkPreview() {
    PreviewFrame(dark = true, widthDp = 360, heightDp = 720) {
        DateRangeSheet(
            initialFrom = "2026-09-01",
            initialTo = "2026-09-30",
            onQuickPick = {},
            onApply = { _, _ -> },
            onClear = {},
            onDismiss = {},
        )
    }
}
