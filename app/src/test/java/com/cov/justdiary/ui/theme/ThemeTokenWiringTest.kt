package com.cov.justdiary.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.cov.justdiary.model.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** `JustDiaryTheme` 确实把 B4 第一批的 token 接进了主题 / CompositionLocal。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ThemeTokenWiringTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `just diary theme provides shapes, typography and derived colors`() {
        var providedShapes: Shapes? = null
        var providedScheme: ColorScheme? = null
        var providedColors: JustDiaryColors? = null
        var providedTypography: Typography? = null
        var increasedContrast = false
        var fontScale = 1f

        rule.setContent {
            JustDiaryTheme(
                themeMode = AppSettings.THEME_LIGHT,
                dynamicColor = false,
            ) {
                providedShapes = MaterialTheme.shapes
                providedScheme = MaterialTheme.colorScheme
                providedColors = LocalJustDiaryColors.current
                providedTypography = MaterialTheme.typography
                increasedContrast = LocalIncreasedContrast.current
                fontScale = LocalDensity.current.fontScale
            }
        }
        rule.waitForIdle()

        val scheme = providedScheme!!
        val typography = providedTypography!!
        assertEquals(JustDiaryShapes, providedShapes)
        assertEquals(JustDiaryColors.from(scheme, increasedContrast), providedColors)
        assertEquals(justDiaryTypography(fontScale), typography)
        assertEquals(22f, typography.titleLargeEmphasized.fontSize.value, 1e-3f)
        assertEquals(16f, typography.bodyLargeEmphasized.fontSize.value, 1e-3f)
    }
}
