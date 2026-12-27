package com.cov.justdiary.ui.screenshot

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.tools.screenshot.PreviewTest
import com.cov.justdiary.data.SearchFilterItem
import com.cov.justdiary.data.SearchUiState
import com.cov.justdiary.data.TimeRangeKind
import com.cov.justdiary.data.MonthBucket
import com.cov.justdiary.data.MonthlyBest
import com.cov.justdiary.data.DiaryTopBarState
import com.cov.justdiary.data.WritingStats
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.ContentPartStyle
import com.cov.justdiary.model.DateUtil
import com.cov.justdiary.model.EditBlock
import com.cov.justdiary.model.SearchResultItem
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.ui.adaptive.AdaptiveLayout
import com.cov.justdiary.ui.adaptive.LocalAdaptiveLayout
import com.cov.justdiary.ui.components.DateRangeSheet
import com.cov.justdiary.ui.diary.DiaryFormatBar
import com.cov.justdiary.ui.diary.DiaryReadScreen
import com.cov.justdiary.ui.diary.DiaryTopBar
import com.cov.justdiary.ui.diary.EditorBlockStyle
import com.cov.justdiary.ui.diary.InlineFlags
import com.cov.justdiary.ui.diary.ReadBlock
import com.cov.justdiary.ui.footprint.FootprintScreen
import com.cov.justdiary.ui.home.CalendarLayout
import com.cov.justdiary.ui.home.DayPanel
import com.cov.justdiary.ui.home.HomeTopBar
import com.cov.justdiary.ui.home.HomeViewMode
import com.cov.justdiary.ui.home.MonthPinnedHeader
import com.cov.justdiary.ui.search.SearchScreen
import com.cov.justdiary.ui.theme.JustDiaryColors
import com.cov.justdiary.ui.theme.JustDiaryTheme
import com.cov.justdiary.ui.theme.LocalIncreasedContrast
import com.cov.justdiary.ui.theme.LocalJustDiaryColors
import com.cov.justdiary.ui.theme.LocalJustDiaryExpressiveColors
import com.cov.justdiary.ui.theme.LocalReduceMotion
import java.time.LocalDate

/**
 * B2 expanded static screenshot baseline: real screens/sections from the app rendered with
 * fake, purely in-memory state. No ViewModel, database, network, permission, Activity or
 * navigation dependency; no production composable is modified for screenshots.
 *
 * Every preview fixes dynamicColor=false, locale="en-rUS", width/height and fontScale in its
 * @Preview annotation. The AdaptiveLayout is pinned to the same width/height so width-based
 * branches (content column, search split) match the captured viewport.
 */
@Composable
internal fun PreviewFrame(
    dark: Boolean,
    widthDp: Int,
    heightDp: Int,
    highContrast: Boolean = false,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    JustDiaryTheme(
        themeMode = if (dark) AppSettings.THEME_DARK else AppSettings.THEME_LIGHT,
        dynamicColor = false,
    ) {
        val increasedContrast = LocalIncreasedContrast.current || highContrast
        val justDiaryColors = if (highContrast) {
            JustDiaryColors.from(MaterialTheme.colorScheme, increasedContrast = true)
        } else {
            LocalJustDiaryColors.current
        }
        CompositionLocalProvider(
            LocalIncreasedContrast provides increasedContrast,
            LocalJustDiaryColors provides justDiaryColors,
            // 只在 preview 里强制打开；与生产 `rememberReduceMotion()` 的 `LocalReduceMotion` 同一入口。
            LocalReduceMotion provides (reduceMotion || LocalReduceMotion.current),
            LocalAdaptiveLayout provides AdaptiveLayout(
                width = widthDp.toFloat(),
                height = heightDp.toFloat(),
            ),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.surface,
                content = content,
            )
        }
    }
}

// ---------------------------------------------------------------------- DiaryReadScreen

internal val previewReadBlocks = listOf(
    ReadBlock(
        id = 1L,
        startTimeUtc = 1_790_000_000_000L,
        timeLabel = "09:41",
        parts = listOf(
            ContentPart(
                style = ContentPartStyle.title,
                text = "A quiet morning in the old town",
            ),
            ContentPart(
                style = ContentPartStyle.body,
                text = "The streets were still cool when I stepped out. I bought a warm bun from " +
                    "the corner shop and walked slowly toward the river, listening to the city " +
                    "wake up around me. This sentence is intentionally long so the baseline " +
                    "captures wrapping, line height and trailing space at the reading width.",
            ),
            ContentPart(
                style = ContentPartStyle.heading,
                text = "What stayed with me",
            ),
            ContentPart(
                style = ContentPartStyle.body,
                text = "A slow start made room for better thoughts. I want to remember the light " +
                    "on the water and the sound of the bakery shutters opening.",
            ),
            ContentPart(
                style = ContentPartStyle.quote,
                text = "Slow mornings make room for better thoughts.",
            ),
            ContentPart(
                style = ContentPartStyle.list,
                items = listOf("Warm bun from the corner shop", "Walk along the river"),
            ),
            ContentPart(
                style = ContentPartStyle.todo,
                items = listOf("Buy tea", "Call mum"),
                done = listOf(true, false),
            ),
        ),
    ),
    ReadBlock(
        id = 2L,
        startTimeUtc = 1_790_000_100_000L,
        timeLabel = "18:20",
        parts = listOf(
            ContentPart(
                style = ContentPartStyle.body,
                text = "By evening the light had changed completely, and the river was full of " +
                    "reflections again.",
            ),
        ),
    ),
)

@Composable
internal fun DiaryReadPagePreview(
    dark: Boolean,
    highContrast: Boolean = false,
    wide: Boolean = false,
    blocks: List<ReadBlock> = previewReadBlocks,
    selectMode: Boolean = false,
    selectedIds: Set<Long> = emptySet(),
    showLunar: Boolean = false,
) {
    val context = LocalContext.current
    val dateFormats = remember(context) {
        DateFormats.forContext(context, AppSettings.LANGUAGE_EN)
    }
    PreviewFrame(
        dark = dark,
        widthDp = if (wide) 840 else 360,
        heightDp = if (wide) 420 else 800,
        highContrast = highContrast,
    ) {
        val topBarState = remember(selectMode, selectedIds) {
            DiaryTopBarState.of(
                isRead = true,
                editingIndex = null,
                selectMode = selectMode,
                selectedIds = selectedIds,
                canEditToday = true,
                showSearch = false,
            )
        }
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = LocalJustDiaryExpressiveColors.current.page,
            topBar = {
                DiaryTopBar(
                    state = topBarState,
                    onBack = {},
                    onToggleSearch = {},
                    onWrite = {},
                    onShare = {},
                    onExitSelect = {},
                    onDeleteSelected = {},
                )
            },
        ) { innerPadding ->
            DiaryReadScreen(
                dayTitle = dateFormats.dayTitle(previewDay),
                blocks = blocks,
                isToday = true,
                dayDate = previewDay,
                dateFormats = dateFormats,
                showLunar = showLunar,
                selectMode = selectMode,
                selectedIds = selectedIds,
                showWriteButton = true,
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
        }
    }
}

@Composable
private fun DiaryReadPreviewContent(dark: Boolean) {
    DiaryReadPagePreview(dark = dark)
}

@PreviewTest
@Preview(
    name = "diary_read_light",
    group = "b2_baseline",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DiaryReadLightPreview() {
    DiaryReadPreviewContent(dark = false)
}

@PreviewTest
@Preview(
    name = "diary_read_dark",
    group = "b2_baseline",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
fun DiaryReadDarkPreview() {
    DiaryReadPreviewContent(dark = true)
}

// ---------------------------------------------------------------------- DiaryFormatBar

@Composable
private fun DiaryFormatBarPreviewContent(dark: Boolean) {
    PreviewFrame(dark = dark, widthDp = 412, heightDp = 160) {
        Box(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            DiaryFormatBar(
                activeBlock = EditorBlockStyle.Body,
                flags = InlineFlags(bold = true, italic = true),
                modifier = Modifier.fillMaxWidth(),
                isList = true,
            )
        }
    }
}

@PreviewTest
@Preview(
    name = "diary_format_bar_light",
    group = "b2_baseline",
    widthDp = 412,
    heightDp = 160,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DiaryFormatBarLightPreview() {
    DiaryFormatBarPreviewContent(dark = false)
}

@PreviewTest
@Preview(
    name = "diary_format_bar_dark",
    group = "b2_baseline",
    widthDp = 412,
    heightDp = 160,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
fun DiaryFormatBarDarkPreview() {
    DiaryFormatBarPreviewContent(dark = true)
}

// ---------------------------------------------------------------------- HomeDayPanel (DayPanel)

internal val previewDay: LocalDate = LocalDate.of(2026, 9, 28)
private const val previewBlockTime = 1_790_000_000_000L

internal fun previewDayBlocks(): List<EditBlock> {
    val morning = listOf(
        ContentPart(style = ContentPartStyle.heading, text = "Morning pages"),
        ContentPart(
            style = ContentPartStyle.body,
            text = "The streets were still cool when I stepped out. I bought a warm bun from the " +
                "corner shop and walked slowly toward the river, listening to the city wake up " +
                "around me. This is a deliberately long preview paragraph for the home day panel.",
        ),
        ContentPart(
            style = ContentPartStyle.quote,
            text = "Slow mornings make room for better thoughts.",
        ),
        ContentPart(
            style = ContentPartStyle.list,
            items = listOf("Warm bun from the corner shop", "Walk along the river"),
        ),
    )
    val evening = listOf(
        ContentPart(
            style = ContentPartStyle.body,
            text = "By evening the light had changed completely, and the river was full of " +
                "reflections again.",
        ),
    )
    return listOf(
        EditBlock(
            id = 1L,
            diaryId = 1L,
            startTimeUtc = previewBlockTime,
            contentJson = ContentFlatten.serializeContent(morning),
            searchText = "Morning pages",
            createdUtc = previewBlockTime,
            updatedUtc = previewBlockTime,
        ),
        EditBlock(
            id = 2L,
            diaryId = 1L,
            startTimeUtc = previewBlockTime + 100_000L,
            contentJson = ContentFlatten.serializeContent(evening),
            searchText = "By evening the light had changed",
            createdUtc = previewBlockTime + 100_000L,
            updatedUtc = previewBlockTime + 100_000L,
        ),
    )
}

@Composable
private fun HomeDayPanelPreviewContent(dark: Boolean) {
    val context = LocalContext.current
    val dateFormats = remember {
        DateFormats.forContext(context, AppSettings.LANGUAGE_EN)
    }
    PreviewFrame(dark = dark, widthDp = 360, heightDp = 720) {
        DayPanel(
            blocks = previewDayBlocks(),
            selectedDate = previewDay,
            todayKey = DateUtil.dayKeyOf(previewDay),
            dateFormats = dateFormats,
            showTime = true,
            imageLoader = { null },
            onOpenDay = {},
            onToday = {},
            showHeader = true,
            showLunar = false,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@PreviewTest
@Preview(
    name = "home_day_panel_light",
    group = "b2_baseline",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun HomeDayPanelLightPreview() {
    HomeDayPanelPreviewContent(dark = false)
}

@PreviewTest
@Preview(
    name = "home_day_panel_dark",
    group = "b2_baseline",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
fun HomeDayPanelDarkPreview() {
    HomeDayPanelPreviewContent(dark = true)
}

@PreviewTest
@Preview(
    name = "home_day_panel_large_font",
    group = "b2_baseline",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1.5f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun HomeDayPanelLargeFontPreview() {
    HomeDayPanelPreviewContent(dark = false)
}

// ---------------------------------------------------------------------- SearchScreen

internal val previewSearchState = SearchUiState(
    keywords = listOf("morning"),
    timeKind = TimeRangeKind.ThisMonth,
    total = 2,
    items = listOf(
        SearchResultItem(
            id = 1L,
            dayKey = "2026-09-28",
            summary = "A quiet morning in the old town",
            snippet = "The streets were still cool when I stepped out and the <hl>morning</hl> " +
                "light was just reaching the river.",
            updatedUtc = previewBlockTime,
        ),
        SearchResultItem(
            id = 2L,
            dayKey = "2026-09-21",
            summary = "Evening notes",
            snippet = "By evening the light had changed completely, and the <hl>morning</hl> " +
                "rain had left the streets shining.",
            updatedUtc = previewBlockTime - 7 * 86_400_000L,
        ),
    ),
)

internal val previewSearchFilters = listOf(
    SearchFilterItem(SearchFilterItem.Kind.Keyword, "morning"),
    SearchFilterItem(SearchFilterItem.Kind.Time, "September"),
)

@Composable
internal fun SearchPreviewContent(
    dark: Boolean,
    wide: Boolean = false,
    highContrast: Boolean = false,
    heightDp: Int = if (wide) 420 else 720,
    reduceMotion: Boolean = false,
    state: SearchUiState = previewSearchState,
    filterItems: List<SearchFilterItem> = previewSearchFilters,
    history: List<String> = emptyList(),
    focusOnStart: Boolean = false,
) {
    PreviewFrame(
        dark = dark,
        widthDp = if (wide) 840 else 360,
        heightDp = heightDp,
        highContrast = highContrast,
        reduceMotion = reduceMotion,
    ) {
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(focusOnStart) {
            if (focusOnStart) {
                focusRequester.requestFocus()
            }
        }
        SearchScreen(
            state = state,
            filterItems = filterItems,
            appLanguage = AppSettings.LANGUAGE_EN,
            history = history,
            searchFieldFocusRequester = if (focusOnStart) focusRequester else null,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@PreviewTest
@Preview(
    name = "search_screen_light",
    group = "b2_baseline",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SearchScreenLightPreview() {
    SearchPreviewContent(dark = false)
}

@PreviewTest
@Preview(
    name = "search_screen_dark",
    group = "b2_baseline",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
fun SearchScreenDarkPreview() {
    SearchPreviewContent(dark = true)
}

@PreviewTest
@Preview(
    name = "search_screen_wide",
    group = "b2_baseline",
    widthDp = 840,
    heightDp = 420,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SearchScreenWidePreview() {
    SearchPreviewContent(dark = false, wide = true)
}

// ---------------------------------------------------------------------- B6 第二批：大字号 / 高对比

@PreviewTest
@Preview(
    name = "diary_read_font_scale_2",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DiaryReadFontScale2Preview() {
    DiaryReadPreviewContent(dark = false)
}

@PreviewTest
@Preview(
    name = "home_day_panel_font_scale_2",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun HomeDayPanelFontScale2Preview() {
    HomeDayPanelPreviewContent(dark = false)
}

internal val previewFootprintStats = WritingStats(
    totalDays = 128,
    totalBlocks = 342,
    totalChars = 86420,
    totalImages = 57,
    totalLocations = 23,
    distinctPlaces = 18,
    currentStreak = 6,
    longestStreak = 21,
    byHour = listOf(
        0, 0, 0, 0, 0, 1, 3, 6, 9, 12, 8, 5,
        4, 3, 4, 5, 7, 10, 12, 8, 5, 3, 1, 0,
    ),
    byWeekday = listOf(8, 12, 15, 10, 18, 9, 7),
    byMonth = List(12) { index ->
        MonthBucket(
            year = 2025 + (index + 9) / 12,
            month = (index + 9) % 12 + 1,
            days = 4 + (index * 3) % 10,
            blocks = 8 + index,
        )
    },
    monthlyBest = MonthlyBest(
        bestMonth = 9,
        bestValue = 14.0,
        worstMonth = 2,
        worstValue = 5.0,
        yearsCovered = 3,
        insufficientSample = false,
        averageDaysPerMonth = 9.6,
    ),
    thisMonthDays = 9,
    thisMonthBlocks = 12,
    recent28 = List(28) { it % 4 != 0 },
)

@Composable
internal fun FootprintPreviewContent(
    dark: Boolean,
    highContrast: Boolean = false,
    heightDp: Int = 800,
    stats: WritingStats = previewFootprintStats,
    widthDp: Int = 360,
    reduceMotion: Boolean = false,
) {
    PreviewFrame(
        dark = dark,
        widthDp = widthDp,
        heightDp = heightDp,
        highContrast = highContrast,
        reduceMotion = reduceMotion,
    ) {
        FootprintScreen(
            stats = stats,
            appLanguage = AppSettings.LANGUAGE_EN,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@PreviewTest
@Preview(
    name = "footprint_font_scale_2",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 2600,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun FootprintFontScale2Preview() {
    // 高：同一张基线里覆盖单列后的全部六张卡与大字号排版。
    FootprintPreviewContent(dark = false, heightDp = 2600)
}

@PreviewTest
@Preview(
    name = "search_screen_high_contrast",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SearchScreenHighContrastPreview() {
    SearchPreviewContent(dark = false, highContrast = true)
}

@PreviewTest
@Preview(
    name = "footprint_high_contrast",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun FootprintHighContrastPreview() {
    FootprintPreviewContent(dark = false, highContrast = true, heightDp = 1500)
}

@PreviewTest
@Preview(
    name = "footprint_light",
    group = "c5_footprint",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun FootprintLightPreview() {
    FootprintPreviewContent(dark = false)
}

@PreviewTest
@Preview(
    name = "footprint_dark",
    group = "c5_footprint",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
fun FootprintDarkPreview() {
    FootprintPreviewContent(dark = true)
}

@PreviewTest
@Preview(
    name = "date_range_sheet_font_scale_2",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DateRangeSheetFontScale2Preview() {
    PreviewFrame(dark = false, widthDp = 360, heightDp = 720) {
        DateRangeSheet(
            initialFrom = "2026-09-01",
            initialTo = "2026-09-30",
            onQuickPick = {},
            onApply = { _, _ -> },
            onClear = {},
            onDismiss = {},
        )
    }
}

@PreviewTest
@Preview(
    name = "home_top_bar_font_scale_2",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 140,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun HomeTopBarFontScale2Preview() {
    PreviewFrame(dark = false, widthDp = 360, heightDp = 140) {
        Box(modifier = Modifier.fillMaxSize()) {
            HomeTopBar(
                leftLabel = "September",
                showLeft = true,
                todayLabel = "Today",
                onLeftClick = {},
                onToday = {},
                mode = HomeViewMode.MONTH,
            )
        }
    }
}

@PreviewTest
@Preview(
    name = "diary_top_bar_font_scale_2",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 110,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DiaryTopBarFontScale2Preview() {
    PreviewFrame(dark = false, widthDp = 360, heightDp = 110) {
        Box(modifier = Modifier.fillMaxSize()) {
            DiaryTopBar(
                state = DiaryTopBarState(
                    mode = DiaryTopBarState.Mode.Select,
                    canWrite = true,
                    doneCount = 0,
                    totalCount = 0,
                    searchActive = false,
                    selectedCount = 3,
                ),
                onBack = {},
                onToggleSearch = {},
                onWrite = {},
                onShare = {},
                onExitSelect = {},
                onDeleteSelected = {},
            )
        }
    }
}

@PreviewTest
@Preview(
    name = "compact_month_title_font_scale_2",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 110,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun CompactMonthTitleFontScale2Preview() {
    PreviewFrame(dark = false, widthDp = 360, heightDp = 110) {
        MonthPinnedHeader(
            title = "September",
            widthDp = 360f,
            titleHeight = CalendarLayout.compactMonthTitleHeight(fontScale = 2f),
            weekdayHeight = CalendarLayout.COMPACT_WEEKDAY_HEADER_H,
            weekStart = AppSettings.WEEK_START_MONDAY,
        )
    }
}
