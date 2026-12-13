package com.cov.justdiary.service

import android.content.Context
import com.cov.justdiary.data.FootprintCardId
import com.cov.justdiary.data.FootprintLayoutDefaults
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** 足迹布局本机持久化：重启保留、坏 JSON 回退、隐藏/尺寸/顺序都保存。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FootprintLayoutStoreRobolectricTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    @After
    fun tearDown() {
        context.getSharedPreferences(FootprintLayoutStore.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun `layout survives a new store instance`() {
        val store = FootprintLayoutStore(context)
        var layout = FootprintLayoutDefaults.DEFAULT
        layout = FootprintLayoutDefaults.toggle(layout, FootprintCardId.MonthlyBest)
        layout = FootprintLayoutDefaults.setSize(layout, FootprintCardId.Monthly, width = 2, height = 4)
        layout = FootprintLayoutDefaults.move(layout, FootprintCardId.Streak, delta = -1)
        store.save(layout)

        val reloaded = FootprintLayoutStore(context).load()
        assertEquals(layout, reloaded)
        assertFalse(reloaded.visibleCards().any { it.id == FootprintCardId.MonthlyBest })
        assertEquals(2, reloaded.config(FootprintCardId.Monthly)!!.width)
    }

    @Test
    fun `corrupt json falls back to the default layout`() {
        context.getSharedPreferences(FootprintLayoutStore.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(FootprintLayoutStore.KEY_LAYOUT, "{not json").commit()
        assertEquals(FootprintLayoutDefaults.DEFAULT, FootprintLayoutStore(context).load())
    }

    @Test
    fun `empty store starts with the default layout`() {
        assertEquals(FootprintLayoutDefaults.DEFAULT, FootprintLayoutStore(context).load())
        assertTrue(FootprintLayoutStore(context).load().visibleCards().isNotEmpty())
    }
}
