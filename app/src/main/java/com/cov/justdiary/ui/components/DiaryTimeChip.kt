package com.cov.justdiary.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.cov.justdiary.ui.theme.JustDiaryExpressiveType

/** 共享时间/元信息胶囊的测试标签；不进入无障碍朗读。 */
internal const val DiaryTimeChipTestTag = "diary_time_chip"

/**
 * 首页 DayPanel、日记阅读条目与编辑器共用的中性时间胶囊。
 *
 * 24dp 高、`surfaceContainerHigh` 底、`onSurfaceVariant` 文字与既有 `schedule` 图标；
 * 大字号下用 `heightIn(min = 24.dp)` 自然增高而不裁切。首页与阅读的条目开始时间、
 * 编辑器的自动时间，以及 DayCover 的“首条时间 + 片段数”元信息都走这一份布局。
 *
 * @param leadingIcon 传 `null` 时不显示前导图标（空日只有片段数，不能暗示存在时间）。
 */
@Composable
internal fun DiaryTimeChip(
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = AppIcons.Schedule,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .testTag(DiaryTimeChipTestTag)
            .heightIn(min = 24.dp)
            .clip(CircleShape)
            .background(colors.surfaceContainerHigh)
            .padding(start = if (leadingIcon == null) 9.dp else 6.dp, end = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = colors.onSurfaceVariant,
            )
        }
        Text(
            text = label,
            style = JustDiaryExpressiveType.valueLabel(),
            color = colors.onSurfaceVariant,
        )
    }
}
