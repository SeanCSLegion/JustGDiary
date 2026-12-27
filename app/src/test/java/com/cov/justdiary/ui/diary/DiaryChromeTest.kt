package com.cov.justdiary.ui.diary

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.data.DiaryTopBarState
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** 日记顶栏与编辑上下文的 chrome 回归：动作顺序、48dp 触控、紧凑写作与日期行。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DiaryChromeTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = RuntimeEnvironment.getApplication()
    private fun str(id: Int): String = context.getString(id)

    private val readState = DiaryTopBarState.of(
        isRead = true,
        editingIndex = null,
        selectMode = false,
        selectedIds = emptySet(),
        canEditToday = true,
        showSearch = false,
    )

    @Test
    fun `reading top bar keeps back search share write order and 48dp controls`() {
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                Box(Modifier.fillMaxSize()) {
                    DiaryTopBar(
                        state = readState,
                        onBack = {},
                        onToggleSearch = {},
                        onWrite = {},
                        onShare = {},
                        onExitSelect = {},
                        onDeleteSelected = {},
                    )
                }
            }
        }

        val back = rule.onNodeWithContentDescription(str(R.string.a11y_back))
        val search = rule.onNodeWithContentDescription(str(R.string.search_title))
        val share = rule.onNodeWithContentDescription(str(R.string.a11y_share))
        val write = rule.onNodeWithTag(DiaryWriteTopBarTestTag)
        write.assertTextEquals(str(R.string.index_write))
        listOf(back, search, share, write).forEach { node ->
            node.assertIsDisplayed().assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        }

        val backBounds = back.getUnclippedBoundsInRoot()
        val searchBounds = search.getUnclippedBoundsInRoot()
        val shareBounds = share.getUnclippedBoundsInRoot()
        val writeBounds = write.getUnclippedBoundsInRoot()
        assertTrue("返回在搜索左侧", backBounds.right <= searchBounds.left)
        assertTrue("搜索在分享左侧", searchBounds.right <= shareBounds.left)
        assertTrue("分享在写作胶囊左侧", shareBounds.right <= writeBounds.left)
    }

    @Test
    fun `diary top toolbar is a compact centered floating capsule`() {
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    DiaryTopBar(
                        state = readState,
                        onBack = {},
                        onToggleSearch = {},
                        onWrite = {},
                        onShare = {},
                        onExitSelect = {},
                        onDeleteSelected = {},
                    )
                }
            }
        }

        val root = rule.onRoot().getUnclippedBoundsInRoot()
        val toolbar = rule.onNodeWithTag(DiaryTopBarTestTag).getUnclippedBoundsInRoot()
        val rootWidth = root.right - root.left
        val toolbarWidth = toolbar.right - toolbar.left
        assertTrue(
            "悬浮顶栏不能再次占满整行（实际 ${toolbarWidth.value} / 根宽 ${rootWidth.value}）",
            rootWidth.value - toolbarWidth.value >= 24f,
        )
        assertEquals(
            "悬浮顶栏应水平居中",
            ((root.left + root.right) / 2).value,
            ((toolbar.left + toolbar.right) / 2).value,
            1f,
        )
    }

    @Test
    fun `large font collapses the reading write pill to a 48dp icon action`() {
        val label = str(R.string.index_write)
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 2f),
            ) {
                JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                    Box(Modifier.fillMaxSize()) {
                        DiaryTopBar(
                            state = readState,
                            onBack = {},
                            onToggleSearch = {},
                            onWrite = {},
                            onShare = {},
                            onExitSelect = {},
                            onDeleteSelected = {},
                        )
                    }
                }
            }
        }

        rule.onNodeWithTag(DiaryWriteTopBarTestTag)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertContentDescriptionEquals(label)
        rule.onAllNodesWithText(label).assertCountEquals(0)
    }

    @Test
    fun `editor shows the existing day title as a separate context row`() {
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                EditorScreen(
                    initialParts = emptyList(),
                    loadToken = 1,
                    dayTitle = "September 28",
                    isNewBlock = true,
                    startTimeUtc = 0L,
                    actions = remember { EditorActions() },
                    contentPadding = PaddingValues(),
                    autoTime = false,
                    startTimeLabel = "",
                )
            }
        }

        rule.onNodeWithText("September 28").assertIsDisplayed()
    }
}
