package com.cov.justdiary.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlinx.coroutines.runBlocking

/**
 * `rememberModalBottomSheetState(skipPartiallyExpanded = true)` → `rememberBottomSheetState`
 * 的等值迁移守卫：初始 Hidden，只允许 Hidden / Expanded，没有 PartiallyExpanded 锚点。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@OptIn(ExperimentalMaterial3Api::class)
class BottomSheetStateMigrationTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `new bottom sheet state skips partial expanded and starts hidden`() {
        var state: SheetState? = null
        rule.setContent {
            state = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            )
        }
        rule.waitForIdle()

        val sheet = state!!
        assertEquals(SheetValue.Hidden, sheet.currentValue)
        assertEquals(SheetValue.Hidden, sheet.targetValue)
        assertFalse(sheet.isVisible)
        assertFalse(sheet.hasPartiallyExpandedState)

        // 与 skipPartiallyExpanded = true 的旧状态一致：不能进入 PartiallyExpanded。
        val error = runCatching { runBlocking { sheet.partialExpand() } }.exceptionOrNull()
        assertTrue(error is IllegalStateException)
    }
}
