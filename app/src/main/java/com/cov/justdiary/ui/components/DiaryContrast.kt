package com.cov.justdiary.ui.components

import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.cov.justdiary.ui.theme.JustDiaryElevation
import com.cov.justdiary.ui.theme.LocalIncreasedContrast
import com.cov.justdiary.ui.theme.LocalJustDiaryColors

/**
 * 增强对比度下的内容分隔线。
 *
 * 普通对比度：和原来的 `HorizontalDivider(color = outlineVariant)` 逐项同值
 * （1dp + `outlineVariant`），默认外观零变化。高对比：`contentBorder`
 * （= `onSurfaceVariant`）+ 1.5dp，与 [DiaryCard] 的边框规则一致。
 */
@Composable
internal fun DiaryHorizontalDivider(modifier: Modifier = Modifier) {
    val increased = LocalIncreasedContrast.current
    HorizontalDivider(
        modifier = modifier,
        thickness = if (increased) JustDiaryElevation.borderWidthStrong else DividerDefaults.Thickness,
        color = LocalJustDiaryColors.current.contentBorder,
    )
}

/** 竖分隔线同样式：普通 1dp `outlineVariant`，高对比 1.5dp `contentBorder`。 */
@Composable
internal fun DiaryVerticalDivider(modifier: Modifier = Modifier) {
    val increased = LocalIncreasedContrast.current
    VerticalDivider(
        modifier = modifier,
        thickness = if (increased) JustDiaryElevation.borderWidthStrong else DividerDefaults.Thickness,
        color = LocalJustDiaryColors.current.contentBorder,
    )
}

/**
 * 输入框边框的增强对比度配色。
 *
 * 普通对比度直接返回默认 `OutlinedTextFieldDefaults.colors()`，外观不变。高对比时只加深
 * 边框颜色（focused / unfocused / disabled → `contentBorder` 系列；error 保持 `error`），
 * 不改输入文本、容器或光标颜色。
 */
@Composable
internal fun diaryOutlinedTextFieldColors(): TextFieldColors {
    val normal = OutlinedTextFieldDefaults.colors()
    if (!LocalIncreasedContrast.current) return normal
    val colors = LocalJustDiaryColors.current
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.contentBorderStrong,
        unfocusedBorderColor = colors.contentBorder,
        disabledBorderColor = colors.contentBorder,
        errorBorderColor = MaterialTheme.colorScheme.error,
    )
}
