package com.cov.justdiary.ui.diary

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.model.CardImage
import com.cov.justdiary.ui.components.AppIcons
import com.cov.justdiary.ui.theme.Radius

/**
 * 阅读态 / 首页预览共用的图片卡。
 *
 * | 图片数 | 框 |
 * | --- | --- |
 * | 1 张 | 原始宽高比（铺满正文列宽） |
 * | 2..N 张 | **正方形**框，横向 pager，右侧露出下一张 |
 *
 * 阅读态传入 [onImageClick] 打开全屏预览；首页不传，点击交给外层日记卡（进阅读页）。
 * 这样两处的框大小、圆角、翻页/滑动行为只有一份实现。
 */
@Composable
fun DiaryImageCard(
    images: List<CardImage>,
    imageLoader: suspend (String) -> ImageBitmap?,
    modifier: Modifier = Modifier,
    onImageClick: ((ImagePreviewOrigin) -> Unit)? = null,
) {
    if (images.isEmpty()) return
    if (images.size == 1) {
        SingleImageFrame(
            image = images.single(),
            imageLoader = imageLoader,
            modifier = modifier,
            onClick = onImageClick,
        )
        return
    }
    MultiImagePager(
        images = images,
        imageLoader = imageLoader,
        modifier = modifier,
        onImageClick = onImageClick,
    )
}

@Composable
private fun SingleImageFrame(
    image: CardImage,
    imageLoader: suspend (String) -> ImageBitmap?,
    modifier: Modifier,
    onClick: ((ImagePreviewOrigin) -> Unit)?,
) {
    val ratio = remember(image.width, image.height) {
        val w = image.width ?: 0.0
        val h = image.height ?: 0.0
        if (w > 0 && h > 0) (w / h).toFloat() else (1.0 / ReadLayout.IMAGE_FALLBACK_RATIO).toFloat()
    }
    val label = stringResource(
        R.string.read_image_label,
        (image.width ?: 0.0).toInt(),
        (image.height ?: 0.0).toInt(),
    )
    val openLabel = stringResource(R.string.read_image_open)
    val bitmap by produceState<ImageBitmap?>(initialValue = null, image.src) {
        value = imageLoader(image.src)
    }
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val clickable = if (onClick != null) {
        Modifier.clickable(onClickLabel = openLabel) {
            onClick(ImagePreviewOrigin(0, bounds))
        }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ReadLayout.IMAGE_MIN_HEIGHT.dp)
            .aspectRatio(ratio)
            .onGloballyPositioned { bounds = it.boundsInWindow() }
            .clip(RoundedCornerShape(Radius.image))
            .then(clickable),
    ) {
        ImageFrameContent(bitmap = bitmap, label = label)
    }
}

@Composable
private fun MultiImagePager(
    images: List<CardImage>,
    imageLoader: suspend (String) -> ImageBitmap?,
    modifier: Modifier,
    onImageClick: ((ImagePreviewOrigin) -> Unit)?,
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        // 与编辑态 `ImageGallerySpan` 同一个上限：280dp 正方形，右侧露出下一张。
        val itemSize = minOf(
            maxWidth * ReadLayout.GALLERY_ITEM_RATIO.toFloat(),
            ReadLayout.GALLERY_MAX_ITEM.dp,
        )
        val pagerState = rememberPagerState(pageCount = { images.size })
        val pageStridePx = with(density) {
            itemSize.toPx() + ReadLayout.GALLERY_PAGE_SPACING.dp.toPx()
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemSize),
        ) {
            HorizontalPager(
                state = pagerState,
                pageSize = PageSize.Fixed(itemSize),
                pageSpacing = ReadLayout.GALLERY_PAGE_SPACING.dp,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val image = images[page]
                val label = stringResource(
                    R.string.read_image_label,
                    (image.width ?: 0.0).toInt(),
                    (image.height ?: 0.0).toInt(),
                )
                val openLabel = stringResource(R.string.read_image_open)
                val bitmap by produceState<ImageBitmap?>(initialValue = null, image.src) {
                    value = imageLoader(image.src)
                }
                var bounds by remember(page) { mutableStateOf(Rect.Zero) }
                val clickable = if (onImageClick != null) {
                    Modifier.clickable(onClickLabel = openLabel) {
                        onImageClick(ImagePreviewOrigin(page, bounds, pageStridePx))
                    }
                } else {
                    Modifier
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { bounds = it.boundsInWindow() }
                        .clip(RoundedCornerShape(Radius.image))
                        .then(clickable),
                ) {
                    ImageFrameContent(bitmap = bitmap, label = label)
                }
            }
            // 计数胶囊画在当前图左下角，和编辑态 `ImageGallerySpan` 同一位置。
            Text(
                text = "${pagerState.currentPage + 1} / ${images.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                        shape = RoundedCornerShape(50),
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun ImageFrameContent(bitmap: ImageBitmap?, label: String) {
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = label,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.Image,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}
