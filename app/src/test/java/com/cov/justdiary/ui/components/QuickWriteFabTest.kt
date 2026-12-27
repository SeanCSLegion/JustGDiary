package com.cov.justdiary.ui.components

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** C6.6：共享 QuickWriteFab 的 48dp 触控目标、单次标签、装饰图标与点击。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class QuickWriteFabTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `fab exposes one label, decorative icon, click action and 48dp target`() {
        var clicks = 0
        rule.setContent {
            JustDiaryTheme {
                QuickWriteFab(label = "Write", onClick = { clicks++ })
            }
        }

        val node = rule.onNodeWithTag(QuickWriteFabTestTag)
            .assertIsDisplayed()
            .assertHasClickAction()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, clicks)

        val config = node.fetchSemanticsNode().config
        assertEquals(listOf("Write"), config[SemanticsProperties.Text].map { it.text })
        // 图标 contentDescription = null：不出现第二条 “Write” 朗读，也不出现图标名。
        assertTrue(config.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty())
    }
}
