package io.github.advaithsrinivas05.banyan.domain

import java.time.DateTimeException
import java.time.LocalDate
import java.time.MonthDay

/** A yearly date is valid if the day exists in that month; 29 February needs a leap year only when the year is known. */
fun isValidDate(day: Int, month: Int, year: Int?): Boolean = try {
    if (year == null) MonthDay.of(month, day) else LocalDate.of(year, month, day)
    true
} catch (_: DateTimeException) {
    false
}
