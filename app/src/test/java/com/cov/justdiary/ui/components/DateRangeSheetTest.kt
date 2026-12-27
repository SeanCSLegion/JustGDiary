package com.cov.justdiary.ui.components

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.cov.justdiary.R
import com.cov.justdiary.data.TimeRangeKind
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** DateRangeSheet 的 Expressive 外衣不改变快捷范围、Apply、Clear、Dismiss 的回调语义。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-mdpi")
class DateRangeSheetTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun `quick pick clear apply and close keep their callbacks`() {
        val picked = mutableListOf<TimeRangeKind>()
        val applied = mutableListOf<Pair<String, String>>()
        var cleared = 0
        var dismissed = 0
        rule.setContent {
            JustDiaryTheme(themeMode = com.cov.justdiary.model.AppSettings.THEME_LIGHT, dynamicColor = false) {
                DateRangeSheet(
                    initialFrom = "2026-09-30",
                    initialTo = "2026-09-01",
                    onQuickPick = { picked += it },
                    onApply = { from, to -> applied += from to to },
                    onClear = { cleared++ },
                    onDismiss = { dismissed++ },
                )
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText(context.getString(R.string.search_time_title)).assertExists()
        rule.onNodeWithText(context.getString(R.string.search_time_hint)).assertExists()
        rule.onNodeWithText(context.getString(R.string.search_time_week)).performClick()
        rule.waitForIdle()
        assertEquals(listOf(TimeRangeKind.ThisWeek), picked)

        rule.onNodeWithText(context.getString(R.string.search_time_apply)).performClick()
        rule.waitForIdle()
        assertEquals(
            "倒序日期应按现有归一化语义交换后再应用",
            listOf("2026-09-01" to "2026-09-30"),
            applied,
        )

        rule.onNodeWithText(context.getString(R.string.search_time_clear)).performClick()
        rule.waitForIdle()
        assertEquals(1, cleared)

        rule.onNodeWithContentDescription(context.getString(R.string.a11y_close)).performClick()
        rule.waitForIdle()
        assertEquals(1, dismissed)
    }
}
