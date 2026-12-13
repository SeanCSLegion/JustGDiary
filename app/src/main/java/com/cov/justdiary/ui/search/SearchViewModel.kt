package com.cov.justdiary.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cov.justdiary.app.AppContainer
import com.cov.justdiary.data.SearchFilterItem
import com.cov.justdiary.data.SearchFilters
import com.cov.justdiary.data.SearchUiState
import com.cov.justdiary.data.TimeRangeKind
import com.cov.justdiary.model.DateUtil
import com.cov.justdiary.service.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * 搜索页状态。
 *
 * 关键词的提交/删除/清空逻辑与 1.5.8 完全一致；2.0 只删除了地点筛选。
 * 输入不触发查询，回车才把词变成胶囊并查询；多关键词之间是"与"。
 */
class SearchViewModel(private val container: AppContainer) : ViewModel() {

    data class State(
        val ui: SearchUiState = SearchUiState(),
        val filterItems: List<SearchFilterItem> = emptyList(),
        val indexing: Boolean = false,
        /** 最近搜索（已提交的关键词，最新在前）。 */
        val history: List<String> = emptyList(),
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private var searchJob: Job? = null

    init {
        _state.value = _state.value.copy(history = container.searchHistory.load())
    }

    /** 输入框变化：只更新输入，不查询。 */
    fun onKeywordChange(value: String) {
        val previous = _state.value.ui.keyword
        apply(_state.value.ui.copy(keyword = value))
        // 从有到无、且没有已提交条件时，回到引导态。
        if (previous.isNotEmpty() && value.isEmpty() && _state.value.ui.keywords.isEmpty()) {
            runSearchNow(reset = true)
        }
    }

    /** 回车 / 搜索键：提交为关键词胶囊并立即查询。 */
    fun commitKeyword() {
        val term = _state.value.ui.keyword.trim()
        if (term.isEmpty()) return
        val history = container.searchHistory.add(term)
        apply(SearchFilters.commitKeyword(_state.value.ui, term))
        _state.value = _state.value.copy(history = history)
        runSearchNow(reset = true)
    }

    /** 点“最近搜索”：填入输入框并立即查询。 */
    fun selectHistory(word: String) {
        val term = word.trim()
        if (term.isEmpty()) return
        apply(_state.value.ui.copy(keyword = term))
        commitKeyword()
    }

    fun clearHistory() {
        container.searchHistory.clear()
        _state.value = _state.value.copy(history = emptyList())
    }

    fun removeKeyword(word: String) {
        apply(SearchFilters.removeKeyword(_state.value.ui, word))
        runSearchNow(reset = true)
    }

    fun clearKeywordInput() {
        apply(_state.value.ui.copy(keyword = ""))
        runSearchNow(reset = true)
    }

    fun setTimeKind(kind: TimeRangeKind) {
        apply(
            _state.value.ui.copy(
                timeKind = kind,
                customRange = if (kind == TimeRangeKind.Custom) _state.value.ui.customRange else null,
            ),
        )
        runSearchNow(reset = true)
    }

    /** 应用自定义时间范围；两端先归一化。 */
    fun applyCustomRange(from: String, to: String) {
        val range = com.cov.justdiary.data.DayKeyInput.normalizeRange(from, to) ?: return
        apply(
            _state.value.ui.copy(
                timeKind = TimeRangeKind.Custom,
                customRange = com.cov.justdiary.data.DayKeyRange(range.first, range.second),
            ),
        )
        runSearchNow(reset = true)
    }

    fun clearTimeFilter() {
        apply(_state.value.ui.copy(timeKind = TimeRangeKind.All, customRange = null))
        runSearchNow(reset = true)
    }

    fun clearAll() {
        apply(SearchFilters.clearAll(_state.value.ui))
        runSearchNow(reset = true)
    }

    /** 点掉"生效条件"里的某一类（关键词 / 时间）。 */
    fun clearFilter(kind: SearchFilterItem.Kind) {
        val ui = _state.value.ui
        apply(
            when (kind) {
                SearchFilterItem.Kind.Keyword -> ui.copy(keyword = "", keywords = emptyList())
                SearchFilterItem.Kind.Time -> ui.copy(timeKind = TimeRangeKind.All, customRange = null)
            },
        )
        runSearchNow(reset = true)
    }

    fun loadMore() {
        if (_state.value.ui.loading || !_state.value.ui.hasMore) return
        runSearchNow(reset = false)
    }

    /** 失败后重试。 */
    fun retry() {
        _state.value = _state.value.copy(ui = _state.value.ui.copy(error = null))
        runSearchNow(reset = true)
    }

    /** 刷新（周起始/语言变了以后重算时间范围标签）。 */
    fun refresh() {
        apply(_state.value.ui)
        if (_state.value.ui.hasAnyCondition) runSearchNow(reset = true)
    }

    // ------------------------------------------------------------------ 内部

    private fun apply(ui: SearchUiState) {
        val weekStart = container.settings.load().weekStart
        val today = LocalDate.now()
        _state.value = _state.value.copy(
            ui = ui,
            filterItems = SearchFilters.activeFilterItems(
                state = ui,
                today = today,
                weekStart = weekStart,
                rangeLabel = { range ->
                    com.cov.justdiary.service.DateFormats
                        .forContext(container.appContext, container.settings.load().appLanguage)
                        .dateRange(
                            DateUtil.parseDayKey(range.from) ?: today,
                            DateUtil.parseDayKey(range.to) ?: today,
                        )
                },
            ),
        )
    }

    private fun runSearchNow(reset: Boolean) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch { runSearch(reset) }
    }

    private fun currentRange(): com.cov.justdiary.data.DayKeyRange =
        SearchFilters.dayKeyRange(
            kind = _state.value.ui.timeKind,
            today = LocalDate.now(),
            weekStart = container.settings.load().weekStart,
            customFrom = _state.value.ui.customRange?.from,
            customTo = _state.value.ui.customRange?.to,
        )

    private suspend fun runSearch(reset: Boolean) {
        val ui = _state.value.ui
        val query = SearchFilters.effectiveKeyword(ui)
        val hasFilters = ui.timeKind != TimeRangeKind.All

        if (query.isEmpty() && !hasFilters) {
            _state.value = _state.value.copy(
                ui = ui.copy(
                    items = emptyList(), hasMore = false, total = 0,
                    loading = false, indexing = false, error = null,
                ),
                indexing = false,
            )
            return
        }

        val needsIndex = !container.repository.searchIndexReady()
        _state.value = _state.value.copy(
            ui = ui.copy(loading = true, indexing = needsIndex, error = null),
            indexing = needsIndex,
        )
        if (needsIndex) {
            runCatching { container.repository.ensureSearchIndex() }
                .onFailure { Log.db.w("搜索索引准备失败：${it.message}") }
        }

        val range = currentRange()
        val offset = if (reset) 0 else ui.offset
        val result = runCatching {
            container.repository.search(query, range.from, range.to, offset)
        }.onFailure { throwable ->
            if (throwable is CancellationException) throw throwable
            Log.db.w("搜索失败：${throwable.message}")
        }

        val page = result.getOrNull()
        if (page == null) {
            _state.value = _state.value.copy(
                ui = _state.value.ui.copy(
                    loading = false,
                    indexing = false,
                    error = result.exceptionOrNull()?.message ?: DEFAULT_ERROR,
                ),
                indexing = false,
            )
            return
        }
        val next = if (reset) {
            SearchFilters.replacePage(_state.value.ui, page)
        } else {
            SearchFilters.appendPage(_state.value.ui, page)
        }
        _state.value = _state.value.copy(ui = next.copy(indexing = false, error = null), indexing = false)
        apply(next)
    }

    companion object {
        /** 查询失败时异常没有 message 的兜底文案。 */
        const val DEFAULT_ERROR = "搜索出错"

        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { SearchViewModel(container) }
        }
    }
}
