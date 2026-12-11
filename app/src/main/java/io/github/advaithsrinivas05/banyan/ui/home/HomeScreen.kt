package io.github.advaithsrinivas05.banyan.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.db.DateType
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.touch.KeepInTouchCard
import java.time.LocalDate
import java.time.MonthDay
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** One upcoming date: [title] says whose and what ("Meera turns 30"), [kind] what sort of date it is. */
data class ComingUp(val date: LocalDate, val title: String, val kind: String, val personId: String)

/** [anyDates] is false until someone has a birthday, anniversary or custom date. */
data class HomeState(val coming: List<ComingUp> = emptyList(), val anyDates: Boolean = false)

private const val COMING_DAYS = 30L
private const val COMING_ROWS = 5

/**
 * Birthdays, anniversaries and custom dates in the next [days] days, soonest first. Anniversaries on the same day and
 * year (both partners have one) become one row. Birthdays of people who have died are left out.
 */
fun comingUp(people: List<Person>, dates: List<ImportantDate>, today: LocalDate, days: Long = COMING_DAYS): List<ComingUp> {
    val byId = people.associateBy { it.id }
    return dates
        .mapNotNull { d ->
            val p = byId[d.personId] ?: return@mapNotNull null
            if (d.type == DateType.DEATH || (d.type == DateType.BIRTHDAY && p.isDeceased)) return@mapNotNull null
            // atYear moves 29 February to the 28th in other years.
            val day = MonthDay.of(d.month, d.day)
            val next = day.atYear(today.year).let { if (it.isBefore(today)) day.atYear(today.year + 1) else it }
            if (ChronoUnit.DAYS.between(today, next) > days) null else Triple(d, p, next)
        }
        .groupBy { (d, _, next) -> if (d.type == DateType.ANNIVERSARY) "$next ${d.year} ${d.label}" else d.id }
        .values
        .map { rows ->
            val (d, p, next) = rows.first()
            val names = rows.joinToString(" and ") { it.second.firstName ?: it.second.displayName }
            val years = d.year?.let { next.year - it }
            when (d.type) {
                DateType.BIRTHDAY -> ComingUp(next, if (years != null) "$names turns $years" else "$names's birthday", "Birthday", p.id)
                DateType.ANNIVERSARY -> {
                    val title = when (years) {
                        null -> names
                        1 -> "$names, 1 year"
                        else -> "$names, $years years"
                    }
                    ComingUp(next, title, "Anniversary", p.id)
                }
                else -> ComingUp(next, names, d.label ?: "Date", p.id)
            }
        }
        .sortedBy { it.date }
}

@HiltViewModel
class HomeViewModel
@Inject
constructor(people: PersonRepository) : ViewModel() {
    val state =
        combine(people.people(), people.dates()) { all, dates ->
            HomeState(comingUp(all, dates, LocalDate.now()), dates.any { it.type != DateType.DEATH })
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())
}

@Composable
fun HomeScreen(onOpenPerson: (String) -> Unit, onSeeOverdue: () -> Unit, viewModel: HomeViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeContent(state, onOpenPerson) { KeepInTouchCard(onOpenPerson, onSeeOverdue) }
}

@Composable
fun HomeContent(
    state: HomeState,
    onOpenPerson: (String) -> Unit,
    today: LocalDate = LocalDate.now(),
    keepInTouch: @Composable () -> Unit = {}
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        keepInTouch()
        ComingUpCard(state, today, onOpenPerson)
    }
}

@Composable
private fun ComingUpCard(state: HomeState, today: LocalDate, onOpenPerson: (String) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = LocalContrast.current.cardBorder
    ) {
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            Text(
                "Coming up",
                Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            val hint = when {
                !state.anyDates -> "Add birthdays and anniversaries on someone's profile to see them here."
                state.coming.isEmpty() -> "Nothing in the next 30 days."
                else -> null
            }
            if (hint != null) {
                Text(
                    hint,
                    Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            state.coming.take(COMING_ROWS).forEach { c ->
                ListItem(
                    headlineContent = { Text(c.title) },
                    supportingContent = { Text("${c.kind}, ${whenLabel(c.date, today)}") },
                    leadingContent = { DateTile(c.date) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onOpenPerson(c.personId) }
                )
            }
        }
    }
}

@Composable
private fun DateTile(date: LocalDate) {
    Column(Modifier.width(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

/** "today", "tomorrow", "on Sunday" within a week, else "in 12 days". */
private fun whenLabel(date: LocalDate, today: LocalDate): String {
    val n = ChronoUnit.DAYS.between(today, date)
    return when {
        n == 0L -> "today"
        n == 1L -> "tomorrow"
        n < 7 -> "on " + date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
        else -> "in $n days"
    }
}
