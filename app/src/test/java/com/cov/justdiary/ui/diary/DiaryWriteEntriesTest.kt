package com.cov.justdiary.ui.diary

import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.cov.justdiary.JustDiaryApplication
import com.cov.justdiary.R
import com.cov.justdiary.model.DateUtil
import com.cov.justdiary.ui.components.HomeWriteFabTestTag
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 日记路由确认没有 FAB；阅读顶栏的“写日记”与列表末尾 CTA 仍进入既有编辑器。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = JustDiaryApplication::class)
class DiaryWriteEntriesTest {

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
    fun `reading route has no fab and the top write action enters the existing editor`() {
        val dayKey = todayKey()
        rule.setContent {
            DiaryPageScreen(dayKey = dayKey, onClose = {})
        }

        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithTag(DiaryWriteTopBarTestTag).fetchSemanticsNodes().isNotEmpty()
        }
        val topBar = rule.onNodeWithTag(DiaryTopBarTestTag).getUnclippedBoundsInRoot()
        val list = rule.onNodeWithTag(DiaryReadListTestTag).getUnclippedBoundsInRoot()
        assertTrue(
            "阅读列表视口必须与悬浮顶栏同起点，不能被顶栏槽位向下挤" +
                "（列表顶 ${list.top} / 顶栏顶 ${topBar.top}）",
            kotlin.math.abs((list.top - topBar.top).value) <= 1f,
        )
        assertTrue(
            "阅读列表应延伸到悬浮顶栏下方（列表底 ${list.bottom} / 顶栏底 ${topBar.bottom}）",
            list.bottom > topBar.bottom + 20.dp,
        )
        rule.onNodeWithTag(HomeWriteFabTestTag).assertDoesNotExist()
        rule.onNodeWithTag(DiaryWriteTopBarTestTag)
            .assertIsDisplayed()
            .performClick()

        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithContentDescription(app.getString(R.string.save))
                .fetchSemanticsNodes().isNotEmpty()
        }
        rule.waitUntil(timeoutMillis = 10_000) { findEditorEditText() != null }
        rule.onNodeWithTag(HomeWriteFabTestTag).assertDoesNotExist()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithTag(DiaryWriteTopBarTestTag).fetchSemanticsNodes().isEmpty()
        }
        rule.onNodeWithTag(DiaryWriteTopBarTestTag).assertDoesNotExist()
    }
}
