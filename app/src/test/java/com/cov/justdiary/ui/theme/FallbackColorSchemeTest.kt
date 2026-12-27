package com.cov.justdiary.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/**
 * Expressive fallback：保留品牌蓝 primary，补齐 berry secondary、teal tertiary、
 * error 与中性表面；关闭动态色时不再退到 M3 基线紫。
 */
class FallbackColorSchemeTest {

    @Test
    fun `fallback secondary roles use the berry tonal family`() {
        assertEquals(Color(0xFFFFD8E6), FallbackLightScheme.secondaryContainer)
        assertEquals(Color(0xFF3C0024), FallbackLightScheme.onSecondaryContainer)
        assertEquals(Color(0xFF7A2949), FallbackDarkScheme.secondaryContainer)
        assertEquals(Color(0xFFFFD9E2), FallbackDarkScheme.onSecondaryContainer)
    }

    @Test
    fun `fallback keeps the brand primary family`() {
        assertEquals(BrandLightPrimary, FallbackLightScheme.primary)
        assertEquals(BrandLightOnPrimary, FallbackLightScheme.onPrimary)
        assertEquals(BrandLightPrimaryContainer, FallbackLightScheme.primaryContainer)
        assertEquals(BrandLightOnPrimaryContainer, FallbackLightScheme.onPrimaryContainer)
        assertEquals(BrandDarkPrimary, FallbackDarkScheme.primary)
        assertEquals(BrandDarkOnPrimary, FallbackDarkScheme.onPrimary)
        assertEquals(BrandDarkPrimaryContainer, FallbackDarkScheme.primaryContainer)
        assertEquals(BrandDarkOnPrimaryContainer, FallbackDarkScheme.onPrimaryContainer)
    }

    @Test
    fun `fallback no longer inherits the material baseline secondary or surfaces`() {
        val baseLight = lightColorScheme()
        val baseDark = darkColorScheme()
        assertNotEquals(baseLight.secondary, FallbackLightScheme.secondary)
        assertNotEquals(baseLight.secondaryContainer, FallbackLightScheme.secondaryContainer)
        assertNotEquals(baseLight.tertiary, FallbackLightScheme.tertiary)
        assertNotEquals(baseLight.tertiaryContainer, FallbackLightScheme.tertiaryContainer)
        assertNotEquals(baseLight.surfaceContainerLow, FallbackLightScheme.surfaceContainerLow)
        assertNotEquals(baseLight.surfaceContainerHigh, FallbackLightScheme.surfaceContainerHigh)
        assertNotEquals(baseDark.secondary, FallbackDarkScheme.secondary)
        assertNotEquals(baseDark.secondaryContainer, FallbackDarkScheme.secondaryContainer)
        assertNotEquals(baseDark.tertiary, FallbackDarkScheme.tertiary)
        assertNotEquals(baseDark.surfaceContainerLow, FallbackDarkScheme.surfaceContainerLow)
    }

    @Test
    fun `fallback roles meet WCAG AA contrast`() {
        val lightPairs = listOf(
            "primary" to (FallbackLightScheme.primary to FallbackLightScheme.onPrimary),
            "primaryContainer" to (FallbackLightScheme.primaryContainer to FallbackLightScheme.onPrimaryContainer),
            "secondary" to (FallbackLightScheme.secondary to FallbackLightScheme.onSecondary),
            "secondaryContainer" to (FallbackLightScheme.secondaryContainer to FallbackLightScheme.onSecondaryContainer),
            "tertiary" to (FallbackLightScheme.tertiary to FallbackLightScheme.onTertiary),
            "tertiaryContainer" to (FallbackLightScheme.tertiaryContainer to FallbackLightScheme.onTertiaryContainer),
            "error" to (FallbackLightScheme.error to FallbackLightScheme.onError),
            "errorContainer" to (FallbackLightScheme.errorContainer to FallbackLightScheme.onErrorContainer),
        )
        val darkPairs = listOf(
            "primary" to (FallbackDarkScheme.primary to FallbackDarkScheme.onPrimary),
            "primaryContainer" to (FallbackDarkScheme.primaryContainer to FallbackDarkScheme.onPrimaryContainer),
            "secondary" to (FallbackDarkScheme.secondary to FallbackDarkScheme.onSecondary),
            "secondaryContainer" to (FallbackDarkScheme.secondaryContainer to FallbackDarkScheme.onSecondaryContainer),
            "tertiary" to (FallbackDarkScheme.tertiary to FallbackDarkScheme.onTertiary),
            "tertiaryContainer" to (FallbackDarkScheme.tertiaryContainer to FallbackDarkScheme.onTertiaryContainer),
            "error" to (FallbackDarkScheme.error to FallbackDarkScheme.onError),
            "errorContainer" to (FallbackDarkScheme.errorContainer to FallbackDarkScheme.onErrorContainer),
        )
        for ((name, pair) in lightPairs) {
            val ratio = contrastRatio(pair.first, pair.second)
            assertTrue("light $name contrast = $ratio", ratio >= 4.5)
        }
        for ((name, pair) in darkPairs) {
            val ratio = contrastRatio(pair.first, pair.second)
            assertTrue("dark $name contrast = $ratio", ratio >= 4.5)
        }
        assertEquals(5.17, contrastRatio(FallbackLightScheme.primary, FallbackLightScheme.onPrimary), 0.05)
        assertEquals(13.32, contrastRatio(FallbackLightScheme.secondaryContainer, FallbackLightScheme.onSecondaryContainer), 0.05)
        assertEquals(7.25, contrastRatio(FallbackDarkScheme.primaryContainer, FallbackDarkScheme.onPrimaryContainer), 0.05)
    }

    @Test
    fun `fallback neutral surfaces follow the documented scale`() {
        assertEquals(Color(0xFFFBFAFF), FallbackLightScheme.surface)
        assertEquals(Color(0xFFFFFFFF), FallbackLightScheme.surfaceContainerLowest)
        assertEquals(Color(0xFFF5F4FC), FallbackLightScheme.surfaceContainerLow)
        assertEquals(Color(0xFFEFEEF7), FallbackLightScheme.surfaceContainer)
        assertEquals(Color(0xFFE9E8F1), FallbackLightScheme.surfaceContainerHigh)
        assertEquals(Color(0xFFE3E2EB), FallbackLightScheme.surfaceContainerHighest)
        assertEquals(Color(0xFF111318), FallbackDarkScheme.surface)
        assertEquals(Color(0xFF0C0E12), FallbackDarkScheme.surfaceContainerLowest)
        assertEquals(Color(0xFF171A1F), FallbackDarkScheme.surfaceContainerLow)
        assertEquals(Color(0xFF26292E), FallbackDarkScheme.surfaceContainerHigh)
    }

    /** WCAG 2.x relative luminance contrast（sRGB 通道）。 */
    private fun contrastRatio(a: Color, b: Color): Double {
        val la = relativeLuminance(a)
        val lb = relativeLuminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(value: Float): Double {
            val v = value.toDouble()
            return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }
}
