package com.cov.justdiary.ui.diary

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performSemanticsAction
import com.cov.justdiary.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** 页内搜索：提交 / 上一处 / 下一处后收起键盘，但保留关键词、计数与搜索栏可再次聚焦。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DiarySearchBarKeyboardTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = RuntimeEnvironment.getApplication()

    private class FakeKeyboard : SoftwareKeyboardController {
        var hides = 0
        override fun hide() {
            hides += 1
        }

        override fun show() = Unit
    }

    @Test
    fun `ime search hides the keyboard without clearing the query`() {
        val keyboard = FakeKeyboard()
        var keyword by mutableStateOf("深圳")
        val steps = mutableListOf<Int>()
        rule.setContent {
            CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard) {
                DiarySearchBar(
                    keyword = keyword,
                    hitOrdinal = 1,
                    hitCount = 4,
                    onSearchChange = { keyword = it },
                    onSearchStep = { steps += it },
                )
            }
        }
        val field = rule.onNode(hasSetTextAction())
        field.performClick()
        field.performImeAction()

        assertEquals("输入法 Search 收起键盘", 1, keyboard.hides)
        assertEquals("搜索词保留", "深圳", keyword)
        rule.onNodeWithContentDescription(context.getString(R.string.read_search_next)).assertExists()
        assertEquals("搜索提交不改变命中", emptyList<Int>(), steps)
    }

    @Test
    fun `next and previous hide the keyboard and still navigate hits`() {
        val keyboard = FakeKeyboard()
        val steps = mutableListOf<Int>()
        rule.setContent {
            CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard) {
                DiarySearchBar(
                    keyword = "深圳",
                    hitOrdinal = 2,
                    hitCount = 4,
                    onSearchChange = {},
                    onSearchStep = { steps += it },
                )
            }
        }
        rule.onNodeWithContentDescription(context.getString(R.string.read_search_next)).performClick()
        assertEquals(1, keyboard.hides)
        rule.onNodeWithContentDescription(context.getString(R.string.read_search_prev)).performClick()
        assertEquals(2, keyboard.hides)
        assertEquals(listOf(1, -1), steps)
    }

    @Test
    fun `the search bar remains focusable and editable after a search`() {
        val keyboard = FakeKeyboard()
        var keyword by mutableStateOf("深圳")
        rule.setContent {
            CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard) {
                DiarySearchBar(
                    keyword = keyword,
                    hitOrdinal = 1,
                    hitCount = 1,
                    onSearchChange = { keyword = it },
                    onSearchStep = {},
                )
            }
        }
        val field = rule.onNode(hasSetTextAction())
        field.performClick()
        field.assertIsFocused()
        field.performImeAction()
        assertEquals(1, keyboard.hides)
        // 搜索栏仍可再次请求焦点（用 semantics 动作避开 Robolectric 的放大镜 NPE）。
        field.performSemanticsAction(SemanticsActions.RequestFocus)
        field.assertIsFocused()
        assertEquals("深圳", keyword)
    }
}
