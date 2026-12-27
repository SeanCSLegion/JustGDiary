package com.cov.justdiary.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription

/**
 * 图标动作按钮的统一语义模板：
 * - 角色固定为 [Role.Button]；
 * - 图标本身仍是装饰性（`contentDescription = null`），由动作节点朗读 [label]；
 * - 可选 [selected] 与 [stateDescription] 承载激活态 / 当前值。
 *
 * 点击动作由调用点的 `clickable(..., onClickLabel = label)` 提供；本扩展只补语义，
 * 不改变点击、禁用、尺寸或视觉。
 */
internal fun Modifier.iconActionSemantics(
    label: String,
    selected: Boolean? = null,
    stateDescription: String? = null,
): Modifier = semantics {
    role = Role.Button
    contentDescription = label
    if (selected != null) this.selected = selected
    if (stateDescription != null) this.stateDescription = stateDescription
}
