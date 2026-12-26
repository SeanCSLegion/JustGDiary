package com.cov.justdiary.ui.components

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.cov.justdiary.R
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** DateRangeSheet 的日期字段：标签 + 当前值绑定成一个可点击节点。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DateRangeFieldA11yTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun `date field description contains its label and value`() {
        rule.setContent {
            JustDiaryTheme {
                RangeDayField(
                    label = "From",
                    value = "2026-09-01",
                    onValueChange = {},
                )
            }
        }

        val description = context.getString(R.string.a11y_date_field, "From", "2026-09-01")
        val field = rule.onNodeWithContentDescription(description)
        field.assertExists()
        assertEquals(
            context.getString(R.string.search_time_pick),
            field.fetchSemanticsNode().config.getOrNull(SemanticsActions.OnClick)?.label,
        )
        // 可见标签仍在正文语义树里；被描述关联的字段本身仍可点。
        rule.onNodeWithText("From").assertExists()
    }

    @Test
    fun `empty date field still names the pick action`() {
        rule.setContent {
            JustDiaryTheme {
                RangeDayField(label = "To", value = "", onValueChange = {})
            }
        }

        val pick = context.getString(R.string.search_time_pick)
        rule.onNodeWithContentDescription(
            context.getString(R.string.a11y_date_field, "To", pick),
        ).assertExists()
    }
}
