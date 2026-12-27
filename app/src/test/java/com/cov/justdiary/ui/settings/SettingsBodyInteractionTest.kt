package com.cov.justdiary.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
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

    private fun state(
        remindEnabled: Boolean = true,
        notificationsGranted: Boolean = true,
    ): SettingsUiState = SettingsUiState(
        settings = AppSettings(
            appLanguage = AppSettings.LANGUAGE_EN,
            themeMode = AppSettings.THEME_LIGHT,
            dynamicColor = false,
            weekStart = AppSettings.WEEK_START_MONDAY,
            autoTime = true,
            allowHistoryEdit = true,
            shareShowTime = true,
            remindEnabled = remindEnabled,
            remindHour = 21,
            remindMinute = 0,
        ),
        locationPermission = LocationPermissionState.EXACT,
        notificationsGranted = notificationsGranted,
        appVersion = "3.1.0",
        storage = StorageUsage(
            databaseBytes = 2_621_440L,
            imagesBytes = 18_874_368L,
            backupBytes = 1_258_291L,
        ),
    )

    private fun setBody(
        actions: SettingsBodyActions,
        stateProvider: () -> SettingsUiState = { state() },
    ) {
        val formats = DateFormats.forContext(context, AppSettings.LANGUAGE_EN)
        rule.setContent {
            JustDiaryTheme {
                SettingsBody(
                    state = stateProvider(),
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
        val zhOption = rule.onNodeWithText(context.getString(R.string.settings_lang_zh))
        zhOption
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
        zhOption.performClick()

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
    @Test
    fun `reminder switch reveals details and notification row with transition state`() {
        var reminders by mutableStateOf(true)
        var notifications by mutableStateOf(true)
        setBody(
            actions = SettingsBodyActions(setRemindEnabled = { reminders = it }),
            stateProvider = {
                state(remindEnabled = reminders, notificationsGranted = notifications)
            },
        )

        val remindTitle = context.getString(R.string.settings_remind_enabled)
        val timeLabel = context.getString(R.string.settings_remind_time)
        val notificationTitle = context.getString(R.string.settings_notif_permission)
        rule.onNode(hasScrollAction()).performScrollToNode(hasText(remindTitle))
        rule.onNodeWithText(timeLabel).assertExists()

        rule.onNodeWithText(remindTitle).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(timeLabel).assertDoesNotExist()

        rule.onNodeWithText(remindTitle).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(timeLabel).assertExists()

        rule.runOnIdle { notifications = false }
        rule.waitForIdle()
        rule.onNodeWithText(notificationTitle).assertExists()

        rule.runOnIdle { notifications = true }
        rule.waitForIdle()
        rule.onNodeWithText(notificationTitle).assertDoesNotExist()
    }

}
