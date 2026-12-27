package com.cov.justdiary.ui.theme

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.DelegatableNode

/**
 * 不绘制任何按压 / hover / focus 状态层的 [Indication]。
 *
 * 主题同时把 Material 的 `LocalRippleConfiguration` 置为 null；两者一起覆盖：
 * - `clickable` / `selectable` / `toggleable` 默认从 [androidx.compose.foundation.LocalIndication]
 *   取到的指示；
 * - Material 组件内部显式使用的 `ripple()`。
 *
 * 点击后的状态变化（选中、切页、弹层）仍由原有业务状态负责，不改变语义或触控区。
 */
internal object NoPressIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = object : Modifier.Node() {}

    override fun hashCode(): Int = 0x4e6f5269

    override fun equals(other: Any?): Boolean = other === this
}
