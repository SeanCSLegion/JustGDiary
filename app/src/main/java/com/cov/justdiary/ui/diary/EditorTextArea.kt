package com.cov.justdiary.ui.diary

import android.text.Editable
import android.text.Spanned
import android.text.TextWatcher
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.appcompat.widget.AppCompatEditText
import androidx.core.view.ViewCompat
import com.cov.justdiary.model.ContentPartStyle
import com.cov.justdiary.ui.components.BlockGeometry
import com.cov.justdiary.ui.components.ImagePreviewOrigin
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
                            if (text != null) {
                                // 复用编辑状态同一时刻的行模型；不再为选区换算重新解码整篇 Spannable。
                                state.onSelectionChanged(currentSelection(state.lines, selectionStart, selectionEnd))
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
                                // `onUserText` 已更新 state.lines（blocked-newline 早退时仍是旧模型）。
                                // 选区换算用同一时刻的 state.lines，不再重复 fromSpannable(spanned)。
                                state.onSelectionChanged(currentSelection(state.lines, selectionStart, selectionEnd))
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

/**
 * 从 `EditText` 的扁平选区换算出行内选区。
 *
 * `lines` 传调用时刻的 `state.lines`：E1 方案 A 不再为选区重新 `fromSpannable` 整篇文本；
 * 与旧路径的等价性（含 blocked-newline 收窄 gate）由 EditorSelectionStateLinesEquivalenceTest 钉住。
 */
private fun currentSelection(lines: List<EditorLine>, start: Int, end: Int): EditorSelection {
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
