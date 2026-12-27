package com.cov.justdiary.ui.theme

import android.animation.ValueAnimator
import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.cov.justdiary.model.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** `JustDiaryTheme` 把 B4 token 接进主题 / CompositionLocal；无包装时回退到 light 派生值。 */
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
        var providedMotionScheme: MotionScheme? = null
        var providedExpressiveColors: JustDiaryExpressiveColors? = null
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
                providedMotionScheme = MaterialTheme.motionScheme
                providedExpressiveColors = LocalJustDiaryExpressiveColors.current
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
        assertSame(MotionScheme.expressive(), providedMotionScheme)
        assertEquals(
            JustDiaryExpressiveColors.from(scheme, dark = false),
            providedExpressiveColors,
        )
        assertEquals(22f, typography.titleLargeEmphasized.fontSize.value, 1e-3f)
        assertEquals(16f, typography.bodyLargeEmphasized.fontSize.value, 1e-3f)
    }

    @Test
    fun `just diary theme uses the expressive motion scheme by default`() {
        var providedMotionScheme: MotionScheme? = null

        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                providedMotionScheme = MaterialTheme.motionScheme
            }
        }
        rule.waitForIdle()

        assertSame(MotionScheme.expressive(), providedMotionScheme)
        assertNotEquals(MotionScheme.standard(), providedMotionScheme)
    }

    @Test
    fun `explicit light and dark fallback schemes survive the expressive theme entry`() {
        var light: ColorScheme? = null
        var dark: ColorScheme? = null

        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                light = MaterialTheme.colorScheme
            }
            JustDiaryTheme(themeMode = AppSettings.THEME_DARK, dynamicColor = false) {
                dark = MaterialTheme.colorScheme
            }
        }
        rule.waitForIdle()

        val capturedLight = checkNotNull(light)
        val capturedDark = checkNotNull(dark)
        assertEquals(FallbackLightScheme, capturedLight)
        assertEquals(FallbackDarkScheme, capturedDark)
        assertEquals(Color(0xFFFFD8E6), capturedLight.secondaryContainer)
        assertEquals(Color(0xFF3C0024), capturedLight.onSecondaryContainer)
        assertEquals(Color(0xFF7A2949), capturedDark.secondaryContainer)
        assertEquals(Color(0xFFFFD9E2), capturedDark.onSecondaryContainer)
        assertNotEquals(capturedLight, capturedDark)
    }

    @Test
    fun `dynamic light and dark color schemes are kept when dynamic color is on`() {
        var context: Context? = null
        var light: ColorScheme? = null
        var dark: ColorScheme? = null

        rule.setContent {
            context = LocalContext.current
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = true) {
                light = MaterialTheme.colorScheme
            }
            JustDiaryTheme(themeMode = AppSettings.THEME_DARK, dynamicColor = true) {
                dark = MaterialTheme.colorScheme
            }
        }
        rule.waitForIdle()

        val ctx = context!!
        // ColorScheme 没有数据类 equals；用 toString 比较全部角色（同时锁住 dynamic 没丢）。
        assertEquals(dynamicLightColorScheme(ctx).toString(), light.toString())
        assertEquals(dynamicDarkColorScheme(ctx).toString(), dark.toString())
        assertNotEquals(FallbackLightScheme, light)
        assertNotEquals(FallbackDarkScheme, dark)
        assertNotEquals(light, dark)
    }

    @Test
    fun `material theme without just diary wrapper falls back to light derived colors`() {
        var colors: JustDiaryColors? = null

        rule.setContent {
            MaterialTheme { colors = LocalJustDiaryColors.current }
        }
        rule.waitForIdle()

        assertEquals(
            JustDiaryColors.from(lightColorScheme(), increasedContrast = false),
            colors,
        )
    }

    @Test
    fun `reduce motion helper honors local reduce motion`() {
        var reduceMotion: Boolean? = null
        rule.setContent {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                reduceMotion = rememberReduceMotion()
            }
        }
        rule.waitForIdle()

        assertEquals(true, reduceMotion)
    }

    @Test
    fun `reduce motion helper follows animator availability when local is false`() {
        var reduceMotion: Boolean? = null
        rule.setContent {
            CompositionLocalProvider(LocalReduceMotion provides false) {
                reduceMotion = rememberReduceMotion()
            }
        }
        rule.waitForIdle()

        assertEquals(!ValueAnimator.areAnimatorsEnabled(), reduceMotion)
    }
}
