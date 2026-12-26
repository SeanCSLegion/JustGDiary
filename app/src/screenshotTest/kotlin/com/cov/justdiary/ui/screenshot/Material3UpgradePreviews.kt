package com.cov.justdiary.ui.screenshot

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.tools.screenshot.PreviewTest
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.ui.adaptive.AdaptiveLayout
import com.cov.justdiary.ui.adaptive.LocalAdaptiveLayout
import com.cov.justdiary.ui.components.AppIcons
import com.cov.justdiary.ui.components.AssistPill
import com.cov.justdiary.ui.components.DateRangeSheet
import com.cov.justdiary.ui.components.InputPill
import com.cov.justdiary.ui.root.AppTab
import com.cov.justdiary.ui.settings.ImportCredentialPassphraseDialog
import com.cov.justdiary.ui.settings.ReminderTimeDialog
import com.cov.justdiary.ui.theme.JustDiaryTheme
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * B3 material3 1.4.0 → 1.5.0 regression previews for the impact areas listed in
 * .refactor/design-system-audit.md §10. All previews use real Material 3 / app
 * components and the real JustDiaryTheme with static fake state; no ViewModel,
 * database, network, permission or Activity dependency.
 *
 * Every preview fixes dynamicColor=false, locale, width/height and fontScale.
 * These reference PNGs are generated on material3 1.4.0 before the upgrade and
 * then validated unchanged against 1.5.0.
 */
@Composable
private fun UpgradePreviewFrame(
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

private val upgradeSelectedDateMillis: Long =
    LocalDate.of(2026, 9, 28).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

// ---------------------------------------------------------------------- NavigationBar

@Composable
private fun UpgradeNavigationBarPreviewContent() {
    UpgradePreviewFrame(dark = false, widthDp = 360, heightDp = 120) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == AppTab.Home,
                        onClick = {},
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(stringResource(tab.labelRes)) },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------- DatePicker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UpgradeDatePickerPreviewContent() {
    UpgradePreviewFrame(dark = false, widthDp = 360, heightDp = 640) {
        Box(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            DatePicker(
                state = rememberDatePickerState(
                    initialSelectedDateMillis = upgradeSelectedDateMillis,
                    initialDisplayedMonthMillis = upgradeSelectedDateMillis,
                ),
            )
        }
    }
}

// ---------------------------------------------------------------------- DateRangeSheet (ModalBottomSheet)

@Composable
private fun UpgradeDateRangeSheetPreviewContent() {
    UpgradePreviewFrame(dark = false, widthDp = 360, heightDp = 720) {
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

// ---------------------------------------------------------------------- SettingsDialogs: TimePicker / OutlinedTextField

@Composable
private fun UpgradeReminderTimeDialogPreviewContent() {
    UpgradePreviewFrame(dark = false, widthDp = 360, heightDp = 640) {
        ReminderTimeDialog(
            initialHour = 9,
            initialMinute = 41,
            onDismiss = {},
            onConfirm = { _, _ -> },
        )
    }
}

@Composable
private fun UpgradePassphraseDialogPreviewContent() {
    UpgradePreviewFrame(dark = false, widthDp = 360, heightDp = 640) {
        ImportCredentialPassphraseDialog(
            onDismiss = {},
            onSkip = {},
            onConfirm = {},
        )
    }
}

// ---------------------------------------------------------------------- Chips

@Composable
private fun UpgradeChipsPreviewContent() {
    UpgradePreviewFrame(dark = false, widthDp = 360, heightDp = 240) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.foundation.layout.Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = true,
                        onClick = {},
                        label = { Text("This month") },
                        leadingIcon = { Icon(Icons.Filled.Check, contentDescription = null) },
                    )
                    FilterChip(
                        selected = false,
                        onClick = {},
                        label = { Text("All time") },
                    )
                }
                androidx.compose.foundation.layout.Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    InputPill(text = "morning", onRemove = {})
                    InputPill(text = "September", onRemove = {})
                }
                androidx.compose.foundation.layout.Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AssistPill(text = "Today", onClick = {})
                    AssistPill(text = "This week", onClick = {}, leading = AppIcons.CalendarMonth)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------- @PreviewTest entries

@PreviewTest
@Preview(
    name = "m3_upgrade_navigation_bar",
    group = "b3_material3_upgrade",
    widthDp = 360,
    heightDp = 120,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun UpgradeNavigationBarPreview() {
    UpgradeNavigationBarPreviewContent()
}

@PreviewTest
@Preview(
    name = "m3_upgrade_date_picker",
    group = "b3_material3_upgrade",
    widthDp = 360,
    heightDp = 640,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun UpgradeDatePickerPreview() {
    UpgradeDatePickerPreviewContent()
}

@PreviewTest
@Preview(
    name = "m3_upgrade_date_range_sheet",
    group = "b3_material3_upgrade",
    widthDp = 360,
    heightDp = 720,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun UpgradeDateRangeSheetPreview() {
    UpgradeDateRangeSheetPreviewContent()
}

@PreviewTest
@Preview(
    name = "m3_upgrade_reminder_time_dialog",
    group = "b3_material3_upgrade",
    widthDp = 360,
    heightDp = 640,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun UpgradeReminderTimeDialogPreview() {
    UpgradeReminderTimeDialogPreviewContent()
}

@PreviewTest
@Preview(
    name = "m3_upgrade_passphrase_dialog",
    group = "b3_material3_upgrade",
    widthDp = 360,
    heightDp = 640,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun UpgradePassphraseDialogPreview() {
    UpgradePassphraseDialogPreviewContent()
}

@PreviewTest
@Preview(
    name = "m3_upgrade_chips",
    group = "b3_material3_upgrade",
    widthDp = 360,
    heightDp = 240,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun UpgradeChipsPreview() {
    UpgradeChipsPreviewContent()
}
