package com.cov.justdiary.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonShapes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.ui.theme.JustDiaryShapes
import com.cov.justdiary.ui.theme.JustDiaryTheme
import com.cov.justdiary.ui.theme.LocalReduceMotion
import com.cov.justdiary.ui.theme.rememberReduceMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * C4：Home 主 CTA 的 Button 按压 shape 规则。
 *
 * 正常 = 静息 pill（CircleShape）/ 按下 small(8dp)；reduce = 两个状态都 pill（不 morph）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PrimaryCtaButtonShapesTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `normal primary CTA button shapes are pill and small pressed`() {
        val shapes = primaryCtaButtonShapesFor(JustDiaryShapes, reduceMotion = false)

        assertEquals("静息保持当前 Button 的 pill", CircleShape, shapes.shape)
        assertEquals("按下 morph 到 8dp small", JustDiaryShapes.small, shapes.pressedShape)
        assertNotEquals("按下态必须与静息不同，shape morph 才有变化", shapes.shape, shapes.pressedShape)
    }

    @Test
    fun `reduce motion primary CTA button shapes are both pill`() {
        val shapes = primaryCtaButtonShapesFor(JustDiaryShapes, reduceMotion = true)

        assertEquals(CircleShape, shapes.shape)
        assertEquals(CircleShape, shapes.pressedShape)
        assertEquals("reduce 下静息/按下同形状，不 morph", shapes.shape, shapes.pressedShape)
    }

    @Test
    fun `home write fab keeps its 28dp resting shape and shares the pressed small shape`() {
        val resting = RoundedCornerShape(28.dp)
        val normal = primaryCtaButtonShapesFor(JustDiaryShapes, reduceMotion = false, restingShape = resting)
        val reduced = primaryCtaButtonShapesFor(JustDiaryShapes, reduceMotion = true, restingShape = resting)

        assertEquals(resting, normal.shape)
        assertEquals(JustDiaryShapes.small, normal.pressedShape)
        assertEquals(resting, reduced.shape)
        assertEquals(resting, reduced.pressedShape)
    }

    @Test
    fun `remember primary CTA button shapes honors local reduce motion`() {
        var reduced: ButtonShapes? = null
        var reduceMotionInside: Boolean? = null

        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                CompositionLocalProvider(LocalReduceMotion provides true) {
                    reduced = rememberPrimaryCtaButtonShapes()
                    reduceMotionInside = rememberReduceMotion()
                }
            }
        }
        rule.waitForIdle()

        assertTrue("reduce motion 必须真的进入 rememberReduceMotion() 的 true 分支", reduceMotionInside == true)
        val reducedShapes = checkNotNull(reduced)
        assertEquals(CircleShape, reducedShapes.shape)
        assertEquals(CircleShape, reducedShapes.pressedShape)
    }
}
