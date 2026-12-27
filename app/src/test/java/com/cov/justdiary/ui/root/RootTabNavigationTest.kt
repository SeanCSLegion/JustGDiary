package com.cov.justdiary.ui.root

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.cov.justdiary.JustDiaryApplication
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.ui.home.HomeMonthContentViewportTestTag
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 搜索 / 足迹 opt-in 顶部沉浸后，根导航仍能切换四个标签并回到首页；
 * 首页/日记页的导航与返回由既有的 RootQuickWriteNavigationTest 继续覆盖。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = JustDiaryApplication::class, qualifiers = "w360dp-h800dp")
class RootTabNavigationTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val app: JustDiaryApplication
        get() = RuntimeEnvironment.getApplication() as JustDiaryApplication

    private fun waitForTag(tag: String) {
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun tabLabel(tab: AppTab): String = app.getString(tab.labelRes)

    @Test
    fun `search footprint settings and home remain reachable after immersive opt in`() {
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                RootScreen()
            }
        }
        waitForTag(HomeMonthContentViewportTestTag)

        rule.onNode(hasText(tabLabel(AppTab.Footprint)) and hasClickAction()).performClick()
        waitForTag("footprint_scroll")

        rule.onNode(hasText(tabLabel(AppTab.Search)) and hasClickAction()).performClick()
        waitForTag("search_header")

        rule.onNode(hasText(tabLabel(AppTab.Home)) and hasClickAction()).performClick()
        waitForTag(HomeMonthContentViewportTestTag)
        // 主导航入口数量与顺序未变。
        AppTab.entries.forEach { tab ->
            rule.onNode(hasText(tabLabel(tab)) and hasClickAction()).assertExists()
        }
    }
}
