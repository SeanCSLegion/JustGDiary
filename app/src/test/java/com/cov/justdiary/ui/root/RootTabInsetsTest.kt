package com.cov.justdiary.ui.root

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 根导航的顶部 inset 策略：带全宽 Hero / 渐变顶栏的页面（搜索、足迹、设置）显式
 * opt-in，页面内部消费 safeDrawing 顶部；首页等其他页面继续交给 Scaffold 统一避让。
 */
class RootTabInsetsTest {

    private val scaffoldPadding = PaddingValues(
        start = 8.dp,
        top = 24.dp,
        end = 10.dp,
        bottom = 72.dp,
    )

    private val immersiveTabs = listOf(AppTab.Footprint, AppTab.Search, AppTab.Settings)

    @Test
    fun `immersive tabs strip only the top inset and keep horizontal and bottom padding`() {
        immersiveTabs.forEach { tab ->
            val padded = tabContentPadding(
                tab = tab,
                innerPadding = scaffoldPadding,
                layoutDirection = LayoutDirection.Ltr,
            )
            assertEquals("${tab.name} start", 8.dp, padded.calculateStartPadding(LayoutDirection.Ltr))
            assertEquals("${tab.name} top", 0.dp, padded.calculateTopPadding())
            assertEquals("${tab.name} end", 10.dp, padded.calculateEndPadding(LayoutDirection.Ltr))
            assertEquals("${tab.name} bottom", 72.dp, padded.calculateBottomPadding())
        }
    }

    @Test
    fun `immersive mapping preserves rtl start and end`() {
        immersiveTabs.forEach { tab ->
            val padded = tabContentPadding(
                tab = tab,
                innerPadding = scaffoldPadding,
                layoutDirection = LayoutDirection.Rtl,
            )
            assertEquals("${tab.name} rtl start", 8.dp, padded.calculateStartPadding(LayoutDirection.Rtl))
            assertEquals("${tab.name} rtl end", 10.dp, padded.calculateEndPadding(LayoutDirection.Rtl))
            assertEquals("${tab.name} rtl top", 0.dp, padded.calculateTopPadding())
        }
    }

    @Test
    fun `home keeps the scaffold padding unchanged`() {
        assertSame(
            scaffoldPadding,
            tabContentPadding(AppTab.Home, scaffoldPadding, LayoutDirection.Ltr),
        )
    }

    @Test
    fun `only footprint search and settings opt into drawing behind the status bar`() {
        val optedIn = AppTab.entries.filter { it.drawsBehindStatusBar }.toSet()
        assertEquals(immersiveTabs.toSet(), optedIn)
        listOf(AppTab.Home).forEach { tab ->
            assertTrue("${tab.name} 不应跳过 Scaffold 顶部避让", !tab.drawsBehindStatusBar)
        }
    }
}
