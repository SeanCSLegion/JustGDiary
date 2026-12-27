package com.cov.justdiary.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cov.justdiary.R
import com.cov.justdiary.ui.components.AppIcons
import com.cov.justdiary.ui.theme.JustDiaryExpressiveType
import com.cov.justdiary.ui.theme.LocalJustDiaryExpressiveColors
import com.cov.justdiary.ui.theme.rememberReduceMotion

/**
 * 动态取色 tile：开 = 三容器渐变 + 6 个角色色点；关 = 中性底 + 品牌三色点。
 * 只有整个 tile 的 switch 是操作；色点只是预览，不单独可点。
 */
@Composable
internal fun DynamicColorTile(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val expressive = LocalJustDiaryExpressiveColors.current
    val style = currentSettingsCardStyle()
    val shape = MaterialTheme.shapes.largeIncreased
    val dark = expressive.dark
    val background = if (checked) {
        Brush.linearGradient(
            colors = listOf(
                scheme.primaryContainer,
                scheme.secondaryContainer,
                scheme.tertiaryContainer,
            ),
        )
    } else {
        SolidColor(scheme.surfaceContainerHigh)
    }
    val iconContainer = if (checked) {
        Color.White.copy(alpha = if (dark) .12f else .62f)
    } else {
        scheme.surfaceContainerHighest
    }
    val swatches = if (checked) {
        listOf(
            scheme.primary,
            scheme.primaryContainer,
            scheme.secondary,
            scheme.secondaryContainer,
            scheme.tertiary,
            scheme.tertiaryContainer,
        )
    } else {
        listOf(scheme.primary, scheme.secondary, scheme.tertiary)
    }
    val swatchWidth = ((swatches.size - 1) * 18 + 24).dp
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(shape)
            .background(background)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            SettingsIconBadge(
                icon = AppIcons.Wallpaper,
                containerColor = iconContainer,
                contentColor = scheme.primary,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_dynamic_color),
                    style = JustDiaryExpressiveType.listTitle(),
                    color = style.content,
                )
                Text(
                    text = stringResource(R.string.settings_dynamic_color_sub),
                    style = JustDiaryExpressiveType.listSupporting(),
                    color = style.supporting,
                )
            }
            SettingsSwitch(
                checked = checked,
                checkedTrackColor = scheme.primary,
                checkedThumbColor = scheme.onPrimary,
                checkedIconColor = scheme.primary,
                uncheckedTrackColor = scheme.surfaceContainerHighest,
                uncheckedThumbColor = scheme.outline,
                uncheckedIconColor = scheme.outline,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .height(24.dp)
                    .width(swatchWidth),
            ) {
                swatches.forEachIndexed { index, color ->
                    Box(
                        modifier = Modifier
                            .offset(x = (index * 18).dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(2.dp, Color.White.copy(alpha = .92f), CircleShape),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(
                    if (checked) {
                        R.string.settings_dynamic_color_on_note
                    } else {
                        R.string.settings_dynamic_color_off_note
                    },
                ),
                style = JustDiaryExpressiveType.listSupporting(),
                color = style.supporting.copy(alpha = .9f),
            )
        }
    }
}

/** 提醒时间大数字块（只在提醒开启的焦点卡内出现）。 */
@Composable
internal fun ReminderTimeTile(
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = currentSettingsCardStyle()
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        shape = MaterialTheme.shapes.largeIncreased,
        color = style.valueContainer,
        contentColor = style.content,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsIconBadge(
                icon = SettingsIcons.remindTime,
                containerColor = style.iconContainer,
                contentColor = style.iconContent,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_remind_time),
                    style = JustDiaryExpressiveType.listSupporting(),
                    color = style.supporting,
                )
                Text(
                    text = value,
                    style = JustDiaryExpressiveType.displayNumber(),
                    color = style.content,
                )
            }
            SettingsChevron()
        }
    }
}

/** 数据卡里的两个动作大按钮；大字号改为上下堆叠。 */
@Composable
internal fun SettingsDataActions(
    onExport: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val style = currentSettingsCardStyle()
    val reduceMotion = rememberReduceMotion()
    val largeText = LocalDensity.current.fontScale >= 1.5f
    val shapes = MaterialTheme.shapes
    val actionShapes = remember(shapes, reduceMotion) {
        if (reduceMotion) {
            androidx.compose.material3.ButtonShapes(
                shape = shapes.largeIncreased,
                pressedShape = shapes.largeIncreased,
            )
        } else {
            androidx.compose.material3.ButtonShapes(
                shape = shapes.largeIncreased,
                pressedShape = shapes.medium,
            )
        }
    }
    val buttonPadding = ButtonDefaults.ContentPadding

    @Composable
    fun ExportContent() {
        DataActionContent(
            icon = AppIcons.Upload,
            title = stringResource(R.string.settings_export),
            supporting = stringResource(R.string.settings_export_sub),
        )
    }

    @Composable
    fun ImportContent() {
        DataActionContent(
            icon = AppIcons.Download,
            title = stringResource(R.string.settings_import),
            supporting = stringResource(R.string.settings_import_sub),
        )
    }

    if (largeText) {
        Column(
            modifier = modifier.padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onExport,
                shapes = actionShapes,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary,
                ),
                contentPadding = buttonPadding,
                content = { ExportContent() },
            )
            FilledTonalButton(
                onClick = onImport,
                shapes = actionShapes,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = style.valueContainer,
                    contentColor = style.valueContent,
                ),
                contentPadding = buttonPadding,
                content = { ImportContent() },
            )
        }
    } else {
        Row(
            modifier = modifier
                .padding(top = 4.dp)
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onExport,
                shapes = actionShapes,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 72.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary,
                ),
                contentPadding = buttonPadding,
                content = { ExportContent() },
            )
            FilledTonalButton(
                onClick = onImport,
                shapes = actionShapes,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 72.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = style.valueContainer,
                    contentColor = style.valueContent,
                ),
                contentPadding = buttonPadding,
                content = { ImportContent() },
            )
        }
    }
}

@Composable
private fun DataActionContent(
    icon: ImageVector,
    title: String,
    supporting: String,
) {
    val contentColor = LocalContentColor.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = JustDiaryExpressiveType.actionTitle(),
                color = contentColor,
            )
            Text(
                text = supporting,
                style = JustDiaryExpressiveType.actionSupporting(),
                color = contentColor.copy(alpha = .94f),
            )
        }
    }
}

@Composable
internal fun SettingsFooter(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val color = scheme.onSurfaceVariant.copy(alpha = .82f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = AppIcons.AutoAwesome,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = "${stringResource(R.string.settings_brand)} · ${stringResource(R.string.app_name)}",
            style = JustDiaryExpressiveType.overline(),
            color = color,
            letterSpacing = 0.7.sp,
        )
    }
}
