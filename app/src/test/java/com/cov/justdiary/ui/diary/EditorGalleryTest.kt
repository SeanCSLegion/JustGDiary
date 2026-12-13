package com.cov.justdiary.ui.diary

import android.graphics.Color
import com.cov.justdiary.model.CardImage
import com.cov.justdiary.model.ContentLocation
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.ContentPartStyle
import com.cov.justdiary.model.DiaryCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 多图卡（一次插入 N 张图 = 一张卡片）的行模型、编解码与编辑器 span。
 *
 * 关键口径：
 * - 落库仍是**一张图一个 `style=image` 段**（与 iOS 完全兼容），读取时连续段合成一张卡；
 * - 编辑器里一张卡只占**一个占位字符**，点按按卡片而不是按字符命中；
 * - 插入卡片不会改写下面已有行的段落样式 / 行内样式。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class EditorGalleryTest {

    private fun images(vararg names: String): List<CardImage> =
        names.mapIndexed { index, name ->
            CardImage("images/$name.jpg", 1000.0 + index, 800.0 + index)
        }

    private fun galleryLine(vararg names: String): EditorLine =
        EditorLine(card = DiaryCard.Images(images(*names)))

    @Test
    fun `consecutive image parts load as one gallery card and round trip`() {
        val parts = listOf(
            ContentPart(style = ContentPartStyle.body, text = "前"),
            ContentPart(style = ContentPartStyle.image, src = "images/a.jpg", w = 1000.0, h = 800.0),
            ContentPart(style = ContentPartStyle.image, src = "images/b.jpg", w = 1001.0, h = 801.0),
            ContentPart(style = ContentPartStyle.body, text = "后"),
        )
        val lines = EditorModel.partsToLines(parts)
        assertEquals(3, lines.size)
        assertEquals(listOf("images/a.jpg", "images/b.jpg"), lines[1].images.map { it.src })
        assertTrue(lines[1].isImage)

        val back = EditorModel.linesToParts(lines)
        // 图片段仍然是一张一段；顺序、src、宽高不变
        assertEquals(ContentPartStyle.image, back[1].style)
        assertEquals(ContentPartStyle.image, back[2].style)
        assertEquals("images/a.jpg", back[1].src)
        assertEquals("images/b.jpg", back[2].src)
        assertEquals(1001.0, back[2].w!!, 1e-6)
    }

    @Test
    fun `a single image is still one card and keeps its part shape`() {
        val line = galleryLine("only")
        val parts = EditorModel.linesToParts(listOf(line))
        assertEquals(1, parts.size)
        assertEquals(ContentPartStyle.image, parts.single().style)
        assertEquals("images/only.jpg", parts.single().src)
        assertEquals("images/only.jpg", EditorModel.partsToLines(parts).single().imageSrc)
    }

    @Test
    fun `a gallery occupies one placeholder and one card span`() {
        val style = GalleryStyle(
            widthPx = 600,
            heightPx = 540,
            verticalPaddingPx = 30,
            itemWidthRatio = 0.86f,
            gapPx = 24,
            cornerRadiusPx = 36f,
            placeholderColor = Color.GRAY,
            indicatorBackgroundColor = Color.BLACK,
            indicatorTextColor = Color.WHITE,
            indicatorTextSizePx = 33f,
            indicatorPaddingPx = 18,
            paragraphSpacingPx = 24,
        )
        val spanned = SpannableBridge.toSpannable(
            lines = listOf(galleryLine("a", "b", "c")),
            containerWidthPx = 600,
            galleryStyle = style,
        )
        assertEquals(
            "一张卡在平台文本里只占一个占位字符",
            1,
            spanned.count { it.toString() == SpannableBridge.IMAGE_PLACEHOLDER },
        )
        val span = spanned.getSpans(0, spanned.length, EditorCardSpan::class.java).single()
        assertTrue(span is ImageGallerySpan)
        assertEquals(3, (span as ImageGallerySpan).card.images.size)
        assertEquals(540, span.heightPx)
    }

    @Test
    fun `the gallery scrolls horizontally and hit tests each image`() {
        val style = GalleryStyle(
            widthPx = 600,
            heightPx = 540,
            verticalPaddingPx = 30,
            itemWidthRatio = 0.86f,
            gapPx = 24,
            cornerRadiusPx = 36f,
            placeholderColor = Color.GRAY,
            indicatorBackgroundColor = Color.BLACK,
            indicatorTextColor = Color.WHITE,
            indicatorTextSizePx = 33f,
            indicatorPaddingPx = 18,
            paragraphSpacingPx = 24,
        )
        val spanned = SpannableBridge.toSpannable(
            lines = listOf(galleryLine("a", "b", "c")),
            containerWidthPx = 600,
            galleryStyle = style,
        )
        val span = spanned.getSpans(0, spanned.length, ImageGallerySpan::class.java).single()
        assertTrue(span.horizontallyScrollable)
        assertEquals(0, span.imageIndexAt(10f))
        assertTrue(span.scrollBy(300f))
        assertTrue("滚动后同一 x 可能落到下一张", span.imageIndexAt(300f) != null)
        span.settleScroll()
    }

    @Test
    fun `a gallery without an explicit style still keeps every image`() {
        val spanned = SpannableBridge.toSpannable(
            lines = listOf(galleryLine("a", "b", "c")),
            containerWidthPx = 600,
        )
        val span = spanned.getSpans(0, spanned.length, ImageGallerySpan::class.java).single()
        assertEquals(3, span.card.images.size)
    }

    @Test
    fun `inserting a card does not rewrite the following line`() {
        val following = EditorLine(
            text = "第二行",
            blockStyle = ContentPartStyle.heading,
            align = EditorModel.ALIGN_CENTER,
            spans = listOf(com.cov.justdiary.model.TextRun(text = "第二行", bold = true)),
        )
        val lines = listOf(EditorLine(text = "第一行"), following)

        val afterImage = EditorModel.insertImageLine(lines, 0, "images/new.jpg")
        assertEquals(3, afterImage.size)
        assertEquals(following, afterImage[2])

        val afterGallery = EditorModel.insertImageLines(lines, 0, images("a", "b"))
        assertEquals(3, afterGallery.size)
        assertEquals(following, afterGallery[2])
    }

    @Test
    fun `inserting a gallery puts the caret on the untouched line below`() {
        val state = EditorTextState(
            listOf(
                EditorLine(text = "第一行"),
                EditorLine(text = "第二行", blockStyle = ContentPartStyle.heading),
            ),
        )
        state.onSelectionChanged(EditorSelection(0, 3, 3))
        state.insertImages(images("a", "b"))

        assertEquals("images/a.jpg", state.lines[1].images.first().src)
        assertEquals(EditorSelection(2, 0, 0), state.selection)
        assertEquals("第二行", state.lines[2].text)
        assertEquals(ContentPartStyle.heading, state.lines[2].blockStyle)
    }

    @Test
    fun `deleting a gallery leaves the editable line intact`() {
        val state = EditorTextState(
            listOf(
                EditorLine(text = "第一行"),
                galleryLine("a", "b"),
                EditorLine(text = "第二行"),
            ),
        )
        state.deleteCard(1)
        assertEquals(listOf("第一行", "第二行"), state.lines.map { it.text })
        assertNull(state.lines.getOrNull(1)?.card)
    }

    @Test
    fun `inserting more images right below a gallery appends to the same card`() {
        val state = EditorTextState(listOf(EditorLine(text = "正文")))
        state.onSelectionChanged(EditorSelection(0, 2, 2))
        state.insertImages(images("a"))
        // 光标现在在图片卡下面的空行（行 2）
        assertEquals(2, state.selection.lineIndex)
        state.insertImages(images("b", "c"))
        assertEquals(1, state.lines.count { it.isImage })
        assertEquals(
            listOf("images/a.jpg", "images/b.jpg", "images/c.jpg"),
            state.lines.first { it.isImage }.images.map { it.src },
        )
    }

    @Test
    fun `location card height stays fixed when the displayed precision changes`() {
        val style = LocationCardStyle(
            widthPx = 600,
            backgroundColor = Color.WHITE,
            borderColor = Color.GRAY,
            borderWidthPx = 1f,
            pinColor = Color.BLUE,
            textColor = Color.BLACK,
            labelColor = Color.DKGRAY,
            chevronColor = Color.GRAY,
            cornerRadiusPx = 12f,
            horizontalPaddingPx = 12,
            verticalPaddingPx = 10,
            iconSizePx = 18,
            textSizePx = 14f,
            labelSizePx = 11f,
            lineSpacingPx = 4f,
            oneLineHeightPx = 168,
            twoLineHeightPx = 200,
            paragraphSpacingPx = 24,
            showChevron = true,
        )
        val long = LocationCardSpan(
            location = ContentLocation(recordedText = "很长很长的地址"),
            address = "5000, Vista Del Lago Road · Ukiah · California · United States",
            precisionLabel = "Exact",
            style = style,
        )
        val short = LocationCardSpan(
            location = ContentLocation(recordedText = "中国"),
            address = "中国",
            precisionLabel = "Province",
            style = style,
        )
        assertEquals(200, long.heightPx)
        assertEquals("切换精度不能改变行高", long.heightPx, short.heightPx)
    }

    @Test
    fun `two cards merged onto one line still decode as two cards`() {
        val spanned = SpannableBridge.toSpannable(
            lines = listOf(galleryLine("a"), galleryLine("b")),
            containerWidthPx = 600,
            imageStyle = ImageStyle(
                verticalPaddingPx = 0,
                cornerRadiusPx = 0f,
                placeholderColor = Color.GRAY,
            ),
        )
        val newline = spanned.indexOf("\n")
        assertTrue(newline > 0)
        spanned.delete(newline, newline + 1)
        val lines = SpannableBridge.fromSpannable(spanned)
        val cards = lines.filter { it.isImage }
        assertEquals("删掉换行不能吞掉第二张卡", 2, cards.size)
        assertEquals("images/a.jpg", cards[0].images.single().src)
        assertEquals("images/b.jpg", cards[1].images.single().src)
    }

    @Test
    fun `loading content that ends with a card adds one editable tail line`() {
        val cardOnly = EditorModel.ensureEditableTail(listOf(galleryLine("a")))
        assertEquals(2, cardOnly.size)
        assertTrue(cardOnly.last().isBlankLike())

        val alreadyHasText = listOf(galleryLine("a"), EditorLine(text = "后"))
        assertEquals(alreadyHasText, EditorModel.ensureEditableTail(alreadyHasText))
    }

    private fun EditorLine.isBlankLike(): Boolean =
        !isCard && text.isEmpty() && marker == null
}
