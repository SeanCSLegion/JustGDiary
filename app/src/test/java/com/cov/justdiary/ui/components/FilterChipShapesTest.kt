package com.cov.justdiary.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ChipShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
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
 * C3：Search 筛选 chip 的 shape 规则。
 *
 * 正常 = 未选中 small(8dp) / 选中 full / 按下 small(8dp)；
 * reduce motion = 三个状态都 small（不 morph；选中仍由颜色 + 勾选图标表达）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FilterChipShapesTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `normal filter chip shapes are small, full and small`() {
        val shapes = filterChipShapesFor(JustDiaryShapes, reduceMotion = false)

        assertEquals(JustDiaryShapes.small, shapes.shape)
        assertEquals(CircleShape, shapes.selectedShape)
        assertEquals(JustDiaryShapes.small, shapes.pressedShape)
        assertNotEquals(
            "选中态必须与未选中/按下态不同，shape morph 才有可见变化",
            shapes.shape,
            shapes.selectedShape,
        )
    }

    @Test
    fun `reduce motion filter chip shapes are all small`() {
        val shapes = filterChipShapesFor(JustDiaryShapes, reduceMotion = true)

        assertEquals(JustDiaryShapes.small, shapes.shape)
        assertEquals(JustDiaryShapes.small, shapes.selectedShape)
        assertEquals(JustDiaryShapes.small, shapes.pressedShape)
        // 三个状态全等：不依赖内部动画是否被系统快进，reduce 分支本身就是 static。
        assertEquals(
            ChipShapes(
                shape = JustDiaryShapes.small,
                selectedShape = JustDiaryShapes.small,
                pressedShape = JustDiaryShapes.small,
            ),
            shapes,
        )
    }

    @Test
    fun `remember filter chip shapes honors local reduce motion`() {
        var reduced: ChipShapes? = null
        var reduceMotionInside: Boolean? = null

        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                // 正常分支由纯函数测试覆盖；这里只验证 LocalReduceMotion=true 时，主题内的
                // rememberReduceMotion() 与 rememberFilterChipShapes() 都进入 reduce 分支。
                CompositionLocalProvider(LocalReduceMotion provides true) {
                    reduced = rememberFilterChipShapes()
                    reduceMotionInside = rememberReduceMotion()
                }
            }
        }
        rule.waitForIdle()

        assertTrue("reduce motion 必须真的进入 rememberReduceMotion() 的 true 分支", reduceMotionInside == true)
        val reducedShapes = checkNotNull(reduced)
        assertEquals(JustDiaryShapes.small, reducedShapes.selectedShape)
        assertEquals(JustDiaryShapes.small, reducedShapes.pressedShape)
        assertEquals(JustDiaryShapes.small, reducedShapes.shape)
    }
}
