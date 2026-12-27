package com.cov.justdiary.ui.components

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.data.SearchUiState
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.service.StorageUsage
import com.cov.justdiary.ui.footprint.FootprintHero
import com.cov.justdiary.ui.search.SearchScreen
import com.cov.justdiary.ui.settings.LocationPermissionState
import com.cov.justdiary.ui.settings.SettingsBody
import com.cov.justdiary.ui.settings.SettingsBodyActions
import com.cov.justdiary.ui.settings.SettingsHero
import com.cov.justdiary.ui.settings.SettingsUiState
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 全页品牌 pill：设置、搜索、足迹 Hero 都只有「页面图标 + JUSTDIARY」，不带版本；
 * 完整版本仍然只在设置页关于卡显示。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-mdpi")
class BrandPillTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = RuntimeEnvironment.getApplication()

    private fun assertBrandWithoutVersion() {
        rule.onAllNodesWithText("JUSTDIARY").assertCountEquals(1)
        listOf("JUSTDIARY 3", "JUSTDIARY 3.3", "3.3.0", "3.3").forEach { version ->
            rule.onAllNodesWithText(version, substring = true).assertCountEquals(0)
        }
    }

    @Test
    fun `settings hero brand pill has no version`() {
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                SettingsHero(topInset = 0.dp)
            }
        }
        assertBrandWithoutVersion()
        rule.onNodeWithText(context.getString(R.string.settings_title)).assertIsDisplayed()
    }

    @Test
    fun `footprint hero brand pill has no version`() {
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                FootprintHero(topInset = 0.dp)
            }
        }
        assertBrandWithoutVersion()
        rule.onNodeWithText(context.getString(R.string.footprint_title)).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.footprint_tagline)).assertIsDisplayed()
    }

    @Test
    fun `search hero brand pill has no version`() {
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                SearchScreen(
                    state = SearchUiState(),
                    filterItems = emptyList(),
                    appLanguage = AppSettings.LANGUAGE_EN,
                )
            }
        }
        assertBrandWithoutVersion()
        rule.onNodeWithText(context.getString(R.string.search_title)).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.search_tagline)).assertIsDisplayed()
    }

    @Test
    fun `settings about card keeps the full version`() {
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
            appVersion = "3.3.0",
            storage = StorageUsage(
                databaseBytes = 2_621_440L,
                imagesBytes = 18_874_368L,
                backupBytes = 1_258_291L,
            ),
        )
        val formats = DateFormats.forContext(context, AppSettings.LANGUAGE_EN)
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                SettingsBody(
                    state = state,
                    formats = formats,
                    actions = SettingsBodyActions(),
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
        // Hero 仍不带版本；关于卡滚动后显示完整版本。
        assertBrandWithoutVersion()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("3.3.0"))
        rule.onNodeWithText("3.3.0").assertIsDisplayed()
    }
}
