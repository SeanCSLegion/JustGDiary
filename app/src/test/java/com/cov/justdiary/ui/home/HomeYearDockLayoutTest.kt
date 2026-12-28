package com.cov.justdiary.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.ui.components.FloatingDockDefaults
import com.cov.justdiary.ui.components.HomeWriteFabTestTag
import com.cov.justdiary.ui.components.LocalBottomDockClearance
import com.cov.justdiary.ui.root.ExpressiveNavigationBar
import com.cov.justdiary.ui.root.ExpressiveNavigationBarTestTag
import com.cov.justdiary.ui.adaptive.AdaptiveLayout
import com.cov.justdiary.ui.adaptive.LocalAdaptiveLayout
import com.cov.justdiary.model.DateUtil
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * #39 回归：组合真实 Root 同款悬浮底栏后，年历必须使用 `bandH - clearance` 的有效高度。
 *
 * 旧的 `HomeYearLightPreview` 只渲染 HomeScreen（clearance = 0），看不到底栏遮挡；
 * 这里在测试里叠加真实 [ExpressiveNavigationBar] 覆盖层并下发 clearance，逐张检查
 * 12 张迷你月的矩形都停在底栏上方、首排不被顶栏裁切，且最下一排仍可点击。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class HomeYearDockLayoutTest {

    @get:Rule
    val rule = createComposeRule()

    private val today = LocalDate.of(2026, 9, 28)
    private val context get() = RuntimeEnvironment.getApplication()

    private fun setHome(fontScale: Float = 1f) {
        val formats = DateFormats.forContext(context, AppSettings.LANGUAGE_EN)
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                val baseDensity = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(baseDensity.density, fontScale),
                    LocalBottomDockClearance provides FloatingDockDefaults.Clearance,
                    LocalAdaptiveLayout provides AdaptiveLayout(
                        width = 360f,
                        height = 800f,
                    ),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        HomeScreen(
                            modifier = Modifier.fillMaxSize(),
                            today = today,
                            initialMode = HomeViewMode.YEAR,
                            initialSelectedDate = today,
                            flags = setOf(DateUtil.dayKeyOf(today)),
                            showLunar = false,
                            dateFormats = formats,
                            dayBlocks = emptyList(),
                            imageLoader = { null },
                        )
                        ExpressiveNavigationBar(
                            selected = com.cov.justdiary.ui.root.AppTab.Home,
                            onSelect = {},
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
    }

    private fun assertTwelveMonthsAboveDock() {
        val formats = DateFormats.forContext(context, AppSettings.LANGUAGE_EN)
        val root = rule.onRoot().getUnclippedBoundsInRoot()
        val dock = rule.onNodeWithTag(ExpressiveNavigationBarTestTag)
            .getUnclippedBoundsInRoot()
        val clearanceBottom = root.bottom - FloatingDockDefaults.Clearance
        assertTrue(
            "测试底栏可见且位于底部（dock=${dock.top}..${dock.bottom}）",
            dock.top >= root.top && dock.bottom <= root.bottom + 0.5.dp,
        )
        for (month in 1..12) {
            val label = formats.monthName(LocalDate.of(2026, month, 1))
            val node = rule.onNode(hasClickAction() and hasContentDescription(label))
            node.assertExists()
            val bounds = node.getUnclippedBoundsInRoot()
            assertTrue(
                "$label 的卡片底边不能进入悬浮底栏覆盖区（card=${bounds.bottom}, " +
                    "clearanceBottom=$clearanceBottom, dockTop=${dock.top}）",
                bounds.bottom <= clearanceBottom + 0.5.dp && bounds.bottom <= dock.top + 0.5.dp,
            )
            assertTrue(
                "$label 的卡片不能被顶栏 / 年份标题裁切（cardTop=${bounds.top}）",
                bounds.top >= root.top + CalendarLayout.HEADER_H.dp - 0.5.dp,
            )
        }
    }

    @Test
    fun `all twelve months sit above the floating dock and the last row is clickable`() {
        setHome()
        assertTwelveMonthsAboveDock()

        val december = rule.onNode(
            hasClickAction() and hasContentDescription(
                DateFormats.forContext(context, AppSettings.LANGUAGE_EN)
                    .monthName(LocalDate.of(2026, 12, 1)),
            ),
        )
        december.performClick()
        rule.waitForIdle()
        // 点最下一排的 12 月回到月态，且今天可写 → FAB 重新出现。
        rule.onNodeWithTag(HomeWriteFabTestTag).assertExists()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w320dp-h640dp")
    fun `narrow 320dp window keeps twelve months above the dock`() {
        setHome()
        assertTwelveMonthsAboveDock()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w500dp-h600dp")
    fun `small non split window keeps twelve months above the dock`() {
        setHome()
        assertTwelveMonthsAboveDock()
    }

    @Test
    fun `two times font scale keeps twelve months above the dock`() {
        setHome(fontScale = 2f)
        assertTwelveMonthsAboveDock()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w500dp-h360dp")
    fun `very short window falls back to scrolling full size months above the dock`() {
        setHome()
        val formats = DateFormats.forContext(context, AppSettings.LANGUAGE_EN)
        val labels = (1..12).map { formats.monthName(LocalDate.of(2026, it, 1)) }
        labels.forEach { label ->
            rule.onNode(hasClickAction() and hasContentDescription(label)).assertExists()
        }
        val root = rule.onRoot().getUnclippedBoundsInRoot()
        val dock = rule.onNodeWithTag(ExpressiveNavigationBarTestTag)
            .getUnclippedBoundsInRoot()
        val december = rule.onNode(
            hasClickAction() and hasContentDescription(
                formats.monthName(LocalDate.of(2026, 12, 1)),
            ),
        )
        december.performScrollTo()
        rule.waitForIdle()
        val bounds = december.getUnclippedBoundsInRoot()
        assertTrue(
            "滚动到底后 12 月必须完整停在底栏上方（card=${bounds.top}..${bounds.bottom}, " +
                "dockTop=${dock.top}）",
            bounds.bottom <= root.bottom - FloatingDockDefaults.Clearance + 0.5.dp &&
                bounds.bottom <= dock.top + 0.5.dp,
        )
        december.performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(HomeWriteFabTestTag).assertExists()
    }
}
