package com.cov.justdiary.ui.theme

import android.animation.ValueAnimator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * 统一的 reduce-motion 判据。
 *
 * 同时尊重 [LocalReduceMotion]（`JustDiaryTheme` 从系统设置读入的「移除动画」）与
 * [ValueAnimator.areAnimatorsEnabled]（开发者选项 / 无障碍 / 省电）。任一为真即
 * 视为 reduce motion；`LocalReduceMotion` 本身的语义与 provider 不变。
 *
 * 这是 Compose 侧唯一入口：新增动效不要再自己拼 `LocalReduceMotion.current` 与
 * `ValueAnimator.areAnimatorsEnabled()`。
 */
@Composable
fun rememberReduceMotion(): Boolean {
    val localReduceMotion = LocalReduceMotion.current
    val animatorsEnabled = remember(localReduceMotion) {
        if (localReduceMotion) {
            false
        } else {
            runCatching { ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true)
        }
    }
    return reduceMotionFor(localReduceMotion, animatorsEnabled)
}

/** [rememberReduceMotion] 的纯逻辑，便于在 JVM 上断言两种判据的合并。 */
internal fun reduceMotionFor(localReduceMotion: Boolean, animatorsEnabled: Boolean): Boolean =
    localReduceMotion || !animatorsEnabled
