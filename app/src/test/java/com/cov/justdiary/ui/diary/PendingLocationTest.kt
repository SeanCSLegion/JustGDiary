package com.cov.justdiary.ui.diary

import com.cov.justdiary.model.ContentLocation
import com.cov.justdiary.model.ContentPartStyle
import com.cov.justdiary.model.DiaryCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 临时「定位中」地点卡的生命周期：只在编辑器内存里，绝不进入可持久化模型。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PendingLocationTest {

    private fun realCard() = ContentLocation(
        country = "中国",
        region1 = "广东省",
        region2 = "深圳市",
        displayPrecision = "city",
        recordedPrecision = "exact",
        recordedText = "深圳湾公园 · 深圳市 · 广东省 · 中国",
    )

    @Test
    fun `a pending card is inserted at the caret and replaced in place on success`() {
        val state = EditorTextState(listOf(EditorLine(text = "第一段")))
        state.onSelectionChanged(EditorSelection(0, 3, 3))
        val token = state.beginPendingLocation()!!

        assertEquals(3, state.lines.size)
        assertTrue(state.lines[1].isPendingLocation)
        assertTrue("末尾保留可继续输入的空行", state.lines[2].text.isEmpty())
        assertEquals(2, state.selection.lineIndex)
        assertTrue("临时卡不写进正文 parts", EditorModel.linesToParts(state.lines).none {
            it.style == ContentPartStyle.location
        })
        assertNull("定位中重复点击不会再插一张", state.beginPendingLocation())

        val location = realCard()
        assertTrue(state.completePendingLocation(token, location))
        assertFalse(state.lines[1].isPendingLocation)
        assertEquals(DiaryCard.Location(location), state.lines[1].card)
        assertEquals("成功原位替换，光标不跳走", 2, state.selection.lineIndex)
        assertEquals(1, EditorModel.linesToParts(state.lines).count {
            it.style == ContentPartStyle.location
        })
    }

    @Test
    fun `cancelling removes the placeholder and keeps the user's caret below it`() {
        val state = EditorTextState(
            listOf(EditorLine(text = "before"), EditorLine(text = "after")),
        )
        state.onSelectionChanged(EditorSelection(0, 6, 6))
        val token = state.beginPendingLocation()!!
        assertEquals(3, state.lines.size)
        state.onSelectionChanged(EditorSelection(2, 2, 2))

        assertTrue(state.cancelPendingLocation(token))
        assertEquals(listOf("before", "after"), state.lines.map { it.text })
        assertEquals(EditorSelection(1, 2, 2), state.selection)
        assertTrue(EditorModel.linesToParts(state.lines).none {
            it.style == ContentPartStyle.location
        })
    }

    @Test
    fun `a pending marker survives the spannable round trip while staying unpersistable`() {
        val state = EditorTextState(listOf(EditorLine(text = "正文")))
        state.onSelectionChanged(EditorSelection(0, 2, 2))
        val token = state.beginPendingLocation()!!
        val spanned = SpannableBridge.toSpannable(state.lines)
        assertEquals("卡片仍只占一个占位字符", 1, spanned.count {
            it == SpannableBridge.IMAGE_PLACEHOLDER[0]
        })
        val restored = SpannableBridge.fromSpannable(spanned)
        assertEquals(token, restored[1].pendingLocationId)
        assertTrue(restored[1].isPendingLocation)
        assertTrue(EditorModel.linesToParts(restored).none {
            it.style == ContentPartStyle.location
        })
    }

    @Test
    fun `a stale completion result cannot mutate a removed pending card`() {
        val state = EditorTextState(listOf(EditorLine(text = "正文")))
        state.onSelectionChanged(EditorSelection(0, 2, 2))
        val token = state.beginPendingLocation()!!
        assertTrue(state.cancelPendingLocation(token))
        val before = state.lines
        assertFalse(state.completePendingLocation(token, realCard()))
        assertEquals(before, state.lines)
    }
}
