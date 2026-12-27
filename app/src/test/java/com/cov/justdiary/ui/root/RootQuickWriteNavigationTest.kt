package com.cov.justdiary.ui.root

import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.cov.justdiary.JustDiaryApplication
import com.cov.justdiary.R
import com.cov.justdiary.app.LaunchIntent
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.DateUtil
import com.cov.justdiary.ui.components.QuickWriteFabTestTag
import com.cov.justdiary.ui.theme.JustDiaryTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * C6.6：根导航的 quick-write one-shot 回归。
 *
 * 真实 RootScreen / HomeScreen / DiaryPageScreen / ViewModel / DB：
 * 1. 首页 QuickWriteFab → DiaryPageScreen 以 startInWrite=true 直接进编辑；
 * 2. 关闭后普通深链（onOpenDay 路径）打开同一天 → 阅读模式（不是编辑）；
 * 3. 普通入口没有被 onQuickWrite 的 one-shot 污染。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = JustDiaryApplication::class, qualifiers = "w360dp-h800dp")
class RootQuickWriteNavigationTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val app: JustDiaryApplication
        get() = RuntimeEnvironment.getApplication() as JustDiaryApplication
    private val marker = "Root quick write marker"

    @After
    fun clearLaunchIntent() {
        LaunchIntent.clear()
    }

    private fun findEditorEditText(): EditText? {
        fun walk(view: View): EditText? {
            if (view is EditText) return view
            if (view is ViewGroup) {
                for (i in 0 until view.childCount) walk(view.getChildAt(i))?.let { return it }
            }
            return null
        }
        return walk(rule.activity.window.decorView)
    }

    private fun waitForText(text: String) {
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForNoText(text: String) {
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun `quick write enters edit once then ordinary deep link opens the same day in read mode`() {
        val settings = app.container.settings.load()
        val now = System.currentTimeMillis()
        val dayKey = DateUtil.dayKeyForUtc(now, settings.dayStartHour)
        runBlocking {
            app.container.repository.addBlock(
                startTimeUtc = now,
                contentJson = ContentFlatten.serializeContent(listOf(ContentPart(text = marker))),
                dayStartHour = settings.dayStartHour,
            )
        }

        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                RootScreen()
            }
        }

        // Home loads today (with content) → QuickWriteFab appears.
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithTag(QuickWriteFabTestTag).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag(QuickWriteFabTestTag).performClick()

        // 1) 直接进编辑（新建片段），不是先阅读再点铅笔。
        rule.waitUntil(timeoutMillis = 10_000) { findEditorEditText() != null }
        rule.onNodeWithTag(QuickWriteFabTestTag).assertDoesNotExist()

        // 空的新片段按返回 → 回阅读态（不关页）。
        rule.onNodeWithContentDescription(app.getString(R.string.a11y_back)).performClick()
        rule.waitUntil(timeoutMillis = 10_000) { findEditorEditText() == null }
        waitForText(marker)

        // 阅读态再按返回 → 关闭日记页，回到首页。
        rule.onNodeWithContentDescription(app.getString(R.string.a11y_back)).performClick()
        waitForNoText(marker)

        // 2) 普通 onOpenDay 路径（深链）打开同一天 → 仍是阅读模式，不是编辑。
        rule.runOnUiThread {
            LaunchIntent.consume(
                Intent(Intent.ACTION_VIEW, Uri.parse("justdiary://editor?dayKey=$dayKey")),
            )
        }
        waitForText(marker)
        rule.waitUntil(timeoutMillis = 10_000) { findEditorEditText() == null }
    }
}
