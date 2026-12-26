package com.cov.justdiary.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** `LocalJustDiaryColors` 的派生测试（审计 §9.1；不写死新 hex，全部跟 colorScheme 走）。 */
class JustDiaryColorsTest {

    private val schemes = listOf(lightColorScheme(), darkColorScheme())

    @Test
    fun `just diary colors derive from the active color scheme`() {
        for (scheme in schemes) {
            val colors = JustDiaryColors.from(scheme, increasedContrast = false)

            assertEquals(scheme.scrim, colors.imageScrim)
            // §9.1 唯一固定白例外：DiaryImagePreview 的三处 Color.White。
            assertEquals(Color.White, colors.onImage)
            assertEquals(scheme.surface.copy(alpha = 0.82f), colors.imageSurface)
            assertEquals(scheme.scrim.copy(alpha = 0.32f), colors.scrimBusy)
            assertEquals(scheme.primary, colors.chartFill)
            assertEquals(scheme.surfaceContainerHighest, colors.chartFillTrack)
            assertEquals(scheme.primaryContainer, colors.chartFillMuted)
            assertEquals(scheme.outlineVariant, colors.contentBorder)
            assertEquals(scheme.onSurfaceVariant, colors.contentBorderStrong)
            assertEquals(scheme.onSurface.copy(alpha = 0.38f), colors.overlayContentDisabled)
        }
    }

    @Test
    fun `content border follows increased contrast`() {
        for (scheme in schemes) {
            val normal = JustDiaryColors.from(scheme, increasedContrast = false)
            val high = JustDiaryColors.from(scheme, increasedContrast = true)

            assertNotEquals(scheme.outlineVariant, scheme.onSurfaceVariant)
            assertEquals(scheme.onSurfaceVariant, high.contentBorder)
            assertEquals(scheme.onSurfaceVariant, high.contentBorderStrong)
            // 高对比只影响内容边框；其他派生字段不应被意外改写。
            assertEquals(normal.copy(contentBorder = high.contentBorder), high)
        }
    }
}
