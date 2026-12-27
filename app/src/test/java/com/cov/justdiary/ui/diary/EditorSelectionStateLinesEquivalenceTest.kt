package com.cov.justdiary.ui.diary

import android.text.Editable
import android.text.Spanned
import android.text.TextWatcher
import android.view.inputmethod.BaseInputConnection
import com.cov.justdiary.model.CardImage
import com.cov.justdiary.model.ContentPartStyle
import com.cov.justdiary.model.DiaryCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * E1 方案 A 的等价性 gate：`EditorTextArea` 的两个选区换算调用点，
 * 能否用同一时刻的 `state.lines` 代替 `SpannableBridge.fromSpannable(spanned)`？
 *
 * 这里不依赖生产代码改动，先用真实的 [DiaryEditText] 与真实 watcher 接线
 * （顺序与 `EditorTextArea` 相同：`onUserText` → 换算选区 → `onSelectionChanged` →
 * `updateComposition` → `consumeInsertedRange`）跑可触达的编辑路径。每次进入
 * `currentSelection` 的位置记一条 [Snapshot]，比较：
 *
 *  - `fromRaw`：改前算法（`fromSpannable(spanned)` 后 `EditorSelectionMap.locate`），保留为 raw oracle；
 *  - `fromState`：方案 A，直接对 `state.lines` 做完全相同的 `locate`（本轮实施后的生产算法）。
 *
 * **收窄后的 gate（2026-12-26 确认）**：
 *
 *  - 除 blocked-newline 外，所有实际可达调用点必须 `fromRaw == fromState`；
 *  - blocked-newline（输入法在居中空行直接 commitText("\n")，被规则 4 吃掉）允许 raw 值
 *    不同：`onUserText` 早退，`state.lines` 还是 2 行，而 `spanned` 已经多了第 3 行；
 *    实际选区在偏移 4，现有换算得到 `(lineIndex=2)`，候选换算 `(lineIndex=1)`。
 *    但这两条调用路径在调用 `state.onSelectionChanged` 之后，写入的
 *    `state.selection`、`pendingFlags`、`currentLine` 以及 `activeFlags` /
 *    `currentFormat` / `lineRange` 等派生状态必须完全一致。
 *
 * 全仓搜索确认 `currentSelection` 只传给 `state.onSelectionChanged`，没有其他消费者。
 * 因此以“`onSelectionChanged` 后的状态等价”作为精确 gate；该 gate 已通过，
 * 方案 A 已在 `EditorTextArea` 的两处调用点实施。核心用例见
 * [blocked newline raw rows differ but post-coerce state is identical]。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class EditorSelectionStateLinesEquivalenceTest {

    private data class Snapshot(
        val step: String,
        val site: String,
        val rawLines: List<EditorLine>,
        val stateLines: List<EditorLine>,
        val start: Int,
        val end: Int,
        val fromRaw: EditorSelection,
        val fromState: EditorSelection,
        val composingAtCall: Boolean,
    )

    /** `onSelectionChanged` 之后所有由 selection/lines 派生的可观察状态。 */
    private data class StateView(
        val selection: EditorSelection,
        val pendingFlags: InlineFlags,
        val currentLine: EditorLine,
        val activeFlags: InlineFlags,
        val selectionFlags: InlineFlags,
        val currentFormat: BlockFormat,
        val lineRange: IntRange,
        val centerEnabled: Boolean,
        val composing: Boolean,
        val revision: Int,
        val lines: List<EditorLine>,
    )

    private data class DerivedState(val step: String, val site: String, val state: StateView)

    /** 与 `EditorTextArea.currentSelection` 相同的换算；只把行来源参数化。 */
    private fun selectionFromLines(lines: List<EditorLine>, start: Int, end: Int): EditorSelection {
        val a = EditorSelectionMap.locate(lines, start)
        val b = EditorSelectionMap.locate(lines, end)
        return if (a.lineIndex == b.lineIndex) {
            EditorSelection(a.lineIndex, a.offsetInLine, b.offsetInLine)
        } else {
            EditorSelection(a.lineIndex, a.offsetInLine, b.offsetInLine, b.lineIndex)
        }
    }

    /**
     * 真实 `DiaryEditText` 的最小接线（`EditorEnterKeyTest` 和 `EditorTextArea` 的同一套动作）。
     *
     * Robolectric 的 `TextView.setSelection` 不一定会触发 `onSelectionChanged`（没有真实
     * layout 时），所以 [move] 在设置选区后手工调用同一个 `onSelectionChangedListener`；
     * 文本插入/删除走真实的 `Editable` → `TextWatcher` 路径。
     *
     * [resolveFromStateLines] 为 false 时模拟改前路径（每次 `fromSpannable(spanned)`，作为 oracle）；
     * 为 true 时模拟方案 A（同一时刻的 `state.lines`，本轮实施后的生产路径）。两个实例可以
     * 跑同一脚本，用于比较 blocked-newline 这种 raw 结果不同、但 `onSelectionChanged` 后应等价的路径。
     */
    private inner class Harness(
        initialLines: List<EditorLine>,
        initialSelection: EditorSelection = EditorSelection.NONE,
        private val resolveFromStateLines: Boolean = false,
    ) {
        val state = EditorTextState(initialLines, initialSelection)
        val view = DiaryEditText(RuntimeEnvironment.getApplication())
        val snapshots = mutableListOf<Snapshot>()
        val derivedStates = mutableListOf<DerivedState>()
        var step: String = "init"
        private var appliedRevision = state.revision

        init {
            state.suppressWatcher = true
            view.setText(SpannableBridge.toSpannable(state.lines))
            val flat = EditorSelectionMap.flatOffset(state.lines, state.selection.lineIndex, state.selection.start)
            view.setSelection(flat, flat)
            state.suppressWatcher = false

            view.shouldBlockNewline = { state.blocksNewlineHere() }
            view.deleteCardBeforeCaret = { state.deleteCardBeforeCaret() }
            view.deleteCardAfterCaret = { state.deleteCardAfterCaret() }
            view.onSelectionChangedListener = {
                if (!state.suppressWatcher) {
                    handleCallSite("onSelectionChangedListener", view.text!!)
                }
            }
            view.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    state.onTextReplaced(if (count > 0) start until (start + count) else IntRange.EMPTY)
                }

                override fun afterTextChanged(s: Editable?) {
                    if (state.suppressWatcher) return
                    val spanned = s ?: return
                    state.onUserText(spanned)
                    handleCallSite("afterTextChanged", spanned)
                    state.updateComposition(spanned)
                    state.consumeInsertedRange()
                }
            })
        }

        /**
         * 两个 call site 的共同执行路径：记录 raw/state 两种换算 → 按模式选一个交给
         * `state.onSelectionChanged` → 记录调用之后的所有派生状态。
         */
        private fun handleCallSite(site: String, text: Spanned) {
            val start = view.selectionStart
            val end = view.selectionEnd
            record(site, text, start, end)
            val selection = if (resolveFromStateLines) {
                selectionFromLines(state.lines, start, end)
            } else {
                selectionFromLines(SpannableBridge.fromSpannable(text), start, end)
            }
            state.onSelectionChanged(selection)
            derivedStates += DerivedState(step, site, stateView(state))
        }

        private fun record(site: String, text: Spanned, start: Int, end: Int) {
            val raw = SpannableBridge.fromSpannable(text)
            snapshots += Snapshot(
                step = step,
                site = site,
                rawLines = raw,
                stateLines = state.lines.toList(),
                start = start,
                end = end,
                fromRaw = selectionFromLines(raw, start, end),
                fromState = selectionFromLines(state.lines, start, end),
                composingAtCall = state.composing,
            )
        }

        /** 模拟 `EditorTextArea.update` 的版本号回写（含光标重设）。 */
        fun settle() {
            if (state.revision == appliedRevision) return
            appliedRevision = state.revision
            state.suppressWatcher = true
            view.setText(SpannableBridge.toSpannable(state.lines))
            val flat = EditorSelectionMap.flatOffset(state.lines, state.selection.lineIndex, state.selection.start)
            view.setSelection(flat.coerceIn(0, view.text?.length ?: 0))
            state.suppressWatcher = false
        }

        /** 用户把光标/选区移到扁平区间 [start, end]（并触发 listener 回调）。 */
        fun move(start: Int, end: Int = start) {
            view.setSelection(start, end)
            view.onSelectionChangedListener?.invoke()
        }

        /** 在指定位置输入（先移动光标，真实路径会先触发一次 listener）。 */
        fun typeAt(position: Int, text: String) {
            move(position)
            view.text!!.replace(position, position, text)
        }

        /** 在当前位置输入 / 替换当前选区。 */
        fun type(text: String) {
            val start = view.selectionStart
            val end = view.selectionEnd
            view.text!!.replace(start, end, text)
        }
    }

    private fun scenario(
        name: String,
        lines: List<EditorLine>,
        initialSelection: EditorSelection,
        block: Harness.() -> Unit,
    ): Harness {
        val harness = Harness(lines, initialSelection)
        harness.step = name
        harness.block()
        return harness
    }

    private fun assertAllEquivalent(harness: Harness) {
        harness.snapshots.forEach { s ->
            assertEquals(
                "${s.step} / ${s.site} start=${s.start} end=${s.end}",
                s.fromRaw,
                s.fromState,
            )
        }
    }

    private fun stateView(state: EditorTextState): StateView = StateView(
        selection = state.selection,
        pendingFlags = state.pendingFlags,
        currentLine = state.currentLine,
        activeFlags = state.activeFlags,
        selectionFlags = state.selectionFlags(),
        currentFormat = state.currentFormat,
        lineRange = state.lineRange,
        centerEnabled = state.centerEnabled,
        composing = state.composing,
        revision = state.revision,
        lines = state.lines.toList(),
    )

    /**
     * 要求的路径：普通单字符插入、跨行选区、只移动光标、IME 组合中、回车修补
     * （列表续项 / 空列表结束 / 行首标题引用 / 中间拆行）、带样式行尾、卡片、
     * phantom、marker、只改 span 不改文字。
     *
     * 这些路径里的所有实际 call-site (start, end) 都要求 `fromRaw == fromState`。
     */
    @Test
    fun `all reachable call sites outside the blocked newline match`() {
        var snapshotCount = 0

        scenario("single-insert", listOf(EditorLine("Hello"), EditorLine("world")), EditorSelection(0, 2, 2)) {
            typeAt(2, "X"); settle()
        }.also { assertAllEquivalent(it); snapshotCount += it.snapshots.size }

        scenario("caret-moves-and-cross-line", listOf(EditorLine("Hello"), EditorLine("world"), EditorLine("third")), EditorSelection(0, 0, 0)) {
            for (i in 0..view.text!!.length) move(i)
            move(1, 8); move(0, 11); move(5, 6); move(3, 10); settle()
        }.also { assertAllEquivalent(it); snapshotCount += it.snapshots.size }

        scenario("title-line-end", listOf(EditorLine("Title", blockStyle = ContentPartStyle.title)), EditorSelection(0, 5, 5)) {
            typeAt(5, "x"); settle(); move(6); settle()
            typeAt(6, "y"); settle()
        }.also { assertAllEquivalent(it); snapshotCount += it.snapshots.size }

        scenario("heading-line-start", listOf(EditorLine("Head", blockStyle = ContentPartStyle.heading)), EditorSelection(0, 0, 0)) {
            typeAt(0, "a"); settle()
        }.also { assertAllEquivalent(it); snapshotCount += it.snapshots.size }

        scenario("list-enter", listOf(EditorLine("甲", marker = EditorLine.MarkerKind.Bullet)), EditorSelection(0, 1, 1)) {
            typeAt(3, "\n"); settle()
            type("b"); settle()
        }.also { assertAllEquivalent(it); snapshotCount += it.snapshots.size }

        scenario("empty-list-enter", listOf(EditorLine("", marker = EditorLine.MarkerKind.Bullet)), EditorSelection(0, 0, 0)) {
            typeAt(2, "\n"); settle()
        }.also { assertAllEquivalent(it); snapshotCount += it.snapshots.size }

        scenario("quote-enter-at-start", listOf(EditorLine("Q", blockStyle = ContentPartStyle.quote)), EditorSelection(0, 0, 0)) {
            typeAt(0, "\n"); settle()
            typeAt(1, "x"); settle()
        }.also { assertAllEquivalent(it); snapshotCount += it.snapshots.size }

        scenario("title-enter-at-start", listOf(EditorLine("T", blockStyle = ContentPartStyle.title)), EditorSelection(0, 0, 0)) {
            typeAt(0, "\n"); settle()
            typeAt(1, "x"); settle()
        }.also { assertAllEquivalent(it); snapshotCount += it.snapshots.size }

        scenario("list-enter-mid", listOf(EditorLine("甲乙", marker = EditorLine.MarkerKind.Bullet)), EditorSelection(0, 1, 1)) {
            typeAt(3, "\n"); settle()
            val len = view.text!!.length
            move(len); move(0, len); settle()
        }.also { assertAllEquivalent(it); snapshotCount += it.snapshots.size }

        scenario("replace-cross-line-selection", listOf(EditorLine("Hello"), EditorLine("world"), EditorLine("third")), EditorSelection(0, 1, 1)) {
            move(1, 8); type("XY"); settle()
        }.also { assertAllEquivalent(it); snapshotCount += it.snapshots.size }

        scenario("delete-cross-line-selection", listOf(EditorLine("Hello"), EditorLine("world"), EditorLine("third")), EditorSelection(0, 1, 1)) {
            move(1, 8); view.text!!.delete(1, 8); settle()
        }.also { assertAllEquivalent(it); snapshotCount += it.snapshots.size }

        scenario("delete-single", listOf(EditorLine("Hello"), EditorLine("world")), EditorSelection(0, 2, 2)) {
            move(2); view.text!!.delete(1, 2); settle()
        }.also { assertAllEquivalent(it); snapshotCount += it.snapshots.size }

        scenario("phantom-quote-typing", listOf(EditorLine("上一行"), EditorLine("", blockStyle = ContentPartStyle.quote)), EditorSelection(1, 0, 0)) {
            // 与 EditorEnterKeyTest 的“在末尾空引用行上打字”同一路径：
            // toSpannable 末尾补位换行；state.selection 在补位空引用行开头（flat 4）。
            move(4); type("A"); settle()
            assertEquals("上一行\nA", view.text.toString())
        }.also { assertAllEquivalent(it); snapshotCount += it.snapshots.size }

        scenario(
            "card",
            listOf(
                EditorLine("上"),
                EditorLine(card = DiaryCard.Images(listOf(CardImage("images/a.jpg", 100.0, 80.0)))),
                EditorLine("下"),
            ),
            EditorSelection(0, 0, 0),
        ) {
            val len = view.text!!.length
            for (i in 0..len) move(i)
            move(0, len); move(2, 5); move(3, 4); settle()
            typeAt(len, "z"); settle()
        }.also { assertAllEquivalent(it); snapshotCount += it.snapshots.size }

        scenario(
            "marker-todo",
            listOf(
                EditorLine("a", marker = EditorLine.MarkerKind.Todo, done = true),
                EditorLine("b", marker = EditorLine.MarkerKind.Todo),
                EditorLine("c"),
            ),
            EditorSelection(0, 0, 0),
        ) {
            val len = view.text!!.length
            for (i in 0..len) move(i)
            move(0, len); move(1, 6); settle()
            typeAt(EditorSelectionMap.flatOffset(state.lines, 1, 0), "X"); settle()
        }.also { assertAllEquivalent(it); snapshotCount += it.snapshots.size }

        scenario("span-only-bold", listOf(EditorLine("abcd"), EditorLine("efgh")), EditorSelection(0, 0, 4)) {
            move(0, 4)
            val before = view.text.toString()
            state.toggleInline(InlineFlag.Bold)
            settle()
            assertEquals("只改 span 不改文字", before, view.text.toString())
            move(0, 0); move(6, 8); settle()
        }.also { assertAllEquivalent(it); snapshotCount += it.snapshots.size }

        assertTrue("应覆盖到 afterTextChanged 调用点", snapshotCount > 0)
    }

    /**
     * IME 组合中：`state.composing == true` 时，文字替换、选区换算、只移动光标。
     * 关键点是记录时的 `composingAtCall` 必须真的为 true，否则没测到组合路径。
     */
    @Test
    fun `IME composing call sites are included and match`() {
        val harness = scenario("composing", listOf(EditorLine("abcd")), EditorSelection(0, 4, 4)) {
            typeAt(4, "xy") // 组合开始：先输入，再把整篇标为 composing
            BaseInputConnection.setComposingSpans(view.text!!)
            state.updateComposition(view.text!!)
            settle()
            assertTrue(state.composing)

            move(4, 6)
            // 关键：state.composing 在 afterTextChanged 开头仍为上一次的 true，选区换算在
            // updateComposition 之前执行（生产顺序），所以这正是“组合中”的调用点。
            type("xyz")
            // 平台替换候选后重新挂 composing span；下一次 move 的 listener 也处于组合中。
            BaseInputConnection.setComposingSpans(view.text!!)
            state.updateComposition(view.text!!)
            settle()
            assertTrue(state.composing)

            move(5, 7)
            settle()
        }
        assertAllEquivalent(harness)
        assertTrue(
            "必须真的在 composing==true 时记录到 afterTextChanged",
            harness.snapshots.any { it.site == "afterTextChanged" && it.composingAtCall },
        )
        assertTrue(
            "必须真的在 composing==true 时记录到 listener",
            harness.snapshots.any { it.site == "onSelectionChangedListener" && it.composingAtCall },
        )
    }

    /**
     * 混合文档（marker + quote + card + title + 末尾 phantom）上遍历**所有** 0≤start≤end≤len
     * 的选区对，逐对比较 listener 的旧换算与基于 `state.lines` 的候选换算。
     */
    @Test
    fun `every caret and cross-line range in a mixed document matches`() {
        val lines = listOf(
            EditorLine("Hi", marker = EditorLine.MarkerKind.Bullet),
            EditorLine("quote", blockStyle = ContentPartStyle.quote),
            EditorLine(card = DiaryCard.Images(listOf(CardImage("images/a.jpg", 100.0, 80.0)))),
            EditorLine("end", blockStyle = ContentPartStyle.title),
            EditorLine("", blockStyle = ContentPartStyle.quote),
        )
        val harness = Harness(lines, EditorSelection(0, 0, 0))
        harness.step = "mixed-all-pairs"
        val length = harness.view.text!!.length
        for (start in 0..length) {
            for (end in start..length) harness.move(start, end)
        }
        assertAllEquivalent(harness)
        val seen = harness.snapshots
            .filter { it.site == "onSelectionChangedListener" }
            .map { it.start to it.end }
            .toSet()
        val expected = (0..length).flatMap { start -> (start..length).map { end -> start to end } }.toSet()
        assertEquals("每个起点/终点组合都要经过 listener 的换算", expected, seen)
    }

    /**
     * **收窄 gate 的核心用例（characterization）**。
     *
     * 居中空行上输入法直接 `commitText("\n")`：`onUserText` 按规则 4 早退，只 revision++，
     * `state.lines` 仍是 2 行；但平台 `spanned` 已经有 3 行（末尾多出的那一行）。实际选区
     * （insert 后为 flat 4）：
     *
     *  - 现有 `currentSelection(spanned,4,4)` → `EditorSelection(lineIndex=2, start=0, end=0)`；
     *  - 候选 `currentSelection(state.lines,4,4)` → `EditorSelection(lineIndex=1, start=0, end=0)`。
     *
     * raw 值不相等（保留记录）；但分别让两条调用路径把各自结果交给
     * `state.onSelectionChanged` 后，写入的 `state.selection` / `pendingFlags` /
     * `currentLine` 及 active/selection flags、currentFormat、lineRange、centerEnabled
     * 等派生状态必须完全一致。afterTextChanged 与 onSelectionChangedListener 两条路径
     * 都要覆盖；旧路径和候选路径用同一脚本各跑一遍做差分。
     */
    @Test
    fun `blocked newline raw rows differ but post-coerce state is identical`() {
        val lines = listOf(
            EditorLine(text = "正文"),
            EditorLine(text = "", align = EditorModel.ALIGN_CENTER),
        )
        val initialSelection = EditorSelection(1, 0, 0)

        fun run(harness: Harness) {
            harness.step = "blocked-centered-enter"
            // 光标在居中空行末尾（flat 3 = "正文\n" 末尾）时，输入法 commitText("\n")：
            // 真实平台只会插入字符，随后 watcher 走 onUserText 的规则 4 早退。
            harness.move(3)
            harness.view.text!!.replace(3, 3, "\n")
            harness.settle()
        }

        val oldPath = Harness(lines, initialSelection, resolveFromStateLines = false)
        val candidatePath = Harness(lines, initialSelection, resolveFromStateLines = true)
        run(oldPath)
        run(candidatePath)

        // raw 差异：保留并固定下来，不允许把它抹掉（这正是收窄 gate 允许的例外）。
        val oldAfter = oldPath.snapshots.filter { it.site == "afterTextChanged" }
        assertEquals(1, oldAfter.size)
        val snap = oldAfter.single()
        assertEquals("实际选区是插入后的 flat 4", 4, snap.start)
        assertEquals(4, snap.end)
        assertEquals(2, snap.stateLines.size)
        assertEquals("平台文本/旧换算看到末尾多出的一行", 3, snap.rawLines.size)
        assertEquals(EditorSelection(2, 0, 0), snap.fromRaw)
        assertEquals(EditorSelection(1, 0, 0), snap.fromState)
        assertTrue("raw 差异必须被记录（收窄 gate 的例外）", snap.fromRaw != snap.fromState)
        val max = maxOf(EditorSelectionMap.totalLength(snap.rawLines), EditorSelectionMap.totalLength(snap.stateLines))
        val diff = (0..max).filter {
            EditorSelectionMap.locate(snap.rawLines, it) != EditorSelectionMap.locate(snap.stateLines, it)
        }
        assertEquals("同一时刻只有这一个 flat 偏移分歧", listOf(4), diff)
        val candidateAfter = candidatePath.snapshots.filter { it.site == "afterTextChanged" }
        assertEquals(1, candidateAfter.size)
        assertEquals("候选路径也记录同一对 raw/state 值", snap.fromRaw, candidateAfter.single().fromRaw)
        assertEquals(snap.fromState, candidateAfter.single().fromState)

        // afterTextChanged 与 onSelectionChangedListener 都实际经历了 raw 差异。
        assertEquals(
            "两个调用点都要覆盖到 raw 差异",
            setOf("afterTextChanged", "onSelectionChangedListener"),
            oldPath.snapshots.filter { it.fromRaw != it.fromState }.map { it.site }.toSet(),
        )
        assertTrue(
            "listener 实际收到的选区是 start=end=4，并非只有 afterTextChanged 的分歧",
            oldPath.snapshots.any {
                it.site == "onSelectionChangedListener" && it.start == 4 && it.end == 4 &&
                    it.fromRaw == EditorSelection(2, 0, 0) && it.fromState == EditorSelection(1, 0, 0)
            },
        )

        // 收窄 gate：每个调用点把各自选区交给 state.onSelectionChanged 之后，派生态逐项相等。
        // derivedStates 覆盖每条路径的每个调用点（含 move(3) 的无分歧 listener、afterTextChanged、
        // 插入后的 listener），这里直接逐条比较完整 StateView。
        assertEquals(
            "旧/候选路径在 onSelectionChanged 之后的派生状态必须逐调用点完全一致",
            oldPath.derivedStates,
            candidatePath.derivedStates,
        )
        val derivedSites = oldPath.derivedStates.map { it.site }.toSet()
        assertTrue("afterTextChanged 必须覆盖", "afterTextChanged" in derivedSites)
        assertTrue("onSelectionChangedListener 必须覆盖", "onSelectionChangedListener" in derivedSites)
        assertEquals("最终状态也必须一致", stateView(oldPath.state), stateView(candidatePath.state))
        assertEquals(EditorSelection(1, 0, 0), oldPath.state.selection)
        assertEquals(EditorSelection(1, 0, 0), candidatePath.state.selection)

        // 回写之后平台文本、光标也一致（旧路径 revision++ 走 toSpannable 重写）。
        assertEquals("正文\n", oldPath.view.text.toString())
        assertEquals(oldPath.view.text.toString(), candidatePath.view.text.toString())
        assertEquals(oldPath.view.selectionStart, candidatePath.view.selectionStart)
        assertEquals(oldPath.view.selectionEnd, candidatePath.view.selectionEnd)
    }
}
