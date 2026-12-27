package com.cov.justdiary.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 首页专属写作胶囊：64dp 圆角胶囊、单标签语义、图标回落与点击。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HomeWriteFabTest {

    @get:Rule
    val rule = createComposeRule()

    private fun setFab(label: String = "Write", onClick: () -> Unit = {}) {
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                HomeWriteFab(label = label, onClick = onClick)
            }
        }
    }

    @Test
    fun `fab exposes one label, decorative icon, click action and 64dp height`() {
        var clicks = 0
        setFab(onClick = { clicks++ })

        val node = rule.onNodeWithTag(HomeWriteFabTestTag)
            .assertIsDisplayed()
            .assertHasClickAction()
            .assertHeightIsAtLeast(64.dp)
            .performClick()
        assertEquals(1, clicks)

        val config = node.fetchSemanticsNode().config
        assertEquals(listOf("Write"), config[SemanticsProperties.Text].map { it.text })
        // 圆章里的编辑图标是装饰：不出现第二条 “Write” 或图标名。
        assertTrue(config.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty())
    }

    @Test
    fun `fab stays content-sized and anchored to the bottom end with safe margins`() {
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                Box(Modifier.fillMaxSize()) {
                    HomeWriteFab(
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
        val fab = rule.onNodeWithTag(HomeWriteFabTestTag).getUnclippedBoundsInRoot()
        val rootWidth = root.right - root.left
        val fabWidth = fab.right - fab.left

        assertTrue(
            "FAB 只能占胶囊自身宽度，不能撑满整行（实际 $fabWidth / 屏宽 $rootWidth）",
            fabWidth.value < rootWidth.value * 0.7f,
        )
        assertEquals("FAB 右边缘应距内容区右侧 16dp", 16f, (root.right - fab.right).value, 1f)
        assertEquals("FAB 底边应距内容区底部 16dp", 16f, (root.bottom - fab.bottom).value, 1f)
        assertEquals("胶囊视觉高度固定为 64dp", 64f, (fab.bottom - fab.top).value, 1f)
    }

    @Test
    fun `large font falls back to a 64dp icon fab that keeps the label for accessibility`() {
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 2f),
            ) {
                JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                    HomeWriteFab(label = "Continue writing", onClick = {})
                }
            }
        }

        rule.onNodeWithTag(HomeWriteFabTestTag)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(64.dp)
            .assertContentDescriptionEquals("Continue writing")
        rule.onAllNodesWithText("Continue writing").assertCountEquals(0)
    }

    @Test
    fun `narrow available width falls back to icon form without ellipsis`() {
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                Box(Modifier.width(100.dp)) {
                    HomeWriteFab(label = "Continue writing", onClick = {})
                }
            }
        }

        val fab = rule.onNodeWithTag(HomeWriteFabTestTag)
            .assertIsDisplayed()
            .assertContentDescriptionEquals("Continue writing")
        rule.onAllNodesWithText("Continue writing").assertCountEquals(0)
        val bounds = fab.getUnclippedBoundsInRoot()
        assertEquals("图标态保持 64dp 方形", 64f, (bounds.right - bounds.left).value, 1f)
    }
}
