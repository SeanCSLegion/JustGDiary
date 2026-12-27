package com.cov.justdiary.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Shape
import com.cov.justdiary.ui.theme.rememberReduceMotion

/**
 * C4：主 CTA 的 Button 按压 shape 规则（唯一来源，便于单测）。
 *
 * - 正常：静息 = full / pill（`CircleShape`，与当前 `ButtonDefaults.shape` 一致）；
 *   按下 = `MaterialTheme.shapes.small`（8dp）；松手回 pill。
 * - reduce motion：静息与按下都 = full（保持静息 pill，不 morph）。
 *
 * 仅用于 Button 的 `shapes =` 重载；该重载内部用 Material 3 1.5.0 的
 * `MotionSchemeKeyTokens.DefaultEffects`（源码注释明确避免 bounce），不要自定义按压动画。
 * 该重载的默认 contentPadding 是 `contentPaddingFor(MinHeight)`（small 尺寸），与普通
 * `Button` 的 `ButtonDefaults.ContentPadding` 不同；调用点必须显式传回
 * `contentPadding = ButtonDefaults.ContentPadding`，否则按钮会变小。
 */
internal fun primaryCtaButtonShapesFor(
    shapes: Shapes,
    reduceMotion: Boolean,
): ButtonShapes = if (reduceMotion) {
    ButtonShapes(shape = CircleShape, pressedShape = CircleShape)
} else {
    ButtonShapes(shape = CircleShape, pressedShape = shapes.small)
}

/** 有阴影的悬浮按钮：按下不改形状，避免阴影轮廓随按压变化。 */
internal fun staticButtonShapesFor(shape: Shape): ButtonShapes =
    ButtonShapes(shape = shape, pressedShape = shape)

@Composable
internal fun rememberPrimaryCtaButtonShapes(): ButtonShapes {
    val reduceMotion = rememberReduceMotion()
    val shapes = MaterialTheme.shapes
    return remember(shapes, reduceMotion) { primaryCtaButtonShapesFor(shapes, reduceMotion) }
}
