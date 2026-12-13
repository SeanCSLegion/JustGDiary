package com.cov.justdiary.ui.diary

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.cov.justdiary.R
import kotlin.math.max
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.view.ViewParent
import android.view.WindowManager
import androidx.compose.ui.graphics.toArgb

/**
 * 内联图片的全屏预览。对应 iOS `MediaViews.swift` 的 `ImagePreviewView`（规范 §2.6）。
 *
 * | 手势 | 行为 |
 * | --- | --- |
 * | 点背景 / 图 | 关闭（iOS P1） |
 * | 下拉 | 背景按位移淡出、图跟着缩小；松手位移 > 140dp 关闭，否则弹回（iOS P2/P3） |
 * | 双击 | 在「适宽 / 原始」之间切换；原始尺寸下可拖动平移 |
 *
 * 无障碍：整层是模态（`isTraversalGroup` + 自定义「关闭」动作），iOS 侧也是 `.isModal`。
 */
@Composable
fun DiaryImagePreview(
    bitmap: ImageBitmap,
    contentDescription: String,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        FullscreenDialogEffect()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            ZoomableImage(
                bitmap = bitmap,
                contentDescription = contentDescription,
                onDismiss = onDismiss,
            )
        }
    }
}

/**
 * 全屏图片：支持双指缩放 / 拖动平移 / 双击在「适宽」与「原始大小」之间切换。
 *
 * 单指在 scale=1 时不消费事件，因此多图 pager 仍能左右翻页；一旦放大，单指
 * 用于平移，pager 不再抢手势。点按图片关闭（外层还有关闭按钮）。
 */
@Composable
private fun ZoomableImage(
    bitmap: ImageBitmap,
    contentDescription: String,
    onDismiss: () -> Unit,
) {
    var scale by remember(bitmap) { mutableFloatStateOf(1f) }
    var offset by remember(bitmap) { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewportWidth = constraints.maxWidth.toFloat()
        val viewportHeight = constraints.maxHeight.toFloat()
        val fitScale = minOf(
            viewportWidth / bitmap.width.coerceAtLeast(1),
            viewportHeight / bitmap.height.coerceAtLeast(1),
        )
        val naturalScale = if (fitScale < 1f) (1f / fitScale).coerceAtLeast(1f) else 1f
        val maxScale = max(4f, naturalScale * 1.5f)

        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(bitmap, viewportWidth, viewportHeight) {
                    detectTapGestures(
                        onTap = { onDismiss() },
                        onDoubleTap = {
                            scale = if (scale > 1.01f) 1f else naturalScale
                            offset = Offset.Zero
                        },
                    )
                }
                .pointerInput(bitmap, viewportWidth, viewportHeight) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var multiTouch = false
                        do {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.count { it.pressed }
                            if (pressed > 1) multiTouch = true
                            // 手指抬起/取消的 event 没有可按的指针；此时 centroid 可能是
                            // Offset.Unspecified（NaN），拿去做平移会让整张图消失。
                            if (pressed == 0) continue
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            if (multiTouch || scale > 1.01f) {
                                val centroid = event.calculateCentroid(useCurrent = true)
                                if (!centroid.x.isFinite() || !centroid.y.isFinite()) continue
                                val newScale = (scale * zoom).coerceIn(1f, maxScale)
                                val zoomChange = newScale / scale
                                val center = Offset(viewportWidth / 2f, viewportHeight / 2f)
                                offset = offset + pan - (centroid - center) * (zoomChange - 1f)
                                scale = newScale
                                offset = clampPreviewOffset(
                                    offset = offset,
                                    scale = scale,
                                    fitScale = fitScale,
                                    bitmap = bitmap,
                                    viewportWidth = viewportWidth,
                                    viewportHeight = viewportHeight,
                                )
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
            contentScale = ContentScale.Fit,
        )
    }
}

/** 放大后把平移限制在图片范围内（fit 尺寸 × scale 与视口的差的一半）。 */
private fun clampPreviewOffset(
    offset: Offset,
    scale: Float,
    fitScale: Float,
    bitmap: ImageBitmap,
    viewportWidth: Float,
    viewportHeight: Float,
): Offset {
    if (scale <= 1.01f) return Offset.Zero
    val displayedWidth = bitmap.width * fitScale
    val displayedHeight = bitmap.height * fitScale
    val maxX = ((displayedWidth * scale - viewportWidth) / 2f).coerceAtLeast(0f)
    val maxY = ((displayedHeight * scale - viewportHeight) / 2f).coerceAtLeast(0f)
    return Offset(
        offset.x.coerceIn(-maxX, maxX),
        offset.y.coerceIn(-maxY, maxY),
    )
}

/**
 * 多图卡的全屏预览：左右滑动翻页，点图片或右上角关闭。
 *
 * 图片按需加载（`load` 在 IO 上执行），因此打开预览不会一次性解码整组大图。
 */
@Composable
fun DiaryImageGalleryPreview(
    sources: List<String>,
    initialIndex: Int,
    load: suspend (String) -> ImageBitmap?,
    onDismiss: () -> Unit,
) {
    if (sources.isEmpty()) return
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        FullscreenDialogEffect()
        val pagerState = rememberPagerState(
            initialPage = initialIndex.coerceIn(0, sources.lastIndex),
            pageCount = { sources.size },
        )
        val closeLabel = stringResource(R.string.a11y_close)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1,
            ) { page ->
                GalleryPreviewPage(
                    source = sources[page],
                    position = page + 1,
                    count = sources.size,
                    load = load,
                    onDismiss = onDismiss,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (sources.size > 1) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${sources.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(start = 16.dp),
                    )
                }
                Box(modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = closeLabel,
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

/**
 * 全屏预览：**真正占满屏幕**，包括状态栏、导航栏与刘海/挖孔区域。
 *
 * Compose 的 `Dialog` 默认会给系统栏让位；这里关掉 decor fits，把 dialog 窗口
 * 铺满 `MATCH_PARENT`，隐藏 system bars，并允许绘制进 display cutout。
 * Dialog 关闭时恢复系统栏（activity 的 bars 原本没有被隐藏）。
 */
@Composable
private fun FullscreenDialogEffect() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = findDialogWindow(view) ?: return@DisposableEffect onDispose { }
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
        )
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.Transparent.toArgb()
        @Suppress("DEPRECATION")
        window.navigationBarColor = Color.Transparent.toArgb()
        window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.BLACK))
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

/** Compose `Dialog` 的 window 由 `DialogWindowProvider` 提供，沿 view 父链找它。 */
private fun findDialogWindow(view: View): android.view.Window? {
    var parent: ViewParent? = view.parent
    while (parent != null) {
        if (parent is DialogWindowProvider) return parent.window
        parent = parent.parent
    }
    return null
}

@Composable
private fun GalleryPreviewPage(
    source: String,
    position: Int,
    count: Int,
    load: suspend (String) -> ImageBitmap?,
    onDismiss: () -> Unit,
) {
    var loading by remember(source) { mutableStateOf(true) }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, source) {
        value = load(source)
        loading = false
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val shown = bitmap
        if (shown != null) {
            ZoomableImage(
                bitmap = shown,
                contentDescription = stringResource(R.string.image_gallery_position, position, count),
                onDismiss = onDismiss,
            )
        } else if (loading) {
            CircularProgressIndicator(color = Color.White)
        }
    }
}
