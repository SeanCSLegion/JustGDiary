package com.cov.justdiary.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.ui.components.ShapedPressFeedback
import com.cov.justdiary.ui.theme.JustDiaryExpressiveType

/**
 * 设置页的行组件：菜单行、值行、开关行。
 *
 * 颜色由所在卡片（[ExpressiveSettingsCard]）经 [currentSettingsCardStyle] 提供；
 * 单独渲染的测试/预览回退到 Quiet 风格。每行整行可点，Switch 不重复获得焦点。
 */

internal enum class OptionVisual {
    None,
    LanguageSystem,
    LanguageZh,
    LanguageEn,
    WeekMonday,
    WeekSunday,
    ThemeSystem,
    ThemeLight,
    ThemeDark,
}

internal data class MenuOption(
    val label: String,
    val selected: Boolean,
    val onSelect: () -> Unit,
    val supportingText: String? = null,
    val visual: OptionVisual = OptionVisual.None,
)

/** 行之间的细分隔线（卡片内全宽）。 */
@Composable
internal fun SettingsRowDivider() {
    val style = currentSettingsCardStyle()
    HorizontalDivider(
        modifier = Modifier.fillMaxWidth(),
        thickness = 1.dp,
        color = style.divider,
    )
}

/** 右侧的值胶囊 + chevron。值胶囊支持长文本换行，不用省略号截断安全/状态文案。 */
@Composable
internal fun SettingsValueTrailing(
    value: String,
    showChevron: Boolean,
    containerColor: Color,
    contentColor: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (value.isNotEmpty()) {
            SettingsValuePill(value, containerColor, contentColor)
        }
        if (showChevron) {
            SettingsChevron()
        }
    }
}

@Composable
internal fun SettingsValuePill(
    value: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    if (value.isEmpty()) return
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .widthIn(max = 180.dp),
    ) {
        Text(
            text = value,
            style = JustDiaryExpressiveType.valueLabel(),
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun SettingsChevron(modifier: Modifier = Modifier) {
    val style = currentSettingsCardStyle()
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = style.supporting,
        modifier = modifier.size(22.dp),
    )
}

/** 点一下打开选择面板的行。 */
@Composable
internal fun MenuRow(
    icon: ImageVector,
    title: String,
    sub: String?,
    value: String,
    options: List<MenuOption>,
    iconContainer: Color? = null,
    iconContent: Color? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val style = currentSettingsCardStyle()
    val stacked = LocalDensity.current.fontScale >= 1.5f
    val interactionSource = remember { MutableInteractionSource() }
    ShapedPressFeedback(
        interactionSource = interactionSource,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                ) { expanded = true }
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsIconBadge(
                icon = icon,
                containerColor = iconContainer ?: style.iconContainer,
                contentColor = iconContent ?: style.iconContent,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = JustDiaryExpressiveType.listTitle(),
                    color = style.content,
                )
                if (sub != null) {
                    Text(
                        text = sub,
                        style = JustDiaryExpressiveType.listSupporting(),
                        color = style.supporting,
                    )
                }
                if (stacked && value.isNotEmpty()) {
                    SettingsValuePill(value, style.valueContainer, style.valueContent)
                }
            }
            if (stacked) {
                SettingsChevron()
            } else {
                SettingsValueTrailing(
                    value = value,
                    showChevron = true,
                    containerColor = style.valueContainer,
                    contentColor = style.valueContent,
                )
            }
        }
    }
    if (expanded) {
        SettingsOptionDialog(
            title = title,
            options = options,
            onDismiss = { expanded = false },
            onSelect = { option ->
                expanded = false
                option.onSelect()
            },
        )
    }
}

/** 点一下执行动作的行；value 为空时只显示标题/说明和 chevron。 */
@Composable
internal fun ValueRow(
    icon: ImageVector,
    title: String,
    sub: String?,
    value: String,
    onClick: () -> Unit = {},
    enabled: Boolean = true,
    actionLabel: String? = null,
    status: String = "",
    iconContainer: Color? = null,
    iconContent: Color? = null,
    valueContainer: Color? = null,
    valueContent: Color? = null,
) {
    val style = currentSettingsCardStyle()
    val stacked = LocalDensity.current.fontScale >= 1.5f
    val resolvedValueContainer = valueContainer ?: style.valueContainer
    val resolvedValueContent = valueContent ?: style.valueContent
    val actionDescription = if (actionLabel != null) {
        stringResource(R.string.settings_value_action_description, title, value, actionLabel)
    } else {
        null
    }
    val interactionSource = remember { MutableInteractionSource() }
    ShapedPressFeedback(
        interactionSource = interactionSource,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsIconBadge(
                icon = icon,
                containerColor = iconContainer ?: style.iconContainer,
                contentColor = iconContent ?: style.iconContent,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = if (actionLabel != null && status.isNotBlank()) "$title · $status" else title,
                    style = JustDiaryExpressiveType.listTitle(),
                    color = style.content,
                    modifier = actionDescription?.let { description ->
                        Modifier.semantics { contentDescription = description }
                    } ?: Modifier,
                )
                if (sub != null) {
                    Text(
                        text = sub,
                        style = JustDiaryExpressiveType.listSupporting(),
                        color = style.supporting,
                    )
                }
                if (stacked && value.isNotEmpty()) {
                    SettingsValuePill(value, resolvedValueContainer, resolvedValueContent)
                }
            }
            if (stacked) {
                if (enabled) {
                    SettingsChevron()
                }
            } else {
                SettingsValueTrailing(
                    value = value,
                    showChevron = enabled,
                    containerColor = resolvedValueContainer,
                    contentColor = resolvedValueContent,
                )
            }
        }
    }
}

/** 开关行：整行 toggleable，Switch 本身不重复可聚焦。 */
@Composable
internal fun SwitchRow(
    icon: ImageVector,
    title: String,
    sub: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    iconContainer: Color? = null,
    iconContent: Color? = null,
) {
    val style = currentSettingsCardStyle()
    val interactionSource = remember { MutableInteractionSource() }
    ShapedPressFeedback(
        interactionSource = interactionSource,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = checked,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Switch,
                    onValueChange = onCheckedChange,
                )
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsIconBadge(
                icon = icon,
                containerColor = iconContainer ?: style.iconContainer,
                contentColor = iconContent ?: style.iconContent,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = JustDiaryExpressiveType.listTitle(),
                    color = style.content,
                )
                if (sub != null) {
                    Text(
                        text = sub,
                        style = JustDiaryExpressiveType.listSupporting(),
                        color = style.supporting,
                    )
                }
            }
            Spacer(Modifier.size(4.dp))
            SettingsSwitch(
                checked = checked,
                checkedTrackColor = style.switchTrack,
                checkedThumbColor = style.switchThumb,
                checkedIconColor = style.switchIcon,
                uncheckedTrackColor = style.switchOffTrack,
                uncheckedThumbColor = style.switchOffThumb,
                uncheckedIconColor = style.switchOffIcon,
            )
        }
    }
}
