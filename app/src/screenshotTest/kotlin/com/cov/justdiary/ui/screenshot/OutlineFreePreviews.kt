package com.cov.justdiary.ui.screenshot

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.tools.screenshot.PreviewTest
import com.cov.justdiary.model.ContentLocation
import com.cov.justdiary.model.LocPrecision
import com.cov.justdiary.ui.components.LocationCard

private val previewLocation = ContentLocation(
    recordedText = "Shenzhen, Nanshan District, Keyuan Road",
    displayPrecision = LocPrecision.city,
    recordedPrecision = LocPrecision.exact,
)

@PreviewTest
@Preview(
    name = "location_card_light",
    group = "outline_free_revision",
    widthDp = 360,
    heightDp = 180,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun LocationCardLightPreview() {
    PreviewFrame(dark = false, widthDp = 360, heightDp = 180) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            LocationCard(location = previewLocation)
        }
    }
}

@PreviewTest
@Preview(
    name = "location_card_high_contrast",
    group = "outline_free_revision",
    widthDp = 360,
    heightDp = 180,
    locale = "en-rUS",
    fontScale = 1f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
)
@Composable
fun LocationCardHighContrastPreview() {
    PreviewFrame(dark = false, widthDp = 360, heightDp = 180, highContrast = true) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            LocationCard(location = previewLocation)
        }
    }
}
