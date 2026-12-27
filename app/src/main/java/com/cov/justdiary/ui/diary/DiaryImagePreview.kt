package com.cov.justdiary.ui.diary

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.cov.justdiary.R
import com.cov.justdiary.ui.components.ImagePreviewOrigin
import com.cov.justdiary.ui.theme.JustDiaryEasing
import com.cov.justdiary.ui.theme.JustDiaryMotion
import com.cov.justdiary.ui.theme.rememberReduceMotion
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.view.ViewParent
import android.view.WindowManager
import androidx.compose.ui.graphics.toArgb

/**
 * 内联图片的全屏预览。对应 iOS `MediaViews.swift` 的 `ImagePreviewView`。
 *
 * 拖动退出只作用于**原始倍率**：放大 / 平移时单指继续操作图片，不会误触退出。
 * 达到阈值时背景随着图片拖走淡出，未达到阈值则回弹；系统减少动态效果时取消
 * 开合 / 回弹动画但仍保留手势本身。
 */
@Composable
fun DiaryImagePreview(
    bitmap: ImageBitmap,
    contentDescription: String,
    onDismiss: () -> Unit,
    origin: ImagePreviewOrigin? = null,
) {
    val reduceMotion = rememberReduceMotion()
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(if (reduceMotion || origin == null) 1f else 0f) }
    var closing by remember { mutableStateOf(false) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 140.dp.toPx() }

    fun requestClose() {
        if (closing) return
        closing = true
        if (origin == null || reduceMotion) {
            onDismiss()
            return
        }
        scope.launch {
            progress.animateTo(0f, tween(200, easing = JustDiaryEasing.Standard))
            onDismiss()
        }
    }

    LaunchedEffect(Unit) {
        if (origin == null || reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(1f, tween(JustDiaryMotion.DefaultMs, easing = JustDiaryEasing.Standard))
        }
    }

    Dialog(
        onDismissRequest = { requestClose() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        FullscreenDialogEffect()
        val rootView = LocalView.current
        val rootLocation = remember(rootView) {
            IntArray(2).also { rootView.getLocationInWindow(it) }
        }
        val originInViewport = remember(origin, rootLocation[0], rootLocation[1]) {
            origin?.let { o ->
                o.copy(
                    bounds = o.bounds.translate(
                        -rootLocation[0].toFloat(),
                        -rootLocation[1].toFloat(),
                    ),
                )
            }
        }
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
        ) {
            val viewportHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val dragFraction = (abs(dragOffsetY) / viewportHeightPx * 1.6f).coerceIn(0f, 1f)
            val backgroundAlpha = (progress.value * (1f - dragFraction)).coerceIn(0f, 1f)

            fun handleDragEnd() {
                if (closing) return
                val offset = dragOffsetY
                if (abs(offset) >= dismissThresholdPx) {
                    closing = true
                    scope.launch {
                        if (!reduceMotion) {
                            val target = (if (offset < 0f) -1f else 1f) * (viewportHeightPx + abs(offset))
                            val anim = Animatable(offset)
                            anim.animateTo(target, tween(180, easing = JustDiaryEasing.Exit)) {
                                dragOffsetY = value
                            }
                        }
                        onDismiss()
                    }
                } else {
                    scope.launch {
                        if (reduceMotion) {
                            dragOffsetY = 0f
                        } else {
                            val anim = Animatable(offset)
                            anim.animateTo(0f, tween(180, easing = JustDiaryEasing.Standard)) {
                                dragOffsetY = value
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = backgroundAlpha)),
            ) {
                ZoomableImage(
                    bitmap = bitmap,
                    contentDescription = contentDescription,
                    onTapDismiss = { requestClose() },
                    transitionProgress = progress.value,
                    originRect = originInViewport?.bounds,
                    dragOffsetY = dragOffsetY,
                    gesturesEnabled = !closing,
                    onDragOffset = { dragOffsetY = it },
                    onDragEnd = { handleDragEnd() },
                )
            }
        }
    }
}

/**
 * 多图卡的全屏预览：左右滑动翻页、双指缩放、原始倍率下垂直拖动退出。
 *
 * [origin] 来自缩略图点击位置：打开时从该矩形展开，关闭时回到对应页的位置。
 */
@Composable
fun DiaryImageGalleryPreview(
    sources: List<String>,
    initialIndex: Int,
    load: suspend (String) -> ImageBitmap?,
    onDismiss: () -> Unit,
    origin: ImagePreviewOrigin? = null,
) {
    if (sources.isEmpty()) return
    val reduceMotion = rememberReduceMotion()
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(if (reduceMotion || origin == null) 1f else 0f) }
    var closing by remember { mutableStateOf(false) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 140.dp.toPx() }

    fun requestClose() {
        if (closing) return
        closing = true
        if (origin == null || reduceMotion) {
            onDismiss()
            return
        }
        scope.launch {
            progress.animateTo(0f, tween(200, easing = JustDiaryEasing.Standard))
            onDismiss()
        }
    }

    LaunchedEffect(Unit) {
        if (origin == null || reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(1f, tween(JustDiaryMotion.DefaultMs, easing = JustDiaryEasing.Standard))
        }
    }

    Dialog(
        onDismissRequest = { requestClose() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        FullscreenDialogEffect()
        val rootView = LocalView.current
        val rootLocation = remember(rootView) {
            IntArray(2).also { rootView.getLocationInWindow(it) }
        }
        val originInViewport = remember(origin, rootLocation[0], rootLocation[1]) {
            origin?.let { o ->
                o.copy(
                    bounds = o.bounds.translate(
                        -rootLocation[0].toFloat(),
                        -rootLocation[1].toFloat(),
                    ),
                )
            }
        }
        val pagerState = rememberPagerState(
            initialPage = initialIndex.coerceIn(0, sources.lastIndex),
            pageCount = { sources.size },
        )
        val closeLabel = stringResource(R.string.a11y_close)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent),
        ) {
            val viewportHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val dragFraction = (abs(dragOffsetY) / viewportHeightPx * 1.6f).coerceIn(0f, 1f)
            val backgroundAlpha = (progress.value * (1f - dragFraction)).coerceIn(0f, 1f)

            fun shiftedOrigin(page: Int): Rect? {
                val base = originInViewport ?: return null
                val stride = base.pageStridePx
                val dx = if (stride > 0f) (page - base.index) * stride else 0f
                return base.bounds.translate(dx, 0f)
            }

            fun handleDragEnd() {
                if (closing) return
                val offset = dragOffsetY
                if (abs(offset) >= dismissThresholdPx) {
                    closing = true
                    scope.launch {
                        if (!reduceMotion) {
                            val target = (if (offset < 0f) -1f else 1f) * (viewportHeightPx + abs(offset))
                            val anim = Animatable(offset)
                            anim.animateTo(target, tween(180, easing = JustDiaryEasing.Exit)) {
                                dragOffsetY = value
                            }
                        }
                        onDismiss()
                    }
                } else {
                    scope.launch {
                        if (reduceMotion) {
                            dragOffsetY = 0f
                        } else {
                            val anim = Animatable(offset)
                            anim.animateTo(0f, tween(180, easing = JustDiaryEasing.Standard)) {
                                dragOffsetY = value
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = backgroundAlpha)),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1,
                    userScrollEnabled = !closing && dragOffsetY == 0f,
                ) { page ->
                    val active = page == pagerState.currentPage
                    GalleryPreviewPage(
                        source = sources[page],
                        position = page + 1,
                        count = sources.size,
                        load = load,
                        transitionProgress = if (active) progress.value else 1f,
                        originRect = if (active) shiftedOrigin(page) else null,
                        dragOffsetY = if (active) dragOffsetY else 0f,
                        gesturesEnabled = !closing && active,
                        onRequestClose = { requestClose() },
                        onDragOffset = { dragOffsetY = it },
                        onDragEnd = { handleDragEnd() },
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .graphicsLayer { alpha = backgroundAlpha },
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
                    IconButton(onClick = { requestClose() }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = closeLabel,
                            tint = Color.White,
                        )
                    }
                }
            }

            LaunchedEffect(pagerState.currentPage) {
                if (!closing) dragOffsetY = 0f
            }
        }
    }
}

/**
 * 全屏图片：支持双指缩放 / 拖动平移 / 双击在「适宽」与「原始大小」之间切换。
 *
 * 单指在 scale=1 时用于上下拖动退出；横向手势仍交给外层 pager 翻页。
 * 一旦放大，单指继续用于平移，不会误触退出。
 */
@Composable
internal fun ZoomableImage(
    bitmap: ImageBitmap,
    contentDescription: String,
    onTapDismiss: () -> Unit,
    transitionProgress: Float = 1f,
    originRect: Rect? = null,
    dragOffsetY: Float = 0f,
    gesturesEnabled: Boolean = true,
    onDragOffset: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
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
        val displayedWidth = (bitmap.width * fitScale).coerceAtLeast(1f)
        val displayedHeight = (bitmap.height * fitScale).coerceAtLeast(1f)

        // 0 = 缩略图矩形，1 = 全屏适宽；无 origin 时直接是 1。
        val appearProgress = transitionProgress.coerceIn(0f, 1f)
        val originScaleX = originRect?.let { it.width / displayedWidth } ?: 1f
        val originScaleY = originRect?.let { it.height / displayedHeight } ?: 1f
        val originCenter = originRect?.center ?: Offset(viewportWidth / 2f, viewportHeight / 2f)
        val center = Offset(viewportWidth / 2f, viewportHeight / 2f)
        val appearScaleX = lerpFloat(originScaleX, 1f, appearProgress)
        val appearScaleY = lerpFloat(originScaleY, 1f, appearProgress)
        val appearTranslationX = lerpFloat(originCenter.x - center.x, 0f, appearProgress)
        val appearTranslationY = lerpFloat(originCenter.y - center.y, 0f, appearProgress)
        val zoomInLabel = stringResource(R.string.image_zoom_in)
        val zoomOutLabel = stringResource(R.string.image_zoom_out)
        val zoomResetLabel = stringResource(R.string.image_zoom_reset)
        val zoomState = stringResource(R.string.image_zoom_state, (scale * 100f).roundToInt())
        val zoomActions = buildList {
            if (scale < maxScale - 0.01f) {
                add(CustomAccessibilityAction(zoomInLabel) {
                    scale = previewZoomedScale(scale, maxScale, zoomIn = true)
                    offset = clampPreviewOffset(
                        offset = offset,
                        scale = scale,
                        fitScale = fitScale,
                        bitmap = bitmap,
                        viewportWidth = viewportWidth,
                        viewportHeight = viewportHeight,
                    )
                    true
                })
            }
            if (scale > 1.01f) {
                add(CustomAccessibilityAction(zoomOutLabel) {
                    scale = previewZoomedScale(scale, maxScale, zoomIn = false)
                    offset = clampPreviewOffset(
                        offset = offset,
                        scale = scale,
                        fitScale = fitScale,
                        bitmap = bitmap,
                        viewportWidth = viewportWidth,
                        viewportHeight = viewportHeight,
                    )
                    true
                })
                add(CustomAccessibilityAction(zoomResetLabel) {
                    scale = 1f
                    offset = Offset.Zero
                    true
                })
            }
        }

        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .semantics {
                    this.contentDescription = contentDescription
                    stateDescription = zoomState
                    customActions = zoomActions
                }
                .pointerInput(bitmap, viewportWidth, viewportHeight, gesturesEnabled) {
                    if (!gesturesEnabled) return@pointerInput
                    detectTapGestures(
                        onTap = { onTapDismiss() },
                        onDoubleTap = {
                            scale = if (scale > 1.01f) 1f else naturalScale
                            offset = Offset.Zero
                        },
                    )
                }
                .pointerInput(bitmap, viewportWidth, viewportHeight, gesturesEnabled) {
                    if (!gesturesEnabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var multiTouch = false
                        var dismissDrag = false
                        var totalDx = 0f
                        var totalDy = 0f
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
                                dismissDrag = false
                                val centroid = event.calculateCentroid(useCurrent = true)
                                if (!centroid.x.isFinite() || !centroid.y.isFinite()) continue
                                val newScale = (scale * zoom).coerceIn(1f, maxScale)
                                val zoomChange = newScale / scale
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
                            } else {
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                if (change != null) {
                                    totalDx = change.position.x - down.position.x
                                    totalDy = change.position.y - down.position.y
                                    if (!dismissDrag &&
                                        abs(totalDy) > viewConfiguration.touchSlop &&
                                        abs(totalDy) > abs(totalDx)
                                    ) {
                                        dismissDrag = true
                                    }
                                    if (dismissDrag) {
                                        onDragOffset(totalDy)
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            }
                        } while (event.changes.any { it.pressed })
                        if (dismissDrag) onDragEnd()
                    }
                }
                .graphicsLayer {
                    scaleX = scale * appearScaleX
                    scaleY = scale * appearScaleY
                    translationX = offset.x + appearTranslationX
                    translationY = offset.y + appearTranslationY + dragOffsetY
                },
            contentScale = ContentScale.Fit,
        )
    }
}

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

/** 放大后把平移限制在图片范围内（fit 尺寸 × scale 与视口的差的一半）。 */
internal fun clampPreviewOffset(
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

/** 读屏的放大/缩小动作：每次按 1.5× 步进，并钳制在 [1, maxScale] 内。 */
internal fun previewZoomedScale(current: Float, maxScale: Float, zoomIn: Boolean): Float {
    val step = 1.5f
    return if (zoomIn) {
        (current * step).coerceIn(1f, maxScale)
    } else {
        (current / step).coerceAtLeast(1f)
    }
}

/**
 * 全屏预览：**真正占满屏幕**，包括状态栏、导航栏与刘海/挖孔区域。
 *
 * Compose 的 `Dialog` 默认会给系统栏让位；这里关掉 decor fits，把 dialog 窗口
 * 铺满 `MATCH_PARENT`，隐藏 system bars，并允许绘制进 display cutout。
 * 窗口背景保持透明（并去掉默认 dim）：收起 / 拖动时背后的日记缩略图仍可见，
 * 背景淡出才不会是"从一块突然出现的黑幕上离开"。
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
        window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            dimAmount = 0f
            flags = flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND.inv()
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
    transitionProgress: Float,
    originRect: Rect?,
    dragOffsetY: Float,
    gesturesEnabled: Boolean,
    onRequestClose: () -> Unit,
    onDragOffset: (Float) -> Unit,
    onDragEnd: () -> Unit,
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
                onTapDismiss = onRequestClose,
                transitionProgress = transitionProgress,
                originRect = originRect,
                dragOffsetY = dragOffsetY,
                gesturesEnabled = gesturesEnabled,
                onDragOffset = onDragOffset,
                onDragEnd = onDragEnd,
            )
        } else if (loading) {
            CircularProgressIndicator(color = Color.White)
        }
    }
}
