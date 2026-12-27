package com.cov.justdiary.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cov.justdiary.R
import com.cov.justdiary.ui.components.AppIcons
import com.cov.justdiary.ui.components.PageSunMark
import com.cov.justdiary.ui.theme.JustDiaryExpressiveType
import com.cov.justdiary.ui.theme.LocalJustDiaryExpressiveColors
import com.cov.justdiary.ui.theme.Radius

/**
 * 设置页 Hero：三容器渐变、超粗标题、品牌 pill 与「页光」图形。
 *
 * 文本列限制在约 56% 宽度，标题通过 [TextAutoSize] 在中文 64sp 与英文/大字号
 * 自动缩小之间找最大可读字号；页光放在右侧并允许让位给文字，不裁标题。
 */
@Composable
internal fun SettingsHero(
    appVersion: String,
    /**
     * 状态栏 / 刘海等顶部安全区。背景保持全宽不缩，只有内容从这里往下让。
     * 由设置页在根 Scaffold 去掉顶部 inset 后传入（见 `AppTab.drawsBehindStatusBar`）。
     */
    topInset: Dp,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val expressive = LocalJustDiaryExpressiveColors.current
    val title = stringResource(R.string.settings_title)
    val tagline = stringResource(R.string.settings_hero_tagline)
    val brand = stringResource(R.string.settings_brand)
    // 2× 字号时品牌 pill 只有约 178dp 可用宽度；版本后缀会让 "JUSTDIARY 3.1"
    // 被静默裁掉，因此大字号只保留完整品牌名，版本仍在关于卡显示。
    val versionBadge = if (LocalDensity.current.fontScale >= 1.5f) {
        null
    } else {
        settingsVersionBadge(appVersion)
    }
    val brandText = if (versionBadge != null) "$brand $versionBadge" else brand
    val heroContentColor = scheme.onPrimaryContainer
    val titleStyle = JustDiaryExpressiveType.heroTitle().copy(color = heroContentColor)
    val heroShape = RoundedCornerShape(
        bottomStart = Radius.extraLargeIncreased,
        bottomEnd = Radius.extraLargeIncreased,
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(heroShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        scheme.primaryContainer,
                        scheme.secondaryContainer,
                        scheme.tertiaryContainer,
                    ),
                ),
            ),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 238.dp)
                // 背景（外层 Box）已经铺到状态栏下；这里让品牌 pill/标题/页光
                // 往下让出 safeDrawing 顶部，避免与时钟、电量等系统图标重叠。
                .padding(top = topInset),
        ) {
            val motifSize = (maxWidth * 0.55f).coerceIn(176.dp, 216.dp)
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = if (expressive.dark) .05f else .18f),
                    radius = size.width * 0.28f,
                    center = Offset(size.width * 0.86f, size.height * 0.48f),
                )
            }
            PageSunMark(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = -(motifSize * 0.12f), y = 10.dp)
                    .size(motifSize),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.56f)
                    .padding(start = 24.dp, top = 22.dp, bottom = 28.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = scheme.primary,
                    contentColor = scheme.onPrimary,
                ) {
                    Row(
                        modifier = Modifier.padding(start = 9.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = AppIcons.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = brandText,
                            style = JustDiaryExpressiveType.overline(),
                            maxLines = 1,
                        )
                    }
                }
                val minTitleSize = (titleStyle.fontSize.value * 0.58f).coerceAtLeast(28f)
                BasicText(
                    text = title,
                    modifier = Modifier
                        .padding(top = 15.dp)
                        .semantics { heading() },
                    style = titleStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = minTitleSize.sp,
                        maxFontSize = titleStyle.fontSize,
                        stepSize = 1.sp,
                    ),
                )
                Text(
                    text = tagline,
                    modifier = Modifier.padding(top = 3.dp),
                    style = JustDiaryExpressiveType.heroSupporting(),
                    color = heroContentColor.copy(alpha = .74f),
                )
            }
        }
    }
}

/** 3.1.0 → 3.1；用于 Hero 品牌标签，不替代关于卡里的完整版本。 */
internal fun settingsVersionBadge(appVersion: String): String? {
    val parts = appVersion.split('.').filter { it.isNotBlank() }
    val major = parts.getOrNull(0)?.takeIf { part -> part.all(Char::isDigit) } ?: return null
    val minor = parts.getOrNull(1)?.takeIf { part -> part.all(Char::isDigit) }
    return if (minor != null) "$major.$minor" else major
}
