package com.cov.justdiary.ui.root

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 根导航的顶部 inset 策略：默认页面交给 Scaffold，设置页主动把 Hero 铺到状态栏下。
 * 这里锁住的只是 padding 分配，Hero 内容如何消费 safeDrawing 顶部在设置页预览中验证。
 */
class RootTabInsetsTest {

    private val scaffoldPadding = PaddingValues(
        start = 8.dp,
        top = 24.dp,
        end = 10.dp,
        bottom = 72.dp,
    )

    @Test
    fun `settings strips only the top inset and keeps horizontal and bottom padding`() {
        val padded = tabContentPadding(
            tab = AppTab.Settings,
            innerPadding = scaffoldPadding,
            layoutDirection = LayoutDirection.Ltr,
        )
        assertEquals(8.dp, padded.calculateStartPadding(LayoutDirection.Ltr))
        assertEquals(0.dp, padded.calculateTopPadding())
        assertEquals(10.dp, padded.calculateEndPadding(LayoutDirection.Ltr))
        assertEquals(72.dp, padded.calculateBottomPadding())
    }

    @Test
    fun `settings mapping preserves rtl start and end`() {
        val padded = tabContentPadding(
            tab = AppTab.Settings,
            innerPadding = scaffoldPadding,
            layoutDirection = LayoutDirection.Rtl,
        )
        assertEquals(8.dp, padded.calculateStartPadding(LayoutDirection.Rtl))
        assertEquals(10.dp, padded.calculateEndPadding(LayoutDirection.Rtl))
        assertEquals(0.dp, padded.calculateTopPadding())
    }

    @Test
    fun `other tabs keep the scaffold padding unchanged`() {
        AppTab.entries.filterNot { it == AppTab.Settings }.forEach { tab ->
            assertSame(
                scaffoldPadding,
                tabContentPadding(tab, scaffoldPadding, LayoutDirection.Ltr),
            )
        }
    }

    @Test
    fun `only settings opts into drawing behind the status bar`() {
        assertTrue(AppTab.Settings.drawsBehindStatusBar)
        AppTab.entries.filterNot { it == AppTab.Settings }.forEach { tab ->
            assertFalse("${tab.name} 不应跳过 Scaffold 顶部避让", tab.drawsBehindStatusBar)
        }
    }
}
