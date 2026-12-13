package com.cov.justdiary.ui.diary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.model.ContentLocation
import com.cov.justdiary.service.LocationCardRules
import com.cov.justdiary.ui.components.AppIcons
import com.cov.justdiary.ui.components.locPrecisionLabel
import com.cov.justdiary.ui.theme.Radius

/**
 * 地点卡的只读渲染（阅读页）。
 *
 * 与编辑器里 `LocationCardSpan` 画的是同一张卡：12dp 圆角、`surfaceContainerLow`
 * 底、18dp 图钉、两行地址 + 精度标签。整张卡合并成一个语义节点。
 */
@Composable
fun LocationCard(
    location: ContentLocation,
    modifier: Modifier = Modifier,
) {
    val address = LocationCardRules.displayText(location)
    val precision = LocationCardRules.effectiveDisplayPrecision(location)
    val precisionText = locPrecisionLabel(precision)
    val description = stringResource(R.string.location_card_a11y, address, precisionText)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        shape = RoundedCornerShape(Radius.field),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = AppIcons.Place,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = precisionText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** 首页当日面板里的紧凑地点：图钉 + 单行地址，不画卡片底。 */
@Composable
fun CompactLocationRow(location: ContentLocation, modifier: Modifier = Modifier) {
    val address = LocationCardRules.displayText(location)
    val precision = locPrecisionLabel(LocationCardRules.effectiveDisplayPrecision(location))
    val description = stringResource(R.string.location_card_a11y, address, precision)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = AppIcons.Place,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = address,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
