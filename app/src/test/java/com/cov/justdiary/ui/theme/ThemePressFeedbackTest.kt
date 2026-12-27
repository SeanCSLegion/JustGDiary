package com.cov.justdiary.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.cov.justdiary.model.AppSettings
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 主题全局关闭 foundation indication 与 Material ripple 状态层。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ThemePressFeedbackTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `theme disables default indication and material ripple configuration`() {
        var captured = false
        var indication: Any? = null
        var rippleConfigured = false
        var rippleConfiguration: Any? = null

        rule.setContent {
            JustDiaryTheme(
                themeMode = AppSettings.THEME_LIGHT,
                dynamicColor = false,
            ) {
                captured = true
                indication = LocalIndication.current
                rippleConfiguration = LocalRippleConfiguration.current
                rippleConfigured = LocalRippleConfiguration.current != null
            }
        }

        rule.runOnIdle {
            assertTrue(captured)
            assertSame(NoPressIndication, indication)
            assertTrue("Material ripple 配置应为 null", !rippleConfigured)
            assertNull(rippleConfiguration)
        }
    }

    @Test
    fun `pressing a material clickable surface draws no ripple or state layer`() {
        rule.setContent {
            JustDiaryTheme(
                themeMode = AppSettings.THEME_LIGHT,
                dynamicColor = false,
            ) {
                Box(modifier = Modifier.size(160.dp)) {
                    Surface(
                        onClick = {},
                        modifier = Modifier.size(120.dp).testTag("press_target"),
                        color = Color(0xFFDDE8FF),
                        contentColor = Color.Black,
                    ) {}
                }
            }
        }

        val target = rule.onNodeWithTag("press_target")
        val idle = target.captureToImage().asAndroidBitmap()
        target.performTouchInput { down(center) }
        rule.waitForIdle()
        val pressed = target.captureToImage().asAndroidBitmap()
        assertTrue("按下 Material Surface 不应出现任何 ripple / 阴影状态层", idle.sameAs(pressed))
        target.performTouchInput { up() }
    }
}
