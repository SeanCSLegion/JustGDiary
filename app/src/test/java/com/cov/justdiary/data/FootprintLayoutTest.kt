package com.cov.justdiary.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 足迹布局的纯函数：读取时 sanitize、显隐、尺寸、顺序。 */
class FootprintLayoutTest {

    @Test
    fun `default layout has six visible cards in the documented order`() {
        val layout = FootprintLayoutDefaults.DEFAULT
        assertEquals(
            listOf(
                FootprintCardId.Overview, FootprintCardId.Streak, FootprintCardId.MonthlyBest,
                FootprintCardId.TimeOfDay, FootprintCardId.Weekday, FootprintCardId.Monthly,
            ),
            layout.cards.map { it.id },
        )
        assertTrue(layout.visibleCards().isNotEmpty())
        assertEquals(6, layout.visibleCards().size)
    }

    @Test
    fun `default cards pair equal heights so no row leaves a hole`() {
        val rows = mutableListOf<MutableList<FootprintCardConfig>>()
        var used = 0
        var row = mutableListOf<FootprintCardConfig>()
        FootprintLayoutDefaults.DEFAULT.cards.forEach { card ->
            row += card
            used += card.width
            if (used == 4) {
                rows += row
                row = mutableListOf()
                used = 0
            }
        }
        assertEquals("默认布局必须恰好铺满 4 列", 0, used)
        rows.forEach { items ->
            assertEquals("同一行内高度一致", 1, items.map { it.height }.distinct().size)
        }
        assertEquals("最终没有孤立半行", 4, rows.last().sumOf { it.width })
    }

    @Test
    fun `sanitize drops unknown duplicates and appends missing cards`() {
        val broken = FootprintLayout(
            cards = listOf(
                FootprintCardConfig(FootprintCardId.Monthly, width = 4, height = 4),
                FootprintCardConfig(FootprintCardId.Monthly, width = 2, height = 2),
                FootprintCardConfig(FootprintCardId.Overview, width = 3, height = 9),
            ),
        )
        val fixed = FootprintLayoutDefaults.sanitize(broken)
        assertEquals(6, fixed.cards.size)
        assertEquals(1, fixed.cards.count { it.id == FootprintCardId.Monthly })
        assertEquals(FootprintLayoutDefaults.defaultSize(FootprintCardId.Overview), fixed.cards.first { it.id == FootprintCardId.Overview }.let { it.width to it.height })
        assertEquals(FootprintCardId.Overview, fixed.cards[1].id)
    }

    @Test
    fun `all hidden cards keep overview visible`() {
        val hidden = FootprintLayoutDefaults.DEFAULT.copy(
            cards = FootprintLayoutDefaults.DEFAULT.cards.map { it.copy(visible = false) },
        )
        val fixed = FootprintLayoutDefaults.sanitize(hidden)
        assertEquals(listOf(FootprintCardId.Overview), fixed.visibleCards().map { it.id })
    }

    @Test
    fun `toggle keeps at least one visible card`() {
        var layout = FootprintLayoutDefaults.DEFAULT
        layout.cards.forEach { layout = FootprintLayoutDefaults.toggle(layout, it.id) }
        assertFalse(layout.visibleCards().isEmpty())
        assertTrue(layout.visibleCards().any { it.id == FootprintCardId.Overview })
    }

    @Test
    fun `set size rejects combinations the card does not support`() {
        val layout = FootprintLayoutDefaults.DEFAULT
        val invalid = FootprintLayoutDefaults.setSize(layout, FootprintCardId.Monthly, width = 2, height = 2)
        assertEquals(layout, invalid)

        val valid = FootprintLayoutDefaults.setSize(layout, FootprintCardId.Monthly, width = 2, height = 4)
        assertEquals(2 to 4, valid.config(FootprintCardId.Monthly)!!.let { it.width to it.height })
    }

    @Test
    fun `move swaps with the neighbour and clamps at the ends`() {
        val layout = FootprintLayoutDefaults.DEFAULT
        val moved = FootprintLayoutDefaults.move(layout, FootprintCardId.Streak, -1)
        assertEquals(FootprintCardId.Streak, moved.cards.first().id)
        assertEquals("越界移动不变", moved, FootprintLayoutDefaults.move(moved, FootprintCardId.Streak, -1))
        assertEquals(
            "向下移动一位",
            FootprintCardId.MonthlyBest,
            FootprintLayoutDefaults.move(layout, FootprintCardId.Streak, 1).cards[1].id,
        )
    }

    @Test
    fun `moveTo drags a card into the target slot in either direction`() {
        val layout = FootprintLayoutDefaults.DEFAULT
        val down = FootprintLayoutDefaults.moveTo(layout, FootprintCardId.Overview, FootprintCardId.MonthlyBest)
        assertEquals(
            listOf(
                FootprintCardId.Streak, FootprintCardId.MonthlyBest, FootprintCardId.Overview,
                FootprintCardId.TimeOfDay, FootprintCardId.Weekday, FootprintCardId.Monthly,
            ),
            down.cards.map { it.id },
        )
        val up = FootprintLayoutDefaults.moveTo(layout, FootprintCardId.Monthly, FootprintCardId.Streak)
        assertEquals(
            listOf(
                FootprintCardId.Overview, FootprintCardId.Monthly, FootprintCardId.Streak,
                FootprintCardId.MonthlyBest, FootprintCardId.TimeOfDay, FootprintCardId.Weekday,
            ),
            up.cards.map { it.id },
        )
        assertEquals("自己拖到自己不变", layout, FootprintLayoutDefaults.moveTo(layout, FootprintCardId.Streak, FootprintCardId.Streak))
    }

    @Test
    fun `moving to the next visible card steps over hidden cards`() {
        val layout = FootprintLayoutDefaults.toggle(FootprintLayoutDefaults.DEFAULT, FootprintCardId.MonthlyBest)
        val visible = layout.visibleCards()
        val streak = visible.indexOfFirst { it.id == FootprintCardId.Streak }
        val moved = FootprintLayoutDefaults.moveTo(layout, FootprintCardId.Streak, visible[streak + 1].id)
        assertEquals(
            "可见顺序里 Streak 的下一位是 TimeOfDay，不应与隐藏的 MonthlyBest 交换",
            listOf(
                FootprintCardId.Overview, FootprintCardId.TimeOfDay, FootprintCardId.Streak,
                FootprintCardId.Weekday, FootprintCardId.Monthly,
            ),
            moved.visibleCards().map { it.id },
        )
    }

    @Test
    fun `reset returns the documented default`() {
        val changed = FootprintLayoutDefaults.toggle(FootprintLayoutDefaults.DEFAULT, FootprintCardId.Monthly)
        assertEquals(FootprintLayoutDefaults.DEFAULT, FootprintLayoutDefaults.reset())
        assertFalse(FootprintLayoutDefaults.sanitize(changed).visibleCards().any { it.id == FootprintCardId.Monthly })
    }
}
