package com.cov.justdiary.ui.theme

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 统一 reduce-motion 判据的纯逻辑测试。 */
class ReduceMotionTest {

    @Test
    fun `local reduce motion and disabled animators both reduce`() {
        assertFalse(reduceMotionFor(localReduceMotion = false, animatorsEnabled = true))
        assertTrue(reduceMotionFor(localReduceMotion = false, animatorsEnabled = false))
        assertTrue(reduceMotionFor(localReduceMotion = true, animatorsEnabled = true))
        assertTrue(reduceMotionFor(localReduceMotion = true, animatorsEnabled = false))
    }
}
