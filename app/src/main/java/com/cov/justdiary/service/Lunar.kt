package com.cov.justdiary.service

import android.icu.util.ChineseCalendar
import java.time.LocalDate
import java.time.ZoneId

/**
 * 农历。移植自 iOS `Models/Lunar.swift`（45 行）。
 *
 * ## 换算来源
 *
 * 平台 `android.icu.util.ChineseCalendar` 在部分月份边界与权威历法不一致
 * （例如 2027-02-06 被算成腊月三十，真实为正月初一；见 issue #40），且设备的
 * ICU 版本不会随 App 更新。默认换算改用内置的 1900–2100 农历历表，以 1900-01-31
 * 为正月初一累计每年大小月与闰月；表值与香港天文台 1901–2100 公历/农历对照表逐日核对。
 * 范围内结果只由公历日期决定，不受设备 ICU、语言或时区影响。
 *
 * 范围外仍回退平台 ICU；若回退失败，则使用最近的边界日期，避免日期绘制或选择崩溃，
 * 但不对 1900–2100 之外的精度作保证。显示标签还会由 [LunarEvents] 覆盖中国大陆法定
 * 节假日与二十四节气；覆盖只替换文字，不改变日期换算。
 *
 * ## 可测性
 *
 * 名称表、干支、生肖与内置历表换算都是**纯逻辑**，因此可在 JVM 上断言；
 * 日期换算通过 [LunarCalendarProvider] 注入（测试里可以换成固定值，真机上用
 * [TableCalendarProvider]）。
 */
object Lunar {

    /** 初一 … 三十。 */
    val DAY_NAMES: List<String> = listOf(
        "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
        "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
        "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十",
    )

    /** 正月 … 腊月（下标 0..11）。 */
    val MONTH_NAMES: List<String> = listOf(
        "正月", "二月", "三月", "四月", "五月", "六月",
        "七月", "八月", "九月", "十月", "冬月", "腊月",
    )

    val STEMS: List<String> = listOf("甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸")

    val BRANCHES: List<String> = listOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")

    val ANIMALS: List<String> = listOf("鼠", "牛", "虎", "兔", "龙", "蛇", "马", "羊", "猴", "鸡", "狗", "猪")

    /**
     * 农历日期的一次快照。
     *
     * ⚠️ [cycleYear] 是**六十甲子内的循环年（1..60）**，不是公历年 —— Foundation 与 ICU 的
     * 农历日历 `.year` 字段都是这个语义。`sexagenary` 的 `(y-1) % 10 / % 12` 公式依赖它：
     * 循环年 43 才是"丙午"（对应公历 2026），若误传 2026 会算出"己酉"。
     */
    data class LunarDate(
        val cycleYear: Int,
        val month: Int,
        val day: Int,
        val isLeapMonth: Boolean,
    )

    /**
     * 干支纪年：`stems[(y-1) % 10] + branches[(y-1) % 12]`（与 iOS `sexagenary` 一致）。
     */
    fun sexagenary(cycleYear: Int): String {
        val year = if (cycleYear <= 0) 1 else cycleYear
        return STEMS[(year - 1) % 10] + BRANCHES[(year - 1) % 12]
    }

    /** 生肖：`animals[(y-1) % 12]`。 */
    fun zodiac(cycleYear: Int): String {
        val year = if (cycleYear <= 0) 1 else cycleYear
        return ANIMALS[(year - 1) % 12]
    }

    /** 月格里的农历行：初一时显示月名（闰月加"闰"），其余显示日名。 */
    fun dayLabel(date: LunarDate): String = if (date.day == 1) {
        monthLabel(date)
    } else {
        DAY_NAMES.getOrElse(date.day - 1) { "" }
    }

    fun monthLabel(date: LunarDate): String {
        val name = MONTH_NAMES.getOrElse(date.month - 1) { "" }
        return if (date.isLeapMonth) "闰$name" else name
    }

    /** 完整标签：干支年 + 闰 + 月 + 日。 */
    fun fullLabel(date: LunarDate): String =
        sexagenary(date.cycleYear) + "年" + monthLabel(date) + DAY_NAMES.getOrElse(date.day - 1) { "" }

    /** 年历标题右侧的"丙午马年"。 */
    fun yearZodiacLabel(cycleYear: Int): String = sexagenary(cycleYear) + zodiac(cycleYear) + "年"

    /**
     * 公历 → 农历。测试可注入固定值，避免依赖平台日历。
     */
    fun interface LunarCalendarProvider {
        fun lunarDateOf(date: LocalDate, zone: ZoneId): LunarDate
    }

    // ------------------------------------------------------------------ 内置历表

    private const val FIRST_LUNAR_YEAR = 1900
    private const val LAST_LUNAR_YEAR = 2100

    /**
     * 农历 1900–2100 的闰月与月长。每个元素（int 的低 17 位）：
     * - 低 4 位：闰月月份，0 表示无闰月；
     * - bit 16：闰月大于 29 天时置位（30 天，否则 29 天）；
     * - bit 15..4 依次对应正月..腊月，置位表示该月 30 天，否则 29 天。
     *
     * 表值与香港天文台 1901–2100 对照表逐日核对；与平台 ICU 的推算表分离，
     * 因此不会随设备系统升级回退。调整数据时须重新跑真实换算回归。
     */
    private val LUNAR_INFO: IntArray = intArrayOf(
        0x04bd8, 0x04ae0, 0x0a570, 0x054d5, 0x0d260, 0x0d950, 0x16554, 0x056a0, 0x09ad0, 0x055d2, // 1900–1909
        0x04ae0, 0x0a5b6, 0x0a4d0, 0x0d250, 0x1d255, 0x0b540, 0x0d6a0, 0x0ada2, 0x095b0, 0x14977, // 1910–1919
        0x04970, 0x0a4b0, 0x0b4b5, 0x06a50, 0x06d40, 0x1ab54, 0x02b60, 0x09570, 0x052f2, 0x04970, // 1920–1929
        0x06566, 0x0d4a0, 0x0ea50, 0x16a95, 0x05ad0, 0x02b60, 0x186e3, 0x092e0, 0x1c8d7, 0x0c950, // 1930–1939
        0x0d4a0, 0x1d8a6, 0x0b550, 0x056a0, 0x1a5b4, 0x025d0, 0x092d0, 0x0d2b2, 0x0a950, 0x0b557, // 1940–1949
        0x06ca0, 0x0b550, 0x15355, 0x04da0, 0x0a5b0, 0x14573, 0x052b0, 0x0a9a8, 0x0e950, 0x06aa0, // 1950–1959
        0x0aea6, 0x0ab50, 0x04b60, 0x0aae4, 0x0a570, 0x05260, 0x0f263, 0x0d950, 0x05b57, 0x056a0, // 1960–1969
        0x096d0, 0x04dd5, 0x04ad0, 0x0a4d0, 0x0d4d4, 0x0d250, 0x0d558, 0x0b540, 0x0b6a0, 0x195a6, // 1970–1979
        0x095b0, 0x049b0, 0x0a974, 0x0a4b0, 0x0b27a, 0x06a50, 0x06d40, 0x0af46, 0x0ab60, 0x09570, // 1980–1989
        0x04af5, 0x04970, 0x064b0, 0x074a3, 0x0ea50, 0x06b58, 0x05ac0, 0x0ab60, 0x096d5, 0x092e0, // 1990–1999
        0x0c960, 0x0d954, 0x0d4a0, 0x0da50, 0x07552, 0x056a0, 0x0abb7, 0x025d0, 0x092d0, 0x0cab5, // 2000–2009
        0x0a950, 0x0b4a0, 0x0baa4, 0x0ad50, 0x055d9, 0x04ba0, 0x0a5b0, 0x15176, 0x052b0, 0x0a930, // 2010–2019
        0x07954, 0x06aa0, 0x0ad50, 0x05b52, 0x04b60, 0x0a6e6, 0x0a4e0, 0x0d260, 0x0ea65, 0x0d530, // 2020–2029
        0x05aa0, 0x076a3, 0x096d0, 0x04afb, 0x04ad0, 0x0a4d0, 0x1d0b6, 0x0d250, 0x0d520, 0x0dd45, // 2030–2039
        0x0b5a0, 0x056d0, 0x055b2, 0x049b0, 0x0a577, 0x0a4b0, 0x0aa50, 0x1b255, 0x06d20, 0x0ada0, // 2040–2049
        0x14b63, 0x09370, 0x049f8, 0x04970, 0x064b0, 0x168a6, 0x0ea50, 0x06aa0, 0x1a6c4, 0x0aae0, // 2050–2059
        0x092e0, 0x0d2e3, 0x0c960, 0x0d557, 0x0d4a0, 0x0da50, 0x05d55, 0x056a0, 0x0a6d0, 0x055d4, // 2060–2069
        0x052d0, 0x0a9b8, 0x0a950, 0x0b4a0, 0x0b6a6, 0x0ad50, 0x055a0, 0x0aba4, 0x0a5b0, 0x052b0, // 2070–2079
        0x0b273, 0x06930, 0x07337, 0x06aa0, 0x0ad50, 0x14b55, 0x04b60, 0x0a570, 0x054e4, 0x0d160, // 2080–2089
        0x0e968, 0x0d520, 0x0daa0, 0x16aa6, 0x056d0, 0x04ae0, 0x0a9d4, 0x0a2d0, 0x0d150, 0x0f252, // 2090–2099
        0x0d520, // 2100
    )

    /** 1900-01-31 是农历 1900 年正月初一。 */
    private val TABLE_START_EPOCH_DAY: Long = LocalDate.of(FIRST_LUNAR_YEAR, 1, 31).toEpochDay()

    private val TABLE_DAYS: Long =
        (FIRST_LUNAR_YEAR..LAST_LUNAR_YEAR).sumOf { yearDays(it).toLong() }

    private fun leapMonthOf(info: Int): Int = info and 0xf

    private fun leapMonthDaysOf(info: Int): Int = if (info and 0x10000 != 0) 30 else 29

    private fun monthDaysOf(info: Int, month: Int): Int =
        if (info and (0x10000 shr month) != 0) 30 else 29

    private fun yearDays(year: Int): Int {
        val info = LUNAR_INFO[year - FIRST_LUNAR_YEAR]
        var days = 0
        for (month in 1..12) days += monthDaysOf(info, month)
        val leapMonth = leapMonthOf(info)
        if (leapMonth != 0) days += leapMonthDaysOf(info)
        return days
    }

    private fun cycleYearOf(lunarYear: Int): Int = Math.floorMod(lunarYear - 4, 60) + 1

    /** 用内置历表把相对 1900-01-31 的天数换算成农历；调用方保证 offset 在表内。 */
    private fun lunarDateFromOffset(offsetDays: Long): LunarDate {
        var remaining = offsetDays
        var year = FIRST_LUNAR_YEAR
        while (true) {
            val days = yearDays(year)
            if (remaining < days) break
            remaining -= days
            year++
        }
        val info = LUNAR_INFO[year - FIRST_LUNAR_YEAR]
        val leapMonth = leapMonthOf(info)
        for (month in 1..12) {
            val days = monthDaysOf(info, month)
            if (remaining < days) {
                return LunarDate(cycleYearOf(year), month, remaining.toInt() + 1, false)
            }
            remaining -= days
            if (month == leapMonth) {
                val leapDays = leapMonthDaysOf(info)
                if (remaining < leapDays) {
                    return LunarDate(cycleYearOf(year), month, remaining.toInt() + 1, true)
                }
                remaining -= leapDays
            }
        }
        error("Lunar offset out of table: $offsetDays")
    }

    /**
     * 默认实现：用内置 1900–2100 历表换算。范围内与设备 ICU / 时区无关。
     * 范围外先回退平台 ICU，回退也失败时取最近的边界日期，保证绘制不崩溃。
     */
    object TableCalendarProvider : LunarCalendarProvider {
        override fun lunarDateOf(date: LocalDate, zone: ZoneId): LunarDate {
            val offset = date.toEpochDay() - TABLE_START_EPOCH_DAY
            if (offset in 0L until TABLE_DAYS) return lunarDateFromOffset(offset)
            return runCatching { PlatformCalendarProvider.lunarDateOf(date, zone) }
                .getOrElse {
                    lunarDateFromOffset(offset.coerceIn(0L, TABLE_DAYS - 1))
                }
        }
    }

    /** 仅用于 1900–2100 之外的兼容回退。 */
    private object PlatformCalendarProvider : LunarCalendarProvider {
        override fun lunarDateOf(date: LocalDate, zone: ZoneId): LunarDate {
            val calendar = ChineseCalendar(android.icu.util.TimeZone.getTimeZone(zone.id))
            // 用绝对时间设置（而不是 set(y, m, d)）：ChineseCalendar 的 YEAR/MONTH/DATE
            // 是**农历**字段，直接 set 会被当成农历日期解释。
            calendar.timeInMillis = date.atStartOfDay(zone).toInstant().toEpochMilli()

            // ICU 的 YEAR 是六十甲子内的循环年（1..60），与 Foundation 的 .year 同义；
            // EXTENDED_YEAR 才是公历年号。
            val cycleYear = calendar.get(ChineseCalendar.YEAR)
            val month = calendar.get(ChineseCalendar.MONTH) + 1 // ICU 的 MONTH 从 0 开始
            val day = calendar.get(ChineseCalendar.DAY_OF_MONTH)
            val isLeap = calendar.get(ChineseCalendar.IS_LEAP_MONTH) == 1
            return LunarDate(cycleYear = cycleYear, month = month, day = day, isLeapMonth = isLeap)
        }
    }

    /** 便捷入口：取某天的农历日名，法定节假日/节气会覆盖普通日名（月格绘制用）。 */
    fun dayLabelOf(
        date: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
        provider: LunarCalendarProvider = TableCalendarProvider,
    ): String {
        val lunar = provider.lunarDateOf(date, zone)
        return LunarEvents.labelOf(date, lunar, provider, zone) ?: dayLabel(lunar)
    }

    /**
     * 完整显示标签：普通日期保持“干支年 + 月 + 日”；有节假日/节气时保留干支年，
     * 用覆盖文字替换月日部分（例如「丁未年春节」「丙午年冬至」）。
     */
    fun fullLabelOf(
        date: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
        provider: LunarCalendarProvider = TableCalendarProvider,
    ): String {
        val lunar = provider.lunarDateOf(date, zone)
        val event = LunarEvents.labelOf(date, lunar, provider, zone)
        return if (event != null) sexagenary(lunar.cycleYear) + "年" + event else fullLabel(lunar)
    }

    /**
     * [dayLabelOf] 的缓存版 —— **绘制路径请一律用它**。
     *
     * 内置历表每次换算都要累计年数与月数；结果只跟公历日期有关，与选中/主题/
     * 动画进度、设备时区都无关。未缓存时：月视图点一次日期要让 60~70 个格子各算一次；
     * 年↔月 morph 每帧 30~60 次。
     */
    private val dayLabelCache = object : LinkedHashMap<Long, String>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, String>) = size > 1024
    }

    fun dayLabelCached(date: LocalDate): String {
        val key = date.toEpochDay()
        dayLabelCache[key]?.let { return it }
        return dayLabelOf(date).also { dayLabelCache[key] = it }
    }

    /**
     * 清空 [dayLabelCached] 的缓存。
     *
     * 内置历表的范围内换算不依赖设备时区，因此换时区无需调用；保留该入口供测试
     * 或未来调整历表数据时使用。
     */
    fun clearCache() = dayLabelCache.clear()
}
