package io.github.advaithsrinivas05.banyan.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.domain.DateSuggestion
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.SuggestionKind
import io.github.advaithsrinivas05.banyan.domain.Upcoming
import io.github.advaithsrinivas05.banyan.domain.YearlyDate
import io.github.advaithsrinivas05.banyan.domain.upcoming
import io.github.advaithsrinivas05.banyan.ui.common.yearlyDates
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.ui.touch.KeepInTouchCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** [anyDates] is false until someone has a birthday, anniversary or custom date. */
data class HomeState(val coming: List<Upcoming> = emptyList(), val anyDates: Boolean = false)

private const val COMING_DAYS = 30L
private const val COMING_ROWS = 5

/** The next [days] days for Home's card: people who have passed away are left to the Upcoming screen. */
fun comingUp(dates: List<YearlyDate>, today: LocalDate, days: Long = COMING_DAYS): List<Upcoming> =
    upcoming(dates, today, days).filterNot { it.remembering }

@HiltViewModel
class HomeViewModel
@Inject
constructor(people: PersonRepository, sync: PhoneSync) : ViewModel() {
    val toMatch = sync.dateSuggestions
    val state =
        combine(people.people(), people.dates()) { all, dates ->
            HomeState(comingUp(yearlyDates(all, dates, emptySet(), false), LocalDate.now()), dates.any { it.type != DateType.DEATH })
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())
}

@Composable
fun HomeScreen(
    onOpenPerson: (String) -> Unit,
    onSeeOverdue: () -> Unit,
    onSeeUpcoming: () -> Unit,
    onMatchDates: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toMatch by viewModel.toMatch.collectAsStateWithLifecycle()
    HomeContent(state, onOpenPerson, onSeeUpcoming = onSeeUpcoming) {
        KeepInTouchCard(onOpenPerson, onSeeOverdue)
        if (toMatch.isNotEmpty()) MatchDatesCard(toMatch, onMatchDates)
    }
}

@Composable
private fun MatchDatesCard(list: List<DateSuggestion>, onReview: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = LocalContrast.current.cardBorder
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (list.size == 1) "1 date to match" else "${list.size} dates to match",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    SuggestionKind.entries.mapNotNull { k ->
                        list.count { it.kind == k }.takeIf { it > 0 }?.let { "$it ${k.name.lowercase()}" }
                    }.joinToString(", ").replaceFirstChar { it.uppercase() } + " from your calendars",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onReview, colors = accentButtonColors()) { Text("Review") }
        }
    }
}

@Composable
fun HomeContent(
    state: HomeState,
    onOpenPerson: (String) -> Unit,
    today: LocalDate = LocalDate.now(),
    onSeeUpcoming: () -> Unit = {},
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
        ComingUpCard(state, today, onOpenPerson, onSeeUpcoming)
    }
}

@Composable
private fun ComingUpCard(state: HomeState, today: LocalDate, onOpenPerson: (String) -> Unit, onSeeAll: () -> Unit) {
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
                    modifier = Modifier.clickable { onOpenPerson(c.personIds.first()) }
                )
            }
            if (state.anyDates) TextButton(onSeeAll, Modifier.padding(start = 4.dp)) { Text("See all") }
        }
    }
}

@Composable
internal fun DateTile(date: LocalDate) {
    Column(Modifier.width(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            date.month.getDisplayName(TextStyle.SHORT, LocalConfiguration.current.locales[0]).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

/** "today", "tomorrow", "on Sunday" within a week, else "in 12 days". */
internal fun whenLabel(date: LocalDate, today: LocalDate): String {
    val n = ChronoUnit.DAYS.between(today, date)
    return when {
        n == 0L -> "today"
        n == 1L -> "tomorrow"
        n < 7 -> "on " + date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
        else -> "in $n days"
    }
}
