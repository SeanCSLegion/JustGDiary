package com.cov.justdiary.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeCalendarNavigationTest {

    @Test
    fun `step month moves one key and clamps at ends`() {
        val start = CalendarGrid.MONTH_KEYS.first()
        assertEquals(CalendarGrid.MONTH_KEYS[1], HomeCalendarNavigation.stepMonthKey(start, 1))
        assertNull(HomeCalendarNavigation.stepMonthKey(start, -1))
        val end = CalendarGrid.MONTH_KEYS.last()
        assertNull(HomeCalendarNavigation.stepMonthKey(end, 1))
    }

    @Test
    fun `step day crosses months`() {
        assertEquals("2026-11-01", HomeCalendarNavigation.stepDayKey("2026-10-31", 1))
        assertEquals("2026-10-31", HomeCalendarNavigation.stepDayKey("2026-11-01", -1))
        assertNull(HomeCalendarNavigation.stepDayKey("bad", 1))
    }

    @Test
    fun `carry selection clamps to target month length`() {
        assertEquals(
            "2026-02-28",
            HomeCalendarNavigation.carrySelectionKey("2026-01-31", 202602),
        )
        assertEquals(
            "2026-12-15",
            HomeCalendarNavigation.carrySelectionKey("2026-11-15", 202612),
        )
    }

    @Test
    fun `page week crosses month and reports target key`() {
        val (key, month) = HomeCalendarNavigation.pageWeek("2026-11-14", 1)!!
        assertEquals("2026-11-21", key)
        assertEquals(202611, month)

        val (nextKey, nextMonth) = HomeCalendarNavigation.pageWeek("2026-11-28", 1)!!
        assertEquals("2026-12-05", nextKey)
        assertEquals(202612, nextMonth)
    }

    @Test
    fun `top bar follows the dominant layer during morph`() {
        assertEquals(
            HomeViewMode.MONTH,
            HomeCalendarNavigation.topBarMode(HomeViewMode.WEEK, true, 0.2f),
        )
        assertEquals(
            HomeViewMode.WEEK,
            HomeCalendarNavigation.topBarMode(HomeViewMode.WEEK, true, 0.6f),
        )
        assertEquals(
            HomeViewMode.MONTH,
            HomeCalendarNavigation.topBarMode(HomeViewMode.MONTH, false, 0f),
        )
    }

    @Test
    fun `layer handoff predicates`() {
        assertTrue(HomeCalendarNavigation.showMonthFlow(HomeViewMode.MONTH, false, 0f))
        assertTrue(!HomeCalendarNavigation.showMonthFlow(HomeViewMode.MONTH, true, 0f))
        assertTrue(!HomeCalendarNavigation.showMonthFlow(HomeViewMode.MONTH, false, 0.1f))
        assertTrue(HomeCalendarNavigation.showWeekLayer(HomeViewMode.WEEK, 1f))
        assertTrue(!HomeCalendarNavigation.showWeekLayer(HomeViewMode.WEEK, 0.9f))
    }

    @Test
    fun `week progress boundary matrix keeps handoff complementary`() {
        val progresses = listOf(0f, 0.499f, 0.5f, 0.999f, 1f)
        val modes = listOf(HomeViewMode.MONTH, HomeViewMode.WEEK)
        val flags = listOf(false, true)

        for (mode in modes) {
            for (progress in progresses) {
                for (weekMorphing in flags) {
                    for (yearMorphing in flags) {
                        val label = "mode=$mode progress=$progress weekMorphing=$weekMorphing " +
                            "yearMorphing=$yearMorphing"
                        val monthLayer =
                            HomeCalendarNavigation.showMonthFlow(mode, yearMorphing, progress)
                        val weekLayer = HomeCalendarNavigation.showWeekLayer(mode, progress)
                        val topBar = HomeCalendarNavigation.topBarMode(mode, weekMorphing, progress)

                        // Real month/week layers are mutually exclusive; thresholds unchanged.
                        assertFalse("real month/week layers overlap: $label", monthLayer && weekLayer)
                        if (monthLayer) {
                            assertTrue(
                                "month layer only at progress <= 0, MONTH, no year morph: $label",
                                mode == HomeViewMode.MONTH && !yearMorphing && progress <= 0f,
                            )
                        }
                        if (weekLayer) {
                            assertTrue(
                                "week layer only at progress >= 1 in WEEK: $label",
                                mode == HomeViewMode.WEEK && progress >= 1f,
                            )
                        }

                        // The top bar switches exactly at 0.5 while morphing, and follows mode
                        // as soon as morphing clears. Both directions use the same predicate.
                        val expectedTop = if (weekMorphing) {
                            if (progress >= 0.5f) HomeViewMode.WEEK else HomeViewMode.MONTH
                        } else {
                            mode
                        }
                        assertEquals(label, expectedTop, topBar)

                        // Interior of a week morph: both real layers must be off; the morph
                        // overlay (weekMorphing && source != null, unchanged) is the only layer
                        // responsible for the calendar at 0.499 / 0.5 / 0.999.
                        if (weekMorphing && progress > 0f && progress < 1f) {
                            assertFalse("month flow must release in interior: $label", monthLayer)
                            assertFalse("week layer must not take over in interior: $label", weekLayer)
                        }
                        // At the exact endpoint the target real layer is eligible immediately;
                        // the morph overlay keeps covering the handoff frame (existing behavior).
                        if (weekMorphing && progress == 1f && mode == HomeViewMode.WEEK) {
                            assertTrue("week endpoint must hand to week layer: $label", weekLayer)
                        }
                        if (weekMorphing && progress == 0f && mode == HomeViewMode.MONTH && !yearMorphing) {
                            assertTrue("month endpoint must hand to month layer: $label", monthLayer)
                        }
                        if (yearMorphing) {
                            assertFalse("year morph covers month flow: $label", monthLayer)
                        }

                        // Settled target endpoints expose exactly one real layer; no gap/overlap.
                        if (!weekMorphing && !yearMorphing) {
                            when {
                                mode == HomeViewMode.MONTH && progress == 0f ->
                                    assertTrue("settled month shows month flow: $label", monthLayer)
                                mode == HomeViewMode.WEEK && progress == 1f ->
                                    assertTrue("settled week shows week layer: $label", weekLayer)
                            }
                        }
                    }
                }
            }
        }
    }
}
