package com.cov.justdiary.ui.home

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import com.cov.justdiary.app.DebugFlags
import com.cov.justdiary.ui.theme.JustDiaryEasing
import com.cov.justdiary.ui.theme.JustDiaryMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 首页动效规格的纯断言：不依赖真实时间 / 帧率。
 *
 * 固定住正常时长/曲线、morph 的 600ms + iOS cubic 与 180ms / 3000ms 特殊分支，
 * 以及 each reduce 分支确实用 snap 直接到终值。
 */
class HomeMotionTest {

    @Test
    fun `home morph keeps the ios curve and all special branches`() {
        val normal = homeMorphSpec(reduceMotion = false, slowMorph = false) as TweenSpec<*>
        assertEquals(600, normal.durationMillis)
        assertEquals(JustDiaryMotion.MorphMs, normal.durationMillis)
        assertEquals(JustDiaryEasing.Morph, normal.easing)
        assertEquals(0f, JustDiaryEasing.Morph.transform(0f), 1e-6f)
        assertEquals(1f, JustDiaryEasing.Morph.transform(1f), 1e-6f)

        val reduced = homeMorphSpec(reduceMotion = true, slowMorph = false) as TweenSpec<*>
        assertEquals(180, reduced.durationMillis)
        assertEquals(JustDiaryEasing.Linear, reduced.easing)

        val slow = homeMorphSpec(reduceMotion = false, slowMorph = true) as TweenSpec<*>
        assertEquals(DebugFlags.SLOW_MORPH_DURATION_MS, slow.durationMillis)
        assertEquals(3000, slow.durationMillis)
        assertEquals(JustDiaryEasing.Linear, slow.easing)

        // reduce 优先于调试慢放（与旧 when 顺序一致）。
        val both = homeMorphSpec(reduceMotion = true, slowMorph = true) as TweenSpec<*>
        assertEquals(180, both.durationMillis)
        assertEquals(JustDiaryEasing.Linear, both.easing)
    }

    @Test
    fun `drag pager settle snaps under reduce motion and keeps normal timing`() {
        assertTrue(dragPagerSettleSpec(reduceMotion = true, settled = true) is SnapSpec<*>)
        assertTrue(dragPagerSettleSpec(reduceMotion = true, settled = false) is SnapSpec<*>)

        val settle = dragPagerSettleSpec(reduceMotion = false, settled = true) as TweenSpec<*>
        assertEquals(220, settle.durationMillis)
        assertEquals(JustDiaryMotion.DefaultMs, settle.durationMillis)
        assertEquals(JustDiaryEasing.Standard, settle.easing)

        val cancel = dragPagerSettleSpec(reduceMotion = false, settled = false) as TweenSpec<*>
        assertEquals(180, cancel.durationMillis)
        assertEquals(JustDiaryEasing.Standard, cancel.easing)
    }

    @Test
    fun `month flow jump and scroll indicator snap under reduce motion`() {
        assertTrue(monthFlowJumpSpec(reduceMotion = true) is SnapSpec<*>)
        val jump = monthFlowJumpSpec(reduceMotion = false) as TweenSpec<*>
        assertEquals(300, jump.durationMillis)
        assertEquals(JustDiaryEasing.Standard, jump.easing)

        assertTrue(flowScrollIndicatorSpec(reduceMotion = true) is SnapSpec<*>)
        val indicator = flowScrollIndicatorSpec(reduceMotion = false) as TweenSpec<*>
        assertEquals(180, indicator.durationMillis)
        assertEquals(JustDiaryEasing.Standard, indicator.easing)
    }

    @Test
    fun `month flow fling keeps its spring normally and snaps under reduce motion`() {
        assertTrue(monthFlowFlingSpec(reduceMotion = true) is SnapSpec<*>)

        val spring = monthFlowFlingSpec(reduceMotion = false) as SpringSpec<*>
        assertEquals(MonthFlowPhysics.SPRING_DAMPING_RATIO, spring.dampingRatio, 0f)
        assertEquals(MonthFlowPhysics.SPRING_STIFFNESS, spring.stiffness, 0f)
        assertEquals(0.5f, spring.visibilityThreshold)
        assertEquals(1.14f, spring.dampingRatio, 0f)
        assertEquals(130f, spring.stiffness, 0f)
    }
}
