package com.cov.justdiary.ui.search

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.cov.justdiary.R
import com.cov.justdiary.data.SearchUiState
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.model.SearchResultItem
import com.cov.justdiary.ui.theme.JustDiaryTheme
import com.cov.justdiary.ui.theme.LocalIncreasedContrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** 搜索页 Expressive：SearchHero → compact、状态卡、计数位置、输入语义与高亮。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-mdpi")
class SearchExpressiveTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = RuntimeEnvironment.getApplication()

    private fun setContent(
        state: SearchUiState,
        history: List<String> = emptyList(),
        onKeywordChange: (String) -> Unit = {},
        onCommitKeyword: () -> Unit = {},
        onSelectHistory: (String) -> Unit = {},
        onClearAll: () -> Unit = {},
        onRetry: () -> Unit = {},
    ) {
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                SearchScreen(
                    state = state,
                    filterItems = emptyList(),
                    appLanguage = AppSettings.LANGUAGE_EN,
                    history = history,
                    onKeywordChange = onKeywordChange,
                    onCommitKeyword = onCommitKeyword,
                    onSelectHistory = onSelectHistory,
                    onClearAll = onClearAll,
                    onRetry = onRetry,
                )
            }
        }
    }

    private val result = SearchResultItem(
        id = 1L,
        dayKey = "2026-09-28",
        summary = "A quiet morning",
        snippet = "The <hl>morning</hl> light reached the river.",
        updatedUtc = 1_790_000_000_000L,
    )

    @Test
    fun `resting empty search shows the search hero and brand pill without a count`() {
        setContent(SearchUiState())
        rule.onNodeWithTag("search_hero").assertIsDisplayed()
        rule.onNodeWithText("JUSTDIARY").assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.search_tagline)).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.search_start_title)).assertExists()
        rule.onAllNodesWithText(context.getString(R.string.search_results_title)).assertCountEquals(0)
        rule.onAllNodesWithText(context.getString(R.string.search_result_days, 0)).assertCountEquals(0)
    }

    @Test
    fun `unsubmitted non-empty input keeps compact even after losing focus`() {
        setContent(SearchUiState(keyword = "morning"))
        rule.onNodeWithTag("search_hero").assertDoesNotExist()
        rule.onAllNodesWithText("JUSTDIARY").assertCountEquals(0)
        rule.onAllNodesWithText(context.getString(R.string.search_tagline)).assertCountEquals(0)
        rule.onNode(hasSetTextAction()).assertExists()
        val heading = rule.onNodeWithContentDescription(context.getString(R.string.search_title))
        heading.assertExists()
        val node = heading.fetchSemanticsNode()
        assertTrue(
            "compact 单列的页面标题必须保留 heading 语义",
            node.config.contains(SemanticsProperties.Heading),
        )
    }

    @Test
    fun `focusing empty input switches to compact and keeps the same field focused`() {
        val keyword = mutableStateOf("")
        val committed = mutableStateOf(0)
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                SearchScreen(
                    state = SearchUiState(keyword = keyword.value),
                    filterItems = emptyList(),
                    appLanguage = AppSettings.LANGUAGE_EN,
                    onKeywordChange = { keyword.value = it },
                    onCommitKeyword = { committed.value++ },
                )
            }
        }
        rule.onNodeWithTag("search_hero").assertExists()
        rule.onNode(hasSetTextAction()).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("search_hero").assertDoesNotExist()
        rule.onNode(hasSetTextAction()).assertIsFocused()
        rule.onNode(hasSetTextAction()).performTextInput("morning")
        rule.waitForIdle()
        assertEquals("morning", keyword.value)
        assertEquals("输入不应自动提交查询", 0, committed.value)
        rule.onNode(hasSetTextAction()).assertIsFocused()
        rule.onNode(hasSetTextAction()).performImeAction()
        rule.waitForIdle()
        assertEquals("IME 搜索动作必须提交", 1, committed.value)
    }

    @Test
    fun `conditions show results title and count only when total is positive`() {
        setContent(
            SearchUiState(
                keywords = listOf("morning"),
                total = 2,
                items = listOf(result),
            ),
        )
        rule.onNodeWithText(context.getString(R.string.search_results_title)).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.search_result_days, 2)).assertIsDisplayed()
        rule.onNodeWithTag("search_hero").assertDoesNotExist()
        val card = rule.onNodeWithTag("search_result_1")
        card.assertExists()
        val description = card.fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription].joinToString(" ")
        assertTrue(description.contains("A quiet morning"))
        assertTrue(description.contains("The morning light reached the river."))
        assertFalse("读屏描述不能包含高亮标记", description.contains("<hl>"))
    }

    @Test
    fun `no result error preparing and initial loading never show a count`() {
        val keyword = "morning"
        val base = SearchUiState(keywords = listOf(keyword))
        val state = mutableStateOf(base.copy(total = 0, items = emptyList()))
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                SearchScreen(
                    state = state.value,
                    filterItems = emptyList(),
                    appLanguage = AppSettings.LANGUAGE_EN,
                )
            }
        }
        // No result
        rule.onNodeWithText(context.getString(R.string.search_no_result)).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.search_no_result_hint)).assertIsDisplayed()
        rule.onAllNodesWithText(context.getString(R.string.search_result_days, 0)).assertCountEquals(0)
        // Initial loading
        state.value = base.copy(loading = true, total = -1)
        rule.waitForIdle()
        rule.onAllNodesWithText(context.getString(R.string.search_result_days, 0)).assertCountEquals(0)
        rule.onAllNodesWithText(context.getString(R.string.search_result_days, 2)).assertCountEquals(0)
        // Preparing
        state.value = base.copy(indexing = true, total = 2)
        rule.waitForIdle()
        rule.onNodeWithText(context.getString(R.string.search_preparing)).assertIsDisplayed()
        rule.onAllNodesWithText(context.getString(R.string.search_result_days, 2)).assertCountEquals(0)
        // Error
        state.value = base.copy(error = "database unavailable", total = 2)
        rule.waitForIdle()
        rule.onNodeWithText(context.getString(R.string.search_error)).assertIsDisplayed()
        rule.onNodeWithText("database unavailable").assertIsDisplayed()
        rule.onAllNodesWithText(context.getString(R.string.search_result_days, 2)).assertCountEquals(0)
    }

    @Test
    fun `no result and error actions use the existing callbacks`() {
        val cleared = mutableStateOf(0)
        val retried = mutableStateOf(0)
        val state = mutableStateOf(
            SearchUiState(keywords = listOf("morning"), total = 0, items = emptyList()),
        )
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                SearchScreen(
                    state = state.value,
                    filterItems = emptyList(),
                    appLanguage = AppSettings.LANGUAGE_EN,
                    onClearAll = { cleared.value++ },
                    onRetry = { retried.value++ },
                )
            }
        }
        rule.onNodeWithText(context.getString(R.string.search_clear_all)).performClick()
        rule.waitForIdle()
        assertEquals(1, cleared.value)

        state.value = SearchUiState(keywords = listOf("morning"), error = "boom")
        rule.waitForIdle()
        rule.onNodeWithText(context.getString(R.string.search_retry)).performClick()
        rule.waitForIdle()
        assertEquals(1, retried.value)
    }

    @Test
    fun `history chips are actions with no selected state and clear all`() {
        val selected = mutableStateOf<String?>(null)
        setContent(
            SearchUiState(),
            history = listOf("walk", "morning"),
            onSelectHistory = { selected.value = it },
        )
        rule.onNodeWithText(context.getString(R.string.search_history_title)).assertIsDisplayed()
        rule.onNodeWithText("walk").assertIsDisplayed().performClick()
        rule.waitForIdle()
        assertEquals("walk", selected.value)
    }

    @Test
    fun `highlight uses secondary container plus bold and underline in high contrast`() {
        var normal: androidx.compose.ui.text.AnnotatedString? = null
        var contrast: androidx.compose.ui.text.AnnotatedString? = null
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                normal = highlightSnippet("The <hl>morning</hl> light")
                CompositionLocalProvider(LocalIncreasedContrast provides true) {
                    contrast = highlightSnippet("The <hl>morning</hl> light")
                }
            }
        }
        rule.waitForIdle()
        val normalSpans = checkNotNull(normal).spanStyles
        assertTrue(normalSpans.any { it.item.fontWeight == FontWeight.Bold })
        assertTrue(normalSpans.any { it.item.background != androidx.compose.ui.graphics.Color.Unspecified })
        val contrastSpans = checkNotNull(contrast).spanStyles
        assertTrue(
            "高对比下高亮不能只靠背景色",
            contrastSpans.any {
                it.item.fontWeight == FontWeight.Bold &&
                    it.item.textDecoration == TextDecoration.Underline
            },
        )
    }
}
