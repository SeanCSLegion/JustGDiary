package com.cov.justdiary.ui.components

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 首页、阅读与编辑共用的中性时间胶囊。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DiaryTimeChipTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `time chip exposes its label and keeps a 24dp minimum height`() {
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                DiaryTimeChip(label = "09:41")
            }
        }

        rule.onNodeWithTag(DiaryTimeChipTestTag)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(24.dp)
        rule.onNodeWithText("09:41").assertIsDisplayed()
    }

    @Test
    fun `metadata chip can omit the leading icon on an empty day`() {
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                DiaryTimeChip(label = "0 moments", leadingIcon = null)
            }
        }

        rule.onNodeWithTag(DiaryTimeChipTestTag)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(24.dp)
        rule.onNodeWithText("0 moments").assertIsDisplayed()
    }
}
