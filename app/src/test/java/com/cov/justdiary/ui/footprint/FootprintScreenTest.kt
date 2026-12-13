package com.cov.justdiary.ui.footprint

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.cov.justdiary.R
import com.cov.justdiary.data.FootprintLayoutDefaults
import com.cov.justdiary.data.WritingStats
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** 足迹 dashboard：默认 6 张卡、合并语义、自定义入口。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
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
}
