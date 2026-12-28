package com.cov.justdiary.ui.screenshot

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.tools.screenshot.PreviewTest
import com.cov.justdiary.data.BackupStats
import com.cov.justdiary.ui.components.AppSnackbar
import com.cov.justdiary.ui.settings.BusyKind
import com.cov.justdiary.ui.settings.BusyOverlay
import com.cov.justdiary.ui.settings.ExportBackupDialog
import com.cov.justdiary.ui.settings.ImportCredentialPassphraseDialog
import com.cov.justdiary.ui.settings.ImportModeDialog
import com.cov.justdiary.ui.settings.MenuOption
import com.cov.justdiary.ui.settings.MirrorAuthDialog
import com.cov.justdiary.ui.settings.OptionVisual
import com.cov.justdiary.ui.settings.SettingsAlert
import com.cov.justdiary.ui.settings.SettingsAlertDialog
import com.cov.justdiary.ui.settings.SettingsOptionDialog
import com.cov.justdiary.ui.settings.UpdateAvailableSheet

/**
 * Material 对话框 / Snackbar 的大字号与高对比防线。
 *
 * 只组合真实组件与静态回调，不依赖 ViewModel。2.0× 用来暴露按钮行、正文和输入框
 * 在极端字号下的裁切；高对比用应用自己的 [PreviewFrame] 开关。
 */

@PreviewTest
@Preview(
    name = "dialog_import_mode_font_scale_2",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DialogImportModeFontScale2Preview() {
    PreviewFrame(dark = false, widthDp = 360, heightDp = 800) {
        ImportModeDialog(onSkip = {}, onOverwrite = {}, onDismiss = {})
    }
}

@PreviewTest
@Preview(
    name = "dialog_export_passphrase_font_scale_2",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DialogExportPassphraseFontScale2Preview() {
    PreviewFrame(dark = false, widthDp = 360, heightDp = 800) {
        ExportBackupDialog(onDismiss = {}, onConfirm = {})
    }
}

@PreviewTest
@Preview(
    name = "dialog_export_passphrase_high_contrast",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DialogExportPassphraseHighContrastPreview() {
    PreviewFrame(dark = false, widthDp = 360, heightDp = 800, highContrast = true) {
        ExportBackupDialog(onDismiss = {}, onConfirm = {})
    }
}

@PreviewTest
@Preview(
    name = "dialog_import_credentials_font_scale_2",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 800,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DialogImportCredentialsFontScale2Preview() {
    PreviewFrame(dark = false, widthDp = 360, heightDp = 800) {
        ImportCredentialPassphraseDialog(onDismiss = {}, onSkip = {}, onConfirm = {})
    }
}

@Composable
private fun AccessibilitySnackbarPreviewContent(highContrast: Boolean) {
    PreviewFrame(
        dark = false,
        widthDp = 360,
        // 2.0× 下正文换成三行、动作另起一行，给足高度避免把动作裁出预览。
        heightDp = 260,
        highContrast = highContrast,
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(Modifier.fillMaxWidth()) { AppSnackbar(PreviewSnackbarData) }
        }
    }
}

private object PreviewSnackbarData : SnackbarData {
    override val visuals: SnackbarVisuals = object : SnackbarVisuals {
        override val message = "Location unavailable. Check permissions and try again."
        override val actionLabel: String? = "Retry"
        override val withDismissAction = true
        override val duration = SnackbarDuration.Indefinite
    }

    override fun performAction() {}

    override fun dismiss() {}
}

@PreviewTest
@Preview(
    name = "snackbar_font_scale_2",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 260,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SnackbarFontScale2Preview() {
    AccessibilitySnackbarPreviewContent(highContrast = false)
}

@PreviewTest
@Preview(
    name = "snackbar_high_contrast",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 260,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SnackbarHighContrastPreview() {
    AccessibilitySnackbarPreviewContent(highContrast = true)
}

@Composable
private fun ImportResultPreviewContent(heightDp: Int) {
    PreviewFrame(dark = false, widthDp = 360, heightDp = heightDp) {
        SettingsAlertDialog(
            alert = SettingsAlert.ImportSucceeded(
                BackupStats(
                    importedDays = 3,
                    skippedDays = 1,
                    overwrittenDays = 2,
                    importedBlocks = 8,
                    importedImages = 1,
                    settingsRestored = true,
                    mirrorCredentialsRestored = true,
                ),
            ),
            onDismiss = {},
        )
    }
}

@PreviewTest
@Preview(
    name = "dialog_import_result_light",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 640,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DialogImportResultLightPreview() {
    ImportResultPreviewContent(heightDp = 640)
}

@PreviewTest
@Preview(
    name = "dialog_import_result_font_scale_2",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 900,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DialogImportResultFontScale2Preview() {
    ImportResultPreviewContent(heightDp = 900)
}

@PreviewTest
@Preview(
    name = "dialog_mirror_auth_font_scale_2",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 900,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DialogMirrorAuthFontScale2Preview() {
    PreviewFrame(dark = false, widthDp = 360, heightDp = 900) {
        MirrorAuthDialog(
            initial = null,
            onDismiss = {},
            onSave = { _, _ -> },
            onClear = {},
        )
    }
}

@PreviewTest
@Preview(
    name = "sheet_update_available_font_scale_2",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 900,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun SheetUpdateAvailableFontScale2Preview() {
    PreviewFrame(dark = false, widthDp = 360, heightDp = 900) {
        UpdateAvailableSheet(
            versionName = "3.1.0",
            currentVersion = "3.0.1",
            releaseNotes = "Expressive settings, a new floating navigation bar, and quieter cards.\n\nRefreshed brand palette and improved large-text layouts.",
            onDismiss = {},
            onDownload = {},
        )
    }
}

@PreviewTest
@Preview(
    name = "overlay_busy_light",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 360,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun OverlayBusyLightPreview() {
    PreviewFrame(dark = false, widthDp = 360, heightDp = 360) {
        BusyOverlay(kind = BusyKind.IMPORT)
    }
}

@PreviewTest
@Preview(
    name = "overlay_busy_font_scale_2",
    group = "b6_accessibility",
    widthDp = 360,
    heightDp = 520,
    locale = "en-rUS",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun OverlayBusyFontScale2Preview() {
    PreviewFrame(dark = false, widthDp = 360, heightDp = 520) {
        BusyOverlay(kind = BusyKind.IMPORT)
    }
}

private fun previewThemeOptions(): List<MenuOption> = listOf(
    MenuOption(
        label = "Follow system",
        selected = true,
        onSelect = {},
        supportingText = "Use the device light or dark appearance",
        visual = OptionVisual.ThemeSystem,
    ),
    MenuOption(
        label = "Light",
        selected = false,
        onSelect = {},
        supportingText = "Always use the light palette",
        visual = OptionVisual.ThemeLight,
    ),
    MenuOption(
        label = "Dark",
        selected = false,
        onSelect = {},
        supportingText = "Always use the dark palette",
        visual = OptionVisual.ThemeDark,
    ),
)

@PreviewTest
@Preview(
    name = "dialog_settings_option_light",
    group = "outline_free_revision",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DialogSettingsOptionLightPreview() {
    PreviewFrame(dark = false, widthDp = 360, heightDp = 720) {
        SettingsOptionDialog(
            title = "Theme",
            options = previewThemeOptions(),
            onDismiss = {},
            onSelect = {},
        )
    }
}

@PreviewTest
@Preview(
    name = "dialog_settings_option_dark",
    group = "outline_free_revision",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
fun DialogSettingsOptionDarkPreview() {
    PreviewFrame(dark = true, widthDp = 360, heightDp = 720) {
        SettingsOptionDialog(
            title = "Theme",
            options = previewThemeOptions(),
            onDismiss = {},
            onSelect = {},
        )
    }
}

@PreviewTest
@Preview(
    name = "dialog_settings_option_high_contrast",
    group = "outline_free_revision",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DialogSettingsOptionHighContrastPreview() {
    PreviewFrame(dark = false, widthDp = 360, heightDp = 720, highContrast = true) {
        SettingsOptionDialog(
            title = "Theme",
            options = previewThemeOptions(),
            onDismiss = {},
            onSelect = {},
        )
    }
}
