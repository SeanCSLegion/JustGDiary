package com.cov.justdiary.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 本项目对 Material 3 颜色角色的补充语义（审计 §9.1）。
 *
 * 这里**不引入新的十六进制色值**：除 §9.1 明确写为“唯一不随主题的例外”的
 * [onImage] 固定白以外，所有字段都从当前 [ColorScheme] 派生；高对比描边也跟随
 * [LocalIncreasedContrast]。B4 第二批已在 `DiaryCard` 边框与 `BusyOverlay` 遮罩
 * 采用；B6 第二批把 `contentBorder` / `contentBorderStrong` 扩到常用分隔线、
 * LocationCard / DayBlockCard / Footprint 卡片、DateRangeSheet、OutlinedTextField
 * 与 AssistPill 的边界（普通对比度逐项不变，只有高对比色加深 / 加粗）。chart* 字段
 * 仍是后续图表迁移的等值别名。
 */
@Immutable
data class JustDiaryColors(
    /** 图片全屏预览遮罩底色；alpha 仍由预览的进度计算。 */
    val imageScrim: Color,
    /** 图片之上固定使用的内容色（当前 `DiaryImagePreview` 的 `Color.White`）。 */
    val onImage: Color,
    /** 图片/编辑区上的浅色浮层表面。 */
    val imageSurface: Color,
    /** BusyOverlay 的 32% 遮罩。 */
    val scrimBusy: Color,
    /** 图表柱的主填充。 */
    val chartFill: Color,
    /** 图表轨道底色。 */
    val chartFillTrack: Color,
    /** 图表次要填充（§9.1：`primaryContainer`，替代旧的 55% primary）。 */
    val chartFillMuted: Color,
    /** 普通内容边界（高对比时由 [contentBorderStrong] 取代）。 */
    val contentBorder: Color,
    /** 高对比内容边界。 */
    val contentBorderStrong: Color,
    /** 禁用态覆盖在内容颜色上的文字/图标色。 */
    val overlayContentDisabled: Color,
) {
    companion object {
        /**
         * 从当前主题 [colorScheme] 与增强对比度派生。
         *
         * `contentBorder` 直接按 [increasedContrast] 解析：普通时是
         * `outlineVariant`，高对比时是 `onSurfaceVariant`（与现有 `DiaryCard` 的
         * if/else 边框一致）；`contentBorderStrong` 始终是强描边色，供需要显式选择
         * 的情况使用。
         */
        fun from(colorScheme: ColorScheme, increasedContrast: Boolean): JustDiaryColors =
            JustDiaryColors(
                imageScrim = colorScheme.scrim,
                // §9.1 唯一固定白例外：现有 DiaryImagePreview 三处 Color.White。
                onImage = Color.White,
                imageSurface = colorScheme.surface.copy(alpha = 0.82f),
                scrimBusy = colorScheme.scrim.copy(alpha = 0.32f),
                chartFill = colorScheme.primary,
                chartFillTrack = colorScheme.surfaceContainerHighest,
                chartFillMuted = colorScheme.primaryContainer,
                contentBorder = if (increasedContrast) {
                    colorScheme.onSurfaceVariant
                } else {
                    colorScheme.outlineVariant
                },
                contentBorderStrong = colorScheme.onSurfaceVariant,
                overlayContentDisabled = colorScheme.onSurface.copy(alpha = 0.38f),
            )
    }
}

/**
 * 当前主题派生的 [JustDiaryColors]。
 *
 * 由 [JustDiaryTheme] 通过 `CompositionLocalProvider` 提供；只应通过
 * `LocalJustDiaryColors.current` 读取，不自行读取系统深浅色。
 *
 * 未包在 `JustDiaryTheme` 里的测试/预览（直接使用 `MaterialTheme` 默认的 light
 * scheme）回退到同一套默认 light 派生值；正式 UI 始终走 [JustDiaryTheme] 的当前
 * colorScheme + 增强对比度。
 */
private val DefaultJustDiaryColors: JustDiaryColors = JustDiaryColors.from(
    colorScheme = lightColorScheme(),
    increasedContrast = false,
)

val LocalJustDiaryColors = staticCompositionLocalOf { DefaultJustDiaryColors }
