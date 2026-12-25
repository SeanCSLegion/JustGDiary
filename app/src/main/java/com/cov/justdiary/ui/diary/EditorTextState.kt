package com.cov.justdiary.ui.diary

import android.text.Spannable
import android.text.Spanned
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.cov.justdiary.model.ContentPartStyle
import com.cov.justdiary.model.DiaryCard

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

internal fun EditorSelection.coerceTo(lines: List<EditorLine>): EditorSelection =
    EditorSelectionMap.normalize(this, lines)
