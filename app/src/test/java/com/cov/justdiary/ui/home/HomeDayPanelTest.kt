package com.cov.justdiary.ui.home

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.cov.justdiary.R
import com.cov.justdiary.model.DateUtil
import com.cov.justdiary.model.EditBlock
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * 首页当日面板：条目卡仍进入阅读；按用户确认，面板底部不再出现与 FAB 重复的写作 CTA。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HomeDayPanelTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = RuntimeEnvironment.getApplication()
    private fun str(id: Int): String = context.getString(id)

    private val today: LocalDate = LocalDate.of(2026, 9, 28)

    private fun block() = EditBlock(
        id = 1L,
        diaryId = 1L,
        startTimeUtc = 1_790_000_000_000L,
        contentJson = """{"parts":[{"style":"body","text":"已经写过的一条"}],"v":3}""",
        searchText = "已经写过的一条",
        createdUtc = 1_790_000_000_000L,
        updatedUtc = 1_790_000_000_000L,
    )

    private fun panel(blocks: List<EditBlock>?, onOpenDay: () -> Unit = {}) {
        rule.setContent {
            DayPanel(
                blocks = blocks,
                selectedDate = today,
                todayKey = DateUtil.dayKeyOf(today),
                dateFormats = null,
                showTime = true,
                imageLoader = { null },
                onOpenDay = onOpenDay,
                onToday = null,
                showHeader = false,
            )
        }
    }

    @Test
    fun `tapping a day card still opens the reading route`() {
        var opened = 0
        panel(blocks = listOf(block()), onOpenDay = { opened++ })

        rule.onNode(hasText("已经写过的一条") and hasClickAction()).performClick()

        assertEquals("条目卡仍进入阅读态", 1, opened)
    }

    @Test
    fun `today panel with content has no duplicate bottom write CTA`() {
        panel(blocks = listOf(block()))

        rule.onAllNodesWithText(str(R.string.index_continue_write)).assertCountEquals(0)
        rule.onAllNodesWithText(str(R.string.index_write)).assertCountEquals(0)
    }

    @Test
    fun `today empty panel has no bottom write CTA`() {
        panel(blocks = emptyList())

        rule.onAllNodesWithText(str(R.string.index_write)).assertCountEquals(0)
        rule.onAllNodesWithText(str(R.string.index_continue_write)).assertCountEquals(0)
        rule.onNodeWithText(str(R.string.index_day_empty)).assertExists()
    }

    @Test
    fun `a past day shows no write entry at all`() {
        var opened = 0
        rule.setContent {
            DayPanel(
                blocks = emptyList(),
                selectedDate = today.minusDays(1),
                todayKey = DateUtil.dayKeyOf(today),
                dateFormats = null,
                showTime = true,
                imageLoader = { null },
                onOpenDay = { opened++ },
                onToday = null,
                showHeader = false,
            )
        }

        rule.onAllNodesWithText(str(R.string.index_write)).assertCountEquals(0)
        rule.onAllNodesWithText(str(R.string.index_continue_write)).assertCountEquals(0)
        assertEquals(0, opened)
    }

    @Test
    fun `loading state never exposes a write entry`() {
        panel(blocks = null)

        rule.onAllNodesWithText(str(R.string.index_write)).assertCountEquals(0)
        rule.onAllNodesWithText(str(R.string.index_continue_write)).assertCountEquals(0)
    }
}
