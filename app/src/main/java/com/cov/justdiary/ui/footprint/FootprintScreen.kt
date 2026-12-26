package com.cov.justdiary.ui.footprint

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.data.FootprintCardConfig
import com.cov.justdiary.data.FootprintCardId
import com.cov.justdiary.data.FootprintLayout
import com.cov.justdiary.data.FootprintLayoutDefaults
import com.cov.justdiary.data.WritingStats
import com.cov.justdiary.model.AppLanguage
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.ui.components.AppIcons
import com.cov.justdiary.ui.components.PageHeader
import com.cov.justdiary.ui.theme.JustDiaryEasing
import com.cov.justdiary.ui.theme.JustDiaryElevation
import com.cov.justdiary.ui.theme.JustDiaryMotion
import com.cov.justdiary.ui.theme.LocalIncreasedContrast
import com.cov.justdiary.ui.theme.LocalJustDiaryColors
import com.cov.justdiary.ui.theme.Radius
import com.cov.justdiary.ui.theme.Spacing
import com.cov.justdiary.ui.theme.rememberReduceMotion
import java.util.Locale
import kotlin.math.roundToInt

/** 2 个高度单位 ≈ 140dp；4 个 ≈ 292dp。大字号下另有 [footprintCardHeightFor]。 */
private val SHORT_CARD_HEIGHT = 140.dp
private val TALL_CARD_HEIGHT = 292.dp

/** 大字号（系统字号 ≥1.5×）下足迹卡改用分行布局；高度由 [footprintCardHeightFor] 抬高。 */
internal const val FOOTPRINT_LARGE_TEXT_SCALE = 1.5f

/**
 * 足迹卡的固定高度。
 *
 * 普通字号保持 140 / 292dp 不变（默认截图零差异）。系统字号 ≥1.5× 时，卡片内部把
 * 五列统计改成两列、把 Streak 两列改成上下排列并隐藏月图的密集数值；内容需要更多
 * 垂直空间，因此同步把短卡抬到 330dp、高卡抬到 540dp。字体本身继续走 M3 的逐档封顶。
 */
internal fun footprintCardHeightFor(units: Int, fontScale: Float): Dp {
    val base = if (units >= 4) TALL_CARD_HEIGHT else SHORT_CARD_HEIGHT
    if (fontScale < FOOTPRINT_LARGE_TEXT_SCALE) return base
    return if (units >= 4) 540.dp else 380.dp
}

/** 拖角标时每跨过这么多（对角位移的平均）才切到相邻尺寸。 */
private val RESIZE_STEP = 36.dp

/** 编辑态拖到网格上 / 下边缘多少 dp 内开始自动滚动，以及每帧最多滚多少。 */
private val AUTO_SCROLL_EDGE = 72.dp
private val AUTO_SCROLL_STEP = 9.dp

/**
 * 足迹页：时间维度的写作 dashboard。
 *
 * 4 列固定网格；布局存本机。普通状态下只读浏览。点右上角「自定义」进入**页内编辑态**：
 * - 长按卡片后拖动，可在页内直接排序（松手即落盘，不弹层）；
 * - 拖动卡片右下角的圆角角标，在该卡片允许的尺寸之间切换；
 * - 右上角变为「完成」；卡片上提供隐藏入口，底部有已隐藏卡片与恢复默认。
 *
 * 编辑态的显隐 / 尺寸 / 顺序仍全部走 [FootprintLayout]，因此与旧的自定义面板完全同源。
 */
@Composable
fun FootprintScreen(
    stats: WritingStats,
    layout: FootprintLayout,
    modifier: Modifier = Modifier,
    rebuilding: Boolean = false,
    customizing: Boolean = false,
    resetPrompt: Boolean = false,
    appLanguage: String = AppSettings.LANGUAGE_SYSTEM,
    weekStart: String = AppSettings.WEEK_START_MONDAY,
    onCustomize: (Boolean) -> Unit = {},
    onToggleCard: (FootprintCardId) -> Unit = {},
    onSetCardSize: (FootprintCardId, Int, Int) -> Unit = { _, _, _ -> },
    onMoveCardTo: (FootprintCardId, FootprintCardId) -> Unit = { _, _ -> },
    onResetLayout: () -> Unit = {},
    onRequestReset: () -> Unit = {},
    onDismissReset: () -> Unit = {},
) {
    val locale = remember(appLanguage) { DateFormats.localeFor(appLanguage) }
    val reduceMotion = rememberReduceMotion()
    val visible = remember(layout) { layout.visibleCards() }
    val hidden = remember(layout) { layout.cards.filterNot { it.visible } }
    val visibleIds = remember(visible) { visible.map { it.id }.toSet() }

    val gridState = rememberLazyGridState()
    val cardBounds = remember { mutableStateMapOf<FootprintCardId, Rect>() }
    var gridBounds by remember { mutableStateOf(Rect.Zero) }
    var draggingId by remember { mutableStateOf<FootprintCardId?>(null) }
    var dragTargetId by remember { mutableStateOf<FootprintCardId?>(null) }
    var dragPointer by remember { mutableStateOf(Offset.Zero) }
    var dragGrabOffset by remember { mutableStateOf(Offset.Zero) }
    var dragCardSize by remember { mutableStateOf(Size.Zero) }
    var screenOrigin by remember { mutableStateOf(Offset.Zero) }
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    fun targetAt(pointer: Offset, dragged: FootprintCardId): FootprintCardId? {
        var best: FootprintCardId? = null
        var bestDistance = Float.MAX_VALUE
        cardBounds.forEach { (id, bounds) ->
            if (id == dragged || id !in visibleIds) return@forEach
            if (!bounds.contains(pointer)) return@forEach
            val distance = (bounds.center - pointer).getDistanceSquared()
            if (distance < bestDistance) {
                best = id
                bestDistance = distance
            }
        }
        return best
    }

    fun startReorderDrag(id: FootprintCardId, pointer: Offset) {
        if (!customizing) return
        draggingId = id
        dragPointer = pointer
        dragTargetId = null
        cardBounds[id]?.let { bounds ->
            dragGrabOffset = pointer - bounds.topLeft
            dragCardSize = bounds.size
        }
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun moveReorderDrag(pointer: Offset) {
        val id = draggingId ?: return
        dragPointer = pointer
        dragTargetId = targetAt(pointer, id)
    }

    fun endReorderDrag(commit: Boolean) {
        val id = draggingId
        val target = dragTargetId
        draggingId = null
        dragTargetId = null
        dragPointer = Offset.Zero
        dragGrabOffset = Offset.Zero
        dragCardSize = Size.Zero
        if (commit && id != null && target != null && target != id) onMoveCardTo(id, target)
    }

    // 离开编辑态时清掉所有拖拽残留（例如点到「完成」时还按着卡片）。
    LaunchedEffect(customizing) {
        if (!customizing) {
            draggingId = null
            dragTargetId = null
            dragPointer = Offset.Zero
            dragGrabOffset = Offset.Zero
            dragCardSize = Size.Zero
        }
    }

    // 拖到网格上下边缘时自动滚动（默认 6 张卡在多数屏幕上超过一屏，底部卡片要靠它拖到顶部）。
    LaunchedEffect(draggingId) {
        if (draggingId == null) return@LaunchedEffect
        val edge = with(density) { AUTO_SCROLL_EDGE.toPx() }
        val maxStep = with(density) { AUTO_SCROLL_STEP.toPx() }
        while (draggingId != null) {
            withFrameNanos { }
            val current = draggingId ?: break
            val pointer = dragPointer
            dragTargetId = targetAt(pointer, current)
            val bounds = gridBounds
            if (bounds.isEmpty || pointer == Offset.Zero) continue
            val speed = when {
                pointer.y < bounds.top + edge ->
                    -maxStep * ((bounds.top + edge - pointer.y) / edge).coerceIn(0f, 1f)
                pointer.y > bounds.bottom - edge ->
                    maxStep * ((pointer.y - (bounds.bottom - edge)) / edge).coerceIn(0f, 1f)
                else -> 0f
            }
            if (speed != 0f) gridState.scrollBy(speed)
        }
    }

    BackHandler(enabled = customizing) { onCustomize(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { screenOrigin = it.positionInRoot() }
            .pointerInput(customizing, visible) {
                if (!customizing) return@pointerInput
                val cornerPx = with(density) { 48.dp.toPx() }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downRoot = down.position + screenOrigin
                    val card = cardBounds.entries.firstOrNull { it.value.contains(downRoot) }?.key
                    if (card == null) return@awaitEachGesture
                    val bounds = cardBounds[card] ?: return@awaitEachGesture
                    // 右下角是改尺寸手柄、右上角是隐藏按钮：这两个区域不能当作「长按卡片」。
                    // 手柄自己的 pointerInput 会接住按下；这里先排除，避免按住不动也触发排序。
                    val inHandle = downRoot.x >= bounds.right - cornerPx &&
                        downRoot.y >= bounds.bottom - cornerPx
                    val inHide = downRoot.x >= bounds.right - cornerPx &&
                        downRoot.y <= bounds.top + cornerPx
                    if (inHandle || inHide) return@awaitEachGesture

                    val longPress = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                    if (draggingId != null) return@awaitEachGesture
                    startReorderDrag(card, longPress.position + screenOrigin)
                    try {
                        longPress.consume()
                        while (true) {
                            // 使用 Initial pass 先于 LazyGrid 的滚动收到移动并消费掉它：
                            // 长按之后的拖动只用于排序，不能再把页面滚走（自动滚动由 LaunchedEffect 负责）。
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                endReorderDrag(commit = true)
                                break
                            }
                            change.consume()
                            moveReorderDrag(change.position + screenOrigin)
                        }
                    } finally {
                        // 手势被系统取消（或组合被回收）时绝不能把拖拽状态留在半路。
                        if (draggingId != null) endReorderDrag(commit = false)
                    }
                }
            },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    // 与其他顶层页面（搜索 / 设置）同一套 PageHeader：标题 + 尾部操作，无副标题。
                    PageHeader(
                        title = stringResource(
                            if (customizing) R.string.footprint_edit_title else R.string.footprint_title,
                        ),
                        trailing = {
                            if (customizing) {
                                IconButton(onClick = { onCustomize(false) }) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = stringResource(R.string.footprint_done),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            } else {
                                IconButton(onClick = { onCustomize(true) }) {
                                    Icon(
                                        AppIcons.Tune,
                                        contentDescription = stringResource(R.string.footprint_customize),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        },
                    )
                    if (customizing) {
                        Text(
                            text = stringResource(R.string.footprint_edit_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = Spacing.page, vertical = 4.dp),
                        )
                    }
                    if (rebuilding) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                        )
                    }
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(4),
                        // 拖动排序期间把用户滚动关掉（自动滚动走 state.scrollBy，不受此开关影响）。
                        userScrollEnabled = draggingId == null,
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { gridBounds = it.boundsInRoot() },
                        contentPadding = PaddingValues(
                            start = Spacing.page,
                            end = Spacing.page,
                            top = 4.dp,
                            bottom = 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(Spacing.card),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.card),
                    ) {
                        items(
                            items = visible,
                            key = { it.id },
                            span = { config -> GridItemSpan(config.width) },
                        ) { config ->
                            val index = visible.indexOfFirst { it.id == config.id }
                            val dragging = draggingId == config.id
                            FootprintCardSlot(
                                config = config,
                                stats = stats,
                                locale = locale,
                                weekStart = weekStart,
                                reduceMotion = reduceMotion,
                                editing = customizing,
                                dragging = false,
                                highlighted = dragTargetId == config.id && draggingId != null,
                                onSetSize = { width, height -> onSetCardSize(config.id, width, height) },
                                onMoveUp = if (customizing && index > 0) {
                                    { onMoveCardTo(config.id, visible[index - 1].id) }
                                } else {
                                    null
                                },
                                onMoveDown = if (customizing && index in 0 until visible.lastIndex) {
                                    { onMoveCardTo(config.id, visible[index + 1].id) }
                                } else {
                                    null
                                },
                                onHide = if (customizing && visible.size > 1) {
                                    { onToggleCard(config.id) }
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .animateContentSize(
                                        animationSpec = tween(
                                            durationMillis = if (reduceMotion) 0 else JustDiaryMotion.DefaultMs,
                                            easing = JustDiaryEasing.Standard,
                                        ),
                                    )
                                    // 被拖起的卡片本体留在原槽位当占位（保持尺寸不跳动），
                                    // 可见的浮层在页面最上面的 Box 里跟着指针走。
                                    .alpha(if (dragging) 0f else 1f)
                                    .onGloballyPositioned { cardBounds[config.id] = it.boundsInRoot() },
                            )
                            // 卡片滚出可视区后 LazyGrid 会回收组合；对应的边界不能留着骗目标命中。
                            DisposableEffect(config.id) {
                                onDispose { cardBounds.remove(config.id) }
                            }
                        }
                        if (customizing) {
                            item(key = "footprint-edit-footer", span = { GridItemSpan(4) }) {
                                FootprintEditFooter(
                                    hidden = hidden,
                                    onShow = onToggleCard,
                                    onRequestReset = onRequestReset,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 拖拽时用一层顶层浮层画「被拖起的卡片」。LazyGrid 的 zIndex 不保证跨 item 生效，
        // 直接把卡片 translate 到邻居下面会被邻卡盖住；浮层放在整页 Box 的最后，天然在最上面。
        val draggedConfig = draggingId?.let { layout.config(it) }
        if (customizing && draggedConfig != null && dragCardSize.width > 0f) {
            val previewOffset = dragPointer - screenOrigin - dragGrabOffset
            Box(
                modifier = Modifier
                    .offset { IntOffset(previewOffset.x.roundToInt(), previewOffset.y.roundToInt()) }
                    .size(
                        with(density) { dragCardSize.width.toDp() },
                        with(density) { dragCardSize.height.toDp() },
                    )
                    .clearAndSetSemantics { },
            ) {
                FootprintCardSlot(
                    config = draggedConfig,
                    stats = stats,
                    locale = locale,
                    weekStart = weekStart,
                    reduceMotion = reduceMotion,
                    editing = false,
                    dragging = true,
                    highlighted = false,
                    onSetSize = { _, _ -> },
                    onMoveUp = null,
                    onMoveDown = null,
                    onHide = null,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    if (resetPrompt) {
        AlertDialog(
            onDismissRequest = onDismissReset,
            title = { Text(stringResource(R.string.footprint_reset_title)) },
            text = { Text(stringResource(R.string.footprint_reset_msg)) },
            confirmButton = {
                TextButton(onClick = onResetLayout) {
                    Text(stringResource(R.string.footprint_reset_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissReset) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

/** 编辑态底部：已隐藏卡片（可重新显示）与恢复默认。 */
@Composable
private fun FootprintEditFooter(
    hidden: List<FootprintCardConfig>,
    onShow: (FootprintCardId) -> Unit,
    onRequestReset: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (hidden.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(Radius.card),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.footprint_hidden_cards),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    hidden.forEach { config ->
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = footprintCardTitle(config.id),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            val showLabel = stringResource(
                                R.string.footprint_show_card,
                                footprintCardTitle(config.id),
                            )
                            TextButton(
                                onClick = { onShow(config.id) },
                                modifier = Modifier.semantics { contentDescription = showLabel },
                            ) {
                                Text(text = stringResource(R.string.footprint_show))
                            }
                        }
                    }
                }
            }
        }
        TextButton(onClick = onRequestReset) {
            Text(stringResource(R.string.footprint_reset))
        }
    }
}

@Composable
private fun FootprintCardSlot(
    config: FootprintCardConfig,
    stats: WritingStats,
    locale: Locale,
    weekStart: String,
    reduceMotion: Boolean,
    editing: Boolean,
    dragging: Boolean,
    highlighted: Boolean,
    onSetSize: (Int, Int) -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    onHide: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var appeared by remember { mutableStateOf(false) }
    val increasedContrast = LocalIncreasedContrast.current
    val justDiaryColors = LocalJustDiaryColors.current
    LaunchedEffect(Unit) { appeared = true }
    val progress by animateFloatAsState(
        targetValue = if (appeared || reduceMotion) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else JustDiaryMotion.SlowMs,
            easing = JustDiaryEasing.Standard,
        ),
        label = "footprint-card-${config.id.name}",
    )
    val summary = footprintCardSummary(config, stats, locale, weekStart)
    val title = footprintCardTitle(config.id)
    val sizeLabel = stringResource(R.string.footprint_size_value, config.width, config.height)

    val moveUpLabel = stringResource(R.string.footprint_move_up)
    val moveDownLabel = stringResource(R.string.footprint_move_down)
    val sizeActions = FootprintLayoutDefaults.allowedSizes(config.id)
        .filter { it.first != config.width || it.second != config.height }
    val sizeActionLabels = sizeActions.map {
        stringResource(R.string.footprint_size_action, it.first, it.second)
    }
    val hideLabel = stringResource(R.string.footprint_hide_card, title)
    val editActions = if (!editing) {
        emptyList()
    } else {
        buildList {
            onMoveUp?.let { action ->
                add(CustomAccessibilityAction(moveUpLabel) { action(); true })
            }
            onMoveDown?.let { action ->
                add(CustomAccessibilityAction(moveDownLabel) { action(); true })
            }
            sizeActions.forEachIndexed { index, (width, height) ->
                add(
                    CustomAccessibilityAction(sizeActionLabels[index]) {
                        onSetSize(width, height)
                        true
                    },
                )
            }
            onHide?.let { action ->
                add(CustomAccessibilityAction(hideLabel) { action(); true })
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(footprintCardHeightFor(config.height, LocalDensity.current.fontScale))
            .graphicsLayer {
                if (dragging) {
                    scaleX = 1.03f
                    scaleY = 1.03f
                }
            }
            .then(
                if (highlighted) {
                    Modifier.border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(Radius.card),
                    )
                } else {
                    Modifier
                },
            )
            .clearAndSetSemantics {
                contentDescription = summary
                if (editing) {
                    stateDescription = sizeLabel
                    customActions = editActions
                }
            },
        shape = RoundedCornerShape(Radius.card),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = if (dragging) 4.dp else 0.dp,
        shadowElevation = if (dragging) 8.dp else 0.dp,
        // 普通对比度维持无描边；高对比时与 DiaryCard 同值的强描边，让 dashboard 卡片边界可见。
        border = if (increasedContrast) {
            BorderStroke(JustDiaryElevation.borderWidthStrong, justDiaryColors.contentBorderStrong)
        } else {
            null
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        FootprintCardBody(config, stats, weekStart, locale, progress)
                    }
                }
            }
            if (editing) {
                onHide?.let { hide ->
                    IconButton(
                        onClick = hide,
                        modifier = Modifier.align(Alignment.TopEnd),
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                ResizeHandle(
                    config = config,
                    onSetSize = onSetSize,
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            }
        }
    }
}

/**
 * iOS 小组件式的右下角弯角手柄：拖它只改这一个卡片的尺寸，不改顺序。
 *
 * 尺寸档位按面积排序（小 → 大）；把「对角位移的平均」换算成档位，跨过 36dp 才换一档
 * （用 `roundToInt` 所以反过来拖也会回到较小档位）。指针的位置用 `localToRoot` 拿根坐标：
 * 更换尺寸后卡片会重排、手柄本身也会移动，局部坐标不能当拖拽的锚点。
 */
@Composable
private fun ResizeHandle(
    config: FootprintCardConfig,
    onSetSize: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val stepPx = with(density) { RESIZE_STEP.toPx() }
    val sizes = remember(config.id) {
        FootprintLayoutDefaults.allowedSizes(config.id).distinct().sortedBy { it.first * it.second }
    }
    val latestConfig by rememberUpdatedState(config)
    val latestOnSetSize by rememberUpdatedState(onSetSize)
    val haptic = LocalHapticFeedback.current
    val coordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val handleColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .size(48.dp)
            .onGloballyPositioned { coordinates[0] = it }
            .pointerInput(config.id) {
                var startIndex = 0
                var startPointer = Offset.Zero
                var appliedIndex = 0
                detectDragGestures(
                    onDragStart = { local ->
                        val current = latestConfig
                        startIndex = sizes.indexOfFirst {
                            it.first == current.width && it.second == current.height
                        }.coerceAtLeast(0)
                        appliedIndex = startIndex
                        startPointer = coordinates[0]?.localToRoot(local) ?: local
                    },
                    onDrag = { change, _ ->
                        val pointer = coordinates[0]?.localToRoot(change.position) ?: change.position
                        val progress = ((pointer.x - startPointer.x) + (pointer.y - startPointer.y)) / 2f
                        val targetIndex = (startIndex + (progress / stepPx).roundToInt())
                            .coerceIn(0, sizes.lastIndex)
                        if (targetIndex != appliedIndex) {
                            appliedIndex = targetIndex
                            latestOnSetSize(sizes[targetIndex].first, sizes[targetIndex].second)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                )
            }
            .clearAndSetSemantics { },
        contentAlignment = Alignment.BottomEnd,
    ) {
        Canvas(modifier = Modifier.padding(6.dp).size(26.dp)) {
            drawArc(
                color = handleColor,
                startAngle = 0f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(size.width * 0.25f, size.height * 0.25f),
                size = Size(size.width * 0.75f, size.height * 0.75f),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )
        }
    }
}
