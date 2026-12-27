package com.cov.justdiary.ui.diary

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.cov.justdiary.JustDiaryApplication
import com.cov.justdiary.model.DateUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = JustDiaryApplication::class)
class DiaryImmersiveInsetTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `diary content draws behind status bar while top bar stays inset`() {
        val app = RuntimeEnvironment.getApplication() as JustDiaryApplication
        val dayKey = DateUtil.dayKeyForUtc(System.currentTimeMillis(), app.container.settings.load().dayStartHour)
        rule.setContent { DiaryPageScreen(dayKey = dayKey, onClose = {}) }
        rule.waitUntil(10_000) { rule.onAllNodesWithTag(DiaryTopBarTestTag).fetchSemanticsNodes().isNotEmpty() }

        val decor = rule.activity.window.decorView
        val px = (72 * decor.resources.displayMetrics.density).toInt()
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, px, 0, 0))
            .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(0, px, 0, 0))
            .build()
            .toWindowInsets()!!
        decor.setOnApplyWindowInsetsListener { v, incoming ->
            v.onApplyWindowInsets(incoming)
            incoming
        }
        decor.dispatchApplyWindowInsets(insets)
        rule.waitForIdle()

        val topBar = rule.onNodeWithTag(DiaryTopBarTestTag).getUnclippedBoundsInRoot()
        val list = rule.onNodeWithTag(DiaryReadListTestTag).getUnclippedBoundsInRoot()
        assertEquals("顶栏应位于 72dp 状态栏下方", 72f, topBar.top.value, 1f)
        assertEquals("列表视口应从 y=0 开始，内容可滚到状态栏下方", 0f, list.top.value, 1f)
        assertTrue("列表应延伸到顶栏下方", list.bottom > topBar.bottom + 20.dp)

        // 同一路由切到编辑态后，顶栏仍避开状态栏，编辑视口仍由同一个顶部策略承载。
        rule.onNodeWithTag(DiaryWriteTopBarTestTag).performClick()
        rule.waitUntil(10_000) {
            rule.onAllNodesWithTag(DiaryWriteTopBarTestTag).fetchSemanticsNodes().isEmpty()
        }
        rule.waitForIdle()
        val editorBar = rule.onNodeWithTag(DiaryTopBarTestTag).getUnclippedBoundsInRoot()
        assertEquals("编辑态顶栏仍位于 72dp 状态栏下方", 72f, editorBar.top.value, 1f)
    }
}
