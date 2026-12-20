package com.cov.justdiary.ui.footprint

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cov.justdiary.app.AppContainer
import com.cov.justdiary.data.FootprintCardId
import com.cov.justdiary.data.FootprintLayout
import com.cov.justdiary.data.FootprintLayoutDefaults
import com.cov.justdiary.data.WritingStats
import com.cov.justdiary.data.WritingStatsAggregator
import com.cov.justdiary.service.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

/**
 * 足迹 dashboard 的状态。
 *
 * 统计只读 `day_key / start_time_utc / content_json` 三列；聚合在
 * `Dispatchers.Default` 上做，旧结果在重新聚合期间继续显示，布局变化只重组、不重算。
 */
class FootprintViewModel(private val container: AppContainer) : ViewModel() {

    data class State(
        val stats: WritingStats = EMPTY_STATS,
        val layout: FootprintLayout = FootprintLayoutDefaults.DEFAULT,
        val loaded: Boolean = false,
        val rebuilding: Boolean = false,
        /** 自定义卡片面板是否打开。 */
        val customizing: Boolean = false,
        /** 「恢复默认」二次确认。 */
        val resetPrompt: Boolean = false,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private var rebuildToken: Int = 0

    init {
        _state.value = _state.value.copy(layout = container.footprintLayout.load())
        load()
    }

    fun load() {
        if (_state.value.loaded) {
            reload()
            return
        }
        rebuild()
    }

    /** 数据或周起始变化后重新读库聚合。 */
    fun reload() = rebuild()

    private fun rebuild() {
        val token = ++rebuildToken
        val showProgress = _state.value.loaded
        _state.value = _state.value.copy(rebuilding = showProgress)
        viewModelScope.launch {
            val rows = runCatching { container.repository.statsRows() }
                .onFailure { Log.db.w("读取足迹数据失败：${it.message}") }
                .getOrDefault(emptyList())
            val today = LocalDate.now()
            val stats = withContext(Dispatchers.Default) {
                WritingStatsAggregator.aggregate(
                    rows = rows,
                    today = today,
                    zoneId = ZoneId.systemDefault(),
                    weekStart = container.settings.load().weekStart,
                )
            }
            if (token != rebuildToken) return@launch
            _state.value = _state.value.copy(
                stats = stats,
                loaded = true,
                rebuilding = false,
            )
        }
    }

    // ------------------------------------------------------------------ 布局

    fun setCustomizing(open: Boolean) {
        _state.value = _state.value.copy(customizing = open, resetPrompt = false)
    }

    fun toggleCard(id: FootprintCardId) {
        applyLayout(FootprintLayoutDefaults.toggle(_state.value.layout, id))
    }

    fun setCardSize(id: FootprintCardId, width: Int, height: Int) {
        applyLayout(FootprintLayoutDefaults.setSize(_state.value.layout, id, width, height))
    }

    /** 拖拽排序：把 [id] 放到 [targetId] 所在的槽位（松手时调用，立即落盘）。 */
    fun moveCardTo(id: FootprintCardId, targetId: FootprintCardId) {
        applyLayout(FootprintLayoutDefaults.moveTo(_state.value.layout, id, targetId))
    }

    fun requestReset() {
        _state.value = _state.value.copy(resetPrompt = true)
    }

    fun dismissReset() {
        _state.value = _state.value.copy(resetPrompt = false)
    }

    fun resetLayout() {
        applyLayout(FootprintLayoutDefaults.reset())
        _state.value = _state.value.copy(resetPrompt = false)
    }

    private fun applyLayout(layout: FootprintLayout) {
        val normalized = FootprintLayoutDefaults.sanitize(layout)
        container.footprintLayout.save(normalized)
        _state.value = _state.value.copy(layout = normalized)
    }

    companion object {
        /** 首帧骨架用的空统计（12 个月全 0，避免图表在加载时闪 "没有月份"）。 */
        val EMPTY_STATS: WritingStats = WritingStatsAggregator.aggregate(
            rows = emptyList(),
            today = LocalDate.now(),
            zoneId = ZoneId.systemDefault(),
        )

        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { FootprintViewModel(container) }
        }
    }
}
