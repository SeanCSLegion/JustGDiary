package com.cov.justdiary.ui.components

import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape

/**
 * 让按压 ripple 只绘制在带 [shape] 的覆盖层上，而不裁剪内容。
 *
 * 使用方式：
 * - 交给 [content] 的交互节点必须使用同一个 [interactionSource]，并显式传
 *   `indication = null`（例如 `clickable` / `toggleable` / `selectable`）；
 * - 普通「形状即容器」的按钮优先用带 `onClick`/`selected` 的 Material `Surface` 或
 *   `.clip(shape).clickable(...)`（clip 必须在 clickable 之前）；
 * - 只有在「视觉形状小于触控区」或「内容不能被圆角裁剪」时才需要这个宿主：
 *   例如整行设置项（内容里有 44dp 图标，不能裁）和 48dp 触控 / 40dp 视觉圆的
 *   格式栏按钮（FormatButton 自己用同样的 interactionSource + indication 结构）。
 *
 * 这里不能改成给父 Box 直接加 `clip(shape)`：那会把图标、文字等真实内容一起裁掉，
 * 只是把「矩形 ripple」换成了「圆角裁内容」，并没有修好问题。
 */
@Composable
internal fun ShapedPressFeedback(
    interactionSource: MutableInteractionSource,
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .indication(
                    interactionSource = interactionSource,
                    indication = ripple(),
                ),
        )
        content()
    }
}
