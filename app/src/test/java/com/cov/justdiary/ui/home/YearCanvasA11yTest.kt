package com.cov.justdiary.ui.home

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 年历标题/生肖的独立语义，以及隐藏月流 header 不进入语义树。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class YearCanvasA11yTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `year title is a heading and zodiac stays separate from twelve month cards`() {
        rule.setContent {
            JustDiaryTheme {
                YearCanvas(
                    year = 2026,
                    selectedMonth = 9,
                    selectedKey = "2026-09-28",
                    todayKey = "2026-09-28",
                    flags = setOf("2026-09-28"),
                    weekStart = AppSettings.WEEK_START_MONDAY,
                    onMonthClick = {},
                    yearTitle = "2026",
                    zodiacLabel = "丙午马年",
                    monthLabel = { "${it.monthValue}月" },
                    modifier = Modifier.size(360.dp, 800.dp),
                )
            }
        }

        rule.onNodeWithContentDescription("2026").assertExists().assert(isHeading())
        rule.onNodeWithContentDescription("丙午马年").assertExists()
        rule.onAllNodes(hasClickAction() and hasContentDescription("月", substring = true))
            .assertCountEquals(12)
    }

    @Test
    fun `hidden month flow header is removed from the semantics tree`() {
        val layout = MonthFlowLayout.of(AppSettings.WEEK_START_MONDAY, rowH = 96f)
        val resetMonth = 202609
        rule.setContent {
            JustDiaryTheme {
                MonthFlow(
                    layout = layout,
                    viewportH = 500f,
                    widthDp = 360f,
                    heightDp = 600f,
                    titleHeight = 72f,
                    weekdayHeight = 30f,
                    weekStart = AppSettings.WEEK_START_MONDAY,
                    selectedKey = "2026-09-28",
                    todayKey = "2026-09-28",
                    flags = emptySet(),
                    showLunar = false,
                    initialOffsetDp = layout.restOffset(resetMonth) ?: 0f,
                    resetKey = layout,
                    resetMonthKey = resetMonth,
                    jump = null,
                    enabled = false,
                    visible = false,
                    onDayTap = { _, _ -> },
                    onTopMonthChange = {},
                    onSettle = {},
                    titleText = { "Hidden Month Title" },
                    labelText = { "Hidden Month Label" },
                    modifier = Modifier.size(360.dp, 600.dp),
                )
            }
        }

        rule.onNodeWithText("Hidden Month Title").assertDoesNotExist()
    }
}
