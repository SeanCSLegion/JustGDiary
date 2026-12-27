package com.cov.justdiary.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Expressive 页面级语义表面。
 *
 * M3 的 container 角色在浅色下“越低越亮”、在深色下“越高越亮”，因此白纸卡片和
 * 深色卡片的映射必须在两种模式下分别选择角色。这里把决定集中成一个 token，
 * 页面/组件不要再自行读取系统深浅色或写死颜色。
 *
 * 具体设计见 `.refactor/expressive-design-system.md` §4.3。
 */
@Immutable
data class JustDiaryExpressiveColors(
    val dark: Boolean,
    /** 页面底。 */
    val page: Color,
    /** 安静卡片（设置页通用/隐私/关于）。 */
    val quietCard: Color,
    /** 底部面板。 */
    val sheet: Color,
    /** 居中结果对话框。 */
    val dialog: Color,
    /** 输入框 / 字段的底色。 */
    val field: Color,
    /** 焦点卡的容器色（浅色 primary / 深色 primaryContainer）。 */
    val focusContainer: Color,
    /** 焦点卡上的文字与图标色。 */
    val onFocusContainer: Color,
) {
    companion object {
        fun from(colorScheme: ColorScheme, dark: Boolean): JustDiaryExpressiveColors =
            JustDiaryExpressiveColors(
                dark = dark,
                page = if (dark) colorScheme.surface else colorScheme.surfaceContainerLow,
                quietCard = if (dark) {
                    colorScheme.surfaceContainerLow
                } else {
                    colorScheme.surfaceContainerLowest
                },
                sheet = if (dark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest,
                dialog = if (dark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest,
                field = colorScheme.surfaceContainerHigh,
                focusContainer = if (dark) colorScheme.primaryContainer else colorScheme.primary,
                onFocusContainer = if (dark) colorScheme.onPrimaryContainer else colorScheme.onPrimary,
            )
    }
}

private val DefaultJustDiaryExpressiveColors = JustDiaryExpressiveColors.from(
    colorScheme = lightColorScheme(),
    dark = false,
)

/**
 * 当前主题的 Expressive 语义表面；未包在 [JustDiaryTheme] 中时回退到 light 派生值。
 */
val LocalJustDiaryExpressiveColors = staticCompositionLocalOf {
    DefaultJustDiaryExpressiveColors
}
