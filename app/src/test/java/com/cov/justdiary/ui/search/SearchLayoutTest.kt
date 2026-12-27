package com.cov.justdiary.ui.search

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cov.justdiary.data.SearchUiState
import com.cov.justdiary.data.TimeRangeKind
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.model.SearchResultItem
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 3.3.2 搜索页布局契约：Hero 高度来自共享 PageHeroContent，搜索框不再叠压顶栏，
 * 搜索框 / 筛选卡 / 搜索区域三段之间统一 16dp；结果卡之间同样 16dp。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h900dp-mdpi")
class SearchLayoutTest {

    @get:Rule
    val rule = createComposeRule()

    private fun Dp.valueInDp(): Float = value

    private fun assertGap(label: String, expected: Dp, actual: Dp) {
        assertEquals("$label（实际 ${actual.valueInDp()}dp）", expected.value, actual.value, 0.75f)
    }

    private fun setContent(state: SearchUiState, history: List<String> = emptyList()) {
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                SearchScreen(
                    state = state,
                    filterItems = emptyList(),
                    appLanguage = AppSettings.LANGUAGE_EN,
                    history = history,
                )
            }
        }
    }

    private fun bounds(tag: String) =
        rule.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()

    @Test
    fun `expanded hero uses shared height and separates field filter and results by 16dp`() {
        setContent(SearchUiState())

        val hero = bounds("search_hero_surface")
        val field = bounds("search_field")
        val filter = bounds("search_filter_card")
        val start = bounds("search_start_card")

        assertEquals("无状态栏 inset 时共享 Hero 高度为 238dp", 238f, (hero.bottom - hero.top).value, 0.75f)
        assertGap("Hero 底 → 搜索框顶", 16.dp, field.top - hero.bottom)
        assertGap("搜索框底 → 时间筛选卡顶", 16.dp, filter.top - field.bottom)
        assertGap("时间筛选卡底 → 搜索区域顶", 16.dp, start.top - filter.bottom)
        assertTrue("搜索框必须完整位于 Hero 下方", field.top >= hero.bottom)
    }

    @Test
    fun `compact field stays inside top bar while all top-level gaps remain 16dp`() {
        setContent(SearchUiState(keyword = "morning"))

        val bar = bounds("search_hero_surface")
        val field = bounds("search_field")
        val filter = bounds("search_filter_card")
        val start = bounds("search_start_card")

        assertEquals("无 inset 的紧凑顶栏高 82dp", 82f, (bar.bottom - bar.top).value, 0.75f)
        assertTrue("搜索框完整位于渐变顶栏内", field.top >= bar.top && field.bottom <= bar.bottom)
        assertGap("搜索框顶距顶栏顶 4dp", 4.dp, field.top - bar.top)
        assertGap("搜索框底 → 时间筛选卡顶", 16.dp, filter.top - field.bottom)
        assertGap("时间筛选卡底 → 搜索区域顶", 16.dp, start.top - filter.bottom)
    }

    @Test
    fun `search results header starts 16dp below filter card and result cards stay 16dp apart`() {
        setContent(
            SearchUiState(
                keywords = listOf("morning"),
                timeKind = TimeRangeKind.ThisMonth,
                total = 2,
                items = listOf(
                    SearchResultItem(
                        id = 1L,
                        dayKey = "2026-09-28",
                        summary = "A quiet morning",
                        snippet = "The <hl>morning</hl> light.",
                        updatedUtc = 1_790_000_000_000L,
                    ),
                    SearchResultItem(
                        id = 2L,
                        dayKey = "2026-09-21",
                        summary = "Another morning",
                        snippet = "A second <hl>morning</hl>.",
                        updatedUtc = 1_790_000_100_000L,
                    ),
                ),
            ),
        )

        val field = bounds("search_field")
        val filter = bounds("search_filter_card")
        val header = bounds("search_results_header")
        val first = bounds("search_result_1")
        val second = bounds("search_result_2")

        assertGap("搜索框底 → 时间筛选卡顶", 16.dp, filter.top - field.bottom)
        assertGap("时间筛选卡底 → 结果标题行顶", 16.dp, header.top - filter.bottom)
        assertGap("结果卡之间", 16.dp, second.top - first.bottom)
    }

    @Test
    fun `hero surface and field collapse on the same timeline without dropping hero content`() {
        rule.mainClock.autoAdvance = false
        setContent(SearchUiState())
        rule.mainClock.advanceTimeByFrame()

        val expandedHero = bounds("search_hero_surface")
        val expandedField = bounds("search_field")
        val expandedHeight = expandedHero.bottom - expandedHero.top

        rule.onNodeWithTag("search_field").performClick()
        rule.mainClock.advanceTimeBy(110)

        val midHero = bounds("search_hero_surface")
        val midField = bounds("search_field")
        val midHeight = midHero.bottom - midHero.top
        assertTrue(
            "收起中途渐变应处于展开与紧凑之间（mid=$midHeight, expanded=$expandedHeight）",
            midHeight < expandedHeight && midHeight > 82.dp,
        )
        assertTrue(
            "收起中途搜索框跟随 Hero 下移 / 收进，不能瞬移（midTop=${midField.top}, expandedTop=${expandedField.top}）",
            midField.top < expandedField.top && midField.top >= 4.dp,
        )
        rule.onAllNodesWithTag("search_hero_visual", useUnmergedTree = true)
            .fetchSemanticsNodes()
            .let { nodes ->
                assertTrue("Hero 内容在收起动画结束前必须继续参与淡出 / 裁剪", nodes.isNotEmpty())
            }

        rule.mainClock.advanceTimeBy(500)
        rule.waitForIdle()
        val compactHero = bounds("search_hero_surface")
        assertEquals("动画结束后顶栏落回 82dp", 82f, (compactHero.bottom - compactHero.top).value, 0.75f)
    }
}
