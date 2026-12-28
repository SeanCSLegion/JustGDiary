package com.cov.justdiary.ui.settings

import android.text.format.DateFormat as AndroidDateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cov.justdiary.R
import com.cov.justdiary.data.BackupStats
import com.cov.justdiary.service.MirrorCredentialBackup
import com.cov.justdiary.service.OssCredentials
import com.cov.justdiary.ui.components.AppIcons
import com.cov.justdiary.ui.components.rememberPrimaryCtaButtonShapes
import com.cov.justdiary.ui.theme.JustDiaryElevation
import com.cov.justdiary.ui.theme.JustDiaryExpressiveType
import com.cov.justdiary.ui.theme.LocalIncreasedContrast
import com.cov.justdiary.ui.theme.LocalJustDiaryColors
import com.cov.justdiary.ui.theme.LocalJustDiaryExpressiveColors
import com.cov.justdiary.ui.theme.Radius

/** Material 3 Expressive 底部面板外壳。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpressiveSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val expressive = LocalJustDiaryExpressiveColors.current
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(
            topStart = Radius.extraLargeIncreased,
            topEnd = Radius.extraLargeIncreased,
        ),
        containerColor = expressive.sheet,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(start = 18.dp, end = 18.dp, bottom = 22.dp),
            content = content,
        )
    }
}

@Composable
private fun SheetMedallion(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
) {
    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(MaterialTheme.shapes.large)
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
private fun SheetHeader(
    title: String,
    subtitle: String?,
    onDismiss: () -> Unit,
    medallion: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (medallion != null) {
            medallion()
            Spacer(Modifier.width(12.dp))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = JustDiaryExpressiveType.sheetTitle(),
                color = scheme.onPrimaryContainer,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = JustDiaryExpressiveType.listSupporting(),
                    color = scheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        IconButton(
            onClick = onDismiss,
        ) {
            // 视觉圆保持 40dp，IconButton 自身的最小交互布局仍是 48dp。
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(scheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.a11y_close),
                    tint = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val shapes = rememberPrimaryCtaButtonShapes()
    Button(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        enabled = enabled,
        contentPadding = ButtonDefaults.ContentPadding,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = JustDiaryExpressiveType.buttonLabel())
    }
}

private data class SheetTextAction(
    val label: String,
    val onClick: () -> Unit,
    val color: Color? = null,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SheetTextActions(vararg actions: SheetTextAction) {
    val scheme = MaterialTheme.colorScheme
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.Center,
    ) {
        actions.forEach { action ->
            TextButton(
                onClick = action.onClick,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = action.color ?: scheme.primary,
                ),
            ) {
                Text(
                    text = action.label,
                    style = JustDiaryExpressiveType.actionTitle(),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ExpressiveTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    enabled: Boolean = true,
    isError: Boolean = false,
    helperText: String? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val scheme = MaterialTheme.colorScheme
    val expressive = LocalJustDiaryExpressiveColors.current
    val highContrast = LocalIncreasedContrast.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val fieldShape = MaterialTheme.shapes.largeIncreased
    val fieldBorder = when {
        !enabled -> if (highContrast) {
            BorderStroke(
                JustDiaryElevation.borderWidthStrong,
                LocalJustDiaryColors.current.contentBorderStrong,
            )
        } else {
            null
        }
        isError -> BorderStroke(
            width = if (focused) 2.dp else if (highContrast) {
                JustDiaryElevation.borderWidthStrong
            } else {
                1.dp
            },
            color = scheme.error,
        )
        focused -> BorderStroke(2.dp, scheme.primary)
        highContrast -> BorderStroke(
            JustDiaryElevation.borderWidthStrong,
            LocalJustDiaryColors.current.contentBorderStrong,
        )
        else -> null
    }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = scheme.onSurface,
        unfocusedTextColor = scheme.onSurface,
        disabledTextColor = scheme.onSurface.copy(alpha = .55f),
        errorTextColor = scheme.onSurface,
        focusedContainerColor = expressive.field,
        unfocusedContainerColor = expressive.field,
        disabledContainerColor = expressive.field.copy(alpha = .55f),
        errorContainerColor = expressive.field,
        cursorColor = scheme.primary,
        errorCursorColor = scheme.error,
        // 边线由外层按「静息无 / 聚焦 2dp 主色 / 错误 / 高对比 1.5dp」统一绘制。
        focusedBorderColor = Color.Transparent,
        unfocusedBorderColor = Color.Transparent,
        disabledBorderColor = Color.Transparent,
        errorBorderColor = Color.Transparent,
        focusedPlaceholderColor = scheme.onSurfaceVariant,
        unfocusedPlaceholderColor = scheme.onSurfaceVariant,
        errorPlaceholderColor = scheme.onSurfaceVariant,
        focusedLabelColor = scheme.primary,
        unfocusedLabelColor = scheme.onSurfaceVariant,
        errorLabelColor = scheme.error,
    )
    Column(modifier = modifier) {
        Text(
            text = label,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
            style = JustDiaryExpressiveType.fieldLabel(),
            color = if (isError) scheme.error else scheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (fieldBorder != null) {
                        Modifier.border(fieldBorder, fieldShape)
                    } else {
                        Modifier
                    },
                ),
            enabled = enabled,
            singleLine = true,
            isError = isError,
            shape = fieldShape,
            textStyle = JustDiaryExpressiveType.fieldText(),
            placeholder = placeholder?.let { text ->
                {
                    Text(
                        text = text,
                        style = JustDiaryExpressiveType.fieldText(),
                        color = scheme.onSurfaceVariant.copy(alpha = .82f),
                    )
                }
            },
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            interactionSource = interactionSource,
            colors = fieldColors,
        )
        if (helperText != null) {
            Text(
                text = helperText,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                style = JustDiaryExpressiveType.listSupporting(),
                color = if (isError) scheme.error else scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OptionPreviewTile(
    visual: OptionVisual,
    label: String,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large
    when (visual) {
        OptionVisual.ThemeSystem -> Box(
            modifier = Modifier
                .size(58.dp)
                .clip(shape)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFFFFF2DC), Color(0xFF211838)),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AppIcons.Contrast,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        OptionVisual.ThemeLight -> Box(
            modifier = Modifier
                .size(58.dp)
                .clip(shape)
                .background(Color(0xFFFFF2DC)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.LightMode,
                contentDescription = null,
                tint = Color(0xFFC46A18),
                modifier = Modifier.size(28.dp),
            )
        }

        OptionVisual.ThemeDark -> Box(
            modifier = Modifier
                .size(58.dp)
                .clip(shape)
                .background(Color(0xFF211838)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.DarkMode,
                contentDescription = null,
                tint = Color(0xFFDAD0FF),
                modifier = Modifier.size(27.dp),
            )
        }

        OptionVisual.LanguageSystem -> Box(
            modifier = Modifier
                .size(58.dp)
                .clip(shape)
                .background(
                    Brush.horizontalGradient(
                        listOf(scheme.primaryContainer, scheme.secondaryContainer),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.Language,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(28.dp),
            )
        }

        OptionVisual.LanguageZh -> Box(
            modifier = Modifier
                .size(58.dp)
                .clip(shape)
                .background(Color(0xFFFFE4D4)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "文",
                color = Color(0xFF7A2B00),
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }

        OptionVisual.LanguageEn -> Box(
            modifier = Modifier
                .size(58.dp)
                .clip(shape)
                .background(Color(0xFFDCE7FF)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "En",
                color = Color(0xFF14215C),
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }

        OptionVisual.WeekMonday -> Box(
            modifier = Modifier
                .size(58.dp)
                .clip(shape)
                .background(scheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "一",
                color = scheme.primary,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }

        OptionVisual.WeekSunday -> Box(
            modifier = Modifier
                .size(58.dp)
                .clip(shape)
                .background(scheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "日",
                color = scheme.primary,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }

        OptionVisual.None -> Box(
            modifier = Modifier
                .size(58.dp)
                .clip(shape)
                .background(scheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label.take(1),
                color = scheme.onSurfaceVariant,
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
private fun OptionCard(
    option: MenuOption,
    onSelect: (MenuOption) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val expressive = LocalJustDiaryExpressiveColors.current
    val selected = option.selected
    val increasedContrast = LocalIncreasedContrast.current
    val shape = if (selected) {
        MaterialTheme.shapes.extraLarge
    } else {
        MaterialTheme.shapes.largeIncreased
    }
    val container = if (selected) {
        scheme.primaryContainer
    } else if (expressive.dark) {
        scheme.surfaceContainerHigh
    } else {
        scheme.surfaceContainerLow
    }
    val content = if (selected) scheme.onPrimaryContainer else scheme.onSurface
    val supporting = if (selected) {
        scheme.onPrimaryContainer.copy(alpha = .76f)
    } else {
        scheme.onSurfaceVariant
    }
    // 用 Material 的 selectable Surface：Surface 内部的 clip 在 selectable/ripple 之前，
    // 按压与选中状态层才会贴合当前 20dp/28dp 选项卡形状；调用方 modifier 上的
    // selectable（在 Surface clip 之前）会留下矩形 ripple。
    Surface(
        selected = selected,
        onClick = { onSelect(option) },
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.RadioButton },
        shape = shape,
        color = container,
        contentColor = content,
        tonalElevation = 0.dp,
        border = if (increasedContrast) {
            BorderStroke(
                JustDiaryElevation.borderWidthStrong,
                LocalJustDiaryColors.current.contentBorderStrong,
            )
        } else if (selected) {
            // 选中态轮廓保留；未选中态用填充与间距区分，不再画 1dp 装饰边框。
            BorderStroke(2.dp, scheme.primary.copy(alpha = .28f))
        } else {
            null
        },
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, top = 10.dp, end = 13.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OptionPreviewTile(option.visual, option.label)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = option.label,
                    style = JustDiaryExpressiveType.optionTitle(),
                    color = content,
                )
                if (option.supportingText != null) {
                    Text(
                        text = option.supportingText,
                        style = JustDiaryExpressiveType.optionSupporting(),
                        color = supporting,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(29.dp)
                    .clip(CircleShape)
                    .background(if (selected) scheme.primary else Color.Transparent)
                    .then(
                        if (selected) {
                            Modifier
                        } else {
                            Modifier.border(1.5.dp, scheme.outlineVariant.copy(alpha = .75f), CircleShape)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/** 选择面板：语言 / 主题 / 周起始日等；选择后立即生效并关闭。 */
@Composable
internal fun SettingsOptionDialog(
    title: String,
    options: List<MenuOption>,
    onDismiss: () -> Unit,
    onSelect: (MenuOption) -> Unit,
) {
    val themeOptions = options.all {
        it.visual == OptionVisual.ThemeSystem ||
            it.visual == OptionVisual.ThemeLight ||
            it.visual == OptionVisual.ThemeDark
    }
    ExpressiveSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = title,
            subtitle = stringResource(R.string.settings_option_sheet_subtitle),
            onDismiss = onDismiss,
        )
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            options.forEach { option ->
                OptionCard(option, onSelect)
            }
        }
        if (themeOptions) {
            Text(
                text = stringResource(R.string.settings_theme_footer_note),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 14.dp),
                style = JustDiaryExpressiveType.listSupporting(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** 提醒时间面板：Material 3 的 vibrant TimePicker，12/24 小时制跟随系统。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReminderTimeDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit,
) {
    val context = LocalContext.current
    val pickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = AndroidDateFormat.is24HourFormat(context),
    )
    val scheme = MaterialTheme.colorScheme
    ExpressiveSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.settings_remind_time),
            subtitle = stringResource(R.string.settings_reminder_time_subtitle),
            onDismiss = onDismiss,
            medallion = {
                SheetMedallion(
                    icon = AppIcons.Schedule,
                    containerColor = scheme.tertiaryContainer,
                    contentColor = scheme.onTertiaryContainer,
                )
            },
        )
        TimePicker(
            state = pickerState,
            shapes = TimePickerDefaults.shapes(
                timeFieldShape = MaterialTheme.shapes.largeIncreased,
                periodSelectorShape = CircleShape,
            ),
            colors = TimePickerDefaults.vibrantColors(),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(12.dp))
        PrimaryActionButton(
            text = stringResource(R.string.save),
            onClick = { onConfirm(pickerState.hour, pickerState.minute) },
        )
        SheetTextActions(
            SheetTextAction(label = stringResource(R.string.cancel), onClick = { onDismiss() }),
        )
    }
}

/** 导入方式：安全跳过 / 破坏性覆盖；上层仍走原有 ImportMode 回调。 */
@Composable
internal fun ImportModeDialog(onSkip: () -> Unit, onOverwrite: () -> Unit, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val expressive = LocalJustDiaryExpressiveColors.current
    val overlay = Color.White.copy(alpha = if (expressive.dark) .12f else .55f)
    ExpressiveSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.settings_import_mode_title),
            subtitle = stringResource(R.string.settings_import_mode_subtitle),
            onDismiss = onDismiss,
            medallion = {
                SheetMedallion(
                    icon = Icons.Filled.Warning,
                    containerColor = scheme.errorContainer,
                    contentColor = scheme.onErrorContainer,
                )
            },
        )
        Text(
            text = stringResource(R.string.settings_import_mode_msg),
            style = JustDiaryExpressiveType.sheetBody(),
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.largeIncreased)
                .background(scheme.errorContainer.copy(alpha = .65f))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = scheme.error,
                modifier = Modifier.size(21.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.settings_import_warning_title),
                    style = JustDiaryExpressiveType.actionTitle(),
                    color = scheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_import_warning_msg),
                    style = JustDiaryExpressiveType.listSupporting(),
                    color = scheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        ChoiceCard(
            icon = Icons.Filled.Check,
            title = stringResource(R.string.settings_import_skip),
            supporting = stringResource(R.string.settings_import_skip_hint),
            containerColor = scheme.primaryContainer,
            contentColor = scheme.onPrimaryContainer,
            iconContainer = overlay,
            iconContent = scheme.onPrimaryContainer,
            onClick = onSkip,
        )
        Spacer(Modifier.height(9.dp))
        ChoiceCard(
            icon = Icons.Filled.Refresh,
            title = stringResource(R.string.settings_import_overwrite),
            supporting = stringResource(R.string.settings_import_overwrite_hint),
            containerColor = scheme.errorContainer,
            contentColor = scheme.onErrorContainer,
            iconContainer = Color.White.copy(alpha = if (expressive.dark) .10f else .52f),
            iconContent = scheme.onErrorContainer,
            onClick = onOverwrite,
        )
        SheetTextActions(
            SheetTextAction(label = stringResource(R.string.cancel), onClick = { onDismiss() }),
        )
    }
}

@Composable
private fun ChoiceCard(
    icon: ImageVector,
    title: String,
    supporting: String,
    containerColor: Color,
    contentColor: Color,
    iconContainer: Color,
    iconContent: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.largeIncreased,
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(start = 11.dp, top = 12.dp, end = 14.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsIconBadge(
                icon = icon,
                containerColor = iconContainer,
                contentColor = iconContent,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = JustDiaryExpressiveType.optionTitle(),
                    color = contentColor,
                )
                Text(
                    text = supporting,
                    style = JustDiaryExpressiveType.listSupporting(),
                    color = contentColor.copy(alpha = .82f),
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = contentColor.copy(alpha = .55f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** 导出前的口令表单；留空仍然只导出日记与设置。 */
@Composable
internal fun ExportBackupDialog(
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit,
) {
    var passphrase by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val tooShort = passphrase.isNotEmpty() &&
        passphrase.length < MirrorCredentialBackup.MIN_PASSPHRASE_LENGTH
    val mismatch = passphrase.isNotEmpty() && passphrase != confirmation
    val valid = passphrase.isEmpty() ||
        (passphrase.length >= MirrorCredentialBackup.MIN_PASSPHRASE_LENGTH && passphrase == confirmation)
    val scheme = MaterialTheme.colorScheme
    ExpressiveSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.backup_export_passphrase_title),
            subtitle = stringResource(R.string.backup_export_passphrase_subtitle),
            onDismiss = onDismiss,
            medallion = {
                SheetMedallion(
                    icon = AppIcons.Key,
                    containerColor = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer,
                )
            },
        )
        Text(
            text = stringResource(R.string.backup_export_passphrase_msg),
            style = JustDiaryExpressiveType.sheetBody(),
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ExpressiveTextField(
                value = passphrase,
                onValueChange = {
                    passphrase = it
                    if (it.isEmpty()) confirmation = ""
                },
                label = stringResource(R.string.backup_export_passphrase_label),
                isError = tooShort,
                helperText = if (tooShort) {
                    stringResource(R.string.backup_export_passphrase_too_short)
                } else {
                    null
                },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.padding(top = 10.dp),
            )
            ExpressiveTextField(
                value = confirmation,
                onValueChange = { confirmation = it },
                label = stringResource(R.string.backup_export_passphrase_confirm_label),
                enabled = passphrase.isNotEmpty(),
                isError = mismatch && confirmation.isNotEmpty(),
                helperText = if (mismatch && confirmation.isNotEmpty()) {
                    stringResource(R.string.backup_export_passphrase_mismatch)
                } else {
                    null
                },
                visualTransformation = PasswordVisualTransformation(),
            )
        }
        Spacer(Modifier.height(16.dp))
        PrimaryActionButton(
            text = stringResource(R.string.backup_export_passphrase_action),
            enabled = valid,
            onClick = { onConfirm(passphrase.takeIf { it.isNotEmpty() }) },
        )
        SheetTextActions(
            SheetTextAction(label = stringResource(R.string.cancel), onClick = { onDismiss() }),
        )
    }
}

/** 导入带密凭证的备份时询问口令；跳过只导入日记与设置。 */
@Composable
internal fun ImportCredentialPassphraseDialog(
    onDismiss: () -> Unit,
    onSkip: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var passphrase by remember { mutableStateOf("") }
    val scheme = MaterialTheme.colorScheme
    ExpressiveSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.backup_import_passphrase_title),
            subtitle = stringResource(R.string.backup_import_passphrase_subtitle),
            onDismiss = onDismiss,
            medallion = {
                SheetMedallion(
                    icon = AppIcons.Key,
                    containerColor = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer,
                )
            },
        )
        Text(
            text = stringResource(R.string.backup_import_passphrase_msg),
            style = JustDiaryExpressiveType.sheetBody(),
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        ExpressiveTextField(
            value = passphrase,
            onValueChange = { passphrase = it },
            label = stringResource(R.string.backup_import_passphrase_label),
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.padding(top = 10.dp),
        )
        Spacer(Modifier.height(16.dp))
        PrimaryActionButton(
            text = stringResource(R.string.backup_import_passphrase_restore),
            enabled = passphrase.isNotBlank(),
            onClick = { onConfirm(passphrase) },
        )
        SheetTextActions(
            SheetTextAction(label = stringResource(R.string.cancel), onClick = { onDismiss() }),
            SheetTextAction(
                label = stringResource(R.string.backup_import_passphrase_skip),
                onClick = { onSkip() },
            ),
        )
    }
}

/** 更新镜像凭证表单（可清除已配置凭证）。 */
@Composable
internal fun MirrorAuthDialog(
    initial: OssCredentials?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onClear: () -> Unit,
) {
    var accessKeyId by remember(initial) { mutableStateOf(initial?.accessKeyId.orEmpty()) }
    var accessKeySecret by remember(initial) { mutableStateOf(initial?.accessKeySecret.orEmpty()) }
    val scheme = MaterialTheme.colorScheme
    ExpressiveSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.update_mirror_auth_title),
            subtitle = stringResource(R.string.update_mirror_auth_sub),
            onDismiss = onDismiss,
            medallion = {
                SheetMedallion(
                    icon = AppIcons.Key,
                    containerColor = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer,
                )
            },
        )
        Text(
            text = stringResource(R.string.update_mirror_auth_hint),
            style = JustDiaryExpressiveType.sheetBody(),
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ExpressiveTextField(
                value = accessKeyId,
                onValueChange = { accessKeyId = it },
                label = stringResource(R.string.update_mirror_auth_key_id),
                placeholder = "AccessKey ID",
                modifier = Modifier.padding(top = 10.dp),
            )
            ExpressiveTextField(
                value = accessKeySecret,
                onValueChange = { accessKeySecret = it },
                label = stringResource(R.string.update_mirror_auth_key_secret),
                placeholder = "AccessKey Secret",
                visualTransformation = PasswordVisualTransformation(),
            )
        }
        Spacer(Modifier.height(16.dp))
        PrimaryActionButton(
            text = stringResource(R.string.update_mirror_auth_save),
            enabled = accessKeyId.isNotBlank() && accessKeySecret.isNotBlank(),
            onClick = { onSave(accessKeyId, accessKeySecret) },
        )
        val cancelLabel = stringResource(R.string.cancel)
        val clearLabel = stringResource(R.string.update_mirror_auth_clear)
        val actions = if (initial != null) {
            listOf(
                SheetTextAction(label = cancelLabel, onClick = onDismiss),
                SheetTextAction(label = clearLabel, onClick = onClear, color = scheme.error),
            )
        } else {
            listOf(SheetTextAction(label = cancelLabel, onClick = onDismiss))
        }
        SheetTextActions(*actions.toTypedArray())
    }
}

/** 结果对话框外壳：居中卡片 + scrim，结果/安装类短消息共用。 */
@Composable
private fun ResultDialogFrame(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val expressive = LocalJustDiaryExpressiveColors.current
    val scheme = MaterialTheme.colorScheme
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = .32f)),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 24.dp)
                    .widthIn(max = 345.dp)
                    .fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLargeIncreased,
                color = expressive.dialog,
                contentColor = scheme.onSurface,
                tonalElevation = 0.dp,
                shadowElevation = JustDiaryElevation.modal,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        // 统计 tile + 徽标 + 两个按钮在 2× 字号下会高于屏幕；
                        // 结果内容必须可滚动，不能把“确定”挤出可视区域。
                        .verticalScroll(rememberScrollState())
                        .padding(start = 22.dp, top = 22.dp, end = 22.dp, bottom = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun ResultIcon(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(34.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResultBadges(labels: List<String>) {
    if (labels.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 11.dp),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        labels.forEach { label ->
            Row(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .clip(CircleShape)
                    .background(scheme.surfaceContainerHigh)
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = scheme.tertiary,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = label,
                    style = JustDiaryExpressiveType.listSupporting(),
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ResultStat(
    value: Int,
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.largeIncreased)
            .background(containerColor)
            .padding(horizontal = 6.dp, vertical = 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = value.toString(),
                style = JustDiaryExpressiveType.statNumber(),
                color = contentColor,
            )
            Spacer(Modifier.width(2.dp))
            Text(
                text = pluralStringResource(R.plurals.settings_days_unit, value),
                modifier = Modifier.padding(bottom = 3.dp),
                style = JustDiaryExpressiveType.actionSupporting(),
                color = contentColor.copy(alpha = .82f),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = JustDiaryExpressiveType.listSupporting(),
            color = contentColor.copy(alpha = .82f),
            textAlign = TextAlign.Center,
        )
    }
}

/** 大字号下用整行统计：三列 tile 放不下 "Skipped" / "Overwritten" 时会断词。 */
@Composable
private fun ResultStatRow(
    value: Int,
    label: String,
    containerColor: Color,
    contentColor: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.largeIncreased)
            .background(containerColor)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value.toString(),
                style = JustDiaryExpressiveType.statNumber(),
                color = contentColor,
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = pluralStringResource(R.plurals.settings_days_unit, value),
                modifier = Modifier.padding(bottom = 3.dp),
                style = JustDiaryExpressiveType.actionSupporting(),
                color = contentColor.copy(alpha = .82f),
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = JustDiaryExpressiveType.listSupporting(),
            color = contentColor.copy(alpha = .82f),
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun ResultDialogContent(
    icon: ImageVector,
    iconContainer: Color,
    iconContent: Color,
    title: String,
    message: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    onDismiss: () -> Unit,
    stats: BackupStats? = null,
    badges: List<String> = emptyList(),
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    ResultIcon(icon, iconContainer, iconContent)
    Spacer(Modifier.height(12.dp))
    Text(
        text = title,
        modifier = Modifier.semantics { heading() },
        style = JustDiaryExpressiveType.dialogTitle(),
        color = scheme.onPrimaryContainer,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(9.dp))
    Text(
        text = message,
        style = JustDiaryExpressiveType.sheetBody(),
        color = scheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    if (stats != null) {
        val addedLabel = stringResource(R.string.settings_result_added)
        val skippedLabel = stringResource(R.string.settings_result_skipped)
        val overwrittenLabel = stringResource(R.string.settings_result_overwritten)
        if (LocalDensity.current.fontScale >= 1.5f) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 15.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ResultStatRow(
                    value = stats.importedDays,
                    label = addedLabel,
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                )
                ResultStatRow(
                    value = stats.skippedDays,
                    label = skippedLabel,
                    containerColor = scheme.surfaceContainerHigh,
                    contentColor = scheme.onSurface,
                )
                ResultStatRow(
                    value = stats.overwrittenDays,
                    label = overwrittenLabel,
                    containerColor = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer,
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 15.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ResultStat(
                    value = stats.importedDays,
                    label = addedLabel,
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
                ResultStat(
                    value = stats.skippedDays,
                    label = skippedLabel,
                    containerColor = scheme.surfaceContainerHigh,
                    contentColor = scheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                ResultStat(
                    value = stats.overwrittenDays,
                    label = overwrittenLabel,
                    containerColor = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        val blocksText = pluralStringResource(
            R.plurals.settings_result_blocks,
            stats.importedBlocks,
            stats.importedBlocks,
        )
        val imagesText = pluralStringResource(
            R.plurals.settings_result_images,
            stats.importedImages,
            stats.importedImages,
        )
        Text(
            text = stringResource(
                R.string.settings_result_blocks_images,
                blocksText,
                imagesText,
            ),
            modifier = Modifier.padding(top = 11.dp),
            style = JustDiaryExpressiveType.listSupporting(),
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
    ResultBadges(badges)
    Spacer(Modifier.height(16.dp))
    PrimaryActionButton(text = primaryLabel, onClick = onPrimary)
    if (secondaryLabel != null && onSecondary != null) {
        SheetTextActions(
            SheetTextAction(label = secondaryLabel, onClick = { onSecondary() }),
        )
    }
}

/** 结果提示（对应原 SettingsAlertDialog：导入成功/失败、导出失败）。 */
@Composable
internal fun SettingsAlertDialog(alert: SettingsAlert, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val restoredBadge = stringResource(R.string.settings_restored_badge)
    val mirrorRestoredBadge = stringResource(R.string.settings_mirror_credentials_restored_badge)
    val title: String
    val message: String
    val icon: ImageVector
    val iconContainer: Color
    val iconContent: Color
    var stats: BackupStats? = null
    var badges: List<String> = emptyList()
    when (alert) {
        SettingsAlert.ExportFailed -> {
            title = stringResource(R.string.settings_export_failed_title)
            message = stringResource(R.string.settings_export_failed_msg)
            icon = AppIcons.Error
            iconContainer = scheme.errorContainer
            iconContent = scheme.onErrorContainer
        }

        is SettingsAlert.ImportFailed -> {
            title = stringResource(R.string.settings_import_failed_title)
            message = alert.message?.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.settings_import_failed_msg)
            icon = AppIcons.Error
            iconContainer = scheme.errorContainer
            iconContent = scheme.onErrorContainer
        }

        is SettingsAlert.ImportSucceeded -> {
            title = stringResource(R.string.settings_import_success_title)
            message = stringResource(R.string.settings_import_success_summary)
            icon = Icons.Filled.Check
            iconContainer = scheme.tertiaryContainer
            iconContent = scheme.onTertiaryContainer
            stats = alert.stats
            badges = listOfNotNull(
                restoredBadge.takeIf { alert.stats.settingsRestored },
                mirrorRestoredBadge.takeIf { alert.stats.mirrorCredentialsRestored },
            )
        }
    }
    ResultDialogFrame(onDismiss = onDismiss) {
        ResultDialogContent(
            icon = icon,
            iconContainer = iconContainer,
            iconContent = iconContent,
            title = title,
            message = message,
            primaryLabel = stringResource(R.string.ok),
            onPrimary = onDismiss,
            onDismiss = onDismiss,
            stats = stats,
            badges = badges,
        )
    }
}

@Composable
internal fun UpdateAvailableSheet(
    versionName: String,
    currentVersion: String,
    releaseNotes: String,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val emptyNotes = stringResource(R.string.update_release_notes_empty)
    val notes = releaseNotes.ifBlank { emptyNotes }
    ExpressiveSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.update_available_title, versionName),
            subtitle = stringResource(R.string.update_current_version, currentVersion),
            onDismiss = onDismiss,
            medallion = {
                SheetMedallion(
                    icon = AppIcons.SystemUpdate,
                    containerColor = scheme.tertiaryContainer,
                    contentColor = scheme.onTertiaryContainer,
                )
            },
        )
        Row(
            modifier = Modifier
                .padding(bottom = 10.dp)
                .clip(CircleShape)
                .background(scheme.tertiaryContainer)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = AppIcons.AutoAwesome,
                contentDescription = null,
                tint = scheme.onTertiaryContainer,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = "${stringResource(R.string.app_name)} $versionName",
                style = JustDiaryExpressiveType.valueLabel(),
                color = scheme.onTertiaryContainer,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.largeIncreased)
                .background(scheme.surfaceContainerHigh)
                .heightIn(max = 238.dp)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.update_whats_new),
                style = JustDiaryExpressiveType.sectionLabel(),
                color = scheme.onSurfaceVariant,
            )
            Text(
                text = notes,
                style = JustDiaryExpressiveType.sheetBody(),
                color = scheme.onSurface,
            )
        }
        Spacer(Modifier.height(16.dp))
        PrimaryActionButton(
            text = stringResource(R.string.update_download_install),
            icon = AppIcons.Download,
            onClick = onDownload,
        )
        SheetTextActions(
            SheetTextAction(label = stringResource(R.string.cancel), onClick = { onDismiss() }),
        )
    }
}

@Composable
internal fun UpdateReadyDialog(
    versionName: String,
    onDismiss: () -> Unit,
    onInstall: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    ResultDialogFrame(onDismiss = onDismiss) {
        ResultDialogContent(
            icon = AppIcons.SystemUpdate,
            iconContainer = scheme.tertiaryContainer,
            iconContent = scheme.onTertiaryContainer,
            title = stringResource(R.string.update_ready_title),
            message = stringResource(R.string.update_ready_message, versionName),
            primaryLabel = stringResource(R.string.update_open_installer),
            onPrimary = onInstall,
            onDismiss = onDismiss,
            secondaryLabel = stringResource(R.string.cancel),
            onSecondary = onDismiss,
        )
    }
}

@Composable
internal fun UpdateFailedDialog(message: String, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    ResultDialogFrame(onDismiss = onDismiss) {
        ResultDialogContent(
            icon = AppIcons.Error,
            iconContainer = scheme.errorContainer,
            iconContent = scheme.onErrorContainer,
            title = stringResource(R.string.update_failed_title),
            message = message,
            primaryLabel = stringResource(R.string.ok),
            onPrimary = onDismiss,
            onDismiss = onDismiss,
        )
    }
}

/** 导出 / 导入期间的忙碌遮罩（带 hint 的共享组件）。 */
@Composable
internal fun BusyOverlay(kind: BusyKind) {
    com.cov.justdiary.ui.components.BusyOverlay(
        text = stringResource(
            when (kind) {
                BusyKind.EXPORT -> R.string.settings_export_busy
                BusyKind.IMPORT -> R.string.settings_import_busy
            },
        ),
        hint = stringResource(R.string.settings_busy_hint),
        visible = true,
    )
}
