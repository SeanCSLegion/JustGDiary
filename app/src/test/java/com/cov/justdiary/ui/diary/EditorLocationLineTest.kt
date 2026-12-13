package com.cov.justdiary.ui.diary

import com.cov.justdiary.model.ContentLocation
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.ContentPartStyle
import com.cov.justdiary.model.LocPrecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 地点卡在编辑器行模型里的插入 / 更新 / 往返。 */
class EditorLocationLineTest {

    private fun card(display: String = LocPrecision.city) = ContentLocation(
        country = "中国",
        displayPrecision = display,
        recordedPrecision = LocPrecision.exact,
        recordedText = "深圳湾公园 · 深圳市 · 广东省 · 中国",
        region1 = "广东省",
        region2 = "深圳市",
        placeName = "深圳湾公园",
    )

    @Test
    fun `inserting on a blank line replaces it and puts the caret below`() {
        val lines = listOf(EditorModel.EMPTY_LINE)
        val next = EditorModel.insertLocationLine(lines, 0, card())
        assertEquals(1, next.size)
        assertEquals(card(), next[0].location)
        assertEquals(0, EditorModel.locationLineIndexAfterInsert(lines, 0))
    }

    @Test
    fun `inserting on a text line adds a new card line after it`() {
        val lines = listOf(EditorLine(text = "正文"))
        val next = EditorModel.insertLocationLine(lines, 0, card())
        assertEquals(2, next.size)
        assertEquals("正文", next[0].text)
        assertEquals(card(), next[1].location)
        assertEquals(1, EditorModel.locationLineIndexAfterInsert(lines, 0))
    }

    @Test
    fun `consecutive cards are allowed`() {
        val first = EditorModel.insertLocationLine(listOf(EditorModel.EMPTY_LINE), 0, card())
        val second = EditorModel.insertLocationLine(first + EditorModel.EMPTY_LINE, 1, card(LocPrecision.district))
        assertEquals(2, second.count { it.isLocation })
    }

    @Test
    fun `updating a card only changes display precision`() {
        val lines = listOf(EditorLine(location = card()))
        val changed = EditorModel.updateLocation(lines, 0, card().copy(displayPrecision = LocPrecision.province))
        assertEquals(LocPrecision.province, changed[0].location?.displayPrecision)
        assertEquals("深圳湾公园", changed[0].location?.placeName)
        assertEquals(card().recordedText, changed[0].location?.recordedText)
    }

    @Test
    fun `codec writes a location part and reads it back`() {
        val lines = listOf(EditorLine(location = card()))
        val parts = EditorModel.linesToParts(lines)
        assertEquals(1, parts.size)
        assertEquals(ContentPartStyle.location, parts[0].style)
        assertEquals(card(), parts[0].location)

        val restored = EditorModel.partsToLines(parts)
        assertEquals(card(), restored.single().location)
    }

    @Test
    fun `a location part without a card degrades to an empty line`() {
        val restored = EditorModel.partsToLines(
            listOf(ContentPart(style = ContentPartStyle.location), ContentPart(style = ContentPartStyle.body, text = "正文")),
        )
        assertEquals(2, restored.size)
        assertNull(restored[0].location)
        assertTrue(EditorModel.isBlankLine(restored[0]))
        assertEquals("正文", restored[1].text)
    }

    @Test
    fun `backspace merging into a card removes the card instead of corrupting text`() {
        val lines = listOf(EditorLine(location = card()), EditorLine(text = "正文"))
        val merged = EditorModel.mergeWithPrevious(lines, 1)
        assertEquals(listOf("正文"), merged.map { it.text })
        assertTrue(merged.none { it.isLocation })
    }

    @Test
    fun `a location line is not considered a blank line`() {
        assertTrue(EditorModel.isBlankLine(EditorLine()))
        assertTrue(!EditorModel.isBlankLine(EditorLine(location = card())))
    }

    @Test
    fun `deleting the only card leaves one editable line`() {
        val state = EditorTextState(listOf(EditorLine(location = card())))
        state.deleteLocation(0)
        assertEquals(1, state.lines.size)
        assertTrue(state.lines.single().text.isEmpty())
        assertTrue(!state.lines.single().isLocation)
        assertEquals(0, state.selection.lineIndex)
    }

    @Test
    fun `deleting one of two cards keeps the other`() {
        val state = EditorTextState(listOf(EditorLine(location = card()), EditorLine(location = card(LocPrecision.district))))
        state.deleteLocation(0)
        assertEquals(1, state.lines.size)
        assertEquals(LocPrecision.district, state.lines.single().location?.displayPrecision)
    }
}
