package com.cov.justdiary.ui.screenshot

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.tools.screenshot.PreviewTest
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.ui.components.CountBadge
import com.cov.justdiary.ui.components.DiaryCard
import com.cov.justdiary.ui.components.EmptyState
import com.cov.justdiary.ui.components.PageHeader
import com.cov.justdiary.ui.components.SectionTitle
import com.cov.justdiary.ui.theme.JustDiaryTheme
import com.cov.justdiary.ui.theme.Spacing

/**
 * B2 screenshot-testing pilot: a static, fake-state screen section built from the real
 * JustDiaryTheme and shared components. Dynamic color, locale, font scale and layout are
 * pinned in the @Preview annotations so reference PNGs are reproducible.
 *
 * Deliberately no ViewModel, database, network, permission or navigation dependency:
 * this is a visual smoke baseline, not a behavior test.
 */
@Composable
private fun DesignSystemSmokeSection(dark: Boolean) {
    JustDiaryTheme(
        themeMode = if (dark) AppSettings.THEME_DARK else AppSettings.THEME_LIGHT,
        dynamicColor = false,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(Spacing.page),
                verticalArrangement = Arrangement.spacedBy(Spacing.card),
            ) {
                PageHeader(
                    title = "Design system pilot",
                    subtitle = "Compose Preview Screenshot Testing",
                    trailing = { CountBadge("3") },
                )
                DiaryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle("Journal preview")
                        Text(
                            text = "A static preview using JustDiaryTheme and shared components.",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = "No ViewModel, database, network or permission dependency.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                EmptyState(
                    icon = Icons.Filled.Search,
                    text = "Nothing here yet",
                    hint = "Adjust the filters and try again.",
                    actionLabel = "Reset filters",
                    onAction = {},
                )
            }
        }
    }
}

@PreviewTest
@Preview(
    name = "design_system_smoke_light",
    group = "b2_screenshot_pilot",
    widthDp = 360,
    heightDp = 640,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun DesignSystemSmokeLightPreview() {
    DesignSystemSmokeSection(dark = false)
}

@PreviewTest
@Preview(
    name = "design_system_smoke_dark",
    group = "b2_screenshot_pilot",
    widthDp = 360,
    heightDp = 640,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
fun DesignSystemSmokeDarkPreview() {
    DesignSystemSmokeSection(dark = true)
}
