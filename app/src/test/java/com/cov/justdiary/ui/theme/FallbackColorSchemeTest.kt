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
 * C2：fallback 的 `secondaryContainer` / `onSecondaryContainer` 复用既有品牌蓝 tonal，
 * 不再落到 M3 基线紫；其它角色、dynamic 取色逻辑不在本测试的修改范围。
 */
class FallbackColorSchemeTest {

    @Test
    fun `fallback secondary roles reuse the existing brand blue tonal family`() {
        assertEquals(BrandLightPrimaryContainer, FallbackLightScheme.secondaryContainer)
        assertEquals(BrandLightOnPrimaryContainer, FallbackLightScheme.onSecondaryContainer)
        assertEquals(BrandDarkPrimaryContainer, FallbackDarkScheme.secondaryContainer)
        assertEquals(BrandDarkOnPrimaryContainer, FallbackDarkScheme.onSecondaryContainer)
    }

    @Test
    fun `fallback secondary roles replace the material baseline purple`() {
        assertNotEquals(lightColorScheme().secondaryContainer, FallbackLightScheme.secondaryContainer)
        assertNotEquals(darkColorScheme().secondaryContainer, FallbackDarkScheme.secondaryContainer)
        assertNotEquals(lightColorScheme().onSecondaryContainer, FallbackLightScheme.onSecondaryContainer)
        assertNotEquals(darkColorScheme().onSecondaryContainer, FallbackDarkScheme.onSecondaryContainer)
    }

    @Test
    fun `fallback secondary pairs meet WCAG AA contrast`() {
        val lightRatio = contrastRatio(
            FallbackLightScheme.secondaryContainer,
            FallbackLightScheme.onSecondaryContainer,
        )
        val darkRatio = contrastRatio(
            FallbackDarkScheme.secondaryContainer,
            FallbackDarkScheme.onSecondaryContainer,
        )
        assertTrue("light secondary contrast = $lightRatio", lightRatio >= 4.5)
        assertTrue("dark secondary contrast = $darkRatio", darkRatio >= 4.5)
        // 复用同一品牌蓝容器对：实测 14.06:1 / 7.25:1（容差锁住 tonal 取值）。
        assertEquals(14.06, lightRatio, 0.05)
        assertEquals(7.25, darkRatio, 0.05)
    }

    @Test
    fun `fallback keeps brand primary and leaves unrelated roles on material baseline`() {
        assertEquals(BrandLightPrimary, FallbackLightScheme.primary)
        assertEquals(BrandLightOnPrimary, FallbackLightScheme.onPrimary)
        assertEquals(BrandLightPrimaryContainer, FallbackLightScheme.primaryContainer)
        assertEquals(BrandLightOnPrimaryContainer, FallbackLightScheme.onPrimaryContainer)
        assertEquals(BrandDarkPrimary, FallbackDarkScheme.primary)
        assertEquals(BrandDarkOnPrimary, FallbackDarkScheme.onPrimary)
        assertEquals(BrandDarkPrimaryContainer, FallbackDarkScheme.primaryContainer)
        assertEquals(BrandDarkOnPrimaryContainer, FallbackDarkScheme.onPrimaryContainer)

        val baseLight = lightColorScheme()
        val baseDark = darkColorScheme()
        assertEquals(baseLight.secondary, FallbackLightScheme.secondary)
        assertEquals(baseLight.tertiary, FallbackLightScheme.tertiary)
        assertEquals(baseLight.surface, FallbackLightScheme.surface)
        assertEquals(baseDark.secondary, FallbackDarkScheme.secondary)
        assertEquals(baseDark.tertiary, FallbackDarkScheme.tertiary)
        assertEquals(baseDark.surface, FallbackDarkScheme.surface)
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
