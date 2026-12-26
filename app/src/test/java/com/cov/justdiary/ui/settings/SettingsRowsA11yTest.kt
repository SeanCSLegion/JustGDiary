package com.cov.justdiary.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** ValueRow 的动作描述逗号要跟 locale 走，不再写死中文逗号。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsRowsA11yTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `value row action description uses the english comma in english locale`() {
        rule.setContent {
            JustDiaryTheme {
                ValueRow(
                    icon = Icons.Filled.Settings,
                    title = "Language",
                    sub = null,
                    value = "English",
                    actionLabel = "Change",
                )
            }
        }
        rule.onNodeWithContentDescription("Language English, Change").assertExists()
    }

    @Test
    @Config(qualifiers = "zh-rCN")
    fun `value row action description uses the chinese comma in chinese locale`() {
        rule.setContent {
            JustDiaryTheme {
                ValueRow(
                    icon = Icons.Filled.Settings,
                    title = "语言",
                    sub = null,
                    value = "中文",
                    actionLabel = "更改",
                )
            }
        }
        rule.onNodeWithContentDescription("语言 中文，更改").assertExists()
    }
}
