package com.cov.justdiary.ui.settings

import android.text.format.Formatter
import androidx.core.app.NotificationCompat
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.cov.justdiary.R
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.service.ReleaseDownloadNotification
import com.cov.justdiary.service.StorageUsage
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 3.0.0 后设置页纠正：
 * - 不允许折叠/展开/二级入口；
 * - 更新镜像凭证直接显示在“检查更新”下方并可进入；
 * - 更新源不进入可见文本、contentDescription 或语义树；
 * - 存储只显示总大小，不显示 Journal / Images / Backups 明细；
 * - 中英文均生效。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsSimplifiedCopyTest {

    @get:Rule
    val rule = createComposeRule()

    private val context get() = RuntimeEnvironment.getApplication()

    private val totalStorageBytes = 2_621_440L + 18_874_368L + 1_258_291L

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
        appVersion = "3.0.0",
        storage = StorageUsage(
            databaseBytes = 2_621_440L,
            imagesBytes = 18_874_368L,
            backupBytes = 1_258_291L,
        ),
    )

    private fun setBody(
        onCheckUpdate: () -> Unit = {},
        onEditMirrorAuth: () -> Unit = {},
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
                    updateStatus = "",
                    onCheckUpdate = onCheckUpdate,
                    mirrorAuthConfigured = mirrorAuthConfigured,
                    onEditMirrorAuth = onEditMirrorAuth,
                    onExport = {},
                    onImport = {},
                )
            }
        }
    }

    private fun scrollTo(text: String) {
        rule.onNode(hasScrollAction()).performScrollToNode(hasText(text))
    }

    private fun semanticsStrings(): List<String> =
        rule.onAllNodes(SemanticsMatcher("all semantics nodes") { true }, useUnmergedTree = true)
            .fetchSemanticsNodes()
            .flatMap { node ->
                buildList {
                    node.config.getOrNull(SemanticsProperties.Text)?.forEach { add(it.text) }
                    node.config.getOrNull(SemanticsProperties.ContentDescription)?.let(::addAll)
                    node.config.getOrNull(SemanticsProperties.StateDescription)?.let(::add)
                }
            }

    private fun assertNoFoldedOrSourceUi() {
        val strings = semanticsStrings()
        assertTrue(
            "设置页不能出现折叠入口或展开状态",
            strings.none {
                it.contains("Advanced", ignoreCase = true) ||
                    it.contains("高级") ||
                    it.trim() in setOf("Expanded", "Collapsed", "已展开", "已收起")
            },
        )
        assertTrue(
            "设置页不能出现更新源标题或来源值",
            strings.none {
                it.contains("Update source", ignoreCase = true) ||
                    it.contains("更新源") ||
                    it.trim() in setOf("GitHub", "Update mirror", "更新镜像")
            },
        )
    }

    private fun assertDirectMirrorCredentialsRow() {
        val title = context.getString(R.string.update_mirror_auth_title)
        scrollTo(title)
        rule.onNodeWithText(title)
            .assertIsDisplayed()
            .assertHasClickAction()
    }

    private fun assertCheckUpdatesRow() {
        val check = context.getString(R.string.update_check)
        scrollTo(check)
        rule.onNodeWithText(check)
            .assertIsDisplayed()
            .assertHasClickAction()
    }

    @Test
    fun `english settings has no folded entry or update source and opens mirror credentials directly`() {
        var checks = 0
        var edits = 0
        setBody(
            onCheckUpdate = { checks++ },
            onEditMirrorAuth = { edits++ },
            mirrorAuthConfigured = true,
        )

        assertCheckUpdatesRow()
        rule.onNodeWithText(context.getString(R.string.update_check)).performClick()
        assertEquals(1, checks)

        assertDirectMirrorCredentialsRow()
        assertNoFoldedOrSourceUi()
        rule.onNodeWithText(context.getString(R.string.update_mirror_auth_title)).performClick()
        assertEquals(1, edits)
    }

    @Test
    fun `english storage row shows only one total size without category breakdown`() {
        setBody()
        val storage = context.getString(R.string.settings_storage)
        val formattedTotal = Formatter.formatShortFileSize(context, totalStorageBytes)
        val total = context.getString(R.string.settings_storage_total, formattedTotal)

        scrollTo(storage)
        rule.onNodeWithText(storage).assertIsDisplayed()
        rule.onAllNodesWithText(total, useUnmergedTree = true).assertCountEquals(1)
        rule.onNodeWithText(total, useUnmergedTree = true).assertIsDisplayed()

        val strings = semanticsStrings()
        assertTrue(
            "存储只显示总大小，不能再出现 Journal / Images / Backups 分类明细",
            strings.none {
                it.contains("Images") || it.contains("Backups")
            },
        )
    }

    @Test
    @Config(qualifiers = "zh-rCN")
    fun `chinese settings has no folded entry or update source and opens mirror credentials directly`() {
        var checks = 0
        var edits = 0
        setBody(
            onCheckUpdate = { checks++ },
            onEditMirrorAuth = { edits++ },
        )

        assertCheckUpdatesRow()
        rule.onNodeWithText(context.getString(R.string.update_check)).performClick()
        assertEquals(1, checks)

        assertDirectMirrorCredentialsRow()
        assertNoFoldedOrSourceUi()
        rule.onNodeWithText(context.getString(R.string.update_mirror_auth_title)).performClick()
        assertEquals(1, edits)
    }

    @Test
    @Config(qualifiers = "zh-rCN")
    fun `chinese storage row shows only one total size without category breakdown`() {
        setBody()
        val storage = context.getString(R.string.settings_storage)
        val formattedTotal = Formatter.formatShortFileSize(context, totalStorageBytes)
        val total = context.getString(R.string.settings_storage_total, formattedTotal)

        scrollTo(storage)
        rule.onNodeWithText(storage).assertIsDisplayed()
        rule.onAllNodesWithText(total, useUnmergedTree = true).assertCountEquals(1)
        rule.onNodeWithText(total, useUnmergedTree = true).assertIsDisplayed()

        val strings = semanticsStrings()
        assertTrue(
            "存储只显示总大小，不能再出现 日记 / 图片 / 备份 分类明细",
            strings.none {
                it.contains("日记 ") || it.contains("图片") || it.contains("· 备份")
            },
        )
    }

    @Test
    fun `download notification progress copy contains no update source`() {
        val info = ReleaseDownloadNotification.notificationInfo(
            context = context,
            percent = 50,
            downloaded = 512L,
            total = 1024L,
        )
        val text = info.notification.extras
            .getCharSequence(NotificationCompat.EXTRA_TEXT)
            .toString()

        assertTrue(text.contains("50%"))
        assertTrue(
            "下载进度通知也不能显示更新源",
            listOf("Update source", "GitHub", "Update mirror", "更新源", "更新镜像")
                .none { text.contains(it, ignoreCase = true) },
        )
    }
}
