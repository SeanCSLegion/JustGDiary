package com.cov.justdiary.ui.components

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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cov.justdiary.R
import com.cov.justdiary.ui.theme.JustDiaryExpressiveType
import com.cov.justdiary.ui.theme.LocalJustDiaryExpressiveColors
import com.cov.justdiary.ui.theme.Radius

/** 页面 Hero 的底边圆角：32dp（母本 §6 / §7.4）。 */
val ExpressiveHeroShape: RoundedCornerShape = RoundedCornerShape(
    bottomStart = Radius.extraLargeIncreased,
    bottomEnd = Radius.extraLargeIncreased,
)

/** 三容器渐变，与设置 / 搜索 / 足迹 Hero 共用。 */
@Composable
fun expressiveHeroBrush(): Brush = Brush.linearGradient(
    colors = listOf(
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.colorScheme.tertiaryContainer,
    ),
)

/**
 * 全页统一的品牌 pill：页面图标 + JUSTDIARY，不带版本。
 *
 * 版本号只在设置页「关于」卡显示。图标是装饰（`contentDescription = null`），
 * 可见品牌文字本身进入语义树。
 */
@Composable
fun PageBrandPill(
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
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
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = stringResource(R.string.settings_brand),
                style = JustDiaryExpressiveType.overline(),
                maxLines = 1,
            )
        }
    }
}

/**
 * Hero 内容（品牌 pill、64sp 标题、支持句、页光与装饰圆）。
 *
 * 外层的全宽渐变与底部圆角由调用方提供（[ExpressivePageHero] 或搜索页需要保留同一
 * 个搜索框节点时自己的容器）；背景始终铺到状态栏下，这里只让内容从 [topInset] 下方开始。
 */
@Composable
fun PageHeroContent(
    title: String,
    tagline: String,
    brandIcon: ImageVector,
    topInset: Dp,
    modifier: Modifier = Modifier,
    minimumHeight: Dp = 238.dp,
    titleWidthFraction: Float = 0.56f,
    animatePageSun: Boolean = true,
    showPageSun: Boolean = true,
    contentPaddingEnd: Dp = 0.dp,
) {
    val scheme = MaterialTheme.colorScheme
    val expressive = LocalJustDiaryExpressiveColors.current
    val heroContentColor = scheme.onPrimaryContainer
    val titleStyle = JustDiaryExpressiveType.heroTitle().copy(color = heroContentColor)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minimumHeight)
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
        if (showPageSun) {
            PageSunMark(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = -(motifSize * 0.12f), y = 10.dp)
                    .size(motifSize),
                animate = animatePageSun,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth(titleWidthFraction)
                .padding(start = 24.dp, top = 22.dp, end = contentPaddingEnd, bottom = 28.dp),
        ) {
            PageBrandPill(icon = brandIcon)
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

/**
 * 标准整页 Hero：全宽三容器渐变 + 底部 32dp 圆角 + [PageHeroContent]。
 *
 * 设置、足迹与搜索的展开态共用同一套结构、颜色角色、字号和 PageSun。
 */
@Composable
fun ExpressivePageHero(
    title: String,
    tagline: String,
    brandIcon: ImageVector,
    topInset: Dp,
    modifier: Modifier = Modifier,
    minimumHeight: Dp = 238.dp,
    animatePageSun: Boolean = true,
    showPageSun: Boolean = true,
    titleWidthFraction: Float = 0.56f,
    contentPaddingEnd: Dp = 0.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(ExpressiveHeroShape)
            .background(expressiveHeroBrush()),
    ) {
        PageHeroContent(
            title = title,
            tagline = tagline,
            brandIcon = brandIcon,
            topInset = topInset,
            minimumHeight = minimumHeight,
            animatePageSun = animatePageSun,
            showPageSun = showPageSun,
            titleWidthFraction = titleWidthFraction,
            contentPaddingEnd = contentPaddingEnd,
        )
    }
}

/**
 * 紧凑/宽屏顶栏的可见标题（28sp/900），或 compact 单列里只保留语义的隐藏标题。
 */
@Composable
fun PageHeroTopBarTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        modifier = modifier.semantics { heading() },
        style = JustDiaryExpressiveType.dialogTitle(),
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** compact 单列视觉隐藏、读屏仍可定位的页面标题。 */
@Composable
fun HiddenPageHeading(
    title: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(1.dp)
            .clearAndSetSemantics {
                heading()
                contentDescription = title
            }
    )
}
