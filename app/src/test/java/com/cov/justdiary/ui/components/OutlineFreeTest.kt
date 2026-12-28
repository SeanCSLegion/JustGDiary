package com.cov.justdiary.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.cov.justdiary.data.SearchUiState
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.ui.search.SearchScreen
import com.cov.justdiary.ui.theme.JustDiaryColors
import com.cov.justdiary.ui.theme.JustDiaryTheme
import com.cov.justdiary.ui.theme.LocalIncreasedContrast
import com.cov.justdiary.ui.theme.LocalJustDiaryColors
import com.cov.justdiary.ui.theme.LocalJustDiaryExpressiveColors
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * 少描边修订的像素级防线：
 * - 安静纸卡普通态无静息描边，高对比仍有 1.5dp 强描边；
 * - 未选中的筛选 chip 有 surfaceContainerHigh 填充，不靠描边也不透明；
 * - 搜索框静息无描边、聚焦后仍有 2dp 主色状态描边。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OutlineFreeTest {

    @get:Rule
    val rule = createComposeRule()

    private fun close(actual: Int, expected: Int, tolerance: Int): Boolean = maxOf(
        abs(AndroidColor.alpha(actual) - AndroidColor.alpha(expected)),
        abs(AndroidColor.red(actual) - AndroidColor.red(expected)),
        abs(AndroidColor.green(actual) - AndroidColor.green(expected)),
        abs(AndroidColor.blue(actual) - AndroidColor.blue(expected)),
    ) <= tolerance

    private fun capture(tag: String): android.graphics.Bitmap =
        rule.onNodeWithTag(tag).captureToImage().asAndroidBitmap()

    private fun topRows(bitmap: android.graphics.Bitmap): List<Int> =
        (0..minOf(3, bitmap.height - 1)).map { y ->
            bitmap.getPixel(bitmap.width / 2, y)
        }

    @Composable
    private fun ThemedCard(highContrast: Boolean, fillOut: (Int) -> Unit, borderOut: (Int) -> Unit) {
        JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
            val increased = highContrast
            val colors = if (increased) {
                JustDiaryColors.from(MaterialTheme.colorScheme, increasedContrast = true)
            } else {
                LocalJustDiaryColors.current
            }
            CompositionLocalProvider(
                LocalIncreasedContrast provides increased,
                LocalJustDiaryColors provides colors,
            ) {
                fillOut(LocalJustDiaryExpressiveColors.current.quietCard.toArgb())
                borderOut(colors.contentBorderStrong.toArgb())
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                        QuietCard(
                            modifier = Modifier.size(200.dp, 80.dp).testTag("quiet_card"),
                        ) {}
                    }
                }
            }
        }
    }

    @Test
    fun `quiet card has no resting border`() {
        var fill = 0
        var border = 0
        rule.setContent { ThemedCard(highContrast = false, fillOut = { fill = it }, borderOut = { border = it }) }
        rule.waitForIdle()
        val bitmap = capture("quiet_card")
        assertTrue(
            "普通对比度安静卡顶部不应出现静息描边：${Integer.toHexString(bitmap.getPixel(bitmap.width / 2, 0))}",
            close(bitmap.getPixel(bitmap.width / 2, 0), fill, 10),
        )
        assertTrue("测试底色与高对比描边色需可区分", !close(fill, border, 10))
    }

    @Test
    fun `quiet card keeps a strong border in high contrast`() {
        var fill = 0
        var border = 0
        rule.setContent { ThemedCard(highContrast = true, fillOut = { fill = it }, borderOut = { border = it }) }
        rule.waitForIdle()
        val high = capture("quiet_card")
        assertTrue(
            "高对比安静卡顶部仍应有强描边：rows=${topRows(high).map { Integer.toHexString(it) }}",
            topRows(high).any { close(it, border, 60) },
        )
    }

    @Composable
    private fun ThemedChip(highContrast: Boolean, colorOut: (Int) -> Unit, borderOut: (Int) -> Unit) {
        JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
            val increased = highContrast
            val colors = if (increased) {
                JustDiaryColors.from(MaterialTheme.colorScheme, increasedContrast = true)
            } else {
                LocalJustDiaryColors.current
            }
            CompositionLocalProvider(
                LocalIncreasedContrast provides increased,
                LocalJustDiaryColors provides colors,
            ) {
                colorOut(MaterialTheme.colorScheme.surfaceContainerHigh.toArgb())
                borderOut(colors.contentBorderStrong.toArgb())
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    FilterChipOption(
                        label = "Week",
                        selected = false,
                        onClick = {},
                        modifier = Modifier.padding(20.dp).testTag("filter_chip"),
                    )
                }
            }
        }
    }

    @Test
    fun `unselected filter chip has a visible fill and no resting outline`() {
        var container = 0
        var border = 0
        rule.setContent { ThemedChip(highContrast = false, colorOut = { container = it }, borderOut = { border = it }) }
        rule.waitForIdle()
        val bitmap = capture("filter_chip")
        val sample = bitmap.getPixel(2, bitmap.height / 2)
        assertTrue(
            "未选中 chip 必须落到 surfaceContainerHigh 填充（实际 ${Integer.toHexString(sample)}）",
            close(sample, container, 10),
        )
        assertTrue("未选中 chip 不能是透明/无边界", !close(sample, AndroidColor.TRANSPARENT, 4))
    }

    @Test
    fun `high contrast filter chip keeps a strong border`() {
        var container = 0
        var border = 0
        rule.setContent { ThemedChip(highContrast = true, colorOut = { container = it }, borderOut = { border = it }) }
        rule.waitForIdle()
        val high = capture("filter_chip")
        assertTrue(
            "高对比 chip 仍有 1.5dp 强描边：rows=${topRows(high).map { Integer.toHexString(it) }}",
            topRows(high).any { close(it, border, 60) },
        )
    }

    @Composable
    private fun SearchContent(colorOut: (Int, Int) -> Unit) {
        JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
            colorOut(
                LocalJustDiaryExpressiveColors.current.quietCard.toArgb(),
                MaterialTheme.colorScheme.primary.toArgb(),
            )
            SearchScreen(
                state = SearchUiState(keyword = "morning"),
                filterItems = emptyList(),
                appLanguage = AppSettings.LANGUAGE_EN,
                history = emptyList(),
                onKeywordChange = {},
                onCommitKeyword = {},
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    @Test
    fun `search field is borderless at rest and shows a primary focus border`() {
        var fill = 0
        var primary = 0
        rule.setContent { SearchContent { f, p -> fill = f; primary = p } }
        rule.waitForIdle()
        val resting = capture("search_field")
        assertTrue(
            "搜索框静息态无描边，应为 quietCard 填充：${Integer.toHexString(resting.getPixel(resting.width / 2, 0))}",
            close(resting.getPixel(resting.width / 2, 0), fill, 12),
        )

        rule.onNode(hasSetTextAction()).performClick()
        rule.waitForIdle()
        val focused = capture("search_field")
        assertTrue(
            "搜索框聚焦时仍需清晰的主色描边：${topRows(focused).map { Integer.toHexString(it) }}",
            topRows(focused).any { close(it, primary, 60) },
        )
    }
}
