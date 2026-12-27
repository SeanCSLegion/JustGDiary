package com.cov.justdiary.ui.search

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.cov.justdiary.JustDiaryApplication
import com.cov.justdiary.data.SearchUiState
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 模拟状态栏 inset：搜索页 Hero 的渐变高度直接来自共享 PageHeroContent，
 * 搜索框与后续内容统一按 16dp 分隔。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = JustDiaryApplication::class, qualifiers = "w360dp-h900dp-mdpi")
class SearchInsetTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun bounds(tag: String) =
        rule.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()

    @Test
    fun `expanded search hero includes the top inset and keeps 16dp gaps`() {
        rule.setContent {
            JustDiaryTheme(themeMode = AppSettings.THEME_LIGHT, dynamicColor = false) {
                SearchScreen(
                    state = SearchUiState(),
                    filterItems = emptyList(),
                    appLanguage = AppSettings.LANGUAGE_EN,
                )
            }
        }
        rule.waitForIdle()

        val decor = rule.activity.window.decorView
        val px = (52 * decor.resources.displayMetrics.density).toInt()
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

        val surface = bounds("search_hero_surface")
        val hero = bounds("search_hero")
        val field = bounds("search_field")
        val filter = bounds("search_filter_card")
        val start = bounds("search_start_card")

        assertEquals("Hero 渐变高度必须与共享 PageHeroContent 完全一致", hero.bottom - hero.top, surface.bottom - surface.top)
        assertTrue(
            "含 52dp 状态栏 inset 的 Hero 应高于 238dp 基准（实际 ${surface.bottom - surface.top}）",
            (surface.bottom - surface.top) > 238.dp,
        )
        assertEquals("Hero 底 → 搜索框顶 16dp", 16f, (field.top - surface.bottom).value, 0.75f)
        assertEquals("搜索框底 → 时间筛选卡顶 16dp", 16f, (filter.top - field.bottom).value, 0.75f)
        assertEquals("时间筛选卡底 → 搜索区域顶 16dp", 16f, (start.top - filter.bottom).value, 0.75f)
    }
}
