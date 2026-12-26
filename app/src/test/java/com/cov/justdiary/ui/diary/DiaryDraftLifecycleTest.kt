package com.cov.justdiary.ui.diary

import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import com.cov.justdiary.JustDiaryApplication
import com.cov.justdiary.R
import com.cov.justdiary.app.AppContainer
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.DateUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 后台 / 退出路径的草稿回归：Activity 进 `ON_STOP`、顶栏返回时，编辑器里**最新**的内容
 * 必须同步落盘，不能只重启 250ms 去抖。
 *
 * 直接驱动生产 [DiaryPageScreen]（真 Compose + Robolectric 生命周期），所以它同时覆盖
 * `DiaryPageScreen` 的生命周期观察者与返回接线、`EditorScreen` 的 `EditorActions.flushDraft`
 * 上报、`DiaryDraftController.pendingDraft` 的同步更新与同步写盘这一整条链路。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = JustDiaryApplication::class)
class DiaryDraftLifecycleTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val app: JustDiaryApplication
        get() = RuntimeEnvironment.getApplication() as JustDiaryApplication

    private fun todayKey(container: AppContainer): String {
        val settings = container.settings.load()
        return DateUtil.dayKeyForUtc(System.currentTimeMillis(), settings.dayStartHour)
    }

    /** 编辑器是这条页面里唯一的 `EditText`（无搜索栏 / 无其他输入框）。 */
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

    @Test
    fun `ON_STOP synchronously persists the latest editor draft`() {
        val container = app.container
        val dayKey = todayKey(container)
        val key = "$dayKey#new"

        rule.setContent {
            DiaryPageScreen(dayKey = dayKey, onClose = {}, startInWrite = true)
        }
        rule.waitUntil(timeoutMillis = 10_000) { findEditorEditText() != null }
        val editor = findEditorEditText()!!

        // 模拟刚输入、250ms 去抖还没到：编辑器模型已被 TextWatcher 同步更新。
        rule.runOnUiThread { editor.setText("进后台前的最新草稿") }

        // Activity 走 ON_STOP（切后台 / 熄屏时进程随时可能被回收）。
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)

        // ON_STOP 返回时就应已经落盘（不等待任何去抖）。
        val saved = container.editorDrafts.load(key)
        assertNotNull("ON_STOP 必须在返回前同步写入最新草稿", saved)
        assertEquals(
            "进后台前的最新草稿",
            ContentFlatten.flattenContent(saved!!.contentJson),
        )
    }

    @Test
    fun `back from the editor flushes the latest draft before asking keep or discard`() {
        val container = app.container
        val dayKey = todayKey(container)
        val key = "$dayKey#new"

        rule.setContent {
            DiaryPageScreen(dayKey = dayKey, onClose = {}, startInWrite = true)
        }
        rule.waitUntil(timeoutMillis = 10_000) { findEditorEditText() != null }
        val editor = findEditorEditText()!!

        rule.runOnUiThread { editor.setText("返回前的最新草稿") }
        rule.onNodeWithContentDescription(app.getString(R.string.a11y_back)).performClick()

        // 顶栏返回先同步落盘，再弹出「保留 / 舍弃」确认框。
        rule.onNodeWithText(app.getString(R.string.editor_exit_title)).assertExists()
        val saved = container.editorDrafts.load(key)
        assertNotNull("返回路径必须在弹确认框前同步写入最新草稿", saved)
        assertEquals("返回前的最新草稿", ContentFlatten.flattenContent(saved!!.contentJson))

        rule.onNodeWithText(app.getString(R.string.editor_exit_keep)).performClick()
        rule.waitForIdle()
        assertEquals(
            "选择保留草稿后草稿仍在",
            "返回前的最新草稿",
            ContentFlatten.flattenContent(container.editorDrafts.load(key)!!.contentJson),
        )
    }
}
