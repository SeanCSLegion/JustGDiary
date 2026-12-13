package com.cov.justdiary.ui.diary

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.cov.justdiary.R
import kotlinx.coroutines.launch
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.view.ViewParent
import android.view.WindowManager
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs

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
        val density = LocalDensity.current
        val scope = rememberCoroutineScope()
        val dismissLabel = stringResource(R.string.a11y_close)
        // 下拉位移（用 Animatable 才能"松手弹回"）
        val dragY = remember { Animatable(0f) }
        var zoomed by remember { mutableStateOf(false) }
        var panX by remember { mutableStateOf(0f) }
        var panY by remember { mutableStateOf(0f) }

        val progress = abs(dragY.value) / DISMISS_DISTANCE
        val backgroundAlpha = (1f - progress).coerceIn(0f, 1f)
        // 原始尺寸 = 位图的像素尺寸换算成 dp（`ContentScale.Fit` 之外的另一档）
        val naturalWidth = with(density) { bitmap.width.toDp() }
        val naturalHeight = with(density) { bitmap.height.toDp() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = backgroundAlpha))
                .semantics(mergeDescendants = true) {
                    dismiss { onDismiss(); true }
                }
                .pointerInput(zoomed) {
                    detectTapGestures(
                        onTap = { onDismiss() },
                        onDoubleTap = {
                            zoomed = !zoomed
                            panX = 0f
                            panY = 0f
                        },
                    )
                }
                .pointerInput(zoomed) {
                    detectDragGestures(
                        onDragEnd = {
                            if (!zoomed && abs(dragY.value) > DISMISS_DISTANCE) {
                                onDismiss()
                            } else if (!zoomed) {
                                scope.launch { dragY.animateTo(0f, spring()) }
                            }
                        },
                        onDragCancel = { scope.launch { dragY.animateTo(0f, spring()) } },
                    ) { change, dragAmount ->
                        change.consume()
                        if (zoomed) {
                            panX += dragAmount.x
                            panY += dragAmount.y
                        } else {
                            scope.launch { dragY.snapTo(dragY.value + dragAmount.y) }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val shrink = if (zoomed) 1f else (1f - progress * 0.4f).coerceAtLeast(0.6f)
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                modifier = Modifier
                    .then(if (zoomed) Modifier.size(naturalWidth, naturalHeight) else Modifier.fillMaxSize())
                    .graphicsLayer {
                        translationY = dragY.value + panY
                        translationX = panX
                        scaleX = shrink
                        scaleY = shrink
                    },
                contentScale = if (zoomed) ContentScale.None else ContentScale.Fit,
            )
        }
    }
}

/** 下拉关闭的位移阈值（iOS P3：> 140pt 关闭）。 */
private const val DISMISS_DISTANCE = 140f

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
                Text(
                    text = "${pagerState.currentPage + 1} / ${sources.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(start = 16.dp),
                )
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
            Image(
                bitmap = shown,
                contentDescription = stringResource(R.string.image_gallery_position, position, count),
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } },
                contentScale = ContentScale.Fit,
            )
        } else if (loading) {
            CircularProgressIndicator(color = Color.White)
        }
    }
}
