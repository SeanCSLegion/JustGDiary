package com.cov.justdiary.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Expressive chrome 的 UI 字体角色（不是内容层）。
 *
 * 内容/编辑器仍使用 M3 15+15 个角色与 [EditorTypography]；这里只给设置页、Hero、
 * 自己的弹层与结果数字使用。所有字号都经 [scaledForDynamicType] 应用既有的
 * DynamicTypeMetrics 逐档封顶。样式值来自 `.refactor/expressive-design-system.md` §5.2。
 */
object JustDiaryExpressiveType {

    @Composable
    fun heroTitle(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 64.sp,
            lineHeight = 60.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-2.5).sp,
        ),
    )

    @Composable
    fun heroSupporting(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 15.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.15).sp,
        ),
    )

    @Composable
    fun overline(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 10.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
        ),
    )

    @Composable
    fun sectionLabel(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.2.sp,
        ),
    )

    @Composable
    fun listTitle(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.1).sp,
        ),
    )

    @Composable
    fun listSupporting(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
        ),
    )

    @Composable
    fun valueLabel(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
        ),
    )

    @Composable
    fun displayNumber(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 36.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1.6).sp,
        ),
    )

    /** 数据页唯一主数字（足迹设计新增，58/52sp、900、约 -4% 字距）。 */
    @Composable
    fun metricDisplay(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 58.sp,
            lineHeight = 52.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-2.3).sp,
        ),
    )

    /** 数据页第二焦点数字（足迹设计新增，48/44sp、900）。 */
    @Composable
    fun metricFocus(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 48.sp,
            lineHeight = 44.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-1.9).sp,
        ),
    )

    @Composable
    fun actionTitle(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.1).sp,
        ),
    )

    @Composable
    fun actionSupporting(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
        ),
    )

    @Composable
    fun sheetTitle(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 30.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-1.4).sp,
        ),
    )

    @Composable
    fun sheetBody(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 13.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        ),
    )

    @Composable
    fun optionTitle(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
        ),
    )

    @Composable
    fun optionSupporting(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
        ),
    )

    @Composable
    fun dialogTitle(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 28.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-1.1).sp,
        ),
    )

    @Composable
    fun statNumber(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 25.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.8).sp,
        ),
    )

    @Composable
    fun fieldLabel(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
        ),
    )

    @Composable
    fun fieldText(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        ),
    )

    @Composable
    fun buttonLabel(): TextStyle = expressiveStyle(
        TextStyle(
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.1).sp,
        ),
    )
}

@Composable
private fun expressiveStyle(base: TextStyle): TextStyle {
    val fontScale = LocalDensity.current.fontScale
    return remember(base, fontScale) { base.scaledForDynamicType(fontScale) }
}
