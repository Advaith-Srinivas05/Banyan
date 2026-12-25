package io.github.advaithsrinivas05.banyan.widget

import io.github.advaithsrinivas05.banyan.domain.DAY_MS
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Due
import io.github.advaithsrinivas05.banyan.domain.Interval
import io.github.advaithsrinivas05.banyan.domain.YearlyDate
import io.github.advaithsrinivas05.banyan.ui.common.initialsOf
import java.time.LocalDate

/** Made-up people for the widget settings preview and the tests. A Sunday, with the same people and dates as the mockups. */
internal val SUNDAY: LocalDate = LocalDate.of(2026, 12, 20)

private val SURNAMES = mapOf(
    "Meera" to "Nair",
    "Kabir" to "Shah",
    "Priya" to "Rao",
    "Arjun" to "Rao",
    "Nani" to "Nair",
    "Dev" to "Kapoor",
    "Anika" to "Khan",
    "Ravi" to "Menon"
)

internal val DATES = listOf(
    date("Meera", 22, 12, 1996),
    date("Kabir", 27, 12),
    date("Priya", 2, 1, 2015, DateType.ANNIVERSARY, partner = "Arjun"),
    date("Arjun", 2, 1, 2015, DateType.ANNIVERSARY, partner = "Priya"),
    date("Nani", 9, 1, 1949),
    date("Dev", 14, 1, 1994),
    date("Anika", 23, 1, type = DateType.CUSTOM, label = "Graduation"),
    date("Ravi", 4, 12, 1991)
)

internal fun date(
    who: String,
    day: Int,
    month: Int,
    year: Int? = null,
    type: DateType = DateType.BIRTHDAY,
    label: String? = null,
    partner: String? = null
) = YearlyDate("$who $type", who, who, false, type, label, day, month, year, partners = listOfNotNull(partner))

internal fun sample(
    today: LocalDate = SUNDAY,
    locked: Boolean = false,
    dates: List<YearlyDate> = DATES,
    waiting: Waiting = if (locked) {
        Waiting(true, 6, nextAt = today.plusDays(9))
    } else {
        waiting(
            "Ravi" to 42,
            "Anika" to 35,
            "Dev" to 21,
            "Kabir" to 14,
            "Priya" to 12,
            "Arjun" to 11
        )
    },
    people: Map<String, Face> = SURNAMES.mapValues { (first, last) -> Face(first, initialsOf("$first $last"), null) }
) = WidgetData(
    today,
    locked,
    dates,
    if (locked) emptyMap() else people,
    if (locked) emptyMap() else (people.keys - "Dev").associateWith { "123" },
    waiting
)

private const val NOON = 1_800_000_000_000

/** People last talked to so many days ago, and Nani next. Nobody has a number for Dev. */
internal fun waiting(vararg due: Pair<String, Int?>, logged: Logged? = null) = Waiting(
    true,
    due.size,
    due.map { (who, days) -> Due(who, Interval(7, 0, null), days?.let { NOON - it * DAY_MS }, 0, false) },
    "Nani",
    SUNDAY.plusDays(9),
    logged,
    NOON
)
