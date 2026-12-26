package com.cov.justdiary.ui.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.ui.components.diaryOutlinedTextFieldColors
import com.cov.justdiary.ui.components.DiaryHorizontalDivider
import com.cov.justdiary.data.SearchFilterItem
import com.cov.justdiary.data.SearchUiState
import com.cov.justdiary.data.TimeRangeKind
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.model.SearchResultItem
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.service.SearchUtil
import com.cov.justdiary.ui.adaptive.LocalAdaptiveLayout
import com.cov.justdiary.ui.components.CountBadge
import com.cov.justdiary.ui.components.DateRangeSheet
import com.cov.justdiary.ui.components.DiaryCard
import com.cov.justdiary.ui.components.EmptyState
import com.cov.justdiary.ui.components.InputPill
import com.cov.justdiary.ui.components.rememberFilterChipShapes
import com.cov.justdiary.ui.components.PageHeader
import com.cov.justdiary.ui.components.SkeletonRows
import com.cov.justdiary.ui.theme.Spacing
import com.cov.justdiary.ui.theme.rememberReduceMotion
import java.time.Instant
import java.time.LocalDate

/**
 * 搜索页（2.0）：删除地点筛选，重排搜索框 / 时间筛选 / 条件摘要 / 结果。
 *
 * 关键词行为与 1.5.8 保持一致：输入不查询，回车/搜索键提交为胶囊并立即查询；
 * 多词之间是"与"；已提交关键词可单独删除；「清除全部」清空关键词 + 时间。
 */
@Composable
fun SearchScreen(
    state: SearchUiState,
    filterItems: List<SearchFilterItem>,
    modifier: Modifier = Modifier,
    appLanguage: String = AppSettings.LANGUAGE_SYSTEM,
    onKeywordChange: (String) -> Unit = {},
    onCommitKeyword: () -> Unit = {},
    history: List<String> = emptyList(),
    onSelectHistory: (String) -> Unit = {},
    onClearHistory: () -> Unit = {},
    onRemoveKeyword: (String) -> Unit = {},
    onClearAll: () -> Unit = {},
    onTimeKindChange: (TimeRangeKind) -> Unit = {},
    onLoadMore: () -> Unit = {},
    onRetry: () -> Unit = {},
    onOpenDiary: (String) -> Unit = {},
    onApplyCustomRange: (from: String, to: String) -> Unit = { _, _ -> },
) {
    var showCustomRange by remember { mutableStateOf(false) }
    var searchFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val formats = remember(appLanguage) { DateFormats.forContext(context, appLanguage) }
    val split = LocalAdaptiveLayout.current.splitsMasterDetail

    if (showCustomRange) {
        DateRangeSheet(
            initialFrom = state.customRange?.from,
            initialTo = state.customRange?.to,
            onQuickPick = { kind -> onTimeKindChange(kind); showCustomRange = false },
            onApply = { from, to -> onApplyCustomRange(from, to); showCustomRange = false },
            onClear = { onTimeKindChange(TimeRangeKind.All); showCustomRange = false },
            onDismiss = { showCustomRange = false },
        )
    }

    val countLabel: String? = if (state.total > 0) resultCountLabel(state.total) else null

    @Composable
    fun countBadge() {
        val label = countLabel ?: return
        CountBadge(
            text = label,
            modifier = Modifier.semantics(mergeDescendants = true) {
                // 搜索结果是异步回来的：计数变化时让 TalkBack 礼貌播报一次。
                liveRegion = LiveRegionMode.Polite
            },
        )
    }

    @Composable
    fun searchField(modifier: Modifier = Modifier) {
        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            OutlinedTextField(
                colors = diaryOutlinedTextFieldColors(),
                value = state.keyword,
                onValueChange = onKeywordChange,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .onFocusChanged { searchFocused = it.isFocused },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                textStyle = MaterialTheme.typography.bodyLarge,
                placeholder = { Text(PLACEHOLDER) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.keyword.isNotEmpty()) {
                        IconButton(onClick = { onKeywordChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = CLEAR_LABEL)
                        }
                    }
                },
                keyboardActions = KeyboardActions(
                    onSearch = { onCommitKeyword() },
                    onDone = { onCommitKeyword() },
                    onGo = { onCommitKeyword() },
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            )
            if (searchFocused) {
                TextButton(
                    onClick = {
                        onKeywordChange("")
                        focusManager.clearFocus()
                    },
                ) { Text(CANCEL_LABEL) }
            }
        }
    }

    @Composable
    fun timeFilter(modifier: Modifier = Modifier) {
        // C3 试点：未选中 8dp → 选中 full → 按下 8dp；reduce motion 下三态同 8dp。
        // 必须用 shapes 重载并显式回传原 colors / horizontalArrangement，否则未选中会变 tonal
        // 颜色、带勾选图标的间距会变成 compact 版。
        val chipShapes = rememberFilterChipShapes()
        Row(
            modifier = modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            timeRangeOptions().forEach { (kind, label) ->
                FilterChip(
                    selected = state.timeKind == kind,
                    onClick = {
                        if (kind == TimeRangeKind.Custom) showCustomRange = true else onTimeKindChange(kind)
                    },
                    label = { Text(label) },
                    shapes = chipShapes,
                    colors = FilterChipDefaults.filterChipColors(),
                    horizontalArrangement = FilterChipDefaults.horizontalArrangement(),
                    leadingIcon = if (state.timeKind == kind) {
                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    } else {
                        null
                    },
                )
            }
        }
    }

    @Composable
    fun summaryRow(modifier: Modifier = Modifier) {
        val reduceMotion = rememberReduceMotion()
        AnimatedVisibility(
            visible = filterItems.isNotEmpty(),
            enter = if (reduceMotion) fadeIn(snap()) else fadeIn(),
            exit = if (reduceMotion) fadeOut(snap()) else fadeOut(),
            modifier = modifier,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    filterItems.forEach { item ->
                        InputPill(
                            text = item.label,
                            onRemove = {
                                when (item.kind) {
                                    SearchFilterItem.Kind.Keyword -> onRemoveKeyword(item.label)
                                    SearchFilterItem.Kind.Time -> onTimeKindChange(TimeRangeKind.All)
                                }
                            },
                        )
                    }
                }
                IconButton(onClick = onClearAll) {
                    Icon(Icons.Filled.Clear, contentDescription = CLEAR_ALL_LABEL)
                }
            }
        }
    }

    @Composable
    fun results(modifier: Modifier = Modifier) {
        Box(modifier = modifier.fillMaxSize()) {
            when {
                state.indexNotReady -> Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = PREPARING_LABEL,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LinearProgressIndicator(
                        modifier = Modifier
                            .padding(top = Spacing.md)
                            .width(160.dp),
                    )
                }

                state.loading && state.items.isEmpty() -> Column(modifier = Modifier.fillMaxSize()) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    SkeletonRows()
                }

                state.hasError -> EmptyState(
                    icon = Icons.Filled.Warning,
                    text = ERROR_LABEL,
                    hint = state.error,
                    actionLabel = RETRY_LABEL,
                    onAction = onRetry,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.TopCenter),
                )

                state.isEmpty && !state.hasAnyCondition -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = Spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (history.isNotEmpty()) {
                        RecentSearches(
                            history = history,
                            onSelect = onSelectHistory,
                            onClear = onClearHistory,
                            modifier = Modifier.padding(horizontal = Spacing.page),
                        )
                    }
                    EmptyState(
                        icon = Icons.Filled.Search,
                        text = START_TITLE,
                        hint = START_HINT,
                    )
                }

                state.isEmpty -> EmptyState(
                    icon = Icons.Filled.Search,
                    text = NO_RESULT_LABEL,
                    actionLabel = CLEAR_ALL_LABEL,
                    onAction = onClearAll,
                    modifier = Modifier.align(Alignment.TopCenter),
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = Spacing.xs, bottom = Spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    if (state.loading) {
                        item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
                    }
                    items(state.items, key = { it.id }) { result ->
                        SearchResultRow(
                            result = result,
                            formats = formats,
                            onClick = { onOpenDiary(result.dayKey) },
                        )
                    }
                    if (state.hasMore) {
                        item {
                            TextButton(
                                onClick = onLoadMore,
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(LOAD_MORE_LABEL) }
                        }
                    }
                }
            }
        }
    }

    if (split) {
        Row(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .width(340.dp)
                    .fillMaxHeight()
                    .padding(horizontal = Spacing.page, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                PageHeader(title = TITLE, trailing = { countBadge() })
                searchField()
                timeFilter()
                summaryRow()
            }
            DiaryHorizontalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp),
            )
            Box(modifier = Modifier.weight(1f).padding(horizontal = Spacing.page, vertical = Spacing.sm)) {
                results()
            }
        }
    } else {
        Column(modifier = modifier.fillMaxSize()) {
            PageHeader(title = TITLE, trailing = { countBadge() })
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.page),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                searchField()
                timeFilter()
                summaryRow()
            }
            DiaryHorizontalDivider(modifier = Modifier.padding(top = Spacing.sm))
            results(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Spacing.page, vertical = Spacing.sm),
            )
        }
    }
}

@Composable
private fun SearchResultRow(
    result: SearchResultItem,
    formats: DateFormats,
    onClick: () -> Unit,
) {
    val date = remember(result.dayKey) { runCatching { LocalDate.parse(result.dayKey) }.getOrNull() }
    val dateLabel = date?.let { formats.dateOnly(it) } ?: result.dayKey
    val timeLabel = remember(result.updatedUtc, formats) {
        formats.timeOf(Instant.ofEpochMilli(result.updatedUtc))
    }
    val description = remember(result) {
        val body = (if (result.snippet.isNotEmpty()) result.snippet else result.summary)
            .replace(SearchUtil.HIGHLIGHT_OPEN, "")
            .replace(SearchUtil.HIGHLIGHT_CLOSE, "")
            .trim()
        buildList {
            add(dateLabel)
            if (body.isNotEmpty()) add(body)
            add(timeLabel)
        }.joinToString(" · ")
    }

    DiaryCard(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.hitTarget),
        onClick = onClick,
        contentModifier = Modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.card),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    CountBadge(dateLabel, leading = Icons.Filled.DateRange)
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = result.summary,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = Spacing.sm),
                )
                if (result.snippet.isNotEmpty()) {
                    Text(
                        text = highlightSnippet(result.snippet),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = Spacing.xs),
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun highlightSnippet(snippet: String): AnnotatedString {
    if (!snippet.contains(SearchUtil.HIGHLIGHT_OPEN)) return AnnotatedString(snippet)
    val background = MaterialTheme.colorScheme.primaryContainer
    val segments = SearchUtil.highlightSnippet(snippet)
    return buildAnnotatedString {
        segments.forEach { segment ->
            if (segment.hit) {
                withStyle(SpanStyle(background = background)) { append(segment.text) }
            } else {
                append(segment.text)
            }
        }
    }
}

@Composable
private fun resultCountLabel(total: Int): String =
    stringResource(R.string.search_result_days, total)

@Composable
private fun timeRangeOptions(): List<Pair<TimeRangeKind, String>> = listOf(
    TimeRangeKind.All to stringResource(R.string.search_all_time),
    TimeRangeKind.ThisWeek to stringResource(R.string.search_time_week),
    TimeRangeKind.ThisMonth to stringResource(R.string.search_time_month),
    TimeRangeKind.ThisYear to stringResource(R.string.search_time_year),
    TimeRangeKind.Custom to stringResource(R.string.search_time_custom),
)

private val TITLE: String
    @Composable get() = stringResource(R.string.search_title)
private val PLACEHOLDER: String
    @Composable get() = stringResource(R.string.search_placeholder)
private val CLEAR_LABEL: String
    @Composable get() = stringResource(R.string.search_time_clear)
private val CLEAR_ALL_LABEL: String
    @Composable get() = stringResource(R.string.search_clear_all)
private val ERROR_LABEL: String
    @Composable get() = stringResource(R.string.search_error)
private val RETRY_LABEL: String
    @Composable get() = stringResource(R.string.search_retry)
private val PREPARING_LABEL: String
    @Composable get() = stringResource(R.string.search_preparing)
private val START_TITLE: String
    @Composable get() = stringResource(R.string.search_start_title)
private val START_HINT: String
    @Composable get() = stringResource(R.string.search_start_hint)
private val NO_RESULT_LABEL: String
    @Composable get() = stringResource(R.string.search_no_result)
private val LOAD_MORE_LABEL: String
    @Composable get() = stringResource(R.string.search_load_more)
private val CANCEL_LABEL: String
    @Composable get() = stringResource(R.string.cancel)

@Composable
private fun RecentSearches(
    history: List<String>,
    onSelect: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.search_history_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onClear) {
                Text(stringResource(R.string.search_history_clear))
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            history.forEach { word ->
                FilterChip(
                    selected = false,
                    onClick = { onSelect(word) },
                    label = { Text(word) },
                )
            }
        }
    }
}
