package com.cov.justdiary.ui.root

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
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

/**
 * Expressive 悬浮底部导航：四个入口都可达，点击切换与选中语义正确。
 * 视觉裁切由 C31 截图基线覆盖。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class ExpressiveNavigationBarTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = RuntimeEnvironment.getApplication()
    private fun label(tab: AppTab): String = context.getString(tab.labelRes)

    @Test
    fun `all four destinations are visible tab items and clicking moves selection`() {
        var selected by mutableStateOf(AppTab.Home)
        rule.setContent {
            JustDiaryTheme {
                ExpressiveNavigationBar(
                    selected = selected,
                    onSelect = { selected = it },
                )
            }
        }

        AppTab.entries.forEach { tab ->
            rule.onNode(hasText(label(tab)) and hasClickAction())
                .assertExists()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
        }
        val home = rule.onNode(hasText(label(AppTab.Home)) and hasClickAction())
        home.assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))

        rule.onNode(hasText(label(AppTab.Settings)) and hasClickAction()).performClick()
        rule.runOnIdle { assertEquals(AppTab.Settings, selected) }
        rule.onNode(hasText(label(AppTab.Settings)) and hasClickAction())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        rule.onNode(hasText(label(AppTab.Home)) and hasClickAction())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
    }
}
