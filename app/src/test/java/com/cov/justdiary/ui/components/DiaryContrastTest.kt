package com.cov.justdiary.ui.components

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.cov.justdiary.ui.theme.JustDiaryColors
import com.cov.justdiary.ui.theme.LocalIncreasedContrast
import com.cov.justdiary.ui.theme.LocalJustDiaryColors
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 高对比度的输入框边框：普通对比度必须逐项等于 Material 默认，只有高对比加深。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DiaryContrastTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `outlined text field borders strengthen only in high contrast`() {
        var scheme: ColorScheme? = null
        var defaultColors: TextFieldColors? = null
        var normalColors: TextFieldColors? = null
        var highColors: TextFieldColors? = null

        rule.setContent {
            MaterialTheme {
                scheme = MaterialTheme.colorScheme
                defaultColors = OutlinedTextFieldDefaults.colors()
                CompositionLocalProvider(
                    LocalIncreasedContrast provides false,
                    LocalJustDiaryColors provides JustDiaryColors.from(
                        MaterialTheme.colorScheme,
                        increasedContrast = false,
                    ),
                ) {
                    normalColors = diaryOutlinedTextFieldColors()
                }
                CompositionLocalProvider(
                    LocalIncreasedContrast provides true,
                    LocalJustDiaryColors provides JustDiaryColors.from(
                        MaterialTheme.colorScheme,
                        increasedContrast = true,
                    ),
                ) {
                    highColors = diaryOutlinedTextFieldColors()
                }
            }
        }
        rule.waitForIdle()

        val palette = scheme!!
        val default = defaultColors!!
        val normal = normalColors!!
        val high = highColors!!

        assertEquals(default.focusedIndicatorColor, normal.focusedIndicatorColor)
        assertEquals(default.unfocusedIndicatorColor, normal.unfocusedIndicatorColor)
        assertEquals(default.disabledIndicatorColor, normal.disabledIndicatorColor)
        assertEquals(default.errorIndicatorColor, normal.errorIndicatorColor)

        assertEquals(palette.onSurfaceVariant, high.focusedIndicatorColor)
        assertEquals(palette.onSurfaceVariant, high.unfocusedIndicatorColor)
        assertEquals(palette.onSurfaceVariant, high.disabledIndicatorColor)
        assertEquals(palette.error, high.errorIndicatorColor)

        // 除边框之外的文字、容器、光标等保持默认，不盲改颜色。
        assertEquals(default.focusedTextColor, high.focusedTextColor)
        assertEquals(default.unfocusedContainerColor, high.unfocusedContainerColor)
        assertEquals(default.cursorColor, high.cursorColor)
        assertEquals(default.focusedLabelColor, high.focusedLabelColor)
    }
}
