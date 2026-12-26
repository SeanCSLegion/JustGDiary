package com.cov.justdiary.ui.footprint

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.data.FootprintCardId
import com.cov.justdiary.data.FootprintLayoutDefaults
import com.cov.justdiary.data.WritingStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** 足迹 dashboard：默认 6 张卡、合并语义、自定义入口。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-mdpi")
class FootprintScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = RuntimeEnvironment.getApplication()

    private val stats = WritingStats(
        totalDays = 128,
        totalBlocks = 342,
        totalChars = 86420,
        totalImages = 57,
        totalLocations = 23,
        distinctPlaces = 18,
        currentStreak = 6,
        longestStreak = 21,
        thisMonthDays = 9,
        thisMonthBlocks = 12,
    )

    private fun setContent(onCustomize: (Boolean) -> Unit = {}) {
        rule.setContent {
            FootprintScreen(
                stats = stats,
                layout = FootprintLayoutDefaults.DEFAULT,
                appLanguage = "en",
                onCustomize = onCustomize,
            )
        }
    }

    @Test
    fun `the default dashboard shows the cards`() {
        setContent()
        // 卡片是合并语义节点，标题文本不再单独可查；用卡片摘要确认前两张卡都在。
        rule.onNodeWithContentDescription(
            context.getString(R.string.footprint_a11y_overview, 128, 342, 86420, 57, 23),
        ).assertIsDisplayed()
        rule.onNodeWithContentDescription(
            context.getString(R.string.footprint_a11y_streak, 6, 21),
        ).assertIsDisplayed()
    }

    @Test
    fun `cards expose one merged summary for screen readers`() {
        setContent()
        rule.onNodeWithContentDescription(
            context.getString(
                R.string.footprint_a11y_overview,
                128, 342, 86420, 57, 23,
            ),
        ).assertIsDisplayed()
    }

    @Test
    fun `the customize button reports its action`() {
        var opened = false
        setContent(onCustomize = { opened = it })
        rule.onNodeWithContentDescription(context.getString(R.string.footprint_customize)).performClick()
        assert(opened)
    }

    private val streakSummary = "Streak: current 6 days, longest 21 days"
    private val overviewSummary = "Totals: 128 days, 342 entries, 86420 characters, 57 images, 23 places"

    @Test
    fun `edit mode offers a done button and inline hint instead of a sheet`() {
        var opened = true
        rule.setContent {
            FootprintScreen(
                stats = stats,
                layout = FootprintLayoutDefaults.DEFAULT,
                appLanguage = "en",
                customizing = true,
                onCustomize = { opened = it },
            )
        }
        rule.onNodeWithText(context.getString(R.string.footprint_edit_hint)).assertIsDisplayed()
        rule.onNodeWithContentDescription(context.getString(R.string.footprint_done)).performClick()
        assertEquals(false, opened)
    }

    @Test
    fun `edit mode exposes drag alternatives as card custom actions`() {
        val layoutState = mutableStateOf(FootprintLayoutDefaults.DEFAULT)
        val moved = mutableListOf<Pair<FootprintCardId, FootprintCardId>>()
        val toggled = mutableListOf<FootprintCardId>()
        val resized = mutableListOf<Triple<FootprintCardId, Int, Int>>()
        rule.setContent {
            val state = remember { mutableStateOf(FootprintLayoutDefaults.DEFAULT) }
            layoutState.value = state.value
            FootprintScreen(
                stats = stats,
                layout = state.value,
                appLanguage = "en",
                customizing = true,
                onToggleCard = { toggled += it },
                onSetCardSize = { id, width, height ->
                    resized += Triple(id, width, height)
                    state.value = FootprintLayoutDefaults.setSize(state.value, id, width, height)
                },
                onMoveCardTo = { id, target ->
                    moved += id to target
                    state.value = FootprintLayoutDefaults.moveTo(state.value, id, target)
                },
            )
        }

        fun actions() = rule.onNodeWithContentDescription(streakSummary)
            .fetchSemanticsNode().config[SemanticsActions.CustomActions]

        val labels = actions().map { it.label }
        assertTrue("缺少下移动作：$labels", "Move down" in labels)
        assertTrue("缺少改尺寸动作：$labels", "Resize to 2×4" in labels)
        assertTrue("缺少隐藏动作：$labels", "Hide Streak" in labels)

        actions().first { it.label == "Move down" }.action()
        assertEquals(FootprintCardId.Streak to FootprintCardId.MonthlyBest, moved.last())
        rule.waitForIdle()
        actions().first { it.label == "Resize to 2×4" }.action()
        assertEquals(Triple(FootprintCardId.Streak, 2, 4), resized.last())
        rule.waitForIdle()
        actions().first { it.label == "Hide Streak" }.action()
        assertEquals(FootprintCardId.Streak, toggled.last())
    }

    @Test
    fun `long press dragging a card onto another reorders the page immediately`() {
        val layoutState = mutableStateOf(FootprintLayoutDefaults.DEFAULT)
        rule.setContent {
            val state = remember { mutableStateOf(FootprintLayoutDefaults.DEFAULT) }
            layoutState.value = state.value
            FootprintScreen(
                stats = stats,
                layout = state.value,
                appLanguage = "en",
                customizing = true,
                onMoveCardTo = { id, target ->
                    state.value = FootprintLayoutDefaults.moveTo(state.value, id, target)
                },
            )
        }

        val from = rule.onNodeWithContentDescription(streakSummary)
        val to = rule.onNodeWithContentDescription(overviewSummary)
        val fromBounds = from.fetchSemanticsNode().boundsInRoot
        val target = to.fetchSemanticsNode().boundsInRoot.center - fromBounds.topLeft
        from.performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 150)
            moveTo(target)
            advanceEventTime(100)
            up()
        }
        rule.waitForIdle()

        assertEquals(
            "拖到 Overview 上松手后应排到它前面",
            listOf(
                FootprintCardId.Streak, FootprintCardId.Overview, FootprintCardId.MonthlyBest,
                FootprintCardId.TimeOfDay, FootprintCardId.Weekday, FootprintCardId.Monthly,
            ),
            layoutState.value.cards.map { it.id },
        )
    }

    @Test
    fun `dragging the corner handle changes the card to its next allowed size`() {
        val layoutState = mutableStateOf(FootprintLayoutDefaults.DEFAULT)
        rule.setContent {
            val state = remember { mutableStateOf(FootprintLayoutDefaults.DEFAULT) }
            layoutState.value = state.value
            FootprintScreen(
                stats = stats,
                layout = state.value,
                appLanguage = "en",
                customizing = true,
                onSetCardSize = { id, width, height ->
                    state.value = FootprintLayoutDefaults.setSize(state.value, id, width, height)
                },
            )
        }

        val density = context.resources.displayMetrics.density
        val start = rule.onNodeWithContentDescription(streakSummary)
        start.performTouchInput {
            down(bottomRight - Offset(20f * density, 20f * density))
            // 第一段只用来越过 touch slop（onDragStart 取的是越过后的位置）；
            // 第二段才是手柄看到的真实拖动距离。
            moveBy(Offset(30f * density, 30f * density))
            advanceEventTime(20)
            moveBy(Offset(50f * density, 50f * density))
            advanceEventTime(20)
            up()
        }
        rule.waitForIdle()

        val resized = layoutState.value.config(FootprintCardId.Streak)!!
        assertEquals(2, resized.width)
        assertEquals("2×2 拖角标下一档应为 2×4", 4, resized.height)
    }

    @Test
    fun `hidden cards can be brought back from the inline edit footer`() {
        val layoutState = mutableStateOf(
            FootprintLayoutDefaults.DEFAULT.copy(
                cards = FootprintLayoutDefaults.DEFAULT.cards.map {
                    it.copy(visible = it.id == FootprintCardId.Overview)
                },
            ),
        )
        val toggled = mutableListOf<FootprintCardId>()
        rule.setContent {
            val state = remember { mutableStateOf(layoutState.value) }
            layoutState.value = state.value
            FootprintScreen(
                stats = stats,
                layout = state.value,
                appLanguage = "en",
                customizing = true,
                onToggleCard = { id ->
                    toggled += id
                    state.value = FootprintLayoutDefaults.toggle(state.value, id)
                },
            )
        }

        rule.onNode(hasScrollAction()).performScrollToNode(
            hasContentDescription("Show Best months"),
        )
        rule.onNodeWithContentDescription("Show Best months").performClick()
        assertEquals(FootprintCardId.MonthlyBest, toggled.last())
    }

    @Test
    fun `default fonts keep card heights while large text raises them`() {
        assertEquals(140.dp, footprintCardHeightFor(units = 2, fontScale = 1f))
        assertEquals(292.dp, footprintCardHeightFor(units = 4, fontScale = 1f))
        assertEquals(140.dp, footprintCardHeightFor(units = 2, fontScale = 1.49f))
        assertEquals(380.dp, footprintCardHeightFor(units = 2, fontScale = 1.5f))
        assertEquals(380.dp, footprintCardHeightFor(units = 2, fontScale = 2f))
        assertEquals(540.dp, footprintCardHeightFor(units = 4, fontScale = 2f))
    }
}
