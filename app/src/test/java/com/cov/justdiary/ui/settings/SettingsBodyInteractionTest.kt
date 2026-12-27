package com.cov.justdiary.ui.settings

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.cov.justdiary.R
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.service.StorageUsage
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Expressive SettingsBody 仍然只做渲染和回调：选项面板选择后立即上报，
 * 开关行整行上报，不把写设置逻辑搬进 Composable。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsBodyInteractionTest {

    @get:Rule
    val rule = createComposeRule()

    private val context get() = RuntimeEnvironment.getApplication()

    private fun setBody(actions: SettingsBodyActions) {
        val state = SettingsUiState(
            settings = AppSettings(
                appLanguage = AppSettings.LANGUAGE_EN,
                themeMode = AppSettings.THEME_LIGHT,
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
        val formats = DateFormats.forContext(context, AppSettings.LANGUAGE_EN)
        rule.setContent {
            JustDiaryTheme {
                SettingsBody(
                    state = state,
                    formats = formats,
                    actions = actions,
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
    }

    @Test
    fun `choosing a language from the option sheet reports the selected code`() {
        var selected: String? = null
        setBody(SettingsBodyActions(setLanguage = { selected = it }))

        rule.onNodeWithText(context.getString(R.string.settings_language)).performClick()
        rule.onNodeWithText(context.getString(R.string.settings_lang_zh)).performClick()

        rule.runOnIdle { assertEquals(AppSettings.LANGUAGE_ZH, selected) }
    }

    @Test
    fun `toggling the auto time row reports the inverse value`() {
        var selected: Boolean? = null
        setBody(SettingsBodyActions(setAutoTime = { selected = it }))

        val label = context.getString(R.string.settings_auto_time)
        rule.onNode(hasScrollAction()).performScrollToNode(hasText(label))
        rule.onNodeWithText(label).performClick()

        rule.runOnIdle { assertEquals(false, selected) }
    }
}
