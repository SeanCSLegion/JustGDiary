package com.cov.justdiary.ui.settings

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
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
 * C6.5：高级区域的可访问性、展开/收起，以及被收起的旧入口仍然可达。
 *
 * SettingsBody 用纯内存状态渲染；不启动 SettingsScreen（因此不会碰 ViewModel / 网络 / 数据库）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsAdvancedCopyTest {

    @get:Rule
    val rule = createComposeRule()

    private val context get() = RuntimeEnvironment.getApplication()

    private fun state(): SettingsUiState = SettingsUiState(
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
        appVersion = "2.0.10",
        storage = StorageUsage(
            databaseBytes = 2_621_440L,
            imagesBytes = 18_874_368L,
            backupBytes = 1_258_291L,
        ),
    )

    private fun setBody(
        onCheckUpdate: () -> Unit = {},
        onEditMirrorAuth: () -> Unit = {},
        updateStatus: String = "",
        updateSource: String = "",
        mirrorAuthConfigured: Boolean = false,
    ) {
        val formats = DateFormats.forContext(context, AppSettings.LANGUAGE_EN)
        rule.setContent {
            JustDiaryTheme {
                SettingsBody(
                    state = state(),
                    formats = formats,
                    actions = SettingsBodyActions(),
                    updateEnabled = true,
                    updateStatus = updateStatus,
                    onCheckUpdate = onCheckUpdate,
                    mirrorAuthConfigured = mirrorAuthConfigured,
                    onEditMirrorAuth = onEditMirrorAuth,
                    onExport = {},
                    onImport = {},
                    updateSource = updateSource,
                )
            }
        }
    }

    private fun scrollTo(text: String) {
        rule.onNode(hasScrollAction()).performScrollToNode(hasText(text))
    }

    private fun assertAdvancedState(value: String) {
        rule.onNodeWithText(context.getString(R.string.settings_advanced))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, value))
    }

    @Test
    fun `collapsed advanced hides update source and credentials while check for updates stays reachable`() {
        var checks = 0
        var edits = 0
        setBody(onCheckUpdate = { checks++ }, onEditMirrorAuth = { edits++ })

        scrollTo(context.getString(R.string.update_check))
        rule.onNodeWithText(context.getString(R.string.update_check))
            .assertIsDisplayed()
            .assertHasClickAction()
            .performClick()
        assertEquals(1, checks)

        scrollTo(context.getString(R.string.settings_advanced))
        assertAdvancedState(context.getString(R.string.settings_advanced_collapsed))
        rule.onNodeWithText(context.getString(R.string.update_source_title)).assertDoesNotExist()
        rule.onNodeWithText(context.getString(R.string.update_mirror_auth_title)).assertDoesNotExist()
        assertEquals(0, edits)
    }

    @Test
    fun `expanding advanced exposes source diagnostics and update mirror credentials`() {
        var edits = 0
        setBody(
            updateStatus = context.getString(R.string.update_current),
            updateSource = context.getString(R.string.update_source_github),
            mirrorAuthConfigured = false,
            onEditMirrorAuth = { edits++ },
        )

        scrollTo(context.getString(R.string.settings_advanced))
        assertAdvancedState(context.getString(R.string.settings_advanced_collapsed))
        rule.onNodeWithText(context.getString(R.string.update_source_github)).assertDoesNotExist()
        rule.onNodeWithText(context.getString(R.string.settings_advanced)).performClick()
        assertAdvancedState(context.getString(R.string.settings_advanced_expanded))

        scrollTo(context.getString(R.string.update_source_title))
        rule.onNodeWithText(context.getString(R.string.update_source_title)).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.update_source_github)).assertIsDisplayed()

        scrollTo(context.getString(R.string.update_mirror_auth_title))
        rule.onNodeWithText(context.getString(R.string.update_mirror_auth_title))
            .assertIsDisplayed()
            .assertHasClickAction()
            .performClick()
        assertEquals(1, edits)

        scrollTo(context.getString(R.string.settings_advanced))
        rule.onNodeWithText(context.getString(R.string.settings_advanced)).performClick()
        assertAdvancedState(context.getString(R.string.settings_advanced_collapsed))
        rule.onNodeWithText(context.getString(R.string.update_source_title)).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "zh-rCN")
    fun `chinese copy uses concise advanced labels and localized state`() {
        setBody(
            updateStatus = context.getString(R.string.update_current),
            updateSource = context.getString(R.string.update_source_github),
        )

        scrollTo(context.getString(R.string.settings_advanced))
        assertAdvancedState(context.getString(R.string.settings_advanced_collapsed))
        rule.onNodeWithText(context.getString(R.string.settings_advanced)).performClick()
        assertAdvancedState(context.getString(R.string.settings_advanced_expanded))

        scrollTo(context.getString(R.string.update_source_title))
        rule.onNodeWithText(context.getString(R.string.update_source_title)).assertIsDisplayed()
        scrollTo(context.getString(R.string.update_mirror_auth_title))
        rule.onNodeWithText(context.getString(R.string.update_mirror_auth_title)).assertIsDisplayed()
    }
}
