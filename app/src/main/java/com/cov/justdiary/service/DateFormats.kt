package com.cov.justdiary.service

import android.content.Context
import android.text.format.DateFormat as AndroidDateFormat
import com.cov.justdiary.R
import com.cov.justdiary.model.AppLanguage
import com.cov.justdiary.model.DateUtil
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * 日期/时间的**语义槽位**格式化。移植自 iOS `Services/L10n.swift:141-235`。
 *
 * ## 为什么要有这一层
 *
 * 同一类信息只允许一种写法：改造前 iOS 侧出现过
 * "时间写死 24 小时制"、"周标题用 ` – ` 而日标题用空格"、"区间用 `~`" 这些不一致。
 * 因此所有日期文案都必须走这里的槽位。
 *
 * ## 两条关键规则
 *
 * 1. **模板来自资源**（`date_formats.xml`，key 与 iOS 的 String Catalog 同名），
 *    月名/星期名由 `java.time` 按**应用内语言**生成 —— 不硬编码任何日期名；
 * 2. **小时制跟设备、AM/PM 跟应用语言**：设备设成 12 小时制时，中文界面显示
 *    "下午9:00"（AM/PM 符号取中文），英文界面显示 "9:00 PM"。
 *
 * 本类**不依赖 Android**（模板通过 [template] 注入、小时制通过 [uses24Hour] 注入），
 * 因此可以在 JVM 上精确断言中英两种输出；[forContext] 是 Android 侧的装配入口。
 */
class DateFormats(
    private val locale: Locale,
    private val uses24Hour: Boolean,
    private val template: (key: String) -> String,
) {

    // ------------------------------------------------------------------ 片段

    /** 年（`date_year`）：zh `2026年` / en `2026`。 */
    fun year(value: Int): String = format(template(KEY_YEAR), value)

    /** 月（紧凑，`shortMonthSymbols`）：zh `9月` / en `Sep`。 */
    fun monthName(date: LocalDate): String = date.month.getDisplayName(TextStyle.SHORT, locale)

    /** 月（大标题，`MMMM`）：zh `九月` / en `September`。 */
    fun monthFull(date: LocalDate): String = date.month.getDisplayName(TextStyle.FULL, locale)


    /**
     * 年历页右侧的干支生肖（`丙午马年`）。
     *
     * **只在中文下有内容**：英文用户看干支没有意义，iOS 侧同样只对中文显示
     * （`HomeView` 的 `if AppLanguage.isZh`）。取该年 6 月的农历年，避开春节前后的跨年歧义
     * （与页面标题的粒度一致 —— 它标的是"这一年"）。
     */
    fun yearZodiac(value: Int): String = if (!isChinese) {
        ""
    } else {
        runCatching {
            Lunar.yearZodiacLabel(
                Lunar.ChineseCalendarProvider
                    .lunarDateOf(LocalDate.of(value, 6, 1), java.time.ZoneId.systemDefault())
                    .cycleYear,
            )
        }.getOrDefault("")
    }

    /** 应用语言是不是中文（农历、干支只在中文下显示）。 */
    val isChinese: Boolean get() = locale.language.startsWith("zh")

    /** 星期（短）：zh `周二` / en `Tue`。 */
    fun weekdayShort(date: LocalDate): String = date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)

    /** 年 + 月（`date_month_title`）：zh `2026年 九月` / en `September 2026`。 */
    fun monthTitle(value: Int, date: LocalDate): String =
        format(template(KEY_MONTH_TITLE), value, monthFull(date))

    /** 月 + 日（`date_day_only`）：zh `9月15日` / en `Sep 15`。 */
    fun dateOnly(date: LocalDate): String =
        format(template(KEY_DAY_ONLY), monthName(date), date.dayOfMonth)

    /** 月 + 日 + 星期（`date_day_title`）：zh `9月15日 周二` / en `Tue, Sep 15`。 */
    fun dayTitle(date: LocalDate): String =
        format(template(KEY_DAY_TITLE), monthName(date), date.dayOfMonth, weekdayShort(date))

    /** 年 + 月 + 日 + 星期（`index_week_head`）：zh `2026年9月15日 周二` / en `Tue, Sep 15, 2026`。 */
    fun weekHeaderTitle(date: LocalDate): String =
        format(template(KEY_WEEK_HEAD), date.year, monthName(date), date.dayOfMonth, weekdayShort(date))

    /** 区间（`date_range`）：两侧都是"月 + 日"，中间是 en dash。 */
    fun dateRange(from: LocalDate, to: LocalDate): String =
        format(template(KEY_RANGE), dateOnly(from), dateOnly(to))

    // ------------------------------------------------------------------ 时刻

    /**
     * 时刻：24 小时制跟随**设备**，AM/PM 符号跟随**应用语言**。
     * 小时不补零（与 iOS 的 `Hmm` / `hmm` 模板一致）。
     */
    fun timeOf(instant: Instant, zone: ZoneId = ZoneId.systemDefault()): String {
        val dateTime = instant.atZone(zone)
        return timeOf(dateTime.hour, dateTime.minute)
    }

    /** 只给小时与分钟（提醒时间、编辑器起始行等）。 */
    fun timeOf(hour: Int, minute: Int): String = if (uses24Hour) {
        String.format(locale, "%d:%02d", hour, minute)
    } else {
        val hour12 = if (hour % 12 == 0) 12 else hour % 12
        val amPm = if (hour < 12) amSymbol() else pmSymbol()
        String.format(locale, "%d:%02d %s", hour12, minute, amPm)
    }

    // ------------------------------------------------------------------ 相对日与起始行

    /** 今天 / 昨天 / 明天 / N 天前 / N 天后。 */
    fun relativeDayLabel(date: LocalDate, today: LocalDate): String {
        val diff = DateUtil.relativeDays(date, today)
        return when {
            diff == 0L -> template(KEY_TODAY)
            diff == -1L -> template(KEY_YESTERDAY)
            diff == 1L -> template(KEY_TOMORROW)
            diff < 0L -> format(template(KEY_DAYS_AGO), -diff)
            else -> format(template(KEY_DAYS_LATER), diff)
        }
    }

    /** 阅读页标题下的"于某时某地开始写"。 */
    fun startLine(time: String, locText: String): String = if (locText.isEmpty()) {
        format(template(KEY_START_TIME), time)
    } else {
        format(template(KEY_START_TIME_LOC), time, locText)
    }

    /**
     * **只有时间**的起始行（`read_start_time`：`8:40 开始写` / `Started at 8:40`）。
     *
     * 分享长图的头部用它：那里的第二行不放地点 —— 地点就在下面第一条记录的时间行里，
     * 重复一遍反而更乱（iOS `ShareRenderer.metaLine` 的注释）。
     */
    fun startTimeOnly(time: String): String = format(template(KEY_START_TIME), time)

    // ------------------------------------------------------------------ 内部

    private fun amSymbol(): String = meridiemSymbol(hour = 9)

    private fun pmSymbol(): String = meridiemSymbol(hour = 15)

    private fun meridiemSymbol(hour: Int): String {
        val reference = LocalDate.of(2000, 1, 1).atTime(hour, 0).atZone(ZoneId.of("UTC"))
        return DateTimeFormatter.ofPattern("a", locale).format(reference)
    }

    private fun format(pattern: String, vararg args: Any): String = try {
        String.format(locale, pattern, *args)
    } catch (_: RuntimeException) {
        // 模板与参数不匹配时不崩，返回模板本身便于定位（资源是唯一真源，出错必然是资源写错了）
        pattern
    }

    companion object {
        // 与 iOS String Catalog 同名的 key
        const val KEY_YEAR = "date_year"
        const val KEY_MONTH_TITLE = "date_month_title"
        const val KEY_DAY_ONLY = "date_day_only"
        const val KEY_DAY_TITLE = "date_day_title"
        const val KEY_RANGE = "date_range"
        const val KEY_WEEK_HEAD = "index_week_head"
        const val KEY_TODAY = "index_today"
        const val KEY_YESTERDAY = "index_yesterday"
        const val KEY_TOMORROW = "index_tomorrow"
        const val KEY_DAYS_AGO = "index_days_ago"
        const val KEY_DAYS_LATER = "index_days_later"
        const val KEY_START_TIME = "read_start_time"
        const val KEY_START_TIME_LOC = "read_start_time_loc"

        /** key → 资源 id。显式映射而不是 `getIdentifier`，这样改名会在编译期被发现。 */
        val RESOURCE_IDS: Map<String, Int> = mapOf(
            KEY_YEAR to R.string.date_year,
            KEY_MONTH_TITLE to R.string.date_month_title,
            KEY_DAY_ONLY to R.string.date_day_only,
            KEY_DAY_TITLE to R.string.date_day_title,
            KEY_RANGE to R.string.date_range,
            KEY_WEEK_HEAD to R.string.index_week_head,
            KEY_TODAY to R.string.index_today,
            KEY_YESTERDAY to R.string.index_yesterday,
            KEY_TOMORROW to R.string.index_tomorrow,
            KEY_DAYS_AGO to R.string.index_days_ago,
            KEY_DAYS_LATER to R.string.index_days_later,
            KEY_START_TIME to R.string.read_start_time,
            KEY_START_TIME_LOC to R.string.read_start_time_loc,
        )

        /** 应用内语言 → 格式化用的 [Locale]（iOS `zh-Hans` ↔ Android `zh-CN`）。 */
        fun localeFor(appLanguage: String, systemLocale: Locale = Locale.getDefault()): Locale =
            Locale.forLanguageTag(AppLanguage.resolve(appLanguage, systemLocale.toLanguageTag()))

        /**
         * Android 侧装配：小时制取**设备设置**，模板取**应用内语言**的资源。
         *
         * `AppCompatDelegate.setApplicationLocales` 生效后 `context.getString` 会按应用内
         * 语言解析，所以这里不需要手动查表。
         */
        fun forContext(context: Context, appLanguage: String): DateFormats {
            val uses24Hour = AndroidDateFormat.is24HourFormat(context)
            val locale = localeFor(appLanguage)
            return DateFormats(
                locale = locale,
                uses24Hour = uses24Hour,
                template = { key ->
                    val id = RESOURCE_IDS[key]
                    if (id == null) key else context.getString(id)
                },
            )
        }

        /** 星期名按设置的周起始排列（0 = 该周第一天）。 */
        fun weekdayNames(locale: Locale, weekStart: String): List<String> =
            weekdayNames(locale, weekStart, TextStyle.SHORT)

        /** 极短星期名（`一 二 三 …` / `M T W …`），周起始顺序与 [weekdayNames] 一致。 */
        fun weekdayNarrowNames(locale: Locale, weekStart: String): List<String> =
            weekdayNames(locale, weekStart, TextStyle.NARROW)

        private fun weekdayNames(locale: Locale, weekStart: String, style: TextStyle): List<String> {
            val anchor = LocalDate.of(2026, 9, 14) // 周一
            val first = DateUtil.weekFirst(anchor, weekStart)
            return (0..6).map { offset ->
                first.plusDays(offset.toLong()).dayOfWeek.getDisplayName(style, locale)
            }
        }

        /**
         * 日历星期栏的**极短**文案（设计规范 §4.4）：中文 `一 二 三 四 五 六 日`。
         *
         * 中文的 `TextStyle.SHORT` 是「周一 / 周二」，七个两字词把 7 列挤满、视觉噪音也大；
         * iOS 侧用的就是极短形式（`一 二 三 …`）。
         *
         * 英文**不走 NARROW**：那会得到 `M T W T F S S`，单字母里 T/T、S/S 有歧义，
         * 仍用 `Mon / Tue`。
         */
        fun weekdayInitials(locale: Locale, weekStart: String): List<String> {
            val style = if (locale.language == Locale.CHINESE.language) {
                TextStyle.NARROW
            } else {
                TextStyle.SHORT
            }
            return weekdayNames(locale, weekStart, style)
        }

        /** 月份短名（`1月` / `Jan`），供足迹等非标题位置复用。 */
        fun monthShortName(month: Int, locale: Locale): String =
            Month.of(month.coerceIn(1, 12)).getDisplayName(TextStyle.SHORT, locale)

        /**
         * 日历日格的无障碍文案（月+日+星期）：zh `9月15日 周二` / en `Tue, Sep 15`。
         *
         * 这里**不复用** [DateFormats.dayTitle] 的模板资源，原因有两个：
         *  1. 日历一屏有 35–42 个格子，每个都去查一次资源没必要；
         *  2. `Modifier.semantics` 的内容描述只需要"能被读出来"，语义槽位（`date_day_title`）
         *     在标题行已经用过了，两者取值本来就相同，重复一次不会带来不一致。
         *
         * 语言取 `Locale.getDefault`：应用内语言通过
         * `AppCompatDelegate.setApplicationLocales` 生效后，它就是应用语言。
         */
        /** 非 Composable 场景下的"月 + 日"（与 `DateFormats.dateOnly` 同模板）。 */
        fun dayTitleFor(date: LocalDate, locale: Locale = Locale.getDefault()): String {
            val month = date.month.getDisplayName(TextStyle.SHORT, locale)
            val weekday = date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
            return if (locale.language == Locale.CHINESE.language) {
                "$month${date.dayOfMonth}日 $weekday"
            } else {
                "$weekday, $month ${date.dayOfMonth}"
            }
        }
    }
}
