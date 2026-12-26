package com.cov.justdiary.ui.home

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import com.cov.justdiary.app.DebugFlags
import com.cov.justdiary.ui.theme.JustDiaryEasing
import com.cov.justdiary.ui.theme.JustDiaryMotion

/**
 * 首页动效的规格选择。
 *
 * 集中在这里，让 reduce-motion 分支、正常时长/曲线可以只靠 [AnimationSpec] 断言，
 * 不必依赖真实时间或设备帧率。所有数值与原调用点逐项相同。
 */

/** 月↔周 / 年↔月 morph。600ms + iOS cubic 与 180ms / 3000ms 两个特殊分支都保留。 */
internal fun homeMorphSpec(reduceMotion: Boolean, slowMorph: Boolean): AnimationSpec<Float> = when {
    reduceMotion -> tween(
        durationMillis = JustDiaryMotion.ReducedMorphMs,
        easing = JustDiaryEasing.Linear,
    )
    slowMorph -> tween(
        durationMillis = DebugFlags.SLOW_MORPH_DURATION_MS,
        easing = JustDiaryEasing.Linear,
    )
    else -> tween(
        durationMillis = JustDiaryMotion.MorphMs,
        easing = JustDiaryEasing.Morph,
    )
}

/** 年层上下翻年 / 周条横向翻周的松手落定；reduce 时直接到终值。 */
internal fun dragPagerSettleSpec(reduceMotion: Boolean, settled: Boolean): AnimationSpec<Float> =
    if (reduceMotion) {
        snap()
    } else {
        tween(
            durationMillis = if (settled) {
                JustDiaryMotion.DefaultMs
            } else {
                CalendarLayout.DragPagerMath.PAGE_CANCEL_MS
            },
            easing = JustDiaryEasing.Standard,
        )
    }

/** 月流外部跳月（今天 / 年历点月 / 无障碍翻月）。300ms 无同值 token，保留本地常量。 */
internal fun monthFlowJumpSpec(reduceMotion: Boolean): AnimationSpec<Float> =
    if (reduceMotion) {
        snap()
    } else {
        tween(
            durationMillis = CalendarLayout.PAGE_SETTLE_DURATION_MS,
            easing = JustDiaryEasing.Standard,
        )
    }

/** 月流右侧滚动条 alpha（180ms 无同值 token，保留该局部时长）。 */
internal fun flowScrollIndicatorSpec(reduceMotion: Boolean): AnimationSpec<Float> =
    if (reduceMotion) {
        snap()
    } else {
        tween(
            durationMillis = 180,
            easing = JustDiaryEasing.Standard,
        )
    }

/** 月流松手惯性：reduce 时直接到投影落点；正常仍是原阻尼比 / 刚度 / 阈值。 */
internal fun monthFlowFlingSpec(reduceMotion: Boolean): AnimationSpec<Float> =
    if (reduceMotion) {
        snap()
    } else {
        spring(
            dampingRatio = MonthFlowPhysics.SPRING_DAMPING_RATIO,
            stiffness = MonthFlowPhysics.SPRING_STIFFNESS,
            visibilityThreshold = 0.5f,
        )
    }
