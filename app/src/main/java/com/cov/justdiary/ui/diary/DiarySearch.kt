package com.cov.justdiary.ui.diary

import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.ContentPartStyle
import com.cov.justdiary.service.SearchUtil
import com.cov.justdiary.ui.components.ReadLayout
import java.util.Locale

/**
 * 在篇内搜索。对应 iOS `DiaryPageView` 的条目内搜索栏（上一个 / 下一个匹配）。
 *
 * ## 一套算法（规范 §2.7）
 *
 * iOS 的命中**计数**与**高亮**是两套算法（ViewModels 按 part 扫描计数，
 * 每个 chunk 各自扫描做高亮），于是跨 chunk 的关键词"只计数不高亮"。
 * Android 侧刻意只留**这一个**函数：计数（[DiaryPageViewModel]）与高亮（阅读页）
 * 都从它的结果出发，两者不可能对不上。
 *
 * 匹配以**文本单元**为单位记录：
 * - 普通段落（含标题 / 引用）→ 整个段落是一段文本，`itemIndex = -1`；
 * - 列表 / 待办 → **逐项**成段（`itemIndex` = 项下标）。
 *
 * 后者很重要：`flattenPart` 把 items 用空串拼起来，若按整段搜索，
 * 一个命中会跨过两项的边界、而渲染时又落在两个 `Text` 上 —— 那是 iOS 那类
 * "计数对了、高亮错了"的来源。
 */
object DiarySearch {

    /** 一个匹配：`partIndex` 是第几个段落；[itemIndex] 为 -1 表示整段，否则是列表项下标。 */
    data class Match(val partIndex: Int, val itemIndex: Int, val start: Int, val end: Int) {
        /** 这个匹配的文本单元是不是列表 / 待办的一项。 */
        val isItem: Boolean get() = itemIndex >= 0
    }

    /** 一个段落里参与搜索的文本单元：`itemIndex` → 文本。普通段落只有 `-1 → 整段`。 */
    fun units(part: ContentPart): List<Pair<Int, String>> {
        // 地点卡不参与全文搜索；显式返回空，避免未来 flattenPart 变化后误入索引。
        if (part.style == ContentPartStyle.location) return emptyList()
        val items = part.items
        if (!items.isNullOrEmpty() &&
            (part.style == ContentPartStyle.list || part.style == ContentPartStyle.todo)
        ) {
            return items.mapIndexed { index, text -> index to text }
        }
        val text = ReadLayout.plainText(part)
        return if (text.isEmpty()) emptyList() else listOf(-1 to text)
    }

    /**
     * 找出全部匹配，按（段落序、项序、段内位置）排序。
     *
     * 同一单元里重叠或相接的命中会合并（与 `SearchUtil.mergeRanges` 同一规则）。
     */
    fun findMatches(parts: List<ContentPart>, keyword: String): List<Match> {
        val terms = SearchUtil.terms(keyword).map { it.lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }
        if (terms.isEmpty()) return emptyList()

        val matches = mutableListOf<Match>()
        parts.forEachIndexed { partIndex, part ->
            for ((itemIndex, text) in units(part)) {
                for (range in rangesIn(text, terms)) {
                    matches.add(Match(partIndex, itemIndex, range.first, range.last + 1))
                }
            }
        }
        return matches
    }

    /** 一处高亮：区间 + 它是不是"当前正在看的那一个"（`当前序号` 指向的命中）。 */
    data class Highlight(val range: IntRange, val current: Boolean)

    /**
     * 某个文本单元要着色的区间（绝对下标，左闭右开）。
     *
     * 渲染侧的**唯一**高亮入口：传进来的 [matches] 就是计数用的那一份
     * （`DiarySearch.findMatches` 的结果），因此"数到几个"与"画出几个"永远一致。
     *
     * [current] 只对**完全相同的那个命中**为真（段落、项、起止都要对上）：
     * 于是"上一个 / 下一个"跳过去以后，用户能一眼看出看的是第几个
     * （iOS 侧没有这个区分，所有命中一个样式 —— 这是有意补上的）。
     */
    fun highlights(
        matches: List<Match>,
        partIndex: Int,
        itemIndex: Int,
        current: Match? = null,
    ): List<Highlight> = matches
        .filter { it.partIndex == partIndex && it.itemIndex == itemIndex }
        .map { Highlight(it.start until it.end, current != null && it == current) }

    /** 下一个匹配（在末尾回到开头）。 */
    fun nextIndex(current: Int, count: Int): Int = when {
        count <= 0 -> -1
        current < 0 -> 0
        current + 1 >= count -> 0
        else -> current + 1
    }

    /** 上一个匹配（在开头回到末尾）。 */
    fun previousIndex(current: Int, count: Int): Int = when {
        count <= 0 -> -1
        current <= 0 -> count - 1
        else -> current - 1
    }

    /** 一个单元里的全部命中区间（已合并）。 */
    private fun rangesIn(text: String, terms: List<String>): List<IntRange> {
        if (text.isEmpty()) return emptyList()
        val lower = text.lowercase(Locale.ROOT)
        val ranges = mutableListOf<IntRange>()
        for (term in terms) {
            var from = 0
            while (true) {
                val at = lower.indexOf(term, startIndex = from)
                if (at < 0) break
                ranges.add(at until (at + term.length))
                from = at + term.length
                if (from >= lower.length) break
            }
        }
        return if (ranges.isEmpty()) emptyList() else merge(ranges)
    }

    private fun merge(ranges: List<IntRange>): List<IntRange> {
        val sorted = ranges.sortedBy { it.first }
        val merged = mutableListOf<IntRange>()
        for (range in sorted) {
            val last = merged.lastOrNull()
            if (last != null && range.first <= last.last + 1) {
                merged[merged.size - 1] = last.first..maxOf(last.last, range.last)
            } else {
                merged.add(range)
            }
        }
        return merged
    }
}

/**
 * 阅读页 `LazyColumn` 的下标换算。纯函数，因为它错一位的后果很隐蔽：
 * 命中跳转会**安静地滚到相邻的那张卡**（真机实测：少算了 DayCover 那一项，
 * 「下一个匹配」总是落在目标卡的上一张，看起来"跳了但没跳对"）。
 */
object DiaryScroll {

    /**
     * 卡片之前的固定项数：只有 DayCover 一项（空日白纸不会与可滚动到的片段同时存在）。
     *
     * （搜索栏**不进列表** —— 它是悬浮在内容之上的，见 `DiarySearchBarOverlay`。）
     */
    const val LEADING_ITEMS: Int = 1

    /** 第 [blockIndex] 张卡片在列表里的绝对下标。 */
    fun itemIndexForBlock(blockIndex: Int): Int = (blockIndex + LEADING_ITEMS).coerceAtLeast(0)
}
