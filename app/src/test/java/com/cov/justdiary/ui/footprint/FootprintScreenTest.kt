package com.cov.justdiary.ui.footprint

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.data.MonthBucket
import com.cov.justdiary.data.MonthlyBest
import com.cov.justdiary.data.WritingStats
import com.cov.justdiary.model.AppSettings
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

/** 足迹 Expressive：固定六卡 bento、固定 8 桶、无自定义入口、空态与旧布局键无关。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h2400dp-mdpi")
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
        byHour = listOf(
            0, 0, 0, 0, 0, 1, 3, 6, 9, 12, 8, 5,
            4, 3, 4, 5, 7, 10, 12, 8, 5, 3, 1, 0,
        ),
        byWeekday = listOf(8, 12, 15, 10, 18, 9, 7),
        byMonth = List(12) { index ->
            MonthBucket(
                year = 2025 + (index + 9) / 12,
                month = (index + 9) % 12 + 1,
                days = 4 + (index * 3) % 10,
                blocks = 8 + index,
            )
        },
        monthlyBest = MonthlyBest(
            bestMonth = 9,
            bestValue = 14.0,
            worstMonth = 2,
            worstValue = 5.0,
            yearsCovered = 3,
            insufficientSample = false,
            averageDaysPerMonth = 9.6,
        ),
        thisMonthDays = 9,
        thisMonthBlocks = 12,
        recent28 = List(28) { it % 4 != 0 },
    )

    private fun setContent(
        stats: WritingStats = this.stats,
        fontScale: Float = 1f,
        rebuilding: Boolean = false,
    ) {
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                    Box(Modifier.size(360.dp, 2400.dp)) {
                        FootprintScreen(
                            stats = stats,
                            rebuilding = rebuilding,
                            appLanguage = AppSettings.LANGUAGE_EN,
                            weekStart = AppSettings.WEEK_START_MONDAY,
                        )
                    }
                }
            }
        }
    }

    private fun bounds(tag: String) =
        rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    @Test
    fun `all six fixed cards are present in the designed order`() {
        setContent()
        val tags = FootprintCard.entries.map(::footprintCardTestTag)
        tags.forEach { rule.onNodeWithTag(it).assertExists() }
        val tops = tags.map { bounds(it).top }
        assertEquals(tops.sorted(), tops)
        assertEquals(
            listOf(
                "footprint_card_Overview",
                "footprint_card_Streak",
                "footprint_card_MonthlyBest",
                "footprint_card_TimeOfDay",
                "footprint_card_Weekday",
                "footprint_card_Monthly",
            ),
            tags,
        )
    }

    @Test
    fun `base heights are fixed and there is no user layout state`() {
        assertEquals(4, FootprintCard.Monthly.span)
        assertEquals(260.dp, FootprintCard.Overview.baseHeight)
        assertEquals(252.dp, FootprintCard.Streak.baseHeight)
        assertEquals(252.dp, FootprintCard.MonthlyBest.baseHeight)
        assertEquals(286.dp, FootprintCard.TimeOfDay.baseHeight)
        assertEquals(286.dp, FootprintCard.Weekday.baseHeight)
        assertEquals(280.dp, FootprintCard.Monthly.baseHeight)
    }

    @Test
    fun `cards have no click or custom actions and no custom layout entry remains`() {
        setContent()
        FootprintCard.entries.forEach { card ->
            val node = rule.onNodeWithTag(footprintCardTestTag(card)).fetchSemanticsNode()
            assertFalse(
                "${card.name} 不应可点击",
                SemanticsActions.OnClick in node.config,
            )
            assertFalse(
                "${card.name} 不应带自定义无障碍动作",
                SemanticsActions.CustomActions in node.config,
            )
        }
        rule.onNodeWithText(context.getString(R.string.footprint_title)).assertExists()
        rule.onAllNodesWithText("Customize").assertCountEquals(0)
        rule.onAllNodesWithText("Restore defaults").assertCountEquals(0)
    }

    @Test
    fun `cards expose merged summaries covering the new visible values`() {
        setContent()
        val overview = rule.onNodeWithTag(footprintCardTestTag(FootprintCard.Overview))
            .fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription].joinToString(" ")
        assertTrue(overview.contains("128 days"))
        assertTrue(overview.contains("342 entries"))
        assertTrue(overview.contains("86420 characters"))
        assertTrue(overview.contains("Distinct places: 18"))
        assertTrue(overview.contains("entries this month: 12"))
        assertTrue(overview.contains("characters per day: 675"))

        val streak = rule.onNodeWithTag(footprintCardTestTag(FootprintCard.Streak))
            .fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription].joinToString(" ")
        assertTrue(streak.contains("current 6 days"))
        assertTrue(streak.contains("longest 21 days"))
        assertTrue(streak.contains("Recent 28 days: 21 days with entries"))
    }

    @Test
    fun `cards are not clickable and expose one summary each`() {
        setContent()
        rule.onNodeWithContentDescription(
            context.getString(
                R.string.footprint_a11y_overview,
                128, 342, 86420, 57, 23,
            ),
            substring = true,
        ).assertIsDisplayed()
        rule.onNodeWithContentDescription(
            context.getString(R.string.footprint_a11y_streak, 6, 21),
            substring = true,
        ).assertExists()
    }

    @Test
    fun `empty stats keep all six cards with zero values and empty charts`() {
        setContent(stats = FootprintViewModel.EMPTY_STATS)
        FootprintCard.entries.forEach { card ->
            rule.onNodeWithTag(footprintCardTestTag(card)).assertExists()
        }
        rule.onAllNodesWithText(
            context.getString(R.string.footprint_empty_chart),
            useUnmergedTree = true,
        )
            .assertCountEquals(4)
        rule.onAllNodesWithContentDescription("0 days", substring = true)
            .assertCountEquals(3)
    }

    @Test
    fun `old local layout preferences do not affect the fixed page`() {
        context.getSharedPreferences("footprint_layout", Context.MODE_PRIVATE)
            .edit()
            .putString(
                "layout_v1",
                """{"version":1,"cards":[{"id":"Monthly","visible":false,"width":4,"height":4}]}""",
            )
            .commit()
        setContent()
        val tops = FootprintCard.entries.map { bounds(footprintCardTestTag(it)).top }
        assertEquals(tops.sorted(), tops)
        rule.onAllNodesWithText("Customize").assertCountEquals(0)
        rule.onNodeWithTag(footprintCardTestTag(FootprintCard.Monthly)).assertExists()
    }

    @Test
    fun `time of day always aggregates into eight three hour buckets`() {
        val buckets = timeOfDayBuckets(
            WritingStats(byHour = (0 until 24).map { it + 1 }),
        )
        assertEquals(8, buckets.size)
        assertEquals(listOf(6, 15, 24, 33, 42, 51, 60, 69), buckets)
    }

    @Test
    fun `normal type keeps paired cards side by side and equal height`() {
        setContent()
        val streak = bounds(footprintCardTestTag(FootprintCard.Streak))
        val best = bounds(footprintCardTestTag(FootprintCard.MonthlyBest))
        assertEquals(streak.top, best.top, 0.5f)
        assertTrue(streak.right <= best.left)
        assertEquals(streak.height, best.height, 0.5f)
    }

    @Test
    fun `all adjacent footprint cards use the 16dp settings section gap`() {
        setContent()
        val overview = bounds(footprintCardTestTag(FootprintCard.Overview))
        val streak = bounds(footprintCardTestTag(FootprintCard.Streak))
        val best = bounds(footprintCardTestTag(FootprintCard.MonthlyBest))
        val time = bounds(footprintCardTestTag(FootprintCard.TimeOfDay))
        val weekday = bounds(footprintCardTestTag(FootprintCard.Weekday))
        val monthly = bounds(footprintCardTestTag(FootprintCard.Monthly))

        val density = context.resources.displayMetrics.density
        fun assertGap(label: String, expectedDp: Float, actualPx: Float) {
            assertEquals(
                "$label（实际 ${actualPx / density}dp）",
                expectedDp * density,
                actualPx,
                0.75f * density,
            )
        }

        assertGap("累计 → 连续记录行", 16f, streak.top - overview.bottom)
        assertGap("连续记录 → 月度之最", 16f, best.left - streak.right)
        assertGap("连续记录行 → 写作时段行", 16f, time.top - streak.bottom)
        assertGap("写作时段 → 星期分布", 16f, weekday.left - time.right)
        assertGap("写作时段行 → 最近 12 个月", 16f, monthly.top - time.bottom)
    }

    @Test
    fun `large text switches paired cards to one equal-order column`() {
        setContent(fontScale = 2f)
        val streak = bounds(footprintCardTestTag(FootprintCard.Streak))
        val best = bounds(footprintCardTestTag(FootprintCard.MonthlyBest))
        assertEquals(streak.left, best.left, 0.5f)
        assertTrue(streak.bottom <= best.top + 0.5f)
        val time = bounds(footprintCardTestTag(FootprintCard.TimeOfDay))
        val weekday = bounds(footprintCardTestTag(FootprintCard.Weekday))
        assertEquals(time.left, weekday.left, 0.5f)
        assertTrue(time.bottom <= weekday.top + 0.5f)
    }

    @Test
    fun `footprint layout store and layout state classes are gone`() {
        listOf(
            "com.cov.justdiary.service.FootprintLayoutStore",
            "com.cov.justdiary.data.FootprintLayout",
            "com.cov.justdiary.data.FootprintLayoutDefaults",
            "com.cov.justdiary.data.FootprintCardConfig",
            "com.cov.justdiary.data.FootprintCardId",
        ).forEach { name ->
            var found = false
            try {
                Class.forName(name)
                found = true
            } catch (_: ClassNotFoundException) {
                // expected
            }
            assertFalse("$name 应已移除", found)
        }
    }
}
