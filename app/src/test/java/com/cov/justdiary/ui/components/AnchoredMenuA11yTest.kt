package com.cov.justdiary.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createComposeRule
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

/** 编辑器轻量浮层的读屏入口：菜单有 paneTitle，遮罩有关闭动作名。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AnchoredMenuA11yTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun `menu exposes pane title and labels its dismiss scrim`() {
        var dismissed = 0
        rule.setContent {
            JustDiaryTheme {
                Box(Modifier.fillMaxSize()) {
                    AnchoredMenu(
                        expanded = true,
                        onDismiss = { dismissed++ },
                        paneTitle = "Card actions",
                    ) {
                        AnchoredMenuItem(label = "Remove card", selected = false, onClick = {})
                    }
                }
            }
        }

        rule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Card actions"),
        ).assertExists()

        val closeLabel = context.getString(R.string.a11y_close)
        val scrim = SemanticsMatcher("OnClick label = $closeLabel") { node ->
            node.config.getOrNull(SemanticsActions.OnClick)?.label == closeLabel
        }
        val scrimNode = rule.onNode(scrim)
        scrimNode.assertExists().performClick()
        assertEquals("点遮罩仍然关闭菜单", 1, dismissed)
    }
}
