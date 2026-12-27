package com.cov.justdiary.ui.footprint

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cov.justdiary.data.FootprintCardId
import com.cov.justdiary.data.FootprintLayoutDefaults
import com.cov.justdiary.data.WritingStats
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * C5：1.0× 360dp 下 Footprint Overview 长数字 fit 与 Streak 主数字 Emphasized 字重。
 *
 * 用 Robolectric NATIVE 文本测量 + 真实 `FootprintCardBody`（内部预览/测试入口）：
 * - 360dp 屏去掉 2×16dp 页面边距与 2×16dp 卡片内边距 = 296dp 内容宽；Overview 五列等宽；
 * - 真实 `TextLayoutResult` 确认长数字不溢出、短数字仍是 22sp/28sp titleLarge；
 * - 真实 `StreakCard` 的 primary 是 displaySmallEmphasized（36/44 medium），secondary 不变。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FootprintTypographyFitTest {

    @get:Rule
    val rule = createComposeRule()

    private val stats = WritingStats(
        totalDays = 128,
        totalBlocks = 342,
        totalChars = 86420,
        totalImages = 57,
        totalLocations = 23,
        distinctPlaces = 18,
        currentStreak = 6,
        longestStreak = 21,
        thisMonthDays = 9,
        thisMonthBlocks = 12,
    )

    private fun layoutOf(text: String): TextLayoutResult {
        val node = rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        assertTrue("GetTextLayoutResult action should return one layout for '$text'", results.size == 1)
        return results.first()
    }

    private fun boundsOf(text: String): Rect =
        rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    @Composable
    private fun OverviewBody() {
        Box(Modifier.width(296.dp).height(160.dp)) {
            FootprintCardBody(
                config = FootprintLayoutDefaults.DEFAULT.config(FootprintCardId.Overview)!!,
                stats = stats,
                weekStart = AppSettings.WEEK_START_MONDAY,
                locale = Locale.US,
                progress = 1f,
            )
        }
    }

    @Test
    fun `long overview value fits at 360dp while short values keep titleLarge`() {
        var titleLarge: TextStyle? = null
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                titleLarge = MaterialTheme.typography.titleLarge
                OverviewBody()
            }
        }
        rule.waitForIdle()

        val shortValues = listOf("128", "342", "57", "23")
        val longValue = "86,420"
        val shortLayouts = shortValues.associateWith { layoutOf(it) }
        val longLayout = layoutOf(longValue)

        // All five values on the row are one-line and fully inside their allocated cell.
        // Measure the required line width (`getLineRight`) against the cell constraint:
        // before C5 the clipped "86,420" reported getLineRight=64dp vs a 59dp cell.
        for ((text, layout) in shortLayouts + (longValue to longLayout)) {
            val maxWidth = layout.layoutInput.constraints.maxWidth
            val debug = "size=${layout.size} maxW=$maxWidth lineRight=${layout.getLineRight(0)} " +
                "font=${layout.layoutInput.style.fontSize} lineHeight=${layout.layoutInput.style.lineHeight}"
            assertEquals("$text must stay single-line ($debug)", 1, layout.lineCount)
            assertTrue(
                "$text line right must be <= $maxWidth ($debug)",
                layout.getLineRight(0) <= maxWidth.toFloat(),
            )
            assertTrue(
                "$text measured width must be <= $maxWidth ($debug)",
                layout.size.width <= maxWidth,
            )
            assertFalse("$text must not be ellipsized", layout.isLineEllipsized(0))
        }

        // Short values keep the exact previous titleLarge metrics (22/28, regular 400).
        val base = checkNotNull(titleLarge)
        for ((text, layout) in shortLayouts) {
            val style = layout.layoutInput.style
            assertEquals("$text fontSize must stay titleLarge", base.fontSize.value, style.fontSize.value, 0.001f)
            assertEquals("$text lineHeight must stay titleLarge", base.lineHeight.value, style.lineHeight.value, 0.001f)
            assertEquals("$text weight must stay normal", FontWeight.Normal, style.fontWeight)
        }

        // Only the overflowing long number shrinks; lineHeight is preserved so the row/label do not move.
        val longStyle = longLayout.layoutInput.style
        assertTrue(
            "86,420 must shrink below titleLarge 22sp (actual ${longStyle.fontSize})",
            longStyle.fontSize.value < base.fontSize.value,
        )
        assertTrue(
            "86,420 must stay readable at >= 12sp (actual ${longStyle.fontSize})",
            longStyle.fontSize.value >= 12f,
        )
        assertEquals("long number keeps the 28sp line box", base.lineHeight.value, longStyle.lineHeight.value, 0.001f)
        assertEquals("long number keeps the normal weight", FontWeight.Normal, longStyle.fontWeight)

        // No overlap between the five value nodes (they stay in equal-weight cells).
        val ordered = (shortValues + longValue).map { it to boundsOf(it) }.sortedBy { it.second.left }
        for (i in 0 until ordered.lastIndex) {
            val (leftText, left) = ordered[i]
            val (rightText, right) = ordered[i + 1]
            assertTrue(
                "$leftText and $rightText overlap: $left vs $right",
                left.right <= right.left + 0.01f,
            )
        }
    }

    @Test
    fun `primary streak value uses displaySmallEmphasized while secondary stays unchanged`() {
        var emphasized: TextStyle? = null
        var headlineSmall: TextStyle? = null
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                emphasized = MaterialTheme.typography.displaySmallEmphasized
                headlineSmall = MaterialTheme.typography.headlineSmall
                // Streak 两张 2 列卡并排：360dp 屏上 (328-12)/2 卡宽 - 2×16 内边距 = 126dp 内容宽。
                Box(Modifier.width(126.dp).height(120.dp)) {
                    FootprintCardBody(
                        config = FootprintLayoutDefaults.DEFAULT.config(FootprintCardId.Streak)!!,
                        stats = stats,
                        weekStart = AppSettings.WEEK_START_MONDAY,
                        locale = Locale.US,
                        progress = 1f,
                    )
                }
            }
        }
        rule.waitForIdle()

        val primary = layoutOf("6").layoutInput.style
        val secondary = layoutOf("21").layoutInput.style
        val primaryExpected = checkNotNull(emphasized)
        val secondaryExpected = checkNotNull(headlineSmall)

        assertEquals(FontWeight.Medium, primaryExpected.fontWeight) // displaySmallEmphasized baseline
        assertEquals("primary streak uses Medium/emphasized weight", FontWeight.Medium, primary.fontWeight)
        assertEquals(primaryExpected.fontSize.value, primary.fontSize.value, 0.001f)
        assertEquals(primaryExpected.lineHeight.value, primary.lineHeight.value, 0.001f)
        assertEquals(36f, primary.fontSize.value, 0.001f)
        assertEquals(44f, primary.lineHeight.value, 0.001f)

        assertEquals("secondary number stays regular headlineSmall", FontWeight.Normal, secondary.fontWeight)
        assertEquals(secondaryExpected.fontSize.value, secondary.fontSize.value, 0.001f)
        assertEquals(secondaryExpected.lineHeight.value, secondary.lineHeight.value, 0.001f)
        assertTrue("secondary is smaller than primary", secondary.fontSize.value < primary.fontSize.value)
    }
}
