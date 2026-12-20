package com.cov.justdiary.ui.diary

import android.graphics.Color
import com.cov.justdiary.model.ContentLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 编辑态地点卡：图钉与地址 / 精度标签作为整体同一垂直中心（覆盖单行、多行、无标签、放大字号）。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LocationCardGeometryTest {

    private fun style(
        cardHeight: Int = 200,
        textSize: Float = 28f,
        labelSize: Float = 22f,
        labelLineHeight: Float = 32f,
        showPrecisionLabel: Boolean = false,
        iconGap: Int = 24,
    ) = LocationCardStyle(
        widthPx = 720,
        backgroundColor = Color.WHITE,
        borderColor = Color.LTGRAY,
        borderWidthPx = 2f,
        pinColor = Color.BLUE,
        textColor = Color.BLACK,
        labelColor = Color.GRAY,
        chevronColor = Color.GRAY,
        cornerRadiusPx = 24f,
        horizontalPaddingPx = 36,
        verticalPaddingPx = 30,
        iconSizePx = 54,
        textSizePx = textSize,
        labelSizePx = labelSize,
        lineSpacingPx = 12f,
        oneLineHeightPx = cardHeight,
        twoLineHeightPx = cardHeight,
        paragraphSpacingPx = 24,
        showChevron = false,
        showPrecisionLabel = showPrecisionLabel,
        lineHeightPx = 40f,
        labelLineHeightPx = labelLineHeight,
        iconTextGapPx = iconGap,
    )

    private fun span(address: String, style: LocationCardStyle) = LocationCardSpan(
        location = ContentLocation(recordedText = address),
        address = address,
        precisionLabel = "City",
        style = style,
    )

    @Test
    fun `pin follows the text block center for single line at 2x without precision label`() {
        val s = style()
        val oneLine = span("深圳", s)
        assertEquals(200f, oneLine.heightPx.toFloat(), 0.01f)
        assertEquals("居中后内容中心 = 卡片中心", 100f, oneLine.contentCenterY(0f), 0.01f)

        val twoLines = span("第一行地址\n第二行地址", s)
        assertTrue("地址折成两行", twoLines.contentHeightPx > oneLine.contentHeightPx)
        assertEquals("两行仍以卡片中心为基准", 100f, twoLines.contentCenterY(0f), 0.01f)
    }

    @Test
    fun `precision label joins the same vertical center as the pin`() {
        val s = style(showPrecisionLabel = true)
        val single = span("深圳", s)
        val expected = single.heightPx / 2f
        assertEquals(expected, single.contentCenterY(0f), 0.01f)
        val withoutLabel = span("深圳", style(showPrecisionLabel = false))
        assertEquals(
            "内容块高度 = 地址行 + 标签行",
            withoutLabel.contentHeightPx + s.labelLineHeightPx,
            single.contentHeightPx,
            0.01f,
        )
    }

    @Test
    fun `dp based icon gap is used instead of a hardcoded pixel gap`() {
        val s = style(iconGap = 24)
        val card = span("深圳", s)
        assertEquals(
            720 - 36 * 2 - 54 - 24,
            card.textWidthPx,
        )
    }
}
