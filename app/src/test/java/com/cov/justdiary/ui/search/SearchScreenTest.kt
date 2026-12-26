package com.cov.justdiary.ui.search

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.cov.justdiary.R
import com.cov.justdiary.data.SearchFilterItem
import com.cov.justdiary.data.SearchUiState
import com.cov.justdiary.data.TimeRangeKind
import com.cov.justdiary.model.SearchResultItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** 2.0 搜索页：没有地点筛选；关键词/时间摘要与结果计数仍在。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SearchScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = RuntimeEnvironment.getApplication()

    private val state = SearchUiState(
        keywords = listOf("深圳"),
        timeKind = TimeRangeKind.ThisMonth,
        total = 2,
        items = listOf(
            SearchResultItem(1, "2026-09-15", "摘要", "命中<hl>深圳</hl>", 0),
            SearchResultItem(2, "2026-09-14", "摘要二", "", 0),
        ),
    )

    @Test
    fun `search page shows keyword and time conditions with a day count`() {
        rule.setContent {
            SearchScreen(
                state = state,
                filterItems = listOf(
                    SearchFilterItem(SearchFilterItem.Kind.Keyword, "深圳"),
                    SearchFilterItem(SearchFilterItem.Kind.Time, "9月"),
                ),
                appLanguage = "en",
            )
        }
        rule.onNodeWithText("深圳").assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.search_result_days, 2)).assertIsDisplayed()
        val countNode = rule.onNodeWithText(context.getString(R.string.search_result_days, 2))
            .fetchSemanticsNode()
        assertEquals(
            "搜索结果计数异步变化时应作为 polite live region 播报",
            LiveRegionMode.Polite,
            countNode.config.getOrNull(SemanticsProperties.LiveRegion),
        )
        rule.onNodeWithText(context.getString(R.string.search_all_time)).assertIsDisplayed()
        rule.onNodeWithText("Location").assertDoesNotExist()
        rule.onNodeWithText("No place recorded").assertDoesNotExist()
    }

    @Test
    fun `selected time filter remains selected and clicking another chip reports the range`() {
        var picked: TimeRangeKind? = null
        rule.setContent {
            SearchScreen(
                state = state,
                filterItems = emptyList(),
                appLanguage = "en",
                onTimeKindChange = { picked = it },
            )
        }

        rule.onNodeWithText(context.getString(R.string.search_time_month)).assertIsSelected()
        rule.onNodeWithText(context.getString(R.string.search_time_week)).assertIsNotSelected()
        rule.onNodeWithText(context.getString(R.string.search_time_week)).performClick()

        assertEquals(TimeRangeKind.ThisWeek, picked)
    }
}
