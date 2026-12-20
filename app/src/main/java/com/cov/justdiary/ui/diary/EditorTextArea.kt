package com.cov.justdiary.ui.diary

import android.animation.ValueAnimator
import android.graphics.Rect
import android.os.Bundle
import android.text.Editable
import android.view.KeyEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.accessibility.AccessibilityEvent
import android.text.Spannable
import android.text.Spanned
import android.text.TextWatcher
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.appcompat.widget.AppCompatEditText
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.customview.widget.ExploreByTouchHelper
import com.cov.justdiary.model.ContentPartStyle
import com.cov.justdiary.model.DiaryCard
import com.cov.justdiary.ui.theme.EditorTypography

/**
 * 编辑器的文本宿主：
 *
 * ```
 * List<EditorLine>  ←→  Spannable  ←→  EditText
 * ```
 *
 * ## 为什么用 `EditText` 而不是纯 Compose 的 `BasicTextField`
 *
 * 方案 §5.2 的结论：Compose 的 `TextFieldState` **不支持 `AnnotatedString` 与局部样式**
 * （Google issue 389978748），而 `OutputTransformation` 只能改文本不能加样式。
 * `EditText` + `Spannable` 与 iOS 的 `UITextView` + `NSAttributedString` 结构对称，
 * 并且 IME（中文候选、手写）、选区、`StaticLayout` 换行、平台撤销都由系统保证。
 *
 * ## 文本的单一来源
 *
 * 用户输入 → `TextWatcher` → [EditorTextState.onUserText] → 模型；
 * 工具栏操作 → 模型 → [EditorTextState.apply] 递增 `revision` → 这里重建文本并恢复光标。
 * 用 [EditorTextState.suppressWatcher] 隔断回环，避免"重建文本又触发 watcher"。
 */
@Composable
fun EditorTextArea(
    state: EditorTextState,
    placeholder: String,
    modifier: Modifier = Modifier,
    minHeight: Dp = EditorTypography.minimumInputHeight,
    bodyTextStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    /** 图片行的位图加载器；null 时用透明占位（`src` 仍会穿过往返，不会丢图）。 */
    imageProvider: ((String) -> android.graphics.Bitmap?)? = null,
    /** 图片异步加载完成后的版本号；变化时回写一次文本，让 ImageSpan 从占位换成真图。 */
    imageRevision: Int = 0,
    /** 段落样式 → 字号/行高/段距（px）；编辑器与阅读态共用同一把尺子。 */
    metricsFor: ((String) -> BlockMetrics?)? = null,
    /** 引用段的外观（底色/圆角/内边距/竖条）；由界面层从主题解析，与阅读态同参数。 */
    quoteStyle: QuoteStyle? = null,
    /** 列表 / 待办标记的外观（缩进/图形/配色）；同上。 */
    markerStyle: MarkerStyle? = null,
    /** 图片行：圆角、上下留白与占位色；与阅读态的图片外观同参数。 */
    imageStyle: ImageStyle? = null,
    /** 地点卡：圆角、颜色与字号；与阅读态的地点卡同参数。 */
    locationStyle: LocationCardStyle? = null,
    /** 多图卡：固定高度与横向滑动参数；与阅读态的图片带同参数。 */
    galleryStyle: GalleryStyle? = null,
    /** 精度档 → 本地化文案。 */
    precisionLabelFor: (String) -> String = { it },
    /** 定位中的临时地点卡占位文案。 */
    locationPendingLabel: String = "",
    /** 点地点卡：传入卡片所在行号（宿主用来切换显示精度）。 */
    onLocationTap: (Int) -> Unit = {},
    /** 点图片卡里的某张图：传入行号、图片下标与缩略图窗口矩形（用于展开转场）。 */
    onImageTap: (Int, Int, ImagePreviewOrigin?) -> Unit = { _, _, _ -> },
    /** 长按任意卡片：传入行号（由宿主打开卡片操作菜单）。 */
    onCardLongPress: (Int) -> Unit = {},
    /** 把内部的 `EditText` 交给宿主（点空白收键盘要用它）。 */
    onViewReady: (AppCompatEditText) -> Unit = {},
    /**
     * 进入编辑时自动聚焦（规范 §3.1：0.25s 后 `becomeFirstResponder`）。
     *
     * 只在**视图创建时**做一次：工具栏改样式不会重建视图，所以用户手动收起的键盘
     * 不会被"叫回来"（iOS 为此专门维护了 `autoFocusEditor` 标志位）。
     */
    autoFocus: Boolean = true,
) {
    val density = LocalDensity.current
    val placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant
    // 空输入时的字号：提示语与开始输入后的正文逐像素一致（提示语是 `EditText` 自己的 hint，
    // 所以它天生就落在光标所在的位置上，不再是一块"单独占位"的文本）。
    val bodyFontSize = bodyTextStyle.fontSize.takeIf { it.isSp }?.value
    // 正文的排版（px）：提示语用它，末尾空行的兜底也用它。
    val bodyMetrics = metricsFor?.invoke(ContentPartStyle.body)

    // ---- 末尾空行：光标高度与水平位置的唯一来源 ----------------------------------
    //
    // 平台的 `Editor.updateCursorPosition`（`android-37.0/android/widget/Editor.java:2449-2464`）取的是
    // `layout.getLineTop(line)` / `getLineBottom(line)` 与 `layout.getPrimaryHorizontal(offset)`；
    // 而**段落 span 只能挂在字符上** —— 文档末尾那一行如果是空的，它一个字符都没有
    // （它的终止换行属于上一段的边界），于是它的行高与对齐只能由**视图级**的
    // `textSize` 与 `gravity` 决定（`TextView.getLayoutAlignment` 就是把 gravity 翻成
    // `Layout.Alignment`，见 `TextView.java:10916-10929`）。
    //
    // 这正是用户规则 6（切大/小标题光标跟着变）与规则 4（空行光标居中/左对齐）的落点。
    // 代价说明：**每一段都显式挂了 `AlignmentSpan`**（见 `SpannableBridge.toSpannable`），
    // 所以这里的 gravity 只会影响末尾那一行。
    val tailMetrics = SpannableBridge.tailDefaults(state.lines, metricsFor)
    val tailCentered = SpannableBridge.tailCentered(state.lines)
    // 文档只有一行、且是"空的引用行"时，它没有字符可挂段落 span —— 由 EditText 自己画
    val tailQuote = SpannableBridge.tailQuoteStyle(state.lines, quoteStyle)

    // 提示语**永远是正文字号**（iOS 的 placeholder 用正文曲线画：`RichTextView.swift:69-77`），
    // 所以给它挂一个正文的排版 span —— 否则把空行改成大标题时 base 字号变大、提示语跟着变巨。
    val hintText: CharSequence = remember(placeholder, bodyMetrics, tailQuote) {
        android.text.SpannableString(placeholder).apply {
            if (bodyMetrics != null) {
                setSpan(
                    BlockMetricsSpan(
                        textSizePx = bodyMetrics.textSizePx,
                        lineHeightPx = bodyMetrics.lineHeightPx,
                        paragraphSpacingPx = 0,
                    ),
                    0,
                    length,
                    Spanned.SPAN_INCLUSIVE_INCLUSIVE,
                )
            }
            // 空文档上先点了「引用」：提示语要跟着引用段的左边距走，
            // 否则它会贴在那块底的边上（正文有 `LeadingMarginSpan`，提示语是另一套 layout）
            if (tailQuote != null) {
                setSpan(
                    android.text.style.LeadingMarginSpan.Standard(tailQuote.textInsetPx),
                    0,
                    length,
                    Spanned.SPAN_INCLUSIVE_INCLUSIVE,
                )
            }
        }
    }

    BoxWithConstraints(modifier = modifier) {
        // 图片按可用宽度等比缩放（不再画成写死的正方形，否则非正方形图片会被拉伸）
        val imageWidthPx = with(density) { maxWidth.toPx().toInt() }
        // 地点卡的宽度 = 编辑器内容区宽度（卡片在 DiaryCard 的内边距里）。
        val effectiveLocationStyle = locationStyle?.copy(widthPx = imageWidthPx)
        // 多图卡：宽度由这里补上；单页框是**正方形**（内容区高度 = 单页宽度），
        // 与阅读态/首页的 `DiaryImageCard` 同一个 280dp 上限。
        val effectiveGalleryStyle = galleryStyle?.let { style ->
            val itemWidth = (imageWidthPx * style.itemWidthRatio).toInt()
                .coerceAtMost(style.maxItemWidthPx)
                .coerceAtLeast(1)
            style.copy(
                widthPx = imageWidthPx,
                heightPx = itemWidth + style.verticalPaddingPx * 2,
            )
        }

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                // 输入区必须吃满剩余高度：早先这里是 wrap-content，行数一多
                // AndroidView 就跟着长高，外层跟着重排，表现为"输入区扩展卡顿"
                // 与"滚动位置不回弹"。高度固定后 EditText 自己滚动。
                .then(
                    if (constraints.hasBoundedHeight) {
                        Modifier.fillMaxHeight()
                    } else {
                        Modifier.defaultMinSize(minHeight = minHeight)
                    },
                ),
            factory = { context ->
                DiaryEditText(context).apply {
                    isSingleLine = false
                    background = null
                    // 上下各留出引用底的纵向内边距：引用段的圆角底要画到行框外 6dp
                    // （`DiaryEditText.onDraw`），视图不留这点地方的话，**第一行**的引用底
                    // 会被视图上沿裁掉一条平边。左右仍是 0 —— 正文与光标贴边（真机实测 x=77）。
                    val quotePadV = with(density) { BlockGeometry.TextInset.toPx() }.toInt()
                    setPadding(0, quotePadV, 0, quotePadV)
                    // 编辑器自己滚（外层不再套 verticalScroll）：Android 会在视口变化
                    // （键盘弹起 / 换行）时把光标滚进可见区，这正是"光标不被挡"的平台做法。
                    setVerticalScrollBarEnabled(false)
                    inputType = android.text.InputType.TYPE_CLASS_TEXT or
                        android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                        android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                    // 平台撤销（API 23+）与 IME 的自动大小写都保留默认行为
                    setText(
                        SpannableBridge.toSpannable(
                            state.lines,
                            imageProvider,
                            imageWidthPx,
                            metricsFor,
                            quoteStyle,
                            markerStyle,
                            imageStyle,
                            effectiveLocationStyle,
                            effectiveGalleryStyle,
                            precisionLabelFor,
                            locationPendingLabel,
                        ),
                    )
                    onLocationTapListener = onLocationTap
                    onImageTapListener = onImageTap
                    onCardLongPressListener = onCardLongPress
                    cardA11y = EditorCardAccessibilityHelper(
                        view = this,
                        onActivate = { line -> tapCard(line) },
                        onLongPress = { line -> onCardLongPressListener?.invoke(line) },
                    ).also { ViewCompat.setAccessibilityDelegate(this, it) }
                    setSelection(text?.length ?: 0)
                    // 光标移动（不改文字）也要更新工具栏：`onSelectionChanged` 是
                    // `TextView` 的 protected 回调，只能靠子类转发。少了它，
                    // 工具栏的高亮与"接下来输入的样式"会停留在上一个位置（真机缺陷）。
                    onSelectionChangedListener = {
                        if (!state.suppressWatcher) {
                            val spanned = text
                            if (spanned != null) {
                                state.onSelectionChanged(currentSelection(spanned, selectionStart, selectionEnd))
                            }
                        }
                    }
                    // 规则 4：本行是空行时，这次回车不算数（判断要读模型，由 state 回答）。
                    // 按键这一路在这里就被吃掉；输入法直接 commitText("\n") 的那一路走
                    // `EditorTextState.onUserText` 的退回分支。
                    shouldBlockNewline = { state.blocksNewlineHere() }
                    deleteCardBeforeCaret = { state.deleteCardBeforeCaret() }
                    deleteCardAfterCaret = { state.deleteCardAfterCaret() }
                    onViewReady(this)
                    if (autoFocus) {
                        postDelayed(
                            {
                                requestFocus()
                                val imm = context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE)
                                    as? android.view.inputmethod.InputMethodManager
                                // `SHOW_IMPLICIT`（= 0）自 API 34 起被标记废弃，语义就是"不加额外标志"
                                imm?.showSoftInput(this, 0)
                            },
                            250,
                        )
                    }
                    addTextChangedListener(
                        object : TextWatcher {
                            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                                // 插入区间：`count` 个字符从 `start` 开始（删除时 count = 0）
                                state.onTextReplaced(
                                    if (count > 0) start until (start + count) else IntRange.EMPTY,
                                )
                            }

                            override fun afterTextChanged(s: Editable?) {
                                if (state.suppressWatcher) return
                                val spanned = s ?: return
                                state.onUserText(spanned)
                                state.onSelectionChanged(currentSelection(spanned, selectionStart, selectionEnd))
                                state.updateComposition(spanned)
                                state.consumeInsertedRange()
                                cardA11y?.invalidateRoot()
                                keepCaretVisible()
                            }
                        },
                    )
                }
            },
            update = { view ->
                // 提示语与字号跟随主题 / 系统字号（每次组合都同步，代价可以忽略）
                if (view.hint?.toString() != hintText.toString()) view.hint = hintText
                if (view.hintTextColors.defaultColor != placeholderColor.toArgb()) {
                    view.setHintTextColor(placeholderColor.toArgb())
                }
                // 末尾空行：base 字号 = 那一行的段落字号（规则 6），gravity = 那一行的对齐（规则 4）。
                // 两者都只在**真的变了**的时候才设：`setTextSize` / `setGravity` 都会让
                // TextView 丢掉 layout 重建一次（光标会闪），不能每次组合都无脑写。
                if (tailMetrics != null) {
                    val targetPx = tailMetrics.textSizePx.toFloat()
                    if (view.textSize != targetPx) {
                        view.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, targetPx)
                    }
                } else if (bodyFontSize != null) {
                    view.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, bodyFontSize)
                }
                val targetGravity = if (tailCentered) {
                    android.view.Gravity.TOP or android.view.Gravity.CENTER_HORIZONTAL
                } else {
                    android.view.Gravity.TOP or android.view.Gravity.START
                }
                if (view.gravity != targetGravity) view.gravity = targetGravity
                view.quoteStyle = quoteStyle
                view.tailQuote = tailQuote != null
                // 回写条件 = "模型被工具栏改过"（版本号变了）**或**整个状态对象换了
                // （放弃修改 / 换了一个片段：`AndroidView` 的节点会被复用、`factory` 不会再跑，
                //  只比版本号会在两边都是 0 时判成"不用回写"，内容就回不去了 —— 真机缺陷）。
                val stamp = view.tag as? EditorViewStamp
                val needsRewrite = stamp == null ||
                    stamp.state !== state ||
                    stamp.revision != state.revision ||
                    stamp.imageRevision != imageRevision
                if (needsRewrite) {
                    val sameState = stamp?.state === state
                    view.tag = EditorViewStamp(state, state.revision, imageRevision)
                    // 换片段/放弃修改：旧 scrollY 属于上一个内容，必须归零；
                    // 同一状态内回写（工具栏/回车）：保留滚动位置，避免跳回顶部。
                    val previousScroll = if (sameState) view.scrollY else 0
                    val caret = EditorSelectionMap.flatOffset(
                        state.lines,
                        state.selection.lineIndex,
                        state.selection.start,
                    )
                    state.suppressWatcher = true
                    view.setText(
                        SpannableBridge.toSpannable(
                            state.lines,
                            imageProvider,
                            imageWidthPx,
                            metricsFor,
                            quoteStyle,
                            markerStyle,
                            imageStyle,
                            effectiveLocationStyle,
                            effectiveGalleryStyle,
                            precisionLabelFor,
                            locationPendingLabel,
                        ),
                    )
                    val safe = caret.coerceIn(0, view.text?.length ?: 0)
                    view.setSelection(safe)
                    state.suppressWatcher = false
                    view.cardA11y?.invalidateRoot()
                    // 工具栏/回车改完模型：保留滚动位置（setText 会把它清 0），
                    // 再把光标带进可见区；否则每次回写都像"跳回顶部再卡一下"。
                    view.post {
                        val maxScroll = view.maxScrollY()
                        view.scrollTo(0, previousScroll.coerceIn(0, maxScroll))
                        view.keepCaretVisible()
                    }
                }
            },
        )
    }
}

/** 从 `EditText` 的扁平选区换算出行内选区。 */
private fun currentSelection(text: Spanned, start: Int, end: Int): EditorSelection {
    val lines = SpannableBridge.fromSpannable(text)
    val a = EditorSelectionMap.locate(lines, start)
    val b = EditorSelectionMap.locate(lines, end)
    // 跨行选区保留"到哪一行"：段落级操作要覆盖选中的**每一整段**（规范 §3.2）
    return if (a.lineIndex == b.lineIndex) {
        EditorSelection(a.lineIndex, a.offsetInLine, b.offsetInLine)
    } else {
        EditorSelection(a.lineIndex, a.offsetInLine, b.offsetInLine, b.lineIndex)
    }
}

/**
 * `AndroidView` 上的回写标记：记住"上一次灌进去的是哪个状态对象、哪个版本"。
 *
 * 两个都要：同一状态内工具栏改模型是版本号变化；换状态对象（放弃修改 / 换片段）时
 * 版本号可能**恰好相同**，只看版本号就会漏掉回写。
 */
private class EditorViewStamp(
    val state: EditorTextState,
    val revision: Int,
    val imageRevision: Int,
)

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

/**
 * 卡片在编辑器里的虚拟无障碍节点。
 *
 * `ReplacementSpan` 对读屏只是一个占位字符，因此用 [ExploreByTouchHelper] 为每张卡
 * 生成一个可聚焦的子节点：地点卡朗读「地点：…；显示精度：…」，图片卡朗读数量。
 * 双击走卡片的**主操作**（地点切精度 / 图片看大图），长按动作打开卡片菜单
 * （删除、选精度）。卡片的视觉位置来自 `Layout` 的行边界，因此与绘制完全对齐。
 */
internal class EditorCardAccessibilityHelper(
    private val view: DiaryEditText,
    private val onActivate: (line: Int) -> Unit,
    private val onLongPress: (line: Int) -> Unit,
) : ExploreByTouchHelper(view) {

    private val precisionLabel: String =
        view.context.getString(com.cov.justdiary.R.string.location_card_precision)
    private val actionsLabel: String =
        view.context.getString(com.cov.justdiary.R.string.card_actions)

    private fun spanAtLine(line: Int): EditorCardSpan? {
        val content = view.text ?: return null
        val layout = view.layout ?: return null
        if (line !in 0 until layout.lineCount) return null
        val start = layout.getLineStart(line).coerceIn(0, content.length)
        val end = layout.getLineEnd(line).coerceIn(start, content.length)
        return content.getSpans(start, end, EditorCardSpan::class.java)
            .firstOrNull { content.getSpanStart(it) in start until end.coerceAtLeast(start + 1) }
    }

    private fun lineForVirtualId(id: Int): Int = id

    override fun getVirtualViewAt(x: Float, y: Float): Int {
        val layout = view.layout ?: return HOST_ID
        val offset = view.getOffsetForPosition(x, y).coerceIn(0, view.text?.length ?: 0)
        if (layout.lineCount == 0) return HOST_ID
        val line = layout.getLineForOffset(offset)
        return if (spanAtLine(line) != null) line else HOST_ID
    }

    override fun getVisibleVirtualViews(virtualViewIds: MutableList<Int>) {
        val layout = view.layout ?: return
        for (line in 0 until layout.lineCount) {
            if (spanAtLine(line) != null) virtualViewIds.add(line)
        }
    }

    override fun onPopulateNodeForVirtualView(
        virtualViewId: Int,
        node: AccessibilityNodeInfoCompat,
    ) {
        val span = spanAtLine(lineForVirtualId(virtualViewId))
        if (span == null) {
            node.contentDescription = ""
            node.setBoundsInParent(Rect(0, 0, 1, 1))
            return
        }
        val context = view.context
        if (span.pendingLocationId != null) {
            node.contentDescription = context.getString(com.cov.justdiary.R.string.editor_location_locating)
            node.className = "android.widget.TextView"
            node.isFocusable = true
            node.isClickable = false
            node.addAction(AccessibilityNodeInfoCompat.ACTION_ACCESSIBILITY_FOCUS)
            val layout = view.layout
            if (layout != null) {
                val line = virtualViewId
                val left = view.paddingLeft - view.scrollX + layout.getLineLeft(line)
                val right = view.paddingLeft - view.scrollX + layout.width
                val top = view.extendedPaddingTop - view.scrollY + layout.getLineTop(line)
                val bottom = view.extendedPaddingTop - view.scrollY + layout.getLineBottom(line)
                node.setBoundsInParent(
                    Rect(
                        left.toInt().coerceAtMost(right.toInt() - 1).coerceAtLeast(0),
                        top.toInt().coerceAtLeast(0),
                        right.toInt().coerceAtLeast(1),
                        bottom.toInt().coerceAtLeast(1),
                    ),
                )
            }
            return
        }
        when (val card = span.card) {
            is com.cov.justdiary.model.DiaryCard.Location -> {
                val address = com.cov.justdiary.service.LocationCardRules.displayText(card.location)
                val precision = com.cov.justdiary.service.LocationCardRules
                    .effectiveDisplayPrecision(card.location)
                val precisionText =
                    com.cov.justdiary.ui.components.locPrecisionLabelFor(context, precision)
                node.contentDescription = context.getString(
                    com.cov.justdiary.R.string.location_card_a11y,
                    address,
                    precisionText,
                )
            }

            is com.cov.justdiary.model.DiaryCard.Images -> {
                node.contentDescription = context.getString(
                    com.cov.justdiary.R.string.image_card_a11y,
                    card.images.size,
                )
            }
        }
        node.className = "android.widget.Button"
        node.isFocusable = true
        node.isClickable = true
        node.addAction(AccessibilityNodeInfoCompat.ACTION_CLICK)
        node.addAction(
            AccessibilityNodeInfoCompat.AccessibilityActionCompat(
                if (span.card.kind == com.cov.justdiary.model.CardKind.Location) {
                    ACTION_CHANGE_PRECISION
                } else {
                    ACTION_CARD_ACTIONS
                },
                if (span.card.kind == com.cov.justdiary.model.CardKind.Location) {
                    precisionLabel
                } else {
                    actionsLabel
                },
            ),
        )
        if (span.card.kind == com.cov.justdiary.model.CardKind.Location) {
            node.addAction(
                AccessibilityNodeInfoCompat.AccessibilityActionCompat(
                    ACTION_CARD_ACTIONS,
                    actionsLabel,
                ),
            )
        }

        val layout = view.layout
        if (layout != null) {
            val line = virtualViewId
            val left = view.paddingLeft - view.scrollX + layout.getLineLeft(line)
            val right = view.paddingLeft - view.scrollX + layout.width
            val top = view.extendedPaddingTop - view.scrollY + layout.getLineTop(line)
            val bottom = view.extendedPaddingTop - view.scrollY + layout.getLineBottom(line)
            node.setBoundsInParent(
                Rect(
                    left.toInt().coerceAtMost(right.toInt() - 1).coerceAtLeast(0),
                    top.toInt().coerceAtLeast(0),
                    right.toInt().coerceAtLeast(1),
                    bottom.toInt().coerceAtLeast(1),
                ),
            )
        }
    }

    override fun onPerformActionForVirtualView(virtualViewId: Int, action: Int, arguments: Bundle?): Boolean {
        val span = spanAtLine(lineForVirtualId(virtualViewId)) ?: return false
        if (span.pendingLocationId != null) return false
        if (action == AccessibilityNodeInfoCompat.ACTION_CLICK) {
            onActivate(lineForVirtualId(virtualViewId))
            return true
        }
        if (action == ACTION_CHANGE_PRECISION || action == ACTION_CARD_ACTIONS) {
            onLongPress(lineForVirtualId(virtualViewId))
            return true
        }
        return false
    }

    override fun onPopulateEventForVirtualView(virtualViewId: Int, event: AccessibilityEvent) {
        val span = spanAtLine(lineForVirtualId(virtualViewId)) ?: return
        if (span.pendingLocationId != null) {
            event.contentDescription = view.context.getString(com.cov.justdiary.R.string.editor_location_locating)
            return
        }
        event.contentDescription = when (val card = span.card) {
            is com.cov.justdiary.model.DiaryCard.Location ->
                com.cov.justdiary.service.LocationCardRules.displayText(card.location)

            is com.cov.justdiary.model.DiaryCard.Images ->
                card.images.size.toString()
        }
    }

    companion object {
        private const val ACTION_CHANGE_PRECISION = 0x0102_0001
        private const val ACTION_CARD_ACTIONS = 0x0102_0002
    }
}

/**
 * 编辑器的可观察状态。
 *
 * 同时持有"模型"（[lines]）与"平台文本的版本号"（[revision]），
 * 并用 [suppressWatcher] 隔断"回写文本 → 触发 watcher → 又改模型"的回环。
 */
class EditorTextState(
    initialLines: List<EditorLine>,
    initialSelection: EditorSelection = EditorSelection.NONE,
) {

    var lines: List<EditorLine> by mutableStateOf(initialLines)
        private set

    var selection: EditorSelection by mutableStateOf(initialSelection.coerceTo(initialLines))
        private set

    /**
     * **待输入的行内样式**（对应 iOS 的 `typingAttributes`）。
     *
     * 规范 §3.2：光标（无选区）时点 B/I/S/U 只改"接下来输入的字符"，已输入的一个都不动；
     * 光标落到加粗的字后面时，接下来输入的自然也是加粗的。落地点在 [onUserText]：
     * 文本插入后对**插入区间**加 span。
     */
    var pendingFlags: InlineFlags by mutableStateOf(InlineFlags.NONE)
        private set

    /** 最近一次文本变更里被插入的区间（由 `TextWatcher.onTextChanged` 给出）。 */
    private var insertedRange: IntRange = IntRange.EMPTY

    internal fun onTextReplaced(range: IntRange) {
        insertedRange = range
    }

    internal fun consumeInsertedRange() {
        insertedRange = IntRange.EMPTY
    }

    /** 是否正在 IME 组合中（组合期间禁用格式操作，见 [FormatGate]）。 */
    var composing: Boolean by mutableStateOf(false)
        private set

    /** 平台文本的版本号；工具栏改模型后递增，驱动 `EditText` 重建文本。 */
    var revision: Int by mutableIntStateOf(0)
        private set

    /** 内部：回写文本时置位，避免 watcher 把重建结果当成用户输入。 */
    internal var suppressWatcher: Boolean = false

    /**
     * 用户输入：采纳平台文本，并修补"回车打断列表"的情况。
     *
     * `EditText` 在列表行里按下回车只会插入 `\n`，新行没有任何标记前缀，
     * 于是列表会被拆成两条。这里用 [EditorModel.repairAfterEnter] 让新建的空行
     * 继承上一行的标记 —— 与 iOS 的标记附件在换行时被继承等价。
     */
    fun onUserText(spanned: Spannable) {
        // ⓪ 规则 4：本行是空行时这次回车不算数。按键那一路已经在 `DiaryEditText.dispatchKeyEvent`
        //    被吃掉，这里是**输入法直接 commitText("\n")** 的那一路 —— 把这次换行退回去：
        //    模型一个字节都不动，只递增版本号让 EditText 按旧模型重写一遍文本。
        if (isBlockedNewlineInsertion(spanned)) {
            // 空引用行上的这次回车同时"结束引用"（iOS）；模型变了的话 endQuoteIfNeeded 已经 +1
            endQuoteIfNeeded()
            revision += 1
            return
        }
        // ① 待输入的行内样式：落在**插入的那几个字符**上（组合中不动 —— 改 span 会打断候选）
        val range = insertedRange
        if (!composing && !range.isEmpty() && pendingFlags != InlineFlags.NONE) {
            applyPendingFlags(spanned, range)
        }
        // ② 解析 + 三步修补，顺序不能换：
        //    ③ 空行把上一版的段落格式接回来（末行没有字符可挂 span，不接就掉回正文）
        //    ④ 给新出现的空行补标记 / 段落格式（回车续项、标题引用延续）
        //    ⑤ 在空行上开始输入时把格式续上
        val parsed = SpannableBridge.fromSpannable(spanned)
        val repaired = EditorModel.carryOverStylesWhenTyping(
            EditorModel.repairAfterEnter(
                EditorModel.keepStylesForBlankLines(parsed, previous = lines),
                previous = lines,
            ),
            previous = lines,
        )
        lines = repaired
        selection = selection.coerceTo(lines)
        // ③ 修补改了模型就必须**回写平台文本**：新行的 `• `/`☐ ` 前缀与段落样式都挂在
        //    `Spannable` 上，不写回去用户看不到标记（真机缺陷：回车后续项没有项目符号）。
        //    只在真的改了东西时递增版本号；普通打字只有「这一行还没有段落排版 span」时
        //    才会请求回写一次（见 [needsBlockMetricsRewrite]），不会每个字都整篇重建。
        if (repaired != parsed) revision += 1
        // ④ 段落样式是**整行**的语义（iOS 同）：行尾新打的字也要落进这一段的 span 里。
        //    Android 的段落 span 用"起点包含、终点不包含"，在行尾插入时**不会**长过去，
        //    于是新字符没有字号 / 行高 span，按正文字号画出来 —— 视觉上像"样式只作用了半行"
        //    （真机实测：切成大标题后接着打的字仍是正文大小；用户 2026-10-01 报的就是这个）。
        //    这里在"插入落在带样式的行尾"时补一次回写；组合中（拼音候选还没上屏）不写，
        //    否则会把候选打断。
        val inserted = insertedRange
        if (!composing && !inserted.isEmpty() && needsWholeLineRewrite(inserted)) revision += 1
        // 「补段落排版」的这一条单独判组合区：不能在拼音候选还没上屏时 setText 把它打断。
        // 这里直接读 spanned 里的组合范围（而不是 state.composing —— 它在 afterTextChanged
        // 末尾才由 updateComposition 更新）。候选提交后范围为空，这一次就能补上排版。
        if (!inserted.isEmpty() &&
            SpannableBridge.compositionRange(spanned).isEmpty() &&
            needsBlockMetricsRewrite(spanned, inserted)
        ) revision += 1
        // ⑤ 平台把段落 span **并进了新插入的换行**（光标在行首敲回车时：字号 / 对齐 / 引用内缩 /
        //    列表缩进都会漏到上面那个空行上）—— 模型侧的归属修正在 `repairAfterEnter` 里做完了，
        //    平台的 span 必须按模型回写一次才会干净。判据自包含，所以不必在这里记"上一版光标在哪"。
        if (SpannableBridge.hasLeakedParagraphSpan(spanned)) revision += 1
    }

    /**
     * 这次插入是不是落在**带段落样式的那一行**的行尾 —— 那种位置平台不会把段落的 span
     * 扩到新字符上（见 [onUserText] ④）。
     *
     * 只看正文以外的样式（大标题 / 小标题 / 引用）：它们的字号与行高与正文不同，漏挂 span
     * 当场就能看出来；列表 / 待办行本来就用正文字号画（`effectiveBlockStyle`），不必为它回写。
     */
    private fun needsWholeLineRewrite(range: IntRange): Boolean {
        var cursor = 0
        lines.forEach { line ->
            val contentEnd = cursor + line.displayText.length
            // range.last + 1 = 插入段的右端（独占）
            if (range.last + 1 == contentEnd && line.blockStyle != ContentPartStyle.body) return true
            cursor = contentEnd + 1 // 终止换行
        }
        return false
    }

    /**
     * 插入的文字是否落在**没有 `BlockMetricsSpan` 的段落**上。
     *
     * 普通正文的输入 / 回车不会修补模型，因此 [onUserText] 早先不会请求回写 —— 从头新建
     * 的片段、以及新回车出来的段落就一直没有段落排版 span，只能退回平台默认的行高，
     * 也没有 8dp 段后距。此时点一次列表 / 引用 / 待办会触发 `apply()` 把整篇重建，
     * 所有正文段落突然变回 M3 行高 + 段距，看起来像是"使用样式改变了正文行间距"。
     *
     * 每段排好之后不再需要额外回写：行尾继续插入时旧的 `BlockMetricsSpan` 仍然覆盖这一行，
     * 平台照样会把它交给 `LineHeightSpan`（大标题 / 引用的字号补丁仍由
     * [needsWholeLineRewrite] 单独负责）。所以这里只在整行完全没有 span 时触发一次。
     *
     * 空行不判：文末空行的字号走 [SpannableBridge.tailDefaults] 的视图级兜底；
     * 在空行上敲下第一个字后它不再是空行，下一次输入就会命中这里并回写。
     */
    private fun needsBlockMetricsRewrite(spanned: Spanned, inserted: IntRange): Boolean {
        val first = EditorSelectionMap.locate(lines, inserted.first).lineIndex
        val last = EditorSelectionMap.locate(lines, inserted.last).lineIndex
        for (index in first..last) {
            val line = lines.getOrNull(index) ?: continue
            if (line.text.isEmpty() || line.isCard) continue
            val start = EditorSelectionMap.flatOffset(lines, index, 0)
            val end = (start + EditorSelectionMap.displayLength(line)).coerceAtMost(spanned.length)
            if (start >= end) continue
            if (spanned.getSpans(start, end, BlockMetricsSpan::class.java).isEmpty()) return true
        }
        return false
    }

    /**
     * 这一次文本变更是不是"在该被吃掉的空行上行尾敲了一个回车"
     * （[EditorModel.blocksNewline]：居中的空行 / 空的引用行）。
     *
     * 行中回车（把一个段落切成两段）不在此列 —— 那不是"多出一个空行"。
     */
    private fun isBlockedNewlineInsertion(spanned: Spannable): Boolean {
        val range = insertedRange
        if (range.isEmpty() || range.last != range.first) return false
        if (range.first < 0 || range.first >= spanned.length) return false
        if (spanned[range.first] != '\n') return false
        if (!selection.isCollapsed) return false
        val index = selection.lineIndex
        val line = lines.getOrNull(index) ?: return false
        // 必须插在本行行尾（行内偏移 = 本行文字长度）
        if (selection.start != line.text.length) return false
        return EditorModel.blocksNewline(lines, index)
    }

    /**
     * 规则 4 / ：**此刻**按回车要不要吃掉（按键路径用；判断依据与输入法路径同源）。
     *
     * 会吃掉的两类（用户 2026-09-28 定稿，与 iOS 逐条对齐）：
     * - **居中的空行**（不让堆空行）；**不居中的空行不受任何限制**；
     * - **空的引用行** —— 顺手**结束引用**（iOS："空引用行回车 → 消费按键 + 结束引用"）。
     *   这一步会改模型，所以这里顺带递增版本号，让 EditText 按新模型回写。
     *
     * 有选区时回车是"用换行替换选区"，不属于"空行上多敲一个回车"，照常放行。
     */
    fun blocksNewlineHere(): Boolean {
        if (!selection.isCollapsed) return false
        if (!EditorModel.blocksNewline(lines, selection.lineIndex)) return false
        endQuoteIfNeeded()
        return true
    }

    /** 空引用行上被吃掉的那次回车 = 结束引用（模型真的变了才请求回写）。 */
    private fun endQuoteIfNeeded() {
        val ended = EditorModel.endQuoteOnBlockedNewline(lines, selection.lineIndex)
        if (ended !== lines) {
            lines = ended
            revision += 1
        }
    }

    /**
     * 把待输入样式写进**平台文本**（直接对 Spannable 加 span，不改文本：
     * 改文本会再触发一次 watcher，也会打断输入法）。
     */
    private fun applyPendingFlags(spanned: Spannable, range: IntRange) {
        val start = range.first.coerceIn(0, spanned.length)
        val end = (range.last + 1).coerceIn(start, spanned.length)
        if (start >= end) return
        val flag = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        if (pendingFlags.bold || pendingFlags.italic) {
            val style = when {
                pendingFlags.bold && pendingFlags.italic -> android.graphics.Typeface.BOLD_ITALIC
                pendingFlags.bold -> android.graphics.Typeface.BOLD
                else -> android.graphics.Typeface.ITALIC
            }
            spanned.setSpan(android.text.style.StyleSpan(style), start, end, flag)
        }
        if (pendingFlags.strike) {
            spanned.setSpan(android.text.style.StrikethroughSpan(), start, end, flag)
        }
        if (pendingFlags.underline) {
            spanned.setSpan(android.text.style.UnderlineSpan(), start, end, flag)
        }
    }

    /**
     * 工具条的 B/I/S/U：
     * - **有选区** → 整个选区统一一个方向（全带 → 取消，否则 → 加上，规范 §3.2）；
     * - **无选区** → 只改 [pendingFlags]，已输入的字一个都不动。
     */
    fun toggleInline(flag: InlineFlag) {
        if (composing) return
        if (selection.isCollapsed) {
            // 无选区：只改"接下来输入的样式"，已输入的字一个都不动
            pendingFlags = pendingFlags.toggle(flag)
            return
        }
        // 有选区：整个选区统一一个方向（全带 → 取消，否则 → 加上）
        val enable = !selectionFlags().has(flag)
        val covered = EditorSelectionMap.coveredRanges(selection, lines)
        apply { current ->
            current.mapIndexed { index, item ->
                val range = covered.firstOrNull { it.first == index }?.second
                if (range == null || range.first >= range.last) {
                    item
                } else {
                    EditorModel.toggleInline(item, range.first, range.last, flag)
                }
            }
        }
        pendingFlags = pendingFlags.with(flag, enable)
    }

    /** 整个选区是否**都带**某一项样式（混合选区按"未开启"处理，与 iOS `activeStyles` 一致）。 */
    fun selectionFlags(): InlineFlags {
        if (selection.isCollapsed) return pendingFlags
        var result: InlineFlags? = null
        for ((index, range) in EditorSelectionMap.coveredRanges(selection, lines)) {
            if (range.first >= range.last) continue
            val line = lines.getOrNull(index) ?: continue
            val flags = EditorModel.activeFlags(line, range.first, range.last)
            result = if (result == null) {
                flags
            } else {
                InlineFlags(
                    bold = result.bold && flags.bold,
                    italic = result.italic && flags.italic,
                    strike = result.strike && flags.strike,
                    underline = result.underline && flags.underline,
                )
            }
        }
        return result ?: InlineFlags.NONE
    }

    /** 工具栏操作：在模型上做变换，然后请 `EditText` 重建文本。 */
    fun apply(transform: (List<EditorLine>) -> List<EditorLine>) {
        // 组合进行中不做结构修改（与 FormatGate 同一条规则）
        if (composing) return
        lines = transform(lines).ifEmpty { listOf(EditorModel.EMPTY_LINE) }
        selection = selection.coerceTo(lines)
        revision += 1
    }

    /**
     * 插入一张图片，并把光标放到**图片之后的新行**上。
     *
     * 对应 iOS `RichTextEngine.insertImage`：那边插入的是"附件 + 一个 `\n`"，然后把
     * `selectedRange` 设到附件之后 —— 效果就是**光标落在图片下面那一行**，接着输入的字
     * 出现在图片之后而不是之前（真机实测：早先的实现把图片插在光标行之后、光标却留在原行，
     * 于是"插图之后继续打字"会打在图片上面）。
     *
     * 图片行本身由 [EditorModel.insertImageLine] 建（它是"独立一行"的附件 → 一行一张图）。
     */
    fun insertImage(src: String, width: Double?, height: Double?) {
        insertImages(listOf(com.cov.justdiary.model.CardImage(src, width, height)))
    }

    /**
     * 插入一张/一组图片卡，光标落到卡片**下面**那一行。
     *
     * 关键点（修 2.0 的"插入后样式错位"）：
     * - 卡片下方的**既有行绝不被改写**：早先会 `copy(blockStyle = 继承样式, spans = empty)`
     *   把下一行原本的段落格式与行内样式清掉，长文里插图就会让后面的排版变样；
     * - 只有卡片落在文档末尾、下面没有行时，才补一个**新**空行；它继承的是**插入前**
     *   光标那一行的格式（与 iOS 插入附件后继续输入的语义一致）。
     */
    fun insertImages(images: List<com.cov.justdiary.model.CardImage>) {
        if (composing || images.isEmpty()) return
        val index = selection.lineIndex.coerceIn(0, (lines.size - 1).coerceAtLeast(0))
        // 光标已经在一张图片卡下面的空行上：再插一批图时**并进上面那张卡**。
        // 否则编辑期是两张相邻的卡、保存再读取却会被合并成一张（行为不一致）。
        val current = lines.getOrNull(index)
        val previous = lines.getOrNull(index - 1)
        if (previous?.card is com.cov.justdiary.model.DiaryCard.Images &&
            current != null && EditorModel.isBlankLine(current) && selection.start == 0
        ) {
            val card = previous.card
            lines = lines.toMutableList().also {
                it[index - 1] = previous.copy(
                    card = card.copy(images = card.images + images),
                )
            }
            revision += 1
            return
        }
        val inheritedFlags = pendingFlags
        val inherited = lines.getOrNull(index) ?: EditorModel.EMPTY_LINE
        val cardLine = EditorModel.imageLineIndexAfterInsert(lines, index)
        var next = EditorModel.insertImageLines(lines, index, images)
        val caretLine = cardLine + 1
        if (caretLine > next.lastIndex) {
            next = next + EditorLine(blockStyle = inherited.blockStyle, align = inherited.align)
        }
        lines = next.ifEmpty { listOf(EditorModel.EMPTY_LINE) }
        selection = EditorSelection(caretLine.coerceIn(0, lines.lastIndex), 0, 0)
        pendingFlags = inheritedFlags
        revision += 1
    }

    /**
     * 在光标处插入一张地点卡，并把光标放到卡片**下面**新开的一行。
     *
     * 规则与 [insertImage] 完全一致（空行原地替换、其它情况插到光标行下方）。
     */
    fun insertLocation(location: com.cov.justdiary.model.ContentLocation) {
        if (composing) return
        val index = selection.lineIndex.coerceIn(0, (lines.size - 1).coerceAtLeast(0))
        val inheritedFlags = pendingFlags
        val inherited = lines.getOrNull(index) ?: EditorModel.EMPTY_LINE
        val cardLine = EditorModel.locationLineIndexAfterInsert(lines, index)
        var next = EditorModel.insertLocationLine(lines, index, location)
        val caretLine = cardLine + 1
        if (caretLine > next.lastIndex) {
            next = next + EditorLine(
                blockStyle = inherited.blockStyle,
                align = inherited.align,
            )
        }
        lines = next.ifEmpty { listOf(EditorModel.EMPTY_LINE) }
        selection = EditorSelection(caretLine.coerceIn(0, lines.lastIndex), 0, 0)
        pendingFlags = inheritedFlags
        revision += 1
    }

    /** 当前有没有还在定位的临时地点卡。 */
    val hasPendingLocation: Boolean get() = lines.any { it.pendingLocationId != null }

    /** 递增的临时卡 id；不用时间戳，方便 JVM 测试稳定断言。 */
    private var pendingLocationSeq: Long = 0L

    /**
     * 在当前光标处插入一张临时「定位中」卡（与正式地点卡同一套插入规则），并把光标
     * 放到卡片下面那行。调用前宿主必须已经拿到定位权限并确认定位服务可用。
     *
     * 这张卡只是内存占位：[EditorModel.linesToParts] / 草稿 / 保存都会跳过它。
     * 返回的 id 交给 [completePendingLocation] / [cancelPendingLocation] 完成收尾。
     */
    fun beginPendingLocation(): Long? {
        if (composing || hasPendingLocation) return null
        val index = selection.lineIndex.coerceIn(0, (lines.size - 1).coerceAtLeast(0))
        val inheritedFlags = pendingFlags
        val inherited = lines.getOrNull(index) ?: EditorModel.EMPTY_LINE
        val cardLine = EditorModel.locationLineIndexAfterInsert(lines, index)
        val token = ++pendingLocationSeq
        var next = EditorModel.insertLocationLine(lines, index, com.cov.justdiary.model.ContentLocation())
        next = next.toMutableList().also { cards ->
            cards[cardLine] = cards[cardLine].copy(pendingLocationId = token)
        }
        val caretLine = cardLine + 1
        if (caretLine > next.lastIndex) {
            next = next + EditorLine(
                blockStyle = inherited.blockStyle,
                align = inherited.align,
            )
        }
        lines = next.ifEmpty { listOf(EditorModel.EMPTY_LINE) }
        selection = EditorSelection(caretLine.coerceIn(0, lines.lastIndex), 0, 0)
        pendingFlags = inheritedFlags
        revision += 1
        return token
    }

    /** 定位成功：把对应的临时卡**原位**换成真实地点卡，光标位置保持不动。 */
    fun completePendingLocation(token: Long, location: com.cov.justdiary.model.ContentLocation): Boolean {
        val index = lines.indexOfFirst { it.pendingLocationId == token }
        if (index < 0) return false
        lines = lines.toMutableList().also {
            it[index] = it[index].copy(
                card = DiaryCard.Location(location),
                pendingLocationId = null,
            )
        }
        revision += 1
        return true
    }

    /**
     * 定位失败、取消或被新的操作作废：移除临时卡，并把光标行号按被删行的位置收回。
     * 用户定位期间可能已经在别处输入，因此不能简单把选区重置到卡片位置。
     */
    fun cancelPendingLocation(token: Long): Boolean {
        val index = lines.indexOfFirst { it.pendingLocationId == token }
        if (index < 0) return false
        val oldSelection = selection
        val next = lines.toMutableList().also { it.removeAt(index) }
        if (next.isEmpty()) next.add(EditorModel.EMPTY_LINE)
        fun adjustLine(line: Int): Int = if (line > index) line - 1 else line
        val startLine = adjustLine(oldSelection.lineIndex)
        val endLine = adjustLine(oldSelection.endLineIndex)
        val startOffset = if (oldSelection.lineIndex == index) 0 else oldSelection.start
        val endOffset = if (oldSelection.endLineIndex == index) 0 else oldSelection.end
        lines = next
        selection = EditorSelection(startLine, startOffset, endOffset, endLine).coerceTo(lines)
        revision += 1
        return true
    }

    /** 删除一张卡片（地点或图片卡）；删空后保留一个可编辑空行。 */
    fun deleteCard(index: Int) {
        if (index !in lines.indices || !lines[index].isCard) return
        lines = EditorModel.deleteCardLine(lines, index)
        selection = EditorSelection(index.coerceIn(0, lines.lastIndex), 0, 0)
        revision += 1
    }

    @Deprecated("Use deleteCard", ReplaceWith("deleteCard(index)"))
    fun deleteLocation(index: Int) = deleteCard(index)

    /** 光标在行首、上一行是卡片：抹掉卡片本身（而不是把占位字符并进文字）。 */
    fun deleteCardBeforeCaret(): Boolean {
        if (!selection.isCollapsed || selection.start != 0) return false
        val index = selection.lineIndex
        if (index <= 0 || index !in lines.indices || !lines[index - 1].isCard) return false
        deleteCard(index - 1)
        return true
    }

    /** 光标在行尾、下一行是卡片：删除卡片。 */
    fun deleteCardAfterCaret(): Boolean {
        if (!selection.isCollapsed) return false
        val index = selection.lineIndex
        val line = lines.getOrNull(index) ?: return false
        if (selection.start != line.text.length) return false
        if (index + 1 >= lines.size || !lines[index + 1].isCard) return false
        deleteCard(index + 1)
        return true
    }

    /** 点地点卡：在可用档位里循环（细 → 粗 → 回到细），只改 `displayPrecision`。 */
    fun cycleLocationPrecision(index: Int): com.cov.justdiary.model.ContentLocation? {
        if (composing) return null
        val line = lines.getOrNull(index) ?: return null
        if (line.pendingLocationId != null) return null
        val card = line.location ?: return null
        val updated = com.cov.justdiary.service.LocationCardRules.cycleDisplayPrecision(card)
        if (updated == card) return card
        lines = EditorModel.updateLocation(lines, index, updated)
        revision += 1
        return updated
    }

    /** 改某张地点卡的显示精度（只改卡片内的 `displayPrecision`）。 */
    fun updateLocation(index: Int, location: com.cov.justdiary.model.ContentLocation) {
        if (index !in lines.indices) return
        if (lines[index].pendingLocationId != null) return
        lines = EditorModel.updateLocation(lines, index, location)
        revision += 1
    }

    /** 直接替换整个模型（载入已有片段 / 撤销）。 */
    fun replace(newLines: List<EditorLine>, caret: EditorSelection = selection) {
        lines = newLines.ifEmpty { listOf(EditorModel.EMPTY_LINE) }
        selection = caret.coerceTo(lines)
        revision += 1
    }

    internal fun onSelectionChanged(next: EditorSelection) {
        selection = next.coerceTo(lines)
        // 光标落到哪里，"接下来输入的样式"就跟到哪里（iOS 的 typingAttributes 同义）
        if (selection.isCollapsed) {
            pendingFlags = EditorModel.caretFlags(currentLine, selection.start)
        }
    }

    /** 测试用：直接指定"是否在组合中"（生产路径由 [updateComposition] 从 Spannable 读）。 */
    internal fun setComposingForTest(value: Boolean) {
        composing = value
    }

    internal fun updateComposition(spanned: Spanned) {
        val range = SpannableBridge.compositionRange(spanned as android.text.Spannable)
        composing = FormatGate.hasComposition(range.first, range.last + 1)
    }

    /** 当前行。 */
    val currentLine: EditorLine get() = lines.getOrNull(selection.lineIndex) ?: EditorModel.EMPTY_LINE

    /**
     * 工具条高亮的"当前行内样式"：
     * - 有选区 → 整个选区**都带**才算（混合选区不高亮）；
     * - 无选区 → 用 [pendingFlags]（光标处的样式）。
     */
    val activeFlags: InlineFlags get() = selectionFlags()

    /** 工具条段落级操作覆盖的整段范围。 */
    val lineRange: IntRange get() = selection.lineRange

    /**
     * 格式栏：光标所在行的段落格式（六选一）。按钮高亮都用它，
     * 于是"列表行上段落样式菜单显示正文"这类规则只有一处实现。
     */
    val currentFormat: BlockFormat get() = BlockFormat.ofLine(currentLine)

    /**
     * 格式栏：居中按钮此刻能不能点（规则 5）。
     *
     * 判据是**整个选区**：选中的行里只要有一行是列表/引用/待办，居中就置灰 ——
     * "启用列表、待办、引用格式的时候……把居中按钮置灰，不允许用户点按"。
     */
    val centerEnabled: Boolean get() = EditorModel.centerAllowed(lines, lineRange)
}

/** 工具栏可用的 `remember` 包装。 */
@Composable
fun rememberEditorTextState(initialLines: List<EditorLine>): EditorTextState =
    remember { EditorTextState(initialLines) }

internal fun EditorSelection.coerceTo(lines: List<EditorLine>): EditorSelection =
    EditorSelectionMap.normalize(this, lines)
