@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.cov.justdiary.ui.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.data.SearchFilterItem
import com.cov.justdiary.data.SearchUiState
import com.cov.justdiary.data.TimeRangeKind
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.model.SearchResultItem
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.service.SearchUtil
import com.cov.justdiary.ui.adaptive.LocalAdaptiveLayout
import com.cov.justdiary.ui.components.AppIcons
import com.cov.justdiary.ui.components.CountBadge
import com.cov.justdiary.ui.components.DateRangeSheet
import com.cov.justdiary.ui.components.DiaryCard
import com.cov.justdiary.ui.components.ExpressiveHeroShape
import com.cov.justdiary.ui.components.FilterChipOption
import com.cov.justdiary.ui.components.HiddenPageHeading
import com.cov.justdiary.ui.components.InputPill
import com.cov.justdiary.ui.components.LocalBottomDockClearance
import com.cov.justdiary.ui.components.PageHeroContent
import com.cov.justdiary.ui.components.PageHeroTopBarTitle
import com.cov.justdiary.ui.components.QuietCard
import com.cov.justdiary.ui.components.expressiveHeroBrush
import com.cov.justdiary.ui.components.rememberFilterChipShapes
import com.cov.justdiary.ui.components.rememberPrimaryCtaButtonShapes
import com.cov.justdiary.ui.theme.JustDiaryEasing
import com.cov.justdiary.ui.theme.JustDiaryElevation
import com.cov.justdiary.ui.theme.JustDiaryExpressiveType
import com.cov.justdiary.ui.theme.JustDiaryMotion
import com.cov.justdiary.ui.theme.LocalIncreasedContrast
import com.cov.justdiary.ui.theme.LocalJustDiaryColors
import com.cov.justdiary.ui.theme.LocalJustDiaryExpressiveColors
import com.cov.justdiary.ui.theme.Spacing
import com.cov.justdiary.ui.theme.rememberReduceMotion
import java.time.Instant
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * 搜索页：SearchHero 入口 → 紧凑搜索模式。
 *
 * 查询语义与 2.x 完全一致：输入只更新 `keyword`，IME 搜索键才提交；多个关键词是 AND；
 * 时间筛选立即生效；最近搜索只保存已提交关键词；FTS / 分页 / 旧结果取消逻辑在
 * ViewModel 与 data 层保持不动。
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
    /** 预览/测试用的聚焦入口；不改变生产默认的未聚焦状态。 */
    searchFieldFocusRequester: FocusRequester? = null,
) {
    var showCustomRange by remember { mutableStateOf(false) }
    var searchFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val formats = remember(appLanguage) { DateFormats.forContext(context, appLanguage) }
    val split = LocalAdaptiveLayout.current.splitsMasterDetail
    val largeText = LocalDensity.current.fontScale >= 1.5f
    val expressive = LocalJustDiaryExpressiveColors.current
    val reduceMotion = rememberReduceMotion()
    val topInset = WindowInsets.safeDrawing
        .only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()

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

    val expanded = !split &&
        !state.hasAnyCondition &&
        state.keyword.isEmpty() &&
        !searchFocused &&
        !largeText
    val stackedCancel = largeText || LocalConfiguration.current.screenWidthDp < 320
    // Search 的 PageSun 与设置 / 足迹共用一次性入场：首次真正露出 Hero 时播放，
    // 同一页面内之后反复聚焦 / 清空、收放顶栏不再重播。
    var pageSunEntryEnabled by remember { mutableStateOf(expanded) }
    LaunchedEffect(expanded) {
        if (expanded) pageSunEntryEnabled = true
    }
    val headerExpansion by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else JustDiaryMotion.DefaultMs,
            easing = JustDiaryEasing.Standard,
        ),
        label = "search-header-expansion",
    )

    val showCount = state.total > 0 &&
        state.items.isNotEmpty() &&
        !state.hasError &&
        !state.indexNotReady &&
        !(state.loading && state.items.isEmpty())

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(expressive.page),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SearchHeader(
                title = stringResource(R.string.search_title),
                placeholder = stringResource(R.string.search_placeholder),
                clearLabel = stringResource(R.string.search_time_clear),
                cancelLabel = stringResource(R.string.cancel),
                state = state,
                expanded = expanded,
                split = split,
                searchFocused = searchFocused,
                onFocusChanged = { searchFocused = it },
                stackedCancel = stackedCancel,
                topInset = topInset,
                headerExpansion = headerExpansion,
                pageSunEntryEnabled = pageSunEntryEnabled,
                onKeywordChange = onKeywordChange,
                onCommitKeyword = onCommitKeyword,
                onCancel = {
                    onKeywordChange("")
                    focusManager.clearFocus()
                },
                focusRequester = searchFieldFocusRequester,
            )

            if (split) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .width(320.dp)
                            .fillMaxHeight()
                            .testTag("search_filter_column")
                            .padding(start = Spacing.page, end = 8.dp),
                    ) {
                        SearchFilterCard(
                            state = state,
                            filterItems = filterItems,
                            wrap = true,
                            largeText = largeText,
                            reduceMotion = reduceMotion,
                            onTimeKindChange = onTimeKindChange,
                            onShowCustomRange = { showCustomRange = true },
                            onRemoveKeyword = onRemoveKeyword,
                            onClearAll = onClearAll,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(start = 8.dp, end = Spacing.page),
                    ) {
                        if (state.hasAnyCondition) {
                            SearchResultsHeader(
                                state = state,
                                showCount = showCount,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(Spacing.md))
                        }
                        SearchResultsBody(
                            state = state,
                            history = history,
                            formats = formats,
                            onSelectHistory = onSelectHistory,
                            onClearHistory = onClearHistory,
                            onClearAll = onClearAll,
                            onRetry = onRetry,
                            onLoadMore = onLoadMore,
                            onOpenDiary = onOpenDiary,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.page)) {
                        SearchFilterCard(
                            state = state,
                            filterItems = filterItems,
                            wrap = largeText,
                            largeText = largeText,
                            reduceMotion = reduceMotion,
                            onTimeKindChange = onTimeKindChange,
                            onShowCustomRange = { showCustomRange = true },
                            onRemoveKeyword = onRemoveKeyword,
                            onClearAll = onClearAll,
                        )
                    }
                    Spacer(Modifier.height(Spacing.lg))
                    if (state.hasAnyCondition) {
                        SearchResultsHeader(
                            state = state,
                            showCount = showCount,
                            modifier = Modifier.padding(horizontal = Spacing.page),
                        )
                        Spacer(Modifier.height(Spacing.md))
                    }
                    SearchResultsBody(
                        state = state,
                        history = history,
                        formats = formats,
                        onSelectHistory = onSelectHistory,
                        onClearHistory = onClearHistory,
                        onClearAll = onClearAll,
                        onRetry = onRetry,
                        onLoadMore = onLoadMore,
                        onOpenDiary = onOpenDiary,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.page),
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchHeader(
    title: String,
    placeholder: String,
    clearLabel: String,
    cancelLabel: String,
    state: SearchUiState,
    expanded: Boolean,
    split: Boolean,
    searchFocused: Boolean,
    onFocusChanged: (Boolean) -> Unit,
    stackedCancel: Boolean,
    topInset: androidx.compose.ui.unit.Dp,
    headerExpansion: Float,
    pageSunEntryEnabled: Boolean,
    onKeywordChange: (String) -> Unit,
    onCommitKeyword: () -> Unit,
    onCancel: () -> Unit,
    focusRequester: FocusRequester?,
) {
    val reduceMotion = rememberReduceMotion()
    val compactBarHeightTarget = topInset + 82.dp +
        if (stackedCancel && searchFocused) 52.dp else 0.dp
    val compactBarHeight by animateDpAsState(
        targetValue = compactBarHeightTarget,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else JustDiaryMotion.DefaultMs,
            easing = JustDiaryEasing.Standard,
        ),
        label = "search-compact-bar-height",
    )
    val compactTitle = stringResource(R.string.search_title)
    Layout(
        modifier = Modifier.fillMaxWidth().testTag("search_header"),
        content = {
            if (split) {
                WideSearchTopBar(
                    title = compactTitle,
                    topInset = topInset,
                    height = compactBarHeight,
                )
            } else {
                SearchHeroSurface(
                    title = title,
                    tagline = stringResource(R.string.search_tagline),
                    topInset = topInset,
                    compactBarHeight = compactBarHeight,
                    expanded = expanded,
                    expansion = headerExpansion,
                    animatePageSun = pageSunEntryEnabled,
                )
            }
            SearchFieldRow(
                value = state.keyword,
                placeholder = placeholder,
                clearLabel = clearLabel,
                cancelLabel = cancelLabel,
                focused = searchFocused,
                wide = split,
                stackedCancel = stackedCancel,
                onValueChange = onKeywordChange,
                onFocusChanged = onFocusChanged,
                onCommit = onCommitKeyword,
                onClear = { onKeywordChange("") },
                onCancel = onCancel,
                focusRequester = focusRequester,
                modifier = Modifier.fillMaxWidth().testTag("search_field_row"),
            )
            if (!split && !expanded) {
                HiddenPageHeading(title = compactTitle)
            } else {
                Spacer(Modifier)
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val childConstraints = Constraints(minWidth = width, maxWidth = width)
        val hero = measurables[0].measure(childConstraints)
        val field = measurables[1].measure(childConstraints)
        val compactTop = topInset.roundToPx()
        val compactFieldTop = compactTop + 4.dp.roundToPx()
        val gap = Spacing.lg.roundToPx()
        val expandedFieldTop = if (split) compactFieldTop else hero.height + gap
        val progress = if (split) 0f else headerExpansion
        val fieldTop = (compactFieldTop + (expandedFieldTop - compactFieldTop) * progress)
            .roundToInt()
        val headerHeight = maxOf(hero.height, fieldTop + field.height + gap)
        val heading = measurables[2].measure(Constraints())
        layout(width, headerHeight) {
            hero.placeRelative(0, 0)
            field.placeRelative(0, fieldTop)
            heading.placeRelative(0, compactTop)
        }
    }
}

/**
 * 搜索页的共享 Hero 高度来源：[PageHeroContent] 按当前宽度 / 字体 / 顶栏 inset 自然测量，
 * 渐变背景随 Hero 收放插值，并始终裁剪到 Hero 形状内。展开态高度与设置 / 足迹完全同源。
 */
@Composable
private fun SearchHeroSurface(
    title: String,
    tagline: String,
    topInset: androidx.compose.ui.unit.Dp,
    compactBarHeight: androidx.compose.ui.unit.Dp,
    expanded: Boolean,
    expansion: Float,
    animatePageSun: Boolean,
) {
    Layout(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ExpressiveHeroShape)
            .background(expressiveHeroBrush())
            .testTag("search_hero_surface"),
        content = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_hero_visual")
                    .graphicsLayer { alpha = expansion }
                    .then(
                        if (expanded) {
                            Modifier
                        } else {
                            Modifier.clearAndSetSemantics {}
                        },
                    ),
            ) {
                PageHeroContent(
                    title = title,
                    tagline = tagline,
                    brandIcon = Icons.Filled.Search,
                    topInset = topInset,
                    animatePageSun = animatePageSun,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (expanded) Modifier.testTag("search_hero") else Modifier),
                )
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val hero = measurables.first().measure(Constraints(minWidth = width, maxWidth = width))
        val compactHeight = compactBarHeight.roundToPx()
        val height = (compactHeight + (hero.height - compactHeight) * expansion)
            .roundToInt()
            .coerceAtLeast(0)
        layout(width, height) {
            hero.placeRelative(0, 0)
        }
    }
}

@Composable
private fun WideSearchTopBar(
    title: String,
    topInset: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(ExpressiveHeroShape)
            .background(expressiveHeroBrush()),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(top = topInset),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                PageHeroTopBarTitle(
                    title = title,
                    modifier = Modifier
                        .padding(start = Spacing.page)
                        .testTag("search_top_bar_title"),
                )
            }
        }
    }
}

@Composable
private fun SearchFieldRow(
    value: String,
    placeholder: String,
    clearLabel: String,
    cancelLabel: String,
    focused: Boolean,
    wide: Boolean,
    stackedCancel: Boolean,
    onValueChange: (String) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onCommit: () -> Unit,
    onClear: () -> Unit,
    onCancel: () -> Unit,
    focusRequester: FocusRequester?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(horizontal = Spacing.page),
        verticalAlignment = Alignment.Top,
    ) {
        // 宽屏顶部 bar：左侧保留标题位置，搜索框仍与单列使用同一个字段组件。
        Spacer(modifier = Modifier.width(if (wide) 120.dp else 0.dp))
        if (stackedCancel) {
            Column(modifier = Modifier.weight(1f)) {
                SearchField(
                    value = value,
                    placeholder = placeholder,
                    clearLabel = clearLabel,
                    focused = focused,
                    onValueChange = onValueChange,
                    onFocusChanged = onFocusChanged,
                    onCommit = onCommit,
                    onClear = onClear,
                    focusRequester = focusRequester,
                )
                if (focused) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        SearchCancelAction(cancelLabel = cancelLabel, onCancel = onCancel)
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchField(
                    value = value,
                    placeholder = placeholder,
                    clearLabel = clearLabel,
                    focused = focused,
                    onValueChange = onValueChange,
                    onFocusChanged = onFocusChanged,
                    onCommit = onCommit,
                    onClear = onClear,
                    focusRequester = focusRequester,
                    modifier = Modifier.weight(1f),
                )
                if (focused) {
                    SearchCancelAction(cancelLabel = cancelLabel, onCancel = onCancel)
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    value: String,
    placeholder: String,
    clearLabel: String,
    focused: Boolean,
    onValueChange: (String) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onCommit: () -> Unit,
    onClear: () -> Unit,
    focusRequester: FocusRequester?,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val expressive = LocalJustDiaryExpressiveColors.current
    val increasedContrast = LocalIncreasedContrast.current
    val justDiaryColors = LocalJustDiaryColors.current
    val border = when {
        focused -> BorderStroke(2.dp, scheme.primary)
        increasedContrast -> BorderStroke(1.5.dp, justDiaryColors.contentBorderStrong)
        else -> null
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .testTag("search_field"),
        shape = MaterialTheme.shapes.extraLarge,
        color = expressive.quietCard,
        contentColor = scheme.onSurface,
        border = border,
        shadowElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.large)
                    .background(scheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = scheme.onPrimaryContainer,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                        if (focusRequester != null) {
                            Modifier.focusRequester(focusRequester)
                        } else {
                            Modifier
                        },
                    )
                    .onFocusChanged { onFocusChanged(it.isFocused) }
                    .semantics { contentDescription = placeholder },
                singleLine = true,
                textStyle = JustDiaryExpressiveType.fieldText().copy(color = scheme.onSurface),
                cursorBrush = SolidColor(scheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { onCommit() },
                    onDone = { onCommit() },
                    onGo = { onCommit() },
                ),
                decorationBox = { innerTextField ->
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = JustDiaryExpressiveType.fieldText(),
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clearAndSetSemantics {},
                            )
                        }
                        innerTextField()
                    }
                },
            )
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(scheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = clearLabel,
                            modifier = Modifier.size(18.dp),
                            tint = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchCancelAction(
    cancelLabel: String,
    onCancel: () -> Unit,
) {
    Surface(
        onClick = onCancel,
        modifier = Modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Box(
            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = cancelLabel, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun SearchFilterCard(
    state: SearchUiState,
    filterItems: List<SearchFilterItem>,
    wrap: Boolean,
    largeText: Boolean,
    reduceMotion: Boolean,
    onTimeKindChange: (TimeRangeKind) -> Unit,
    onShowCustomRange: () -> Unit,
    onRemoveKeyword: (String) -> Unit,
    onClearAll: () -> Unit,
) {
    val chipShapes = rememberFilterChipShapes()
    val selectedContainer = MaterialTheme.colorScheme.tertiaryContainer
    val selectedContent = MaterialTheme.colorScheme.onTertiaryContainer
    val conditionsEnter = if (reduceMotion) {
        EnterTransition.None
    } else {
        expandVertically(expandFrom = Alignment.Top, animationSpec = tween(JustDiaryMotion.DefaultMs)) +
            fadeIn(animationSpec = tween(JustDiaryMotion.DefaultMs))
    }
    val conditionsExit = if (reduceMotion) {
        ExitTransition.None
    } else {
        shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = tween(JustDiaryMotion.DefaultMs)) +
            fadeOut(animationSpec = tween(JustDiaryMotion.DefaultMs))
    }
    QuietCard(
        modifier = Modifier.fillMaxWidth().testTag("search_filter_card"),
        contentPadding = PaddingValues(12.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val chipContent: @Composable () -> Unit = {
                timeRangeOptions().forEach { (kind, label) ->
                    FilterChipOption(
                        label = label,
                        selected = state.timeKind == kind,
                        onClick = {
                            if (kind == TimeRangeKind.Custom) onShowCustomRange() else onTimeKindChange(kind)
                        },
                        showCheck = true,
                        chipShapes = chipShapes,
                        selectedContainerColor = selectedContainer,
                        selectedContentColor = selectedContent,
                    )
                }
            }
            if (wrap) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) { chipContent() }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) { chipContent() }
            }
            AnimatedVisibility(
                visible = filterItems.isNotEmpty(),
                enter = conditionsEnter,
                exit = conditionsExit,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    )
                    if (largeText) {
                        Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                            ConditionPills(
                                filterItems = filterItems,
                                wrap = true,
                                onRemoveKeyword = onRemoveKeyword,
                                onTimeKindChange = onTimeKindChange,
                            )
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                ClearAllFiltersAction(onClearAll = onClearAll)
                            }
                        }
                    } else if (wrap) {
                        Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                            ConditionPills(
                                filterItems = filterItems,
                                wrap = true,
                                onRemoveKeyword = onRemoveKeyword,
                                onTimeKindChange = onTimeKindChange,
                            )
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                ClearAllFiltersAction(onClearAll = onClearAll)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                ConditionPills(
                                    filterItems = filterItems,
                                    wrap = false,
                                    onRemoveKeyword = onRemoveKeyword,
                                    onTimeKindChange = onTimeKindChange,
                                )
                            }
                            ClearAllFiltersAction(onClearAll = onClearAll)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConditionPills(
    filterItems: List<SearchFilterItem>,
    wrap: Boolean,
    onRemoveKeyword: (String) -> Unit,
    onTimeKindChange: (TimeRangeKind) -> Unit,
) {
    val pills: @Composable () -> Unit = {
        filterItems.forEach { item ->
            InputPill(
                text = item.label,
                onRemove = {
                    when (item.kind) {
                        SearchFilterItem.Kind.Keyword -> onRemoveKeyword(item.label)
                        SearchFilterItem.Kind.Time -> onTimeKindChange(TimeRangeKind.All)
                    }
                },
                containerColor = when (item.kind) {
                    SearchFilterItem.Kind.Keyword -> MaterialTheme.colorScheme.primaryContainer
                    SearchFilterItem.Kind.Time -> MaterialTheme.colorScheme.tertiaryContainer
                },
                contentColor = when (item.kind) {
                    SearchFilterItem.Kind.Keyword -> MaterialTheme.colorScheme.onPrimaryContainer
                    SearchFilterItem.Kind.Time -> MaterialTheme.colorScheme.onTertiaryContainer
                },
            )
        }
    }
    if (wrap) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) { pills() }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) { pills() }
    }
}

@Composable
private fun ClearAllFiltersAction(onClearAll: () -> Unit) {
    TextButton(
        onClick = onClearAll,
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Text(stringResource(R.string.search_clear_all))
    }
}

@Composable
private fun SearchResultsHeader(
    state: SearchUiState,
    showCount: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp)
            .testTag("search_results_header"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.search_results_title),
            modifier = Modifier.semantics { heading() },
            style = JustDiaryExpressiveType.sectionLabel(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (showCount) {
            CountBadge(
                text = stringResource(R.string.search_result_days, state.total),
                modifier = Modifier.semantics(mergeDescendants = true) {
                    // 搜索结果是异步回来的：计数变化时让 TalkBack 礼貌播报一次。
                    liveRegion = LiveRegionMode.Polite
                },
            )
        }
    }
}

@Composable
private fun SearchResultsBody(
    state: SearchUiState,
    history: List<String>,
    formats: DateFormats,
    onSelectHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onClearAll: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenDiary: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val bottomDockClearance = LocalBottomDockClearance.current
    LazyColumn(
        state = listState,
        modifier = modifier,
        // 搜索框 / 筛选卡 / 搜索区域之间由页面顶层统一留 16dp；列表内部不再叠顶部 padding。
        contentPadding = PaddingValues(top = 0.dp, bottom = bottomDockClearance + 24.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        if (!state.hasAnyCondition) {
            if (history.isNotEmpty()) {
                item(key = "search-history") {
                    RecentSearchesCard(
                        history = history,
                        onSelect = onSelectHistory,
                        onClear = onClearHistory,
                    )
                }
            }
            item(key = "search-start") {
                StartGuideCard()
            }
        } else {
            when {
                state.indexNotReady -> item(key = "search-preparing") { PreparingCard() }
                state.loading && state.items.isEmpty() -> {
                    item(key = "search-loading-progress") {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(3.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                    }
                    items(count = 2, key = { "search-skeleton-$it" }) { SearchSkeletonCard() }
                }

                state.hasError -> item(key = "search-error") {
                    SearchErrorCard(message = state.error ?: "", onRetry = onRetry)
                }

                state.isEmpty -> item(key = "search-empty") {
                    SearchNoResultCard(onClearAll = onClearAll)
                }

                else -> {
                    if (state.loading) {
                        item(key = "search-loading-more") {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().height(3.dp),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            )
                        }
                    }
                    items(state.items, key = { it.id }) { result ->
                        SearchResultRow(
                            result = result,
                            formats = formats,
                            onClick = { onOpenDiary(result.dayKey) },
                        )
                    }
                    if (state.hasMore) {
                        item(key = "search-load-more") {
                            LoadMoreButton(onLoadMore = onLoadMore)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentSearchesCard(
    history: List<String>,
    onSelect: (String) -> Unit,
    onClear: () -> Unit,
) {
    QuietCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.search_history_title),
                    style = JustDiaryExpressiveType.sectionLabel(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = onClear,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.search_history_clear))
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                history.forEach { word ->
                    val palette = MaterialTheme.colorScheme
                    AssistChip(
                        onClick = { onSelect(word) },
                        label = {
                            Text(
                                text = word,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        leadingIcon = {
                            Icon(
                                imageVector = AppIcons.History,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        shape = CircleShape,
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = palette.surfaceContainerHigh,
                            labelColor = palette.primary,
                            leadingIconContentColor = palette.primary,
                        ),
                        border = if (LocalIncreasedContrast.current) {
                            BorderStroke(
                                JustDiaryElevation.borderWidthStrong,
                                LocalJustDiaryColors.current.contentBorderStrong,
                            )
                        } else {
                            null
                        },
                        elevation = AssistChipDefaults.assistChipElevation(
                            elevation = 0.dp,
                            pressedElevation = 0.dp,
                            focusedElevation = 0.dp,
                            hoveredElevation = 0.dp,
                            draggedElevation = 0.dp,
                            disabledElevation = 0.dp,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun StartGuideCard() {
    QuietCard(
        modifier = Modifier.fillMaxWidth().testTag("search_start_card"),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text(
                text = stringResource(R.string.search_start_title),
                style = JustDiaryExpressiveType.listTitle(),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.search_start_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PreparingCard() {
    QuietCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StateMedallion(
                icon = AppIcons.ManageSearch,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = stringResource(R.string.search_preparing),
                modifier = Modifier.semantics { heading() },
                style = JustDiaryExpressiveType.dialogTitle(),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
        }
    }
}

@Composable
private fun SearchNoResultCard(onClearAll: () -> Unit) {
    SearchStateCard(
        icon = AppIcons.SearchOff,
        iconContainer = MaterialTheme.colorScheme.surfaceContainerHigh,
        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
        title = stringResource(R.string.search_no_result),
        body = stringResource(R.string.search_no_result_hint),
        actionLabel = stringResource(R.string.search_clear_all),
        onAction = onClearAll,
    )
}

@Composable
private fun SearchErrorCard(message: String, onRetry: () -> Unit) {
    SearchStateCard(
        icon = AppIcons.Error,
        iconContainer = MaterialTheme.colorScheme.errorContainer,
        iconTint = MaterialTheme.colorScheme.onErrorContainer,
        title = stringResource(R.string.search_error),
        body = message,
        actionLabel = stringResource(R.string.search_retry),
        onAction = onRetry,
    )
}

@Composable
private fun SearchStateCard(
    icon: ImageVector,
    iconContainer: androidx.compose.ui.graphics.Color,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String,
    body: String?,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val shapes = rememberPrimaryCtaButtonShapes()
    QuietCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StateMedallion(icon = icon, containerColor = iconContainer, contentColor = iconTint)
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = JustDiaryExpressiveType.dialogTitle(),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            if (!body.isNullOrBlank()) {
                Text(
                    text = body,
                    style = JustDiaryExpressiveType.sheetBody(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 300.dp),
                )
            }
            Button(
                onClick = onAction,
                shapes = shapes,
                modifier = Modifier.heightIn(min = 48.dp),
                contentPadding = ButtonDefaults.ContentPadding,
            ) {
                Text(
                    text = actionLabel,
                    style = JustDiaryExpressiveType.buttonLabel(),
                )
            }
        }
    }
}

@Composable
private fun StateMedallion(
    icon: ImageVector,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(28.dp),
            tint = contentColor,
        )
    }
}

@Composable
private fun SearchSkeletonCard() {
    QuietCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SkeletonBlock(width = 96.dp, height = 20.dp, shape = CircleShape)
            SkeletonBlock(widthFraction = 0.72f, height = 18.dp)
            SkeletonBlock(widthFraction = 1f, height = 14.dp)
            SkeletonBlock(widthFraction = 0.62f, height = 14.dp)
        }
    }
}

@Composable
private fun SkeletonBlock(
    width: androidx.compose.ui.unit.Dp? = null,
    widthFraction: Float = 1f,
    height: androidx.compose.ui.unit.Dp,
    shape: androidx.compose.ui.graphics.Shape = MaterialTheme.shapes.small,
) {
    val base = Modifier
        .let { if (width != null) it.width(width) else it.fillMaxWidth(widthFraction) }
        .height(height)
        .clip(shape)
        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    Box(modifier = base)
}

@Composable
private fun LoadMoreButton(onLoadMore: () -> Unit) {
    val shapes = rememberPrimaryCtaButtonShapes()
    Button(
        onClick = onLoadMore,
        shapes = shapes,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.primary,
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
        contentPadding = ButtonDefaults.ContentPadding,
    ) {
        Text(
            text = stringResource(R.string.search_load_more),
            style = JustDiaryExpressiveType.buttonLabel(),
        )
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
    val description = remember(result, dateLabel, timeLabel) {
        val cleanSnippet = result.snippet
            .replace(SearchUtil.HIGHLIGHT_OPEN, "")
            .replace(SearchUtil.HIGHLIGHT_CLOSE, "")
            .trim()
        buildList {
            add(dateLabel)
            if (result.summary.isNotBlank()) add(result.summary.trim())
            if (cleanSnippet.isNotEmpty() && cleanSnippet != result.summary.trim()) add(cleanSnippet)
            add(timeLabel)
        }.joinToString(" · ")
    }

    DiaryCard(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.hitTarget)
            .testTag("search_result_${result.id}"),
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = LocalJustDiaryExpressiveColors.current.quietCard,
        contentPadding = PaddingValues(16.dp),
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
                    CountBadge(
                        text = dateLabel,
                        leading = AppIcons.CalendarMonth,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = result.summary,
                    style = JustDiaryExpressiveType.listTitle(),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = Spacing.sm),
                )
                if (result.snippet.isNotEmpty()) {
                    Text(
                        text = highlightSnippet(result.snippet),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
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
internal fun highlightSnippet(snippet: String): AnnotatedString {
    if (!snippet.contains(SearchUtil.HIGHLIGHT_OPEN)) return AnnotatedString(snippet)
    val scheme = MaterialTheme.colorScheme
    val increasedContrast = LocalIncreasedContrast.current
    val segments = SearchUtil.highlightSnippet(snippet)
    return buildAnnotatedString {
        segments.forEach { segment ->
            if (segment.hit) {
                withStyle(
                    SpanStyle(
                        background = scheme.secondaryContainer,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (increasedContrast) TextDecoration.Underline else null,
                    ),
                ) { append(segment.text) }
            } else {
                append(segment.text)
            }
        }
    }
}

@Composable
private fun timeRangeOptions(): List<Pair<TimeRangeKind, String>> = listOf(
    TimeRangeKind.All to stringResource(R.string.search_all_time),
    TimeRangeKind.ThisWeek to stringResource(R.string.search_time_week),
    TimeRangeKind.ThisMonth to stringResource(R.string.search_time_month),
    TimeRangeKind.ThisYear to stringResource(R.string.search_time_year),
    TimeRangeKind.Custom to stringResource(R.string.search_time_custom),
)
