package com.cov.justdiary.ui.screenshot

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.tools.screenshot.PreviewTest
import com.cov.justdiary.data.SearchFilterItem
import com.cov.justdiary.data.SearchUiState
import com.cov.justdiary.data.TimeRangeKind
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
import com.cov.justdiary.ui.diary.DiaryFormatBar
import com.cov.justdiary.ui.diary.DiaryReadScreen
import com.cov.justdiary.ui.diary.EditorBlockStyle
import com.cov.justdiary.ui.diary.InlineFlags
import com.cov.justdiary.ui.diary.ReadBlock
import com.cov.justdiary.ui.home.DayPanel
import com.cov.justdiary.ui.search.SearchScreen
import com.cov.justdiary.ui.theme.JustDiaryTheme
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
private fun PreviewFrame(
    dark: Boolean,
    widthDp: Int,
    heightDp: Int,
    content: @Composable () -> Unit,
) {
    JustDiaryTheme(
        themeMode = if (dark) AppSettings.THEME_DARK else AppSettings.THEME_LIGHT,
        dynamicColor = false,
    ) {
        CompositionLocalProvider(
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

private val previewReadBlocks = listOf(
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
private fun DiaryReadPreviewContent(dark: Boolean) {
    PreviewFrame(
        dark = dark,
        widthDp = 360,
        heightDp = 800,
    ) {
        DiaryReadScreen(
            dayTitle = "September 28",
            blocks = previewReadBlocks,
            isToday = true,
            showWriteButton = true,
            modifier = Modifier.fillMaxSize(),
        )
    }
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

private val previewDay: LocalDate = LocalDate.of(2026, 9, 28)
private const val previewBlockTime = 1_790_000_000_000L

private fun previewDayBlocks(): List<EditBlock> {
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
            onWrite = {},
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

private val previewSearchState = SearchUiState(
    keyword = "morning",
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

private val previewSearchFilters = listOf(
    SearchFilterItem(SearchFilterItem.Kind.Keyword, "morning"),
    SearchFilterItem(SearchFilterItem.Kind.Time, "September"),
)

@Composable
private fun SearchPreviewContent(dark: Boolean, wide: Boolean = false) {
    PreviewFrame(
        dark = dark,
        widthDp = if (wide) 840 else 360,
        heightDp = if (wide) 420 else 720,
    ) {
        SearchScreen(
            state = previewSearchState,
            filterItems = previewSearchFilters,
            appLanguage = AppSettings.LANGUAGE_EN,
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
