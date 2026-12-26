package com.cov.justdiary.ui.screenshot

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.cov.justdiary.data.SearchFilterItem
import com.cov.justdiary.data.SearchUiState
import com.cov.justdiary.data.TimeRangeKind

/**
 * C3 Search pilot static screenshot variants: 2.0x type, no-result empty state, and the
 * reduce-motion selected state. All use the real SearchScreen + static in-memory state.
 *
 * The reduce-motion preview passes `reduceMotion = true` into [PreviewFrame], which provides
 * LocalReduceMotion=true inside JustDiaryTheme; rememberReduceMotion() therefore returns true
 * and the filter chips take the all-small no-morph branch.
 */

private val previewEmptySearchState = SearchUiState(
    keyword = "quiet",
    keywords = listOf("quiet"),
    timeKind = TimeRangeKind.ThisMonth,
    total = 0,
    items = emptyList(),
)

private val previewEmptySearchFilters = listOf(
    SearchFilterItem(SearchFilterItem.Kind.Keyword, "quiet"),
    SearchFilterItem(SearchFilterItem.Kind.Time, "September"),
)

// 2.0x 下 ThisMonth 是第三枚 chip，会落在横向滚动视口外；换 ThisWeek 让被选中的 chip
// 完整留在首屏里（未被选中的 ThisMonth/更靠后的 chip 仍按现有横向滚动裁到视口边缘）。
private val previewFontScale2SearchState = previewSearchState.copy(timeKind = TimeRangeKind.ThisWeek)

private val previewFontScale2SearchFilters = listOf(
    SearchFilterItem(SearchFilterItem.Kind.Keyword, "morning"),
    SearchFilterItem(SearchFilterItem.Kind.Time, "This week"),
)

@PreviewTest
@Preview(
    name = "search_screen_font_scale_2",
    group = "c3_search_pilot",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SearchScreenFontScale2Preview() {
    SearchPreviewContent(
        dark = false,
        heightDp = 720,
        state = previewFontScale2SearchState,
        filterItems = previewFontScale2SearchFilters,
    )
}

@PreviewTest
@Preview(
    name = "search_screen_empty",
    group = "c3_search_pilot",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SearchScreenEmptyPreview() {
    SearchPreviewContent(
        dark = false,
        state = previewEmptySearchState,
        filterItems = previewEmptySearchFilters,
    )
}

@PreviewTest
@Preview(
    name = "search_screen_reduce_motion",
    group = "c3_search_pilot",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SearchScreenReduceMotionPreview() {
    SearchPreviewContent(dark = false, reduceMotion = true)
}
