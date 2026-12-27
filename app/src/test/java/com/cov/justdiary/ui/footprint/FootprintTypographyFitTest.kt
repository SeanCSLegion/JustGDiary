package com.cov.justdiary.ui.footprint

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.ui.theme.JustDiaryExpressiveType
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 足迹数据字号与长数字适配：
 * - `metricDisplay` = 58/52sp/900，`metricFocus` = 48/44sp/900，均经过 DynamicTypeMetrics 封顶；
 * - Overview 四列里的长数字仍可逐级缩小，不裁切。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FootprintTypographyFitTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `shared metric display and focus roles use the confirmed typography`() {
        var display: TextStyle? = null
        var focus: TextStyle? = null
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                display = JustDiaryExpressiveType.metricDisplay()
                focus = JustDiaryExpressiveType.metricFocus()
            }
        }
        rule.waitForIdle()
        val displayStyle = checkNotNull(display)
        val focusStyle = checkNotNull(focus)
        assertEquals(58f, displayStyle.fontSize.value, 0.001f)
        assertEquals(52f, displayStyle.lineHeight.value, 0.001f)
        assertEquals(FontWeight.Black, displayStyle.fontWeight)
        assertEquals(48f, focusStyle.fontSize.value, 0.001f)
        assertEquals(44f, focusStyle.lineHeight.value, 0.001f)
        assertEquals(FontWeight.Black, focusStyle.fontWeight)
    }

    @Test
    fun `metric roles cap growth at two times font scale`() {
        var display: TextStyle? = null
        var focus: TextStyle? = null
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale = 2f)) {
                JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                    display = JustDiaryExpressiveType.metricDisplay()
                    focus = JustDiaryExpressiveType.metricFocus()
                }
            }
        }
        rule.waitForIdle()
        // 58sp → LargeTitle 上限 1.35；48sp → Title1 上限 1.40。
        assertEquals(58f * 1.35f, checkNotNull(display).fontSize.value * 2f, 0.01f)
        assertEquals(48f * 1.35f, checkNotNull(focus).fontSize.value * 2f, 0.01f)
    }

    @Test
    fun `long overview value shrinks to fit its column while short values keep titleLarge`() {
        var longStyle: TextStyle? = null
        var shortStyle: TextStyle? = null
        var baseStyle: TextStyle? = null
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                val density = LocalDensity.current
                val measurer = rememberTextMeasurer()
                val titleLarge = MaterialTheme.typography.titleLarge
                baseStyle = titleLarge
                val widthPx = with(density) { 59.dp.roundToPx() }
                shortStyle = fitFootprintStatValueStyle("128", titleLarge, widthPx, measurer)
                longStyle = fitFootprintStatValueStyle("86,420", titleLarge, widthPx, measurer)
            }
        }
        rule.waitForIdle()
        val base = checkNotNull(baseStyle)
        val short = checkNotNull(shortStyle)
        val long = checkNotNull(longStyle)
        assertEquals(base.fontSize.value, short.fontSize.value, 0.001f)
        assertTrue(long.fontSize.value < base.fontSize.value)
        assertTrue(long.fontSize.value >= 12f)
        assertEquals(base.lineHeight.value, long.lineHeight.value, 0.001f)
    }
}
