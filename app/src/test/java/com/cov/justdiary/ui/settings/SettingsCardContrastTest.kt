package com.cov.justdiary.ui.settings

import androidx.compose.ui.graphics.Color
import com.cov.justdiary.ui.theme.FallbackDarkScheme
import com.cov.justdiary.ui.theme.FallbackLightScheme
import com.cov.justdiary.ui.theme.JustDiaryExpressiveColors
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/**
 * 彩色设置卡上的小字号说明文字必须达到 WCAG AA 4.5:1。
 * 这些颜色带 alpha，直接对容器做混合后计算；回退色板是关闭动态色时的可见形态。
 */
class SettingsCardContrastTest {

    @Test
    fun `light fallback card supporting text meets aa`() {
        assertSupportingContrast(dark = false, scheme = FallbackLightScheme, minimum = 4.5)
    }

    @Test
    fun `dark fallback card supporting text meets aa`() {
        assertSupportingContrast(dark = true, scheme = FallbackDarkScheme, minimum = 4.5)
    }

    private fun assertSupportingContrast(
        dark: Boolean,
        scheme: androidx.compose.material3.ColorScheme,
        minimum: Double,
    ) {
        val expressive = JustDiaryExpressiveColors.from(scheme, dark)
        SettingsCardTone.entries.forEach { tone ->
            val style = settingsCardStyle(tone, scheme, expressive)
            val supporting = style.supporting.compositeOver(style.container)
            val ratio = contrast(supporting, style.container)
            assertTrue(
                "$tone supporting text contrast $ratio is below $minimum",
                ratio >= minimum,
            )
        }
    }

    private fun Color.compositeOver(background: Color): Color {
        val a = alpha
        return Color(
            red = red * a + background.red * (1 - a),
            green = green * a + background.green * (1 - a),
            blue = blue * a + background.blue * (1 - a),
        )
    }

    private fun contrast(a: Color, b: Color): Double {
        val la = relativeLuminance(a)
        val lb = relativeLuminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(value: Float): Double {
            val v = value.toDouble()
            return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) +
            0.7152 * channel(color.green) +
            0.0722 * channel(color.blue)
    }
}
