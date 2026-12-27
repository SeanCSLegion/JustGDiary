package com.cov.justdiary.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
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

    @Test
    fun `fab stays content-sized and anchored to the bottom end with safe margins`() {
        rule.setContent {
            JustDiaryTheme {
                Box(Modifier.fillMaxSize()) {
                    QuickWriteFab(
                        label = "Continue writing",
                        onClick = {},
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 16.dp),
                    )
                }
            }
        }

        val root = rule.onRoot().getUnclippedBoundsInRoot()
        val fab = rule.onNodeWithTag(QuickWriteFabTestTag).getUnclippedBoundsInRoot()
        val rootWidth = root.right - root.left
        val fabWidth = fab.right - fab.left

        assertTrue(
            "FAB 只能占图标+文字的自有宽度，不能撑满整行（实际 $fabWidth / 屏宽 $rootWidth）",
            fabWidth.value < rootWidth.value * 0.7f,
        )
        assertEquals(
            "FAB 右边缘应距内容区右侧 16dp",
            16f,
            (root.right - fab.right).value,
            1f,
        )
        assertEquals(
            "FAB 底边应距内容区底部 16dp",
            16f,
            (root.bottom - fab.bottom).value,
            1f,
        )
        assertTrue("FAB 触控高度必须 ≥48dp", (fab.bottom - fab.top) >= 48.dp)
    }
}
