package com.cov.justdiary.ui.diary

import android.animation.ValueAnimator
import android.view.KeyEvent
import android.view.animation.DecelerateInterpolator
import android.text.Spanned
import androidx.appcompat.widget.AppCompatEditText
import com.cov.justdiary.ui.components.ImagePreviewOrigin

/**
 * 带选区回调的 `EditText`。
 *
 * `TextView` 把"光标/选区变了"这件事只发给 protected 的 `onSelectionChanged`，
 * 没有公开监听器；而工具栏的高亮与"接下来输入的样式"都要跟着光标走，因此必须转发出来。
 *
 * **文本从顶部开始**（[gravity]）：`EditText` 从宿主主题继承来的 gravity 会把首行
 * 垂直居中，而输入区的最小高度是 160dp —— 真机实测：提示语画在输入区顶部、光标却停在
 * 正中间（两者相差 65dp），看起来就像"提示语单独占了一块地方"。
 */
internal class DiaryEditText(context: android.content.Context) : AppCompatEditText(context) {

    init {
        gravity = android.view.Gravity.TOP or android.view.Gravity.START
        // 输入区自己滚动，不需要边缘拉伸/发光：越界回弹由 keepCaretVisible 统一处理。
        overScrollMode = android.view.View.OVER_SCROLL_NEVER
    }

    var onSelectionChangedListener: (() -> Unit)? = null

    /** 点地点卡：参数是卡片所在的逻辑行号（主操作 = 切换显示精度）。 */
    var onLocationTapListener: ((Int) -> Unit)? = null

    /** 点图片卡里的某张图：行号 + 卡片内的图片下标。 */
    var onImageTapListener: ((Int, Int, ImagePreviewOrigin?) -> Unit)? = null

    /** 长按任意卡片：行号（宿主打开卡片操作菜单）。 */
    var onCardLongPressListener: ((Int) -> Unit)? = null

    /** 退格落在卡片下一行行首：删掉上面那张卡片。 */
    var deleteCardBeforeCaret: (() -> Boolean)? = null

    /** 删除键落在卡片上一行行尾：删掉下面那张卡片。 */
    var deleteCardAfterCaret: (() -> Boolean)? = null

    /** 卡片的虚拟无障碍节点（读屏可逐张聚焦、朗读、执行动作）。 */
    var cardA11y: EditorCardAccessibilityHelper? = null

    private val touchSlop: Int =
        android.view.ViewConfiguration.get(context).scaledTouchSlop

    private val longPressTimeout: Long =
        android.view.ViewConfiguration.getLongPressTimeout().toLong()

    private var cardTouch: CardTouch? = null

    /**
     * 一次卡片触摸。
     *
     * 卡片不再交给 `TextView` 的命中测试：一旦按下就由这里接管，直到抬起。
     * 这样点/长按/横滑都是**按卡片**分派，也不会把光标放进卡片行。
     */
    private class CardTouch(
        val line: Int,
        val span: EditorCardSpan,
        val downX: Float,
        val downY: Float,
        var lastX: Float,
        var lastY: Float,
    ) {
        var horizontal: Boolean = false
        var moved: Boolean = false
        var longPressed: Boolean = false
    }

    private val longPressRunnable = Runnable {
        val touch = cardTouch ?: return@Runnable
        if (touch.span.pendingLocationId != null) return@Runnable
        if (touch.moved || touch.longPressed) return@Runnable
        touch.longPressed = true
        performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        onCardLongPressListener?.invoke(touch.line)
    }

    /** 找出 `(x, y)` 命中的卡片行；不是卡片返回 null。 */
    internal fun cardAt(x: Float, y: Float): Pair<Int, EditorCardSpan>? {
        val content = text ?: return null
        val l = layout ?: return null
        if (l.lineCount == 0 || content.isEmpty()) return null
        val layoutY = (y - extendedPaddingTop + scrollY).toInt()
        if (layoutY < 0 || layoutY > l.height) return null
        val line = l.getLineForVertical(layoutY)
        val start = l.getLineStart(line).coerceIn(0, content.length)
        val end = l.getLineEnd(line).coerceIn(start, content.length)
        val span = content.getSpans(start, end, EditorCardSpan::class.java).firstOrNull()
            ?: return null
        if (content.getSpanStart(span) !in start until end.coerceAtLeast(start + 1)) return null
        if (layoutY < l.getLineTop(line) || layoutY > l.getLineBottom(line)) return null
        return line to span
    }

    private fun cardLeft(span: EditorCardSpan): Float {
        val l = layout ?: return 0f
        val content = text ?: return 0f
        val start = content.getSpanStart(span).coerceAtLeast(0)
        return l.getPrimaryHorizontal(start)
    }

    /** 把编辑器里被点的图片卡转成窗口坐标的缩略图矩形，供全屏预览从原位展开。 */
    private fun imageOrigin(line: Int, span: EditorCardSpan, index: Int): ImagePreviewOrigin? {
        val l = layout ?: return null
        if (line !in 0 until l.lineCount) return null
        val lineLeft = paddingLeft - scrollX + l.getLineLeft(line)
        val lineTop = (extendedPaddingTop - scrollY + l.getLineTop(line)).toFloat()
        val rect = if (span is ImageGallerySpan) {
            span.imageRectInView(index, lineLeft, lineTop)
        } else {
            val right = paddingLeft - scrollX + l.getLineRight(line)
            val bottom = (extendedPaddingTop - scrollY + l.getLineBottom(line)).toFloat()
            android.graphics.RectF(
                lineLeft,
                lineTop,
                right.coerceAtLeast(lineLeft + 1f),
                bottom.coerceAtLeast(lineTop + 1f),
            )
        }
        val location = IntArray(2)
        getLocationInWindow(location)
        return ImagePreviewOrigin(
            index = index,
            bounds = androidx.compose.ui.geometry.Rect(
                location[0] + rect.left,
                location[1] + rect.top,
                location[0] + rect.right,
                location[1] + rect.bottom,
            ),
            pageStridePx = if (span is ImageGallerySpan) span.pageStridePx else 0f,
        )
    }

    /** 无障碍"双击卡片"：按卡片类型走主操作（地点切精度 / 图片看大图）。 */
    internal fun tapCard(line: Int) {
        val content = text ?: return
        val l = layout ?: return
        if (line !in 0 until l.lineCount) return
        val start = l.getLineStart(line).coerceIn(0, content.length)
        val end = l.getLineEnd(line).coerceIn(start, content.length)
        val span = content.getSpans(start, end, EditorCardSpan::class.java)
            .firstOrNull { content.getSpanStart(it) in start until end.coerceAtLeast(start + 1) }
            ?: return
        if (span.pendingLocationId != null) return
        when (span.card.kind) {
            com.cov.justdiary.model.CardKind.Location -> onLocationTapListener?.invoke(line)
            com.cov.justdiary.model.CardKind.Images -> onImageTapListener?.invoke(
                line,
                0,
                imageOrigin(line, span, 0),
            )
        }
    }

    override fun onTouchEvent(event: android.view.MotionEvent): Boolean {
        if (event.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
            scrollSettleAnimator?.cancel()
            scrollSettleAnimator = null
        }
        val handled = handleTouchEvent(event)
        if (event.actionMasked == android.view.MotionEvent.ACTION_UP ||
            event.actionMasked == android.view.MotionEvent.ACTION_CANCEL
        ) {
            settleScrollToBounds(animate = true)
        }
        return handled
    }

    private var scrollSettleAnimator: ValueAnimator? = null

    /** 卡片上的纵向拖动也要受合法滚动范围约束（越界时带阻尼，松手回弹）。 */
    private fun scrollByDrag(dy: Int) {
        val max = maxScrollY()
        val raw = scrollY + dy
        val overScrollPx = (48f * resources.displayMetrics.density).toInt()
        val target = when {
            raw < 0 -> if (scrollY < 0) raw else (raw * 0.35f).toInt()
            raw > max -> if (scrollY > max) raw else max + ((raw - max) * 0.35f).toInt()
            else -> raw
        }
        scrollTo(scrollX, target.coerceIn(-overScrollPx, max + overScrollPx))
    }

    /** 顶部 / 底部越界后回到合法边界；有动画时用短促的回弹，不拖泥带水。 */
    private fun settleScrollToBounds(animate: Boolean) {
        val target = scrollY.coerceIn(0, maxScrollY())
        if (target == scrollY) return
        scrollSettleAnimator?.cancel()
        scrollSettleAnimator = null
        if (!animate || !ValueAnimator.areAnimatorsEnabled()) {
            scrollTo(scrollX, target)
            return
        }
        val from = scrollY
        val animator = ValueAnimator.ofInt(from, target).apply {
            duration = 180L
            interpolator = DecelerateInterpolator()
            addUpdateListener { value ->
                val y = value.animatedValue as Int
                if (scrollY != y) scrollTo(scrollX, y)
            }
        }
        scrollSettleAnimator = animator
        animator.start()
    }

    private fun handleTouchEvent(event: android.view.MotionEvent): Boolean {
        when (event.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                val hit = cardAt(event.x, event.y)
                if (hit != null) {
                    val touch = CardTouch(
                        line = hit.first,
                        span = hit.second,
                        downX = event.x,
                        downY = event.y,
                        lastX = event.x,
                        lastY = event.y,
                    )
                    cardTouch = touch
                    removeCallbacks(longPressRunnable)
                    postDelayed(longPressRunnable, longPressTimeout)
                    return true
                }
                cardTouch = null
            }

            android.view.MotionEvent.ACTION_MOVE -> {
                val touch = cardTouch ?: return super.onTouchEvent(event)
                // 长按菜单已经打开：后续手指移动只用于"松手"，不再滚动 / 命中。
                if (touch.longPressed) return true
                val totalDx = event.x - touch.downX
                val totalDy = event.y - touch.downY
                if (!touch.horizontal &&
                    kotlin.math.abs(totalDx) > touchSlop &&
                    kotlin.math.abs(totalDx) > kotlin.math.abs(totalDy) &&
                    touch.span.horizontallyScrollable
                ) {
                    touch.horizontal = true
                    removeCallbacks(longPressRunnable)
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
                if (touch.horizontal) {
                    touch.moved = true
                    touch.span.scrollBy(-(event.x - touch.lastX))
                    touch.lastX = event.x
                    touch.lastY = event.y
                    invalidate()
                    return true
                }
                if (kotlin.math.abs(totalDy) > touchSlop) {
                    touch.moved = true
                    removeCallbacks(longPressRunnable)
                    // 卡片上也能纵向滚动正文；走统一的阻尼 + 回弹边界，不能再裸 scrollBy
                    // 把内容滚出有效区域留下空白。
                    scrollByDrag((touch.lastY - event.y).toInt())
                    touch.lastX = event.x
                    touch.lastY = event.y
                    return true
                }
                touch.lastX = event.x
                touch.lastY = event.y
                return true
            }

            android.view.MotionEvent.ACTION_UP -> {
                val touch = cardTouch ?: return super.onTouchEvent(event)
                cardTouch = null
                removeCallbacks(longPressRunnable)
                parent?.requestDisallowInterceptTouchEvent(false)
                if (touch.horizontal) {
                    touch.span.settleScroll()
                    invalidate()
                    return true
                }
                if (touch.longPressed) return true
                if (!touch.moved) {
                    performClick()
                    if (touch.span.pendingLocationId != null) return true
                    val localX = event.x - cardLeft(touch.span)
                    val index = touch.span.imageIndexAt(localX)
                    if (index != null) {
                        onImageTapListener?.invoke(
                            touch.line,
                            index,
                            imageOrigin(touch.line, touch.span, index),
                        )
                    } else {
                        // 地点卡 / 单图卡：没有"第几张图"的概念，按类型分派。
                        when (touch.span.card.kind) {
                            com.cov.justdiary.model.CardKind.Location ->
                                onLocationTapListener?.invoke(touch.line)

                            com.cov.justdiary.model.CardKind.Images ->
                                onImageTapListener?.invoke(
                                    touch.line,
                                    0,
                                    imageOrigin(touch.line, touch.span, 0),
                                )
                        }
                    }
                }
                return true
            }

            android.view.MotionEvent.ACTION_CANCEL -> {
                val touch = cardTouch
                cardTouch = null
                removeCallbacks(longPressRunnable)
                parent?.requestDisallowInterceptTouchEvent(false)
                if (touch?.horizontal == true) {
                    touch.span.settleScroll()
                    invalidate()
                }
                if (touch != null) return true
            }
        }
        return super.onTouchEvent(event)
    }

    /**
     * 这一次回车要不要**吃掉**（规则 4：本行是空行时不换行）。判断要读行模型，
     * 所以由 [EditorTextState] 回答。
     *
     * 软键盘的回车在多数输入法里是 `sendKeyEvent(KEYCODE_ENTER)`，最终落到
     * `dispatchKeyEvent`；少数输入法直接 `commitText("\n")`，那一路由
     * [EditorTextState.onUserText] 把换行退回去。
     */
    var shouldBlockNewline: (() -> Boolean)? = null

    /**
     * **引用底**（所有引用段）由视图自己画 —— 与末尾那个空行走同一条路径。
     *
     * ## 为什么不用 `LineBackgroundSpan`
     *
     * 平台画文本与光标的顺序是（`android-37.0/android/widget/Editor.java:2143-2154`）：
     *
     * ```
     * drawCursor   →   drawLayout（行背景 span → 字形）
     * ```
     *
     * 光标**在文字之前**画。一块不透明的圆角引用底只要挂在 `LineBackgroundSpan` 上，
     * 就会把光标整个盖住（不透明、铺满整行）—— 真机实测：引用段里打上第一个字之后，
     * 光标在 8 张连拍里一张都找不到；正文 / 大标题行里同样的操作 3/8 张能找到。
     *
     * 在 `super.onDraw` **之前**画就没有这个问题（光标由 `super.onDraw` 里的 `Editor` 画）。
     * 顺带还修掉了另一个真机缺陷：以前那个 `QuoteBackgroundSpan`（已删）复用同一个 `Paint`，
     * 而 [QuoteStyle.drawBox] 画竖条时会把 `Paint.color` 改成竖条色 ——
     * 第二帧起整块底就变成竖条那种深灰（截图里引用底明显比末尾空行那块底暗一档）。
     */
    var quoteStyle: QuoteStyle? = null

    /**
     * 文档**只有一行**、且那一行是空的引用行时，它的底没有任何字符可挂（见
     * [SpannableBridge.tailQuoteStyle]）—— 由视图按最后一行兜底画出来。
     */
    var tailQuote: Boolean = false

    private val boxPaint = android.graphics.Paint().apply {
        isAntiAlias = true
        style = android.graphics.Paint.Style.FILL
    }
    private val boxPath = android.graphics.Path()
    private val boxRadii = FloatArray(8)

    override fun onDraw(canvas: android.graphics.Canvas) {
        val style = quoteStyle
        val l = layout
        val content: Spanned? = text
        if (style != null && l != null && content != null && l.lineCount > 0) {
            canvas.save()
            // 与 TextView 自己画文本时同一套平移（含滚动），否则文档一长、滚动之后底就错位。
            // gravity 固定 TOP（见 init），所以没有垂直居中的 voffset。
            canvas.translate(
                (compoundPaddingLeft - scrollX).toFloat(),
                (extendedPaddingTop - scrollY).toFloat(),
            )
            for ((start, end) in SpannableBridge.quoteRanges(content)) {
                drawQuoteParagraph(canvas, l, style, start, end)
            }
            if (tailQuote) {
                val line = l.lineCount - 1
                drawQuoteBox(
                    canvas = canvas, layout = l, style = style, line = line,
                    firstLine = line, lastLine = line, bakedSpacingPx = 0,
                )
            }
            canvas.restore()
        }
        // 引用底画在**这一句之前**：`super.onDraw` 里的 `Editor` 先画光标、再画文字
        // （`Editor.java:2143-2154`），块底因此永远压在光标下面
        super.onDraw(canvas)
    }

    /** 画一个引用段：它可能折成多行，首行上扩、末行下扩、中间行直接接上（[QuoteStyle.drawBox]）。 */
    private fun drawQuoteParagraph(
        canvas: android.graphics.Canvas,
        layout: android.text.Layout,
        style: QuoteStyle,
        start: Int,
        end: Int,
    ) {
        val firstLine = layout.getLineForOffset(start)
        val lastLine = layout.getLineForOffset((end - 1).coerceAtLeast(start))
        // 段后距烘在段末行的 descent 里（`BlockMetricsSpan`）：底要减掉，否则会多出一截。
        // **文末最后一段**没有那段距离（`applyHeight` 只加在段与段之间），减了反而会把底削短。
        val baked = if (end >= layout.text.length) 0 else style.paragraphSpacingPx
        for (line in firstLine..lastLine) {
            drawQuoteBox(
                canvas = canvas, layout = layout, style = style, line = line,
                firstLine = firstLine, lastLine = lastLine, bakedSpacingPx = baked,
            )
        }
    }

    private fun drawQuoteBox(
        canvas: android.graphics.Canvas,
        layout: android.text.Layout,
        style: QuoteStyle,
        line: Int,
        firstLine: Int,
        lastLine: Int,
        bakedSpacingPx: Int,
    ) {
        // 每次画之前都重新上色：`drawBox` 画完竖条会把 Paint 留在竖条色上（真机缺陷根源之一）
        boxPaint.color = style.backgroundColor
        style.drawBox(
            canvas = canvas,
            paint = boxPaint,
            path = boxPath,
            radii = boxRadii,
            // 底铺满**视图**宽度：画布已按 compoundPaddingLeft 平移，左边界在这里就是 -paddingLeft
            left = -paddingLeft.toFloat(),
            top = layout.getLineTop(line).toFloat(),
            right = layout.width.toFloat(),
            bottom = layout.getLineBottom(line, /* includeLineSpacing = */ false).toFloat(),
            first = line == firstLine,
            last = line == lastLine,
            bakedSpacingPx = bakedSpacingPx,
        )
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN &&
            (event.keyCode == KeyEvent.KEYCODE_ENTER || event.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) &&
            shouldBlockNewline?.invoke() == true
        ) {
            return true
        }
        // 卡片是独立的一行：在它下面行首按退格 / 在它上面行尾按删除，
        // 直接删卡片，而不是让平台把占位字符并进文字（那会造出"卡+字"混合行）。
        if (event.action == KeyEvent.ACTION_DOWN && selectionStart == selectionEnd) {
            if (event.keyCode == KeyEvent.KEYCODE_DEL && deleteCardBeforeCaret?.invoke() == true) {
                return true
            }
            if (event.keyCode == KeyEvent.KEYCODE_FORWARD_DEL &&
                deleteCardAfterCaret?.invoke() == true
            ) {
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private var adjustingCardCaret = false

    /**
     * 文本/视口变化后把滚动位置拉回合法范围，并保证光标在可见区。
     *
     * 输入区现在高度固定（`fillMaxHeight`），内容在内部滚动；长文末尾回车时
     * 平台可能留下"滚过头/滚不到底"的偏移，这里统一 post 一次回收。
     */
    internal fun keepCaretVisible() {
        post {
            clampScrollNow()
            // 光标已经可见时不要再调 bringPointIntoView：平台会为了"留一点边距"
            // 轻微滚动一下，连续打字/滚动后看起来就是莫名其妙的回弹。
            if (!isCaretVisible() && selectionEnd in 0..(text?.length ?: 0)) {
                bringPointIntoView(selectionEnd)
            }
            clampScrollNow()
        }
    }

    /** 光标所在行是否完整落在视口内（含上下 padding）。 */
    private fun isCaretVisible(): Boolean {
        val l = layout ?: return false
        val length = text?.length ?: return false
        if (selectionEnd !in 0..length) return false
        val line = l.getLineForOffset(selectionEnd)
        val top = l.getLineTop(line) - scrollY + extendedPaddingTop
        val bottom = l.getLineBottom(line) - scrollY + extendedPaddingTop
        val viewportTop = extendedPaddingTop
        val viewportBottom = height - extendedPaddingBottom
        return top >= viewportTop && bottom <= viewportBottom
    }

    /** 只回收越界滚动，不动光标；视口尺寸变化时用，避免把用户刚滚到的位置拉回光标。 */
    internal fun clampScroll() {
        post {
            if (isAttachedToWindow) {
                settleScrollToBounds(animate = true)
            } else {
                clampScrollNow()
            }
        }
    }

    private fun clampScrollNow() {
        val target = scrollY.coerceIn(0, maxScrollY())
        if (target != scrollY) scrollTo(scrollX, target)
    }

    /** EditText 内部滚动的合法最大值（受保护 API 的公开包装）。 */
    internal fun maxScrollY(): Int =
        (computeVerticalScrollRange() - computeVerticalScrollExtent()).coerceAtLeast(0)

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        // 键盘/转屏/分屏改变视口高度后只回收越界滚动；不要顺手 bringPointIntoView，
        // 否则用户刚滚到别处看内容时会被"弹"回光标。
        if (changed) clampScroll()
    }

    /**
     * 卡片行内部没有可编辑位置：光标落在占位字符上时，把它送到**卡片后面**
     * （没有下一行就送到卡片前面）。这样方向键跨过卡片不会停在卡上、接着打的字
     * 也不会被并进卡片行。
     */
    private fun caretOutsideCard(offset: Int): Int? {
        val content = text ?: return null
        val l = layout ?: return null
        if (l.lineCount == 0) return null
        val line = l.getLineForOffset(offset.coerceIn(0, content.length))
        val start = l.getLineStart(line)
        val end = l.getLineEnd(line)
        if (offset < start || offset > end) return null
        if (end <= start) return null
        val hasCard = content.getSpans(start, end, EditorCardSpan::class.java).isNotEmpty()
        if (!hasCard) return null
        return when {
            line + 1 < l.lineCount -> l.getLineStart(line + 1)
            line > 0 -> (start - 1).coerceAtLeast(0)
            else -> null
        }
    }

    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        super.onSelectionChanged(selStart, selEnd)
        if (!adjustingCardCaret && selStart == selEnd) {
            val target = caretOutsideCard(selStart)
            if (target != null && target != selStart) {
                adjustingCardCaret = true
                setSelection(target)
                adjustingCardCaret = false
                onSelectionChangedListener?.invoke()
                return
            }
        }
        onSelectionChangedListener?.invoke()
    }
}
