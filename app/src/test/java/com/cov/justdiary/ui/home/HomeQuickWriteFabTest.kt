package com.cov.justdiary.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.cov.justdiary.R
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.EditBlock
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.ui.components.QuickWriteFabTestTag
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * C6.6：首页 QuickWriteFab 的月/周显示、年隐藏、不可写日隐藏与点击回调。
 *
 * 直接驱动真实 HomeScreen（初始 mode 是 preview/test 的初态注入，之后走同一套状态机）；
 * 纯策略另测 morph / 分栏。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class HomeQuickWriteFabTest {

    @get:Rule
    val rule = createComposeRule()

    private val today = LocalDate.of(2026, 9, 28)
    private val context get() = RuntimeEnvironment.getApplication()

    private fun contentBlocks(): List<EditBlock> {
        val json = ContentFlatten.serializeContent(listOf(ContentPart(text = "Preview entry")))
        return listOf(
            EditBlock(
                id = 1L,
                diaryId = 1L,
                startTimeUtc = 1_790_000_000_000L,
                contentJson = json,
                searchText = "Preview entry",
                createdUtc = 1_790_000_000_000L,
                updatedUtc = 1_790_000_000_000L,
            ),
        )
    }

    private fun setHome(
        initialMode: HomeViewMode = HomeViewMode.MONTH,
        initialSelectedDate: LocalDate = today,
        dayBlocks: List<EditBlock>? = emptyList(),
        onOpenDay: (LocalDate) -> Unit = {},
        onWrite: (LocalDate) -> Unit = {},
        onQuickWrite: (LocalDate) -> Unit = {},
    ) {
        val formats = DateFormats.forContext(context, AppSettings.LANGUAGE_EN)
        rule.setContent {
            JustDiaryTheme {
                HomeScreen(
                    today = today,
                    initialMode = initialMode,
                    initialSelectedDate = initialSelectedDate,
                    flags = emptySet(),
                    showLunar = false,
                    dateFormats = formats,
                    dayBlocks = dayBlocks,
                    onOpenDay = onOpenDay,
                    onWrite = onWrite,
                    onQuickWrite = onQuickWrite,
                )
            }
        }
    }

    private fun fabTexts(): List<String> =
        rule.onNodeWithTag(QuickWriteFabTestTag)
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .map { it.text }

    @Test
    fun `month view shows quick write fab and click calls onQuickWrite with selected date`() {
        var quick: LocalDate? = null
        var opened: LocalDate? = null
        var written: LocalDate? = null
        setHome(
            initialMode = HomeViewMode.MONTH,
            onOpenDay = { opened = it },
            onWrite = { written = it },
            onQuickWrite = { quick = it },
        )

        rule.onNodeWithTag(QuickWriteFabTestTag)
            .assertIsDisplayed()
            .assertHasClickAction()
            .performClick()
        assertEquals(today, quick)
        assertEquals(null, opened)
        assertEquals(null, written)
        assertTrue(fabTexts().contains(context.getString(R.string.index_write)))
    }

    @Test
    fun `month view uses continue writing label when today already has entries`() {
        setHome(dayBlocks = contentBlocks())
        rule.onNodeWithTag(QuickWriteFabTestTag).assertIsDisplayed()
        assertTrue(fabTexts().contains(context.getString(R.string.index_continue_write)))
    }

    @Test
    fun `week view also shows quick write fab and clicks the selected day`() {
        var quick: LocalDate? = null
        setHome(
            initialMode = HomeViewMode.WEEK,
            dayBlocks = contentBlocks(),
            onQuickWrite = { quick = it },
        )

        rule.onNodeWithTag(QuickWriteFabTestTag)
            .assertIsDisplayed()
            .assertHasClickAction()
            .performClick()
        assertEquals(today, quick)
        assertTrue(fabTexts().contains(context.getString(R.string.index_continue_write)))
    }

    @Test
    fun `year view hides quick write fab`() {
        setHome(initialMode = HomeViewMode.YEAR)
        rule.onNodeWithTag(QuickWriteFabTestTag).assertDoesNotExist()
    }

    @Test
    fun `history and future read-only dates hide quick write fab`() {
        setHome(
            initialMode = HomeViewMode.WEEK,
            initialSelectedDate = today.minusDays(1),
            dayBlocks = contentBlocks(),
        )
        rule.onNodeWithTag(QuickWriteFabTestTag).assertDoesNotExist()
    }

    @Test
    fun `future date hides quick write fab even in month view`() {
        setHome(
            initialMode = HomeViewMode.MONTH,
            initialSelectedDate = today.plusDays(1),
        )
        rule.onNodeWithTag(QuickWriteFabTestTag).assertDoesNotExist()
    }

    @Test
    fun `policy hides during morph and year, allows month week and split month`() {
        val todayKey = "2026-09-28"
        assertTrue(homeQuickWriteFabVisible(HomeViewMode.MONTH, false, false, todayKey, todayKey))
        assertTrue(homeQuickWriteFabVisible(HomeViewMode.WEEK, false, false, todayKey, todayKey))
        assertTrue(homeQuickWriteFabVisible(HomeViewMode.MONTH, false, true, todayKey, todayKey))
        assertFalse(homeQuickWriteFabVisible(HomeViewMode.YEAR, false, false, todayKey, todayKey))
        assertFalse(homeQuickWriteFabVisible(HomeViewMode.MONTH, true, false, todayKey, todayKey))
        assertFalse(homeQuickWriteFabVisible(HomeViewMode.WEEK, true, false, todayKey, todayKey))
        assertFalse(homeQuickWriteFabVisible(HomeViewMode.MONTH, false, false, "2026-09-27", todayKey))
    }
}
