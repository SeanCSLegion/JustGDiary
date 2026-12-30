package com.cov.justdiary.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/**
 * 农历测试。
 *
 * 名称表、干支/生肖与内置历表换算都是**纯逻辑**，逐条断言；显示逻辑另外通过
 * [Lunar.LunarCalendarProvider] 注入固定值验证。真实换算回归以香港天文台历表为准，
 * 覆盖平台 ICU 此前算错的春节与闰月边界（issue #40）。
 */
class LunarTest {

    private val shanghai = ZoneId.of("Asia/Shanghai")

    @Test
    fun `name tables match the ios lunar tables`() {
        assertEquals(30, Lunar.DAY_NAMES.size)
        assertEquals("初一", Lunar.DAY_NAMES.first())
        assertEquals("十五", Lunar.DAY_NAMES[14])
        assertEquals("三十", Lunar.DAY_NAMES.last())

        assertEquals(12, Lunar.MONTH_NAMES.size)
        assertEquals("正月", Lunar.MONTH_NAMES.first())
        assertEquals("腊月", Lunar.MONTH_NAMES.last())

        assertEquals(listOf("甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸"), Lunar.STEMS)
        assertEquals(12, Lunar.BRANCHES.size)
        assertEquals(12, Lunar.ANIMALS.size)
        assertEquals("鼠", Lunar.ANIMALS.first())
        assertEquals("猪", Lunar.ANIMALS.last())
    }

    @Test
    fun `sexagenary cycle follows the ios formula`() {
        // ⚠️ 入参是**六十甲子内的循环年（1..60）**，不是公历年
        assertEquals("甲子", Lunar.sexagenary(1))
        assertEquals("乙丑", Lunar.sexagenary(2))

        // 公历 2026 = 循环年 43 = 丙午，对应首页年历标题右侧的"丙午马年"
        assertEquals("丙午", Lunar.sexagenary(43))
        assertEquals("马", Lunar.zodiac(43))
        assertEquals("丙午马年", Lunar.yearZodiacLabel(43))

        // 若误传公历年会算出"己酉" —— 这正是这个字段命名要提醒的坑
        assertEquals("己酉", Lunar.sexagenary(2026))

        // 边界：<= 0 时按 1 处理，不崩
        assertEquals(Lunar.sexagenary(1), Lunar.sexagenary(0))
    }

    @Test
    fun `cycle repeats every sixty years`() {
        for (year in listOf(1, 20, 43, 60)) {
            assertEquals(Lunar.sexagenary(year), Lunar.sexagenary(year + 60))
            assertEquals(Lunar.zodiac(year), Lunar.zodiac(year + 12))
        }
    }

    @Test
    fun `day label shows the month name on the first day`() {
        assertEquals("正月", Lunar.dayLabel(Lunar.LunarDate(43, 1, 1, false)))
        assertEquals("闰二月", Lunar.dayLabel(Lunar.LunarDate(43, 2, 1, true)))
        assertEquals("腊月", Lunar.dayLabel(Lunar.LunarDate(43, 12, 1, false)))
        assertEquals("初二", Lunar.dayLabel(Lunar.LunarDate(43, 1, 2, false)))
        assertEquals("十五", Lunar.dayLabel(Lunar.LunarDate(43, 1, 15, false)))
    }

    @Test
    fun `full label combines sexagenary month and day`() {
        assertEquals("丙午年正月初一", Lunar.fullLabel(Lunar.LunarDate(43, 1, 1, false)))
        assertEquals("丙午年腊月三十", Lunar.fullLabel(Lunar.LunarDate(43, 12, 30, false)))
    }

    @Test
    fun `out of range day falls back to an empty label instead of crashing`() {
        assertEquals("", Lunar.dayLabel(Lunar.LunarDate(43, 1, 31, false)))
        assertEquals("", Lunar.dayLabel(Lunar.LunarDate(43, 1, 0, false)))
    }

    @Test
    fun `day label of uses the injected provider`() {
        val provider = Lunar.LunarCalendarProvider { _, _ -> Lunar.LunarDate(43, 9, 15, false) }
        assertEquals("十五", Lunar.dayLabelOf(LocalDate.of(2026, 9, 15), shanghai, provider))
    }

    @Test
    fun `month canvas numbers are stable for the design month`() {
        // 设计文档里的示例：2026-09-15
        val provider = Lunar.LunarCalendarProvider { date, _ ->
            // 只是构造一个确定的农历值，验证组合逻辑
            Lunar.LunarDate(cycleYear = 43, month = 8, day = date.dayOfMonth, isLeapMonth = false)
        }
        val label = Lunar.dayLabelOf(LocalDate.of(2026, 9, 15), shanghai, provider)
        assertEquals("十五", label)
        assertTrue(label.isNotEmpty())
    }

    @Test
    fun `table fixes the 2027 spring festival that platform icu shifted one day late`() {
        assertEquals(
            Lunar.LunarDate(43, 12, 29, false),
            Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(2027, 2, 5), shanghai),
        )
        assertEquals(
            Lunar.LunarDate(44, 1, 1, false),
            Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(2027, 2, 6), shanghai),
        )
        assertEquals("廿九", Lunar.dayLabelOf(LocalDate.of(2027, 2, 5), shanghai))
        assertEquals(
            "丙午年腊月廿九",
            Lunar.fullLabel(Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(2027, 2, 5), shanghai)),
        )
        assertEquals("丁未年正月初一", Lunar.fullLabel(Lunar.LunarDate(44, 1, 1, false)))
        assertEquals(
            Lunar.LunarDate(44, 1, 2, false),
            Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(2027, 2, 7), shanghai),
        )
    }

    @Test
    fun `table fixes the 2030 spring festival that platform icu shifted one day early`() {
        assertEquals(
            Lunar.LunarDate(46, 12, 30, false),
            Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(2030, 2, 2), shanghai),
        )
        assertEquals(
            Lunar.LunarDate(47, 1, 1, false),
            Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(2030, 2, 3), shanghai),
        )
        assertEquals("庚戌年正月初一", Lunar.fullLabel(Lunar.LunarDate(47, 1, 1, false)))
        assertEquals(
            Lunar.LunarDate(47, 1, 2, false),
            Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(2030, 2, 4), shanghai),
        )
    }

    @Test
    fun `table carries leap months from the official calendar`() {
        assertEquals(
            Lunar.LunarDate(37, 4, 1, true),
            Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(2020, 5, 23), shanghai),
        )
        assertEquals("闰四月", Lunar.dayLabelOf(LocalDate.of(2020, 5, 23), shanghai))
        assertEquals(
            Lunar.LunarDate(40, 2, 1, true),
            Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(2023, 3, 22), shanghai),
        )
        assertEquals(
            Lunar.LunarDate(42, 6, 1, true),
            Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(2025, 7, 25), shanghai),
        )
        assertEquals("乙巳年闰六月初一", Lunar.fullLabel(Lunar.LunarDate(42, 6, 1, true)))
    }

    @Test
    fun `table handles ordinary months and lunar new year boundaries`() {
        assertEquals(
            Lunar.LunarDate(43, 11, 22, false),
            Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(2026, 12, 30), shanghai),
        )
        assertEquals("廿二", Lunar.dayLabelOf(LocalDate.of(2026, 12, 30), shanghai))
        assertEquals(
            "丙午年冬月廿二",
            Lunar.fullLabel(Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(2026, 12, 30), shanghai)),
        )

        // 2026-02-16 是乙巳年腊月廿九，次日进入丙午年正月初一。
        assertEquals(
            Lunar.LunarDate(42, 12, 29, false),
            Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(2026, 2, 16), shanghai),
        )
        assertEquals(
            Lunar.LunarDate(43, 1, 1, false),
            Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(2026, 2, 17), shanghai),
        )
        assertEquals("丙午年正月初一", Lunar.fullLabel(Lunar.LunarDate(43, 1, 1, false)))

        // 内置历表覆盖的第一天：1900-01-31 是农历 1900 年正月初一。
        assertEquals(
            Lunar.LunarDate(37, 1, 1, false),
            Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(1900, 1, 31), shanghai),
        )
    }

    @Test
    fun `table follows hko at corrected historical and future month boundaries`() {
        // 1933 年闰五月为 30 天；2057 年九月从初八对齐；2097 年六月只有 29 天。
        assertEquals(
            Lunar.LunarDate(10, 5, 30, true),
            Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(1933, 7, 22), shanghai),
        )
        assertEquals(
            Lunar.LunarDate(14, 9, 8, false),
            Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(2057, 10, 5), shanghai),
        )
        assertEquals(
            Lunar.LunarDate(54, 7, 1, false),
            Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(2097, 8, 7), shanghai),
        )
    }

    @Test
    fun `dates outside the table still return a valid lunar date`() {
        val before = Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(1800, 1, 1), shanghai)
        val after = Lunar.TableCalendarProvider.lunarDateOf(LocalDate.of(2200, 1, 1), shanghai)
        for (value in listOf(before, after)) {
            assertTrue(value.month in 1..12)
            assertTrue(value.day in 1..30)
            assertTrue(value.cycleYear in 1..60)
        }
    }
}
