package com.cov.justdiary.ui.components

import com.cov.justdiary.service.Lunar
import java.time.LocalDate
import java.time.ZoneId

/** 该日期的农历全称（干支年 + 闰月 + 日），如「丙午年八月初四」。 */
internal fun lunarFullLabelOf(date: LocalDate): String =
    Lunar.fullLabel(Lunar.ChineseCalendarProvider.lunarDateOf(date, ZoneId.systemDefault()))
