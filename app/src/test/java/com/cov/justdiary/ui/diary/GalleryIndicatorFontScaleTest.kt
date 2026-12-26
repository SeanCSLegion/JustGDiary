package com.cov.justdiary.ui.diary

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.cov.justdiary.ui.theme.DynamicTypeMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 编辑器多图卡「2 / 5」角标：必须经过 DynamicTypeMetrics，不再直接 11sp × fontScale。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GalleryIndicatorFontScaleTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `gallery indicator text is capped at large font scale`() {
        var normal: GalleryStyle? = null
        var large: GalleryStyle? = null

        rule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                    normal = rememberGalleryStyle()
                }
                CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                    large = rememberGalleryStyle()
                }
            }
        }
        rule.waitForIdle()

        val largeStyle = large!!
        assertEquals(11f, normal!!.indicatorTextSizePx, 0.01f)
        val expected = with(Density(1f, 2f)) {
            DynamicTypeMetrics.effectiveSp(11.dp, 2f).toPx()
        }
        assertEquals(expected, largeStyle.indicatorTextSizePx, 0.01f)
        assertTrue(
            "角标不能按 11.sp 直接线性放大到 22px；封顶后应为 19.25px",
            largeStyle.indicatorTextSizePx < 11f * 2f,
        )
    }
}
