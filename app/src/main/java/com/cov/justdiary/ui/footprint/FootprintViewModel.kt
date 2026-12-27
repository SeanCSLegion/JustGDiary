package com.cov.justdiary.ui.footprint

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cov.justdiary.app.AppContainer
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
 * `Dispatchers.Default` 上做，旧结果在重新聚合期间继续显示。页面布局固定，
 * ViewModel 不再持有任何布局/自定义状态。
 */
class FootprintViewModel(private val container: AppContainer) : ViewModel() {

    data class State(
        val stats: WritingStats = EMPTY_STATS,
        val loaded: Boolean = false,
        val rebuilding: Boolean = false,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private var rebuildToken: Int = 0

    init {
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

    companion object {
        /** 首帧用的空统计（12 个月全 0，避免图表在加载时闪 "没有月份"）。 */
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
