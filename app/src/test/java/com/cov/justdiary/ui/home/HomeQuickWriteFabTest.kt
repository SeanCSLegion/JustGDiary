package com.cov.justdiary.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.EditBlock
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.ui.adaptive.AdaptiveLayout
import com.cov.justdiary.ui.adaptive.LocalAdaptiveLayout
import com.cov.justdiary.ui.components.HomeWriteFabTestTag
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * 首页 HomeWriteFab 的月/周显示、年隐藏、不可写日隐藏与点击回调。
 *
 * 直接驱动真实 HomeScreen（初始 mode 是 preview/test 的初态注入，之后走同一套状态机）；
 * 纯策略另测 morph / 分栏。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class HomeQuickWriteFabTest {

    @get:Rule
    val rule = createComposeRule()

    private val today = LocalDate.of(2026, 9, 28)
    private val context get() = RuntimeEnvironment.getApplication()

    private fun contentBlocks(): List<EditBlock> {
        val json = ContentFlatten.serializeContent(listOf(ContentPart(text = "Preview entry")))
        return listOf(
            EditBlock(
                id = 1L,
                diaryId = 1L,
                startTimeUtc = 1_790_000_000_000L,
                contentJson = json,
                searchText = "Preview entry",
                createdUtc = 1_790_000_000_000L,
                updatedUtc = 1_790_000_000_000L,
            ),
        )
    }

    private fun setHome(
        initialMode: HomeViewMode = HomeViewMode.MONTH,
        initialSelectedDate: LocalDate = today,
        dayBlocks: List<EditBlock>? = emptyList(),
        onOpenDay: (LocalDate) -> Unit = {},
        onQuickWrite: (LocalDate) -> Unit = {},
        adaptive: AdaptiveLayout? = null,
    ) {
        val formats = DateFormats.forContext(context, AppSettings.LANGUAGE_EN)
        rule.setContent {
            JustDiaryTheme {
                val adaptiveNow = LocalAdaptiveLayout.current
                CompositionLocalProvider(
                    LocalAdaptiveLayout provides (adaptive ?: adaptiveNow),
                ) {
                    HomeScreen(
                        today = today,
                        initialMode = initialMode,
                        initialSelectedDate = initialSelectedDate,
                        flags = emptySet(),
                        showLunar = false,
                        dateFormats = formats,
                        dayBlocks = dayBlocks,
                        onOpenDay = onOpenDay,
                        onQuickWrite = onQuickWrite,
                    )
                }
            }
        }
    }

    private fun fabTexts(): List<String> =
        rule.onNodeWithTag(HomeWriteFabTestTag)
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .map { it.text }

    private fun assertFloatingFabBounds() {
        val root = rule.onRoot().getUnclippedBoundsInRoot()
        val fab = rule.onNodeWithTag(HomeWriteFabTestTag).getUnclippedBoundsInRoot()
        val rootWidth = root.right - root.left
        val fabWidth = fab.right - fab.left

        assertTrue(
            "FAB 只能占图标+文字的自有宽度，不能撑满整行（实际 $fabWidth / 屏宽 $rootWidth）",
            fabWidth.value < rootWidth.value * 0.7f,
        )
        assertEquals(
            "FAB 右边缘应距内容区右侧 16dp",
            16f,
            (root.right - fab.right).value,
            1f,
        )
        assertEquals(
            "FAB 底边应距内容区底部 16dp",
            16f,
            (root.bottom - fab.bottom).value,
            1f,
        )
        assertEquals("首页写作胶囊视觉高度固定为 64dp", 64f, (fab.bottom - fab.top).value, 1f)
    }

    @Test
    fun `month view shows quick write fab and click calls onQuickWrite with selected date`() {
        var quick: LocalDate? = null
        var opened: LocalDate? = null
        setHome(
            initialMode = HomeViewMode.MONTH,
            onOpenDay = { opened = it },
            onQuickWrite = { quick = it },
        )

        rule.onNodeWithTag(HomeWriteFabTestTag)
            .assertIsDisplayed()
            .assertHasClickAction()
            .performClick()
        assertEquals(today, quick)
        assertEquals(null, opened)
        assertTrue(fabTexts().contains(context.getString(R.string.index_write)))
    }

    @Test
    fun `month view uses continue writing label when today already has entries`() {
        setHome(dayBlocks = contentBlocks())
        rule.onNodeWithTag(HomeWriteFabTestTag).assertIsDisplayed()
        assertTrue(fabTexts().contains(context.getString(R.string.index_continue_write)))
    }

    @Test
    fun `week view also shows quick write fab and clicks the selected day`() {
        var quick: LocalDate? = null
        setHome(
            initialMode = HomeViewMode.WEEK,
            dayBlocks = contentBlocks(),
            onQuickWrite = { quick = it },
        )

        rule.onNodeWithTag(HomeWriteFabTestTag)
            .assertIsDisplayed()
            .assertHasClickAction()
            .performClick()
        assertEquals(today, quick)
        assertTrue(fabTexts().contains(context.getString(R.string.index_continue_write)))
    }

    @Test
    fun `week view exposes only the home write fab as its write entry`() {
        setHome(initialMode = HomeViewMode.WEEK, dayBlocks = contentBlocks())

        rule.onAllNodesWithText(context.getString(R.string.index_continue_write))
            .assertCountEquals(1)
        rule.onNodeWithTag(HomeWriteFabTestTag).assertIsDisplayed()
    }

    @Test
    fun `year view hides quick write fab`() {
        setHome(initialMode = HomeViewMode.YEAR)
        rule.onNodeWithTag(HomeWriteFabTestTag).assertDoesNotExist()
    }

    @Test
    fun `history and future read-only dates hide quick write fab`() {
        setHome(
            initialMode = HomeViewMode.WEEK,
            initialSelectedDate = today.minusDays(1),
            dayBlocks = contentBlocks(),
        )
        rule.onNodeWithTag(HomeWriteFabTestTag).assertDoesNotExist()
    }

    @Test
    fun `future date hides quick write fab even in month view`() {
        setHome(
            initialMode = HomeViewMode.MONTH,
            initialSelectedDate = today.plusDays(1),
        )
        rule.onNodeWithTag(HomeWriteFabTestTag).assertDoesNotExist()
    }

    @Test
    fun `month fab floats over the full calendar content without a reserved band`() {
        setHome(dayBlocks = contentBlocks())

        assertFloatingFabBounds()
        val root = rule.onRoot().getUnclippedBoundsInRoot()
        val viewport = rule.onNodeWithTag(HomeMonthContentViewportTestTag)
            .getUnclippedBoundsInRoot()
        assertTrue(
            "月历内容视口必须一直铺到内容区底部，不能被 FAB 占掉一整条横向带" +
                "（视口底 ${viewport.bottom} / 内容区底 ${root.bottom}）",
            viewport.bottom >= root.bottom - 1.dp,
        )
    }

    @Test
    fun `week fab floats over the full day panel viewport without a reserved band`() {
        setHome(initialMode = HomeViewMode.WEEK, dayBlocks = contentBlocks())

        assertFloatingFabBounds()
        val root = rule.onRoot().getUnclippedBoundsInRoot()
        val viewport = rule.onNodeWithTag(DayPanelScrollViewportTestTag)
            .getUnclippedBoundsInRoot()
        assertTrue(
            "周视图内容视口必须一直铺到内容区底部，不能被 FAB 占掉一整条横向带" +
                "（视口底 ${viewport.bottom} / 内容区底 ${root.bottom}）",
            viewport.bottom >= root.bottom - 1.dp,
        )
    }

    @Test
    @Config(sdk = [35], qualifiers = "w840dp-h420dp")
    fun `wide split fab floats over the full day panel without a reserved band`() {
        setHome(
            dayBlocks = contentBlocks(),
            adaptive = AdaptiveLayout(width = 840f, height = 420f),
        )

        assertFloatingFabBounds()
        val root = rule.onRoot().getUnclippedBoundsInRoot()
        val viewport = rule.onNodeWithTag(DayPanelScrollViewportTestTag)
            .getUnclippedBoundsInRoot()
        assertTrue(
            "分栏右栏视口必须一直铺到内容区底部，不能被 FAB 占掉一整条横向带" +
                "（视口底 ${viewport.bottom} / 内容区底 ${root.bottom}）",
            viewport.bottom >= root.bottom - 1.dp,
        )
    }

    @Test
    fun `policy hides during morph and year, allows month week and split month`() {
        val todayKey = "2026-09-28"
        assertTrue(homeQuickWriteFabVisible(HomeViewMode.MONTH, false, false, todayKey, todayKey))
        assertTrue(homeQuickWriteFabVisible(HomeViewMode.WEEK, false, false, todayKey, todayKey))
        assertTrue(homeQuickWriteFabVisible(HomeViewMode.MONTH, false, true, todayKey, todayKey))
        assertFalse(homeQuickWriteFabVisible(HomeViewMode.YEAR, false, false, todayKey, todayKey))
        assertFalse(homeQuickWriteFabVisible(HomeViewMode.MONTH, true, false, todayKey, todayKey))
        assertFalse(homeQuickWriteFabVisible(HomeViewMode.WEEK, true, false, todayKey, todayKey))
        assertFalse(homeQuickWriteFabVisible(HomeViewMode.MONTH, false, false, "2026-09-27", todayKey))
    }
}
