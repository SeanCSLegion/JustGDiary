package com.cov.justdiary.ui.components

import com.cov.justdiary.service.Lunar
import java.time.LocalDate

/** 该日期的农历全称；有法定节假日或节气时由 [Lunar.fullLabelOf] 覆盖月日部分。 */
internal fun lunarFullLabelOf(date: LocalDate): String =
    Lunar.fullLabelOf(date)
