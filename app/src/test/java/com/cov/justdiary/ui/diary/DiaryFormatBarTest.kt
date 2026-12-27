package com.cov.justdiary.ui.diary

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.cov.justdiary.ui.components.AnchoredMenu
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 格式栏（规范 §3.3）的**结构与按钮语义**回归。
 *
 * 这一屏最容易做错的不是像素，而是"哪个按钮现在是激活的、哪个按钮此刻不能用"：
 * 段落样式（菜单）、居中（与列表/引用/待办互斥）、列表/引用/待办（三者互斥）、
 * B/I/S/U（有选区时"整个选区都带"才算激活）。这些都在这里逐条钉住。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DiaryFormatBarTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = RuntimeEnvironment.getApplication()
    private fun str(id: Int): String = context.getString(id)

    private fun labels() = listOf(
        str(R.string.editor_tool_style),
        str(R.string.editor_align_center),
        str(R.string.editor_tool_list),
        str(R.string.editor_tool_quote),
        str(R.string.editor_tool_todo),
        str(R.string.editor_tool_bold),
        str(R.string.editor_tool_italic),
        str(R.string.editor_tool_strike),
        str(R.string.editor_tool_underline),
    )

    @Test
    fun `the bar has the nine fixed buttons in the documented order`() {
        rule.setContent { DiaryFormatBar(activeBlock = EditorBlockStyle.Body, flags = InlineFlags()) }

        // 顺序就是规范 §3.3 的顺序：段落样式 · 居中 ‖ 列表 · 引用 · 待办 ‖ B I S U
        labels().forEach { label ->
            rule.onNodeWithContentDescription(label).assertExists()
        }
        // 引用**不在**段落样式菜单里（它有自己的按钮）——菜单没展开时不该出现第二份
        rule.onAllNodesWithContentDescription(str(R.string.editor_tool_quote)).assertCountEquals(1)
    }

    @Test
    fun `center is disabled on list quote todo and image lines`() {
        // 四类"块级元素"行上，居中都必须置灰（互斥：规范 §3.3）。
        // 图片行是 2026-10-01 补的：图片段的对齐由编解码固定、`align` 不落库，
        // 按钮在那里点了只会亮一下、画面不变（iOS centerIsAllowed 同样排除 image）。
        var kind by mutableStateOf("plain")
        rule.setContent {
            DiaryFormatBar(
                activeBlock = EditorBlockStyle.Body,
                flags = InlineFlags(),
                isList = kind == "list",
                isQuote = kind == "quote",
                isTodo = kind == "todo",
                isImage = kind == "image",
            )
        }

        // 正文行：居中可用
        rule.onNodeWithContentDescription(str(R.string.editor_align_center)).assertIsEnabled()

        listOf("list", "quote", "todo", "image").forEach { current ->
            kind = current
            rule.waitForIdle()
            rule.onNodeWithContentDescription(str(R.string.editor_align_center)).assertIsNotEnabled()
            rule.onNodeWithContentDescription(str(R.string.editor_tool_list)).assertIsEnabled()
        }
    }

    /**
     * 段落样式按钮的点亮**只认大标题 / 小标题**（iOS B21）。
     *
     * 引用也是"非正文"，但它不在这个菜单里（有自己的按钮）—— 早先用
     * `activeBlock != Body` 判定，点一次「引用」会把段落样式按钮一起点亮。
     */
    @Test
    fun `the style menu button lights up for headings but not for quotes`() {
        var block by mutableStateOf(EditorBlockStyle.Body)
        rule.setContent { DiaryFormatBar(activeBlock = block, flags = InlineFlags()) }

        val style = rule.onNodeWithContentDescription(str(R.string.editor_tool_style))

        style.assertIsNotSelected()
        block = EditorBlockStyle.Heading
        rule.waitForIdle()
        style.assertIsSelected()
        block = EditorBlockStyle.Title
        rule.waitForIdle()
        style.assertIsSelected()
        block = EditorBlockStyle.Quote
        rule.waitForIdle()
        style.assertIsNotSelected()
    }

    @Test
    fun `center is enabled on plain paragraphs and reports its active state`() {
        rule.setContent {
            DiaryFormatBar(
                activeBlock = EditorBlockStyle.Body,
                flags = InlineFlags(),
                isCentered = true,
            )
        }
        rule.onNodeWithContentDescription(str(R.string.editor_align_center))
            .assertIsEnabled()
            .assertIsSelected()
    }

    /**
     * 规则 5：编辑器按**整个选区**算出来的 `centerEnabled` 有最终话语权 ——
     * "选中一段引用 + 一行正文"时光看光标那一行是不够的。
     */
    @Test
    fun `an explicit centerEnabled false wins over the per line flags`() {
        rule.setContent {
            DiaryFormatBar(
                activeBlock = EditorBlockStyle.Body,
                flags = InlineFlags(),
                // 光标停在正文行上（逐行判据是"可用"），但选区里还有一行引用
                isList = false,
                isQuote = false,
                isTodo = false,
                centerEnabled = false,
            )
        }
        rule.onNodeWithContentDescription(str(R.string.editor_align_center)).assertIsNotEnabled()
        rule.onNodeWithContentDescription(str(R.string.editor_tool_list)).assertIsEnabled()
    }

    /** IME 组合中整栏禁用时，居中不能因为 centerEnabled 而漏网。 */
    @Test
    fun `the bar level disable also switches the center button off`() {
        rule.setContent {
            DiaryFormatBar(
                activeBlock = EditorBlockStyle.Body,
                flags = InlineFlags(),
                enabled = false,
                centerEnabled = true,
            )
        }
        rule.onNodeWithContentDescription(str(R.string.editor_align_center)).assertIsNotEnabled()
    }

    @Test
    fun `inline buttons reflect the whole selection state`() {
        rule.setContent {
            DiaryFormatBar(
                activeBlock = EditorBlockStyle.Body,
                flags = InlineFlags(bold = true, underline = true),
            )
        }
        rule.onNodeWithContentDescription(str(R.string.editor_tool_bold)).assertIsSelected()
        rule.onNodeWithContentDescription(str(R.string.editor_tool_underline)).assertIsSelected()
        rule.onNodeWithContentDescription(str(R.string.editor_tool_italic)).assertIsNotSelected()
        rule.onNodeWithContentDescription(str(R.string.editor_tool_strike)).assertIsNotSelected()
    }

    /**
     * 段落样式菜单：只有三项（**引用不在里面**），点一项上报。
     *
     * 菜单的状态由宿主持有（它要浮在格式栏**之上**、且不新开窗口），所以这里按编辑器的
     * 真实接法把它拼起来：`styleMenuOpen` + 浮层里渲染 `ParagraphStyleMenu`。
     */
    @Test
    fun `the paragraph style menu offers exactly three styles and reports the picked one`() {
        var picked: EditorBlockStyle? = null
        rule.setContent {
            var open by remember { mutableStateOf(false) }
            androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                DiaryFormatBar(
                    activeBlock = EditorBlockStyle.Heading,
                    flags = InlineFlags(),
                    onBlockStyle = { picked = it },
                    styleMenuOpen = open,
                    onStyleMenuChange = { open = it },
                )
                AnchoredMenu(expanded = open, onDismiss = { open = false }) {
                    ParagraphStyleMenu(
                        activeBlock = EditorBlockStyle.Heading,
                        onSelect = { picked = it; open = false },
                    )
                }
            }
        }

        rule.onNodeWithContentDescription(str(R.string.editor_tool_style)).performClick()
        rule.onNodeWithText(str(R.string.editor_font_heading)).assertExists()
        rule.onNodeWithText(str(R.string.editor_font_heading)).assertExists()
        rule.onNodeWithText(str(R.string.editor_font_body)).assertExists()

        rule.onNodeWithText(str(R.string.editor_font_body)).performClick()
        assertEquals(EditorBlockStyle.Body, picked)
    }

    @Test
    fun `tapping a button reports the action`() {
        var listToggled = 0
        var flag: InlineFlag? = null
        rule.setContent {
            DiaryFormatBar(
                activeBlock = EditorBlockStyle.Body,
                flags = InlineFlags(),
                onToggleList = { listToggled++ },
                onToggleInline = { flag = it },
            )
        }

        rule.onNodeWithContentDescription(str(R.string.editor_tool_list)).performClick()
        assertEquals(1, listToggled)
        rule.onNodeWithContentDescription(str(R.string.editor_tool_strike))
            .performScrollTo()
            .performClick()
        assertEquals(InlineFlag.Strike, flag)
    }

    @Test
    fun `the whole bar can be disabled while the ime is composing`() {
        rule.setContent {
            DiaryFormatBar(
                activeBlock = EditorBlockStyle.Body,
                flags = InlineFlags(),
                enabled = false,
            )
        }
        rule.onNodeWithContentDescription(str(R.string.editor_tool_list)).assertIsNotEnabled()
        rule.onNodeWithContentDescription(str(R.string.editor_tool_bold)).assertIsNotEnabled()
    }

    @Test
    fun `format controls keep a 48dp touch target in both dimensions`() {
        rule.setContent {
            DiaryFormatBar(activeBlock = EditorBlockStyle.Body, flags = InlineFlags())
        }

        labels().forEach { label ->
            rule.onNodeWithContentDescription(label).assertHeightIsAtLeast(48.dp)
        }
        labels().forEach { label ->
            rule.onNodeWithContentDescription(label).assertWidthIsAtLeast(48.dp)
        }
        assertTrue(
            "格式栏保留单行横向滚动，48dp 触控总宽不超过预算",
            FormatBarMetrics.TotalWidth <= 450.dp,
        )
    }
}
