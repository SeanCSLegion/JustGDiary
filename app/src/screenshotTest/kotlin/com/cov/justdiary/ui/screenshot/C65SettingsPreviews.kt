package com.cov.justdiary.ui.screenshot

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.cov.justdiary.R
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.service.StorageUsage
import com.cov.justdiary.ui.settings.LocationPermissionState
import com.cov.justdiary.ui.settings.SettingsBody
import com.cov.justdiary.ui.settings.SettingsBodyActions
import com.cov.justdiary.ui.settings.SettingsUiState

/**
 * C6.5：Settings 的高级区域展开态基线。
 *
 * 只新增「高级」展开与更新源诊断视图；其余 4 张 C2 基线继续覆盖默认收起态。
 * 仍是真实 SettingsBody / SettingsRows / 图标；假状态与回调均为纯内存。
 */
private fun advancedPreviewState(dark: Boolean): SettingsUiState = SettingsUiState(
    settings = AppSettings(
        appLanguage = AppSettings.LANGUAGE_EN,
        themeMode = if (dark) AppSettings.THEME_DARK else AppSettings.THEME_LIGHT,
        dynamicColor = false,
        weekStart = AppSettings.WEEK_START_MONDAY,
        autoTime = true,
        allowHistoryEdit = true,
        shareShowTime = true,
        remindEnabled = true,
        remindHour = 21,
        remindMinute = 0,
    ),
    locationPermission = LocationPermissionState.EXACT,
    notificationsGranted = true,
    appVersion = "2.0.10",
    storage = StorageUsage(
        databaseBytes = 2_621_440L,
        imagesBytes = 18_874_368L,
        backupBytes = 1_258_291L,
    ),
)

@Composable
private fun SettingsAdvancedPreviewContent(
    dark: Boolean,
    heightDp: Int,
    highContrast: Boolean = false,
    mirrorConfigured: Boolean,
    sourceMirror: Boolean,
) {
    PreviewFrame(
        dark = dark,
        widthDp = 360,
        heightDp = heightDp,
        highContrast = highContrast,
    ) {
        val context = LocalContext.current
        val formats = remember(context) {
            DateFormats.forContext(context, AppSettings.LANGUAGE_EN)
        }
        SettingsBody(
            state = advancedPreviewState(dark = dark),
            formats = formats,
            actions = remember { SettingsBodyActions() },
            updateEnabled = true,
            updateStatus = stringResource(R.string.update_current),
            onCheckUpdate = {},
            mirrorAuthConfigured = mirrorConfigured,
            onEditMirrorAuth = {},
            onExport = {},
            onImport = {},
            updateSource = stringResource(
                if (sourceMirror) R.string.update_source_mirror else R.string.update_source_github,
            ),
            initiallyAdvancedExpanded = true,
        )
    }
}

@PreviewTest
@Preview(
    name = "settings_advanced",
    group = "c65_settings_copy",
    widthDp = 360,
    heightDp = 1520,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SettingsAdvancedPreview() {
    SettingsAdvancedPreviewContent(
        dark = false,
        heightDp = 1520,
        mirrorConfigured = false,
        sourceMirror = false,
    )
}

@PreviewTest
@Preview(
    name = "settings_advanced_font_scale_2",
    group = "c65_settings_copy",
    widthDp = 360,
    heightDp = 3000,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SettingsAdvancedFontScale2Preview() {
    SettingsAdvancedPreviewContent(
        dark = false,
        heightDp = 3000,
        mirrorConfigured = true,
        sourceMirror = true,
    )
}
