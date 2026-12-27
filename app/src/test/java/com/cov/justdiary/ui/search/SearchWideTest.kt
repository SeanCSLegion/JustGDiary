package com.cov.justdiary.ui.search

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.cov.justdiary.R
import com.cov.justdiary.data.SearchUiState
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.model.SearchResultItem
import com.cov.justdiary.ui.adaptive.AdaptiveLayout
import com.cov.justdiary.ui.adaptive.LocalAdaptiveLayout
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** 宽屏搜索：顶部标题 + 搜索框、仅筛选的 320dp 左栏与右栏结果/计数。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w840dp-h420dp-mdpi")
class SearchWideTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = RuntimeEnvironment.getApplication()

    private val state = SearchUiState(
        keywords = listOf("morning"),
        timeKind = com.cov.justdiary.data.TimeRangeKind.ThisMonth,
        total = 1,
        items = listOf(
            SearchResultItem(
                id = 7L,
                dayKey = "2026-09-28",
                summary = "A quiet morning",
                snippet = "The <hl>morning</hl> light.",
                updatedUtc = 1_790_000_000_000L,
            ),
        ),
    )

    @Test
    fun `wide search uses top bar and a 320dp filter-only left column`() {
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                CompositionLocalProvider(
                    LocalAdaptiveLayout provides AdaptiveLayout(width = 840f, height = 420f),
                ) {
                    SearchScreen(
                        state = state,
                        filterItems = emptyList(),
                        appLanguage = AppSettings.LANGUAGE_EN,
                    )
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("search_top_bar_title").assertIsDisplayed()
        rule.onNodeWithTag("search_hero").assertDoesNotExist()
        rule.onAllNodesWithText("JUSTDIARY").assertCountEquals(0)
        rule.onAllNodesWithText(context.getString(R.string.search_tagline)).assertCountEquals(0)
        rule.onNodeWithText(context.getString(R.string.search_results_title)).assertIsDisplayed()

        val density = context.resources.displayMetrics.density
        val column = rule.onNodeWithTag("search_filter_column").fetchSemanticsNode().boundsInRoot
        assertEquals("左栏应为 320dp", 320f, column.width / density, 0.75f)
        val filter = rule.onNodeWithTag("search_filter_card").fetchSemanticsNode().boundsInRoot
        assertTrue("筛选卡应在 320dp 左栏内", filter.left >= column.left - 0.5f && filter.right <= column.right + 0.5f)
        val field = rule.onNodeWithTag("search_field").fetchSemanticsNode().boundsInRoot
        assertTrue("搜索框应位于顶部 bar，而不是左栏内", field.top < filter.top)
        val count = rule.onNodeWithText(context.getString(R.string.search_result_days, 1))
            .fetchSemanticsNode().boundsInRoot
        assertTrue("计数应位于右栏结果标题行", count.left >= column.right - 0.5f)
        rule.onNodeWithTag("search_result_7").assertExists()
    }
}
