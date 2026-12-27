package com.cov.justdiary.ui.screenshot

import android.content.res.Configuration
import android.view.ContextThemeWrapper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.cov.justdiary.R
import com.cov.justdiary.data.DiaryTopBarState
import com.cov.justdiary.ui.diary.DiaryTopBar
import com.cov.justdiary.ui.diary.DiaryTopBarHeight
import com.cov.justdiary.ui.diary.EditorActions
import com.cov.justdiary.ui.diary.EditorScreen
import com.cov.justdiary.ui.diary.ReadBlock

/**
 * C6 Diary / Editor 静态基线（真实 `DiaryReadScreen` / `EditorScreen` + 固定假状态）。
 *
 * `EditorScreen` 的宿主顶栏在真实页面里由 `DiaryPageScreen` 作为覆盖层提供；这里用同一
 * `DiaryTopBar`（编辑态）+ 真实 `EditorScreen` 重现布局，不接 ViewModel / 数据库 / 生命周期。
 * 编辑正文是真实 `EditorScreen`（含真实 EditText 桥）；如果 screenshot 引擎对 AndroidView
 * 有额外限制，会在 C6 报告中注明。
 */

private val previewEditorParts = previewReadBlocks.first().parts

@Composable
private fun DiaryReadStatePreviewContent(
    dark: Boolean,
    highContrast: Boolean = false,
    wide: Boolean = false,
    blocks: List<ReadBlock> = previewReadBlocks,
    selectMode: Boolean = false,
    selectedIds: Set<Long> = emptySet(),
) {
    DiaryReadPagePreview(
        dark = dark,
        highContrast = highContrast,
        wide = wide,
        blocks = blocks,
        selectMode = selectMode,
        selectedIds = selectedIds,
    )
}

@PreviewTest
@Preview(
    name = "diary_read_high_contrast",
    group = "c6_diary_pilot",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DiaryReadHighContrastPreview() {
    DiaryReadStatePreviewContent(dark = false, highContrast = true)
}

@PreviewTest
@Preview(
    name = "diary_read_wide",
    group = "c6_diary_pilot",
    widthDp = 840,
    heightDp = 420,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DiaryReadWidePreview() {
    DiaryReadStatePreviewContent(dark = false, wide = true)
}

@PreviewTest
@Preview(
    name = "diary_read_empty",
    group = "c6_diary_pilot",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DiaryReadEmptyPreview() {
    DiaryReadStatePreviewContent(dark = false, blocks = emptyList())
}

@PreviewTest
@Preview(
    name = "diary_read_select",
    group = "c6_diary_pilot",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DiaryReadSelectPreview() {
    DiaryReadStatePreviewContent(
        dark = false,
        selectMode = true,
        selectedIds = setOf(previewReadBlocks.first().id),
    )
}

@Composable
private fun EditorPreviewContent(
    dark: Boolean,
    highContrast: Boolean = false,
    wide: Boolean = false,
    heightDp: Int = if (wide) 600 else 800,
) {
    PreviewFrame(
        dark = dark,
        widthDp = if (wide) 840 else 360,
        heightDp = heightDp,
        highContrast = highContrast,
    ) {
        // preview-only：真实 EditorScreen 内的 AndroidView EditText 用宿主 Context 的
        // DayNight 主题取默认文字色；screenshot 预览宿主不会自动把 uiMode=night 传给它，
        // 因此仅在 dark 预览里提供一个 night 配置 + 同一 Theme.JustDiary 的 Context。
        val ambientContext = LocalContext.current
        val editorContext = remember(ambientContext, dark) {
            if (!dark) {
                ambientContext
            } else {
                val config = android.content.res.Configuration(ambientContext.resources.configuration).apply {
                    uiMode = (uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK.inv()) or
                        android.content.res.Configuration.UI_MODE_NIGHT_YES
                }
                ContextThemeWrapper(
                    ambientContext.createConfigurationContext(config),
                    R.style.Theme_JustDiary,
                )
            }
        }
        CompositionLocalProvider(LocalContext provides editorContext) {
        val actions = remember { EditorActions() }
        val topBarState = remember {
            DiaryTopBarState.of(
                isRead = false,
                editingIndex = 0,
                selectMode = false,
                selectedIds = emptySet(),
                canEditToday = true,
                showSearch = false,
            )
        }
        Box(modifier = Modifier.fillMaxSize()) {
            EditorScreen(
                initialParts = previewEditorParts,
                loadToken = 1,
                dayTitle = "September 28",
                isNewBlock = false,
                startTimeUtc = 1_790_000_000_000L,
                actions = actions,
                contentPadding = PaddingValues(top = DiaryTopBarHeight),
                startTimeLabel = "09:41",
                autoTime = true,
                modifier = Modifier.fillMaxSize(),
            )
            DiaryTopBar(
                state = topBarState,
                onBack = {},
                onToggleSearch = {},
                onWrite = {},
                onShare = {},
                onExitSelect = {},
                onDeleteSelected = {},
                onInsertImage = actions::insertImage,
                onInsertLocation = actions::insertLocation,
                onSave = actions::save,
                modifier = Modifier.align(Alignment.TopStart),
            )
        }
        }
    }
}

@PreviewTest
@Preview(
    name = "editor_light",
    group = "c6_diary_pilot",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun EditorLightPreview() {
    EditorPreviewContent(dark = false)
}

@PreviewTest
@Preview(
    name = "editor_dark",
    group = "c6_diary_pilot",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
fun EditorDarkPreview() {
    EditorPreviewContent(dark = true)
}

@PreviewTest
@Preview(
    name = "editor_font_scale_2",
    group = "c6_diary_pilot",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun EditorFontScale2Preview() {
    EditorPreviewContent(dark = false)
}

@PreviewTest
@Preview(
    name = "editor_high_contrast",
    group = "c6_diary_pilot",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun EditorHighContrastPreview() {
    EditorPreviewContent(dark = false, highContrast = true)
}

@PreviewTest
@Preview(
    name = "editor_wide",
    group = "c6_diary_pilot",
    widthDp = 840,
    heightDp = 600,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun EditorWidePreview() {
    EditorPreviewContent(dark = false, wide = true)
}
