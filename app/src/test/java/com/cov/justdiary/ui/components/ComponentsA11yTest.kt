package com.cov.justdiary.ui.components

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.cov.justdiary.R
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** 共享原语的读屏语义：remove 动作名、busy 播报。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ComponentsA11yTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = RuntimeEnvironment.getApplication()
    private fun str(id: Int, vararg args: Any): String = context.getString(id, *args)

    @Test
    fun `input pill exposes a localized remove action label`() {
        var removed = 0
        rule.setContent {
            JustDiaryTheme {
                InputPill(text = "Morning", onRemove = { removed++ })
            }
        }

        val chip = rule.onNode(hasText("Morning") and hasClickAction())
        assertEquals(
            str(R.string.a11y_remove_item, "Morning"),
            chip.fetchSemanticsNode().config.getOrNull(SemanticsActions.OnClick)?.label,
        )
        chip.performClick()
        assertEquals("带标签的点击仍要执行原 onRemove", 1, removed)
    }

    @Test
    fun `busy overlay text is a polite live region and keeps its pane title`() {
        rule.setContent {
            JustDiaryTheme {
                BusyOverlay(text = "Exporting backup", visible = true)
            }
        }

        val textNode = rule.onNodeWithText("Exporting backup").fetchSemanticsNode()
        assertEquals(
            "导入 / 导出完成等异步状态需要读屏主动播报",
            LiveRegionMode.Polite,
            textNode.config.getOrNull(SemanticsProperties.LiveRegion),
        )
        rule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Exporting backup"),
        ).assertExists()
    }
}
