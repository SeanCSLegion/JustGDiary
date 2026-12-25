package com.cov.justdiary.ui.diary

import com.cov.justdiary.model.ContentFlatten
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 页内搜索：150ms 防抖、命中计算与过期结果丢弃。
 *
 * 从 [DiaryPageViewModel] 拆出：`state` / `update` 两个函数由 ViewModel 注入，
 * 与 [DiaryPageShareController] 采用同一种写法。
 */
internal class DiarySearchController(
    private val scope: CoroutineScope,
    private val state: () -> DiaryPageState,
    private val update: (DiaryPageState) -> Unit,
) {
    private var searchJob: Job? = null

    fun setSearchVisible(visible: Boolean) {
        update(
            state().copy(
                showSearch = visible,
                searchText = if (visible) state().searchText else "",
                hits = if (visible) state().hits else emptyList(),
                hitIndex = 0,
            ),
        )
    }

    /** 输入变化 → 150ms 防抖后算命中（与 iOS 一致）。 */
    fun onSearchTextChange(value: String) {
        update(state().copy(searchText = value))
        searchJob?.cancel()
        searchJob = scope.launch {
            delay(DiaryPageViewModel.SEARCH_DEBOUNCE_MS)
            recomputeHits()
        }
    }

    fun stepHit(delta: Int) {
        val hits = state().hits
        if (hits.isEmpty()) return
        val index = ((state().hitIndex + delta) % hits.size + hits.size) % hits.size
        update(state().copy(hitIndex = index, scrollTargetBlockId = hits[index].blockId))
    }

    fun consumeScrollTarget() {
        update(state().copy(scrollTargetBlockId = null))
    }

    /**
     * 重算命中。**与阅读页的高亮共用 [DiarySearch.findMatches]**（规范 §2.7：
     * iOS 那种"计数一套、高亮另一套"会让跨 chunk 的关键词只计数不高亮）。
     *
     * 命中数变化后下标要收回界内：删掉片段 / 改关键词后，`hitIndex` 可能指着旧位置。
     */
    suspend fun recomputeHits() {
        val snapshot = state()
        val keyword = snapshot.searchText
        if (keyword.isBlank()) {
            update(state().copy(hits = emptyList(), hitIndex = 0, scrollTargetBlockId = null))
            return
        }
        // JSON 解析 + findMatches 放 Default；长日记不会再在每次防抖后卡主线程 1–2 帧。
        val blocks = snapshot.blocks
        val found = withContext(Dispatchers.Default) {
            buildList {
                for (block in blocks) {
                    val parts = snapshot.partsByBlock[block.id]
                        ?: ContentFlatten.parseContent(block.contentJson)
                    DiarySearch.findMatches(parts, keyword).forEach { match ->
                        add(
                            DiaryPageSearchHit(
                                blockId = block.id,
                                partIndex = match.partIndex,
                                itemIndex = match.itemIndex,
                                start = match.start,
                                end = match.end,
                            ),
                        )
                    }
                }
            }
        }
        // 计算期间用户又改了词：这一轮结果已经过期，直接丢弃（与搜索 Job 取消同义）。
        if (state().searchText != keyword) return
        val index = state().hitIndex.coerceIn(0, (found.size - 1).coerceAtLeast(0))
        update(state().copy(hits = found, hitIndex = index))
    }
}
