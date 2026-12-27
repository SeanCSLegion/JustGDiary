package com.cov.justdiary.ui.diary

import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.cov.justdiary.JustDiaryApplication
import com.cov.justdiary.model.DateUtil
import com.cov.justdiary.ui.components.QuickWriteFabTestTag
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * C6.6：阅读态的 QuickWriteFab 走既有的 `viewModel.enterWrite()`，直接进编辑器；
 * 编辑模式隐藏。真实 DiaryPageScreen（真 ViewModel / 真 Composable），不 mock 路由。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = JustDiaryApplication::class)
class DiaryQuickWriteFabTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val app: JustDiaryApplication
        get() = RuntimeEnvironment.getApplication() as JustDiaryApplication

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

    private fun todayKey(): String {
        val settings = app.container.settings.load()
        return DateUtil.dayKeyForUtc(System.currentTimeMillis(), settings.dayStartHour)
    }

    @Test
    fun `reading fab enters the existing editor and hides while editing`() {
        val dayKey = todayKey()
        rule.setContent {
            DiaryPageScreen(dayKey = dayKey, onClose = {})
        }

        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithTag(QuickWriteFabTestTag).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag(QuickWriteFabTestTag)
            .assertIsDisplayed()
            .performClick()

        rule.waitUntil(timeoutMillis = 10_000) { findEditorEditText() != null }
        rule.onNodeWithTag(QuickWriteFabTestTag).assertDoesNotExist()
    }
}
