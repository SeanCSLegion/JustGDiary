package com.cov.justdiary.ui.screenshot

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.service.StorageUsage
import com.cov.justdiary.ui.settings.LocationPermissionState
import com.cov.justdiary.ui.settings.SettingsBody
import com.cov.justdiary.ui.settings.SettingsBodyActions
import com.cov.justdiary.ui.settings.SettingsUiState

/**
 * C2 Settings pilot static screenshot baseline.
 *
 * These previews render the real [SettingsBody] / SettingsRows / icons / dialogs-free root layout
 * with a fake, purely in-memory [SettingsUiState]. No ViewModel, database, permission, network,
 * Activity or navigation dependency is involved; [SettingsBodyActions] defaults are no-ops.
 *
 * The 4 previews were captured on the pre-C2 appearance first (old fallback colors + regular
 * PageHeader); the C2 theme / Emphasized changes are then diffed against that baseline.
 */

private fun previewSettingsState(
    dark: Boolean,
    language: String = AppSettings.LANGUAGE_EN,
): SettingsUiState = SettingsUiState(
    settings = AppSettings(
        appLanguage = language,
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
    appVersion = "3.1.0",
    storage = StorageUsage(
        databaseBytes = 2_621_440L,
        imagesBytes = 18_874_368L,
        backupBytes = 1_258_291L,
    ),
)

@Composable
private fun SettingsPreviewContent(
    dark: Boolean,
    heightDp: Int,
    highContrast: Boolean = false,
    language: String = AppSettings.LANGUAGE_EN,
) {
    PreviewFrame(
        dark = dark,
        widthDp = 360,
        heightDp = heightDp,
        highContrast = highContrast,
    ) {
        val context = LocalContext.current
        val formats = remember(context) {
            DateFormats.forContext(context, language)
        }
        SettingsBody(
            state = previewSettingsState(dark = dark, language = language),
            formats = formats,
            actions = remember { SettingsBodyActions() },
            updateEnabled = true,
            updateStatus = "",
            onCheckUpdate = {},
            mirrorAuthConfigured = false,
            onEditMirrorAuth = {},
            onExport = {},
            onImport = {},
        )
    }
}

@PreviewTest
@Preview(
    name = "settings_light",
    group = "c2_settings_pilot",
    widthDp = 360,
    heightDp = 1960,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SettingsLightPreview() {
    SettingsPreviewContent(dark = false, heightDp = 1960)
}

@PreviewTest
@Preview(
    name = "settings_dark",
    group = "c2_settings_pilot",
    widthDp = 360,
    heightDp = 1960,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
fun SettingsDarkPreview() {
    SettingsPreviewContent(dark = true, heightDp = 1960)
}

@PreviewTest
@Preview(
    name = "settings_font_scale_2",
    group = "c2_settings_pilot",
    widthDp = 360,
    heightDp = 2560,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SettingsFontScale2Preview() {
    SettingsPreviewContent(dark = false, heightDp = 2560)
}

@PreviewTest
@Preview(
    name = "settings_high_contrast",
    group = "c2_settings_pilot",
    widthDp = 360,
    heightDp = 1960,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SettingsHighContrastPreview() {
    SettingsPreviewContent(dark = false, heightDp = 1960, highContrast = true)
}

@PreviewTest
@Preview(
    name = "settings_zh_light",
    group = "c2_settings_pilot",
    widthDp = 360,
    heightDp = 1960,
    locale = "zh-rCN",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SettingsChinesePreview() {
    SettingsPreviewContent(
        dark = false,
        heightDp = 1960,
        language = AppSettings.LANGUAGE_ZH,
    )
}
