package com.cov.justdiary.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cov.justdiary.ui.theme.JustDiaryElevation
import com.cov.justdiary.ui.theme.JustDiaryExpressiveColors
import com.cov.justdiary.ui.theme.JustDiaryExpressiveType
import com.cov.justdiary.ui.theme.LocalIncreasedContrast
import com.cov.justdiary.ui.theme.LocalJustDiaryColors
import com.cov.justdiary.ui.theme.LocalJustDiaryExpressiveColors

/**
 * 设置页 Expressive 卡片的视觉上下文。
 *
 * 同一个「提醒」行会在安静卡与焦点卡上出现；颜色不在行内自行判断，而由卡片提供。
 * 所有色值都从 MaterialTheme / Expressive 语义 token 派生，不写裸 hex。
 */
internal enum class SettingsCardTone {
    Quiet,
    Time,
    Diary,
    Reminder,
    Data,
}

@Immutable
internal data class SettingsCardStyle(
    val dark: Boolean,
    val container: Color,
    val content: Color,
    val supporting: Color,
    val labelContainer: Color,
    val labelContent: Color,
    val valueContainer: Color,
    val valueContent: Color,
    val iconContainer: Color,
    val iconContent: Color,
    val divider: Color,
    val switchTrack: Color,
    val switchThumb: Color,
    val switchIcon: Color,
    val switchOffTrack: Color,
    val switchOffThumb: Color,
    val switchOffIcon: Color,
    val decoration: Color?,
    val shadowElevation: Dp,
    val focus: Boolean = false,
)

private val LocalSettingsCardStyle = staticCompositionLocalOf<SettingsCardStyle?> { null }

@Composable
internal fun rememberSettingsCardStyle(tone: SettingsCardTone): SettingsCardStyle =
    settingsCardStyle(
        tone = tone,
        scheme = MaterialTheme.colorScheme,
        expressive = LocalJustDiaryExpressiveColors.current,
    )

/**
 * 纯函数版本，供对比度测试直接验证 fallback 浅/深色卡片的 supporting 文本。
 * 对比度 ≥ 4.5 是这些小字号说明文字的底线；调色时不要只靠肉眼。
 */
internal fun settingsCardStyle(
    tone: SettingsCardTone,
    scheme: ColorScheme,
    expressive: JustDiaryExpressiveColors,
): SettingsCardStyle {
    val dark = expressive.dark
    val overlayAlpha = if (dark) 0.12f else 0.55f
    val focusOverlayAlpha = if (dark) 0.12f else 0.17f
    val overlay = Color.White.copy(alpha = overlayAlpha)
    val focusOverlay = Color.White.copy(alpha = focusOverlayAlpha)

    return when (tone) {
        SettingsCardTone.Quiet -> SettingsCardStyle(
            dark = dark,
            container = expressive.quietCard,
            content = scheme.onSurface,
            supporting = scheme.onSurfaceVariant,
            labelContainer = scheme.surfaceContainerHigh,
            labelContent = scheme.onSurfaceVariant,
            valueContainer = scheme.surfaceContainerHigh,
            valueContent = scheme.onSurface,
            iconContainer = scheme.primaryContainer,
            iconContent = scheme.onPrimaryContainer,
            divider = scheme.outlineVariant.copy(alpha = .72f),
            switchTrack = scheme.primary,
            switchThumb = scheme.onPrimary,
            switchIcon = scheme.primary,
            switchOffTrack = scheme.surfaceContainerHighest,
            switchOffThumb = scheme.outline,
            switchOffIcon = scheme.outline,
            decoration = null,
            shadowElevation = 1.dp,
        )

        SettingsCardTone.Time -> SettingsCardStyle(
            dark = dark,
            container = scheme.tertiaryContainer,
            content = scheme.onTertiaryContainer,
            supporting = scheme.onTertiaryContainer.copy(alpha = if (dark) .74f else .68f),
            labelContainer = overlay,
            labelContent = scheme.onTertiaryContainer,
            valueContainer = overlay,
            valueContent = scheme.onTertiaryContainer,
            iconContainer = overlay,
            iconContent = scheme.onTertiaryContainer,
            divider = scheme.onTertiaryContainer.copy(alpha = .13f),
            switchTrack = scheme.tertiary,
            switchThumb = scheme.onTertiary,
            switchIcon = scheme.tertiary,
            switchOffTrack = scheme.onTertiaryContainer.copy(alpha = .16f),
            switchOffThumb = scheme.onTertiaryContainer.copy(alpha = .9f),
            switchOffIcon = scheme.onTertiaryContainer.copy(alpha = .9f),
            decoration = Color.White.copy(alpha = if (dark) .06f else .26f),
            shadowElevation = 0.dp,
        )

        SettingsCardTone.Diary -> SettingsCardStyle(
            dark = dark,
            container = scheme.secondaryContainer,
            content = scheme.onSecondaryContainer,
            supporting = scheme.onSecondaryContainer.copy(alpha = if (dark) .74f else .68f),
            labelContainer = overlay,
            labelContent = scheme.onSecondaryContainer,
            valueContainer = overlay,
            valueContent = scheme.onSecondaryContainer,
            iconContainer = overlay,
            iconContent = scheme.onSecondaryContainer,
            divider = scheme.onSecondaryContainer.copy(alpha = .11f),
            switchTrack = scheme.secondary,
            switchThumb = scheme.onSecondary,
            switchIcon = scheme.secondary,
            switchOffTrack = scheme.onSecondaryContainer.copy(alpha = .16f),
            switchOffThumb = scheme.onSecondaryContainer.copy(alpha = .9f),
            switchOffIcon = scheme.onSecondaryContainer.copy(alpha = .9f),
            decoration = Color.White.copy(alpha = if (dark) .06f else .30f),
            shadowElevation = 0.dp,
        )

        SettingsCardTone.Reminder -> SettingsCardStyle(
            dark = dark,
            container = expressive.focusContainer,
            content = expressive.onFocusContainer,
            supporting = expressive.onFocusContainer.copy(alpha = if (dark) .80f else .92f),
            labelContainer = focusOverlay,
            labelContent = expressive.onFocusContainer,
            valueContainer = focusOverlay,
            valueContent = expressive.onFocusContainer,
            iconContainer = focusOverlay,
            iconContent = expressive.onFocusContainer,
            divider = expressive.onFocusContainer.copy(alpha = .15f),
            switchTrack = if (dark) scheme.primary else scheme.onPrimary,
            switchThumb = if (dark) scheme.onPrimary else scheme.primary,
            switchIcon = if (dark) scheme.primary else scheme.onPrimary,
            switchOffTrack = expressive.onFocusContainer.copy(alpha = .18f),
            switchOffThumb = expressive.onFocusContainer.copy(alpha = .92f),
            switchOffIcon = expressive.onFocusContainer.copy(alpha = .92f),
            decoration = Color.White.copy(alpha = .065f),
            shadowElevation = 1.dp,
            focus = true,
        )

        SettingsCardTone.Data -> SettingsCardStyle(
            dark = dark,
            container = scheme.primaryContainer,
            content = scheme.onPrimaryContainer,
            supporting = scheme.onPrimaryContainer.copy(alpha = if (dark) .74f else .68f),
            labelContainer = overlay,
            labelContent = scheme.onPrimaryContainer,
            valueContainer = overlay,
            valueContent = scheme.onPrimaryContainer,
            iconContainer = overlay,
            iconContent = scheme.onPrimaryContainer,
            divider = scheme.onPrimaryContainer.copy(alpha = .11f),
            switchTrack = scheme.primary,
            switchThumb = scheme.onPrimary,
            switchIcon = scheme.primary,
            switchOffTrack = scheme.onPrimaryContainer.copy(alpha = .16f),
            switchOffThumb = scheme.onPrimaryContainer.copy(alpha = .9f),
            switchOffIcon = scheme.onPrimaryContainer.copy(alpha = .9f),
            decoration = Color.White.copy(alpha = if (dark) .06f else .29f),
            shadowElevation = 0.dp,
        )
    }
}

@Composable
internal fun currentSettingsCardStyle(): SettingsCardStyle {
    val provided = LocalSettingsCardStyle.current
    val fallback = rememberSettingsCardStyle(SettingsCardTone.Quiet)
    return provided ?: fallback
}

/** 统一的 28dp 圆角设置卡，带 section pill、角色色、可选装饰圆与高对比描边。 */
@Composable
internal fun ExpressiveSettingsCard(
    tone: SettingsCardTone,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val style = rememberSettingsCardStyle(tone)
    val shape = MaterialTheme.shapes.extraLarge
    val increasedContrast = LocalIncreasedContrast.current
    val border = if (increasedContrast) {
        BorderStroke(
            JustDiaryElevation.borderWidthStrong,
            LocalJustDiaryColors.current.contentBorderStrong,
        )
    } else {
        null
    }
    CompositionLocalProvider(LocalSettingsCardStyle provides style) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = style.container,
            contentColor = style.content,
            tonalElevation = 0.dp,
            shadowElevation = style.shadowElevation,
            border = border,
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                val decoration = style.decoration
                if (decoration != null) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val center = Offset(size.width * 0.93f, size.height * 0.04f)
                        if (style.focus) {
                            drawCircle(
                                color = decoration,
                                radius = size.width * 0.23f,
                                center = center,
                                style = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round),
                            )
                        } else {
                            drawCircle(
                                color = decoration,
                                radius = size.width * 0.22f,
                                center = center,
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
internal fun SettingsSectionPill(
    text: String,
    modifier: Modifier = Modifier,
) {
    val style = currentSettingsCardStyle()
    Row(
        modifier = modifier
            .padding(bottom = 4.dp)
            .clip(CircleShape)
            .background(style.labelContainer)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(style.labelContent.copy(alpha = .52f)),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = JustDiaryExpressiveType.sectionLabel(),
            color = style.labelContent,
        )
    }
}

@Composable
internal fun SettingsIconBadge(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(MaterialTheme.shapes.large)
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * 设置页 switch：整行已经负责点击，这里 `onCheckedChange = null`，避免读屏重复聚焦；
 * 选中态带 check 图标。颜色由调用方传，支持焦点卡的反色轨道。
 */
@Composable
internal fun SettingsSwitch(
    checked: Boolean,
    checkedTrackColor: Color,
    checkedThumbColor: Color,
    checkedIconColor: Color,
    uncheckedTrackColor: Color,
    uncheckedThumbColor: Color,
    uncheckedIconColor: Color,
    modifier: Modifier = Modifier,
) {
    Switch(
        checked = checked,
        onCheckedChange = null,
        modifier = modifier,
        thumbContent = if (checked) {
            {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            null
        },
        colors = SwitchDefaults.colors(
            checkedTrackColor = checkedTrackColor,
            checkedThumbColor = checkedThumbColor,
            checkedIconColor = checkedIconColor,
            checkedBorderColor = Color.Transparent,
            uncheckedTrackColor = uncheckedTrackColor,
            uncheckedThumbColor = uncheckedThumbColor,
            uncheckedIconColor = uncheckedIconColor,
            uncheckedBorderColor = Color.Transparent,
        ),
    )
}
