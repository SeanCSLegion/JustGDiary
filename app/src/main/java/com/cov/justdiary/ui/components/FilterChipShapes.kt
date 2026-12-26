package com.cov.justdiary.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ChipShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Shape
import com.cov.justdiary.ui.theme.rememberReduceMotion

/**
 * C3 Search 筛选 chip 的 shape 规则（唯一来源，便于单测）。
 *
 * - 正常：未选中 = 现状 `small`（8dp），选中 = full（胶囊），按下 = `small`（8dp）；
 * - reduce motion：三个状态都 = `small`（不 morph，选中仍由颜色 + 勾选图标表达）。
 *
 * 形状只影响 chip 的轮廓；颜色 / 边框 / 高度 / 语义仍由 `FilterChip` 与调用方负责。
 */
internal fun filterChipShapesFor(
    shapes: Shapes,
    reduceMotion: Boolean,
    selectedShape: Shape = CircleShape,
): ChipShapes = if (reduceMotion) {
    ChipShapes(
        shape = shapes.small,
        selectedShape = shapes.small,
        pressedShape = shapes.small,
    )
} else {
    ChipShapes(
        shape = shapes.small,
        selectedShape = selectedShape,
        pressedShape = shapes.small,
    )
}

/**
 * 当前主题 + `rememberReduceMotion()` 下取筛选 chip 的 shapes。
 *
 * 只用于 C3 的 Search 时间范围 chip（以及共用同一 shape 规则的 DateRangeSheet 快选 chip）。
 * 调用 `FilterChip` 的 `shapes = ...` 重载时，必须同时显式回传
 * `colors = FilterChipDefaults.filterChipColors()` 与
 * `horizontalArrangement = FilterChipDefaults.horizontalArrangement()`：
 * 该重载的默认是 tonal colors / compact 排列，不回传会改变未选中外观。
 */
@Composable
internal fun rememberFilterChipShapes(): ChipShapes {
    val reduceMotion = rememberReduceMotion()
    val shapes = MaterialTheme.shapes
    return remember(shapes, reduceMotion) { filterChipShapesFor(shapes, reduceMotion) }
}
