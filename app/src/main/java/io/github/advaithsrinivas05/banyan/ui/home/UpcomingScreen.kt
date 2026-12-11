package io.github.advaithsrinivas05.banyan.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Upcoming
import io.github.advaithsrinivas05.banyan.domain.upcoming
import io.github.advaithsrinivas05.banyan.ui.common.BellOffIcon
import io.github.advaithsrinivas05.banyan.ui.common.yearlyDates
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.pageTopAppBarColors
import java.time.LocalDate
import java.time.format.TextStyle
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** [remindersOn] is the Settings switch; rows without a reminder are only marked while it's on. */
data class UpcomingState(val items: List<Upcoming> = emptyList(), val remindersOn: Boolean = false)

enum class UpcomingFilter(val label: String) { ALL("All"), BIRTHDAYS("Birthdays"), ANNIVERSARIES("Anniversaries"), OTHER("Other") }

fun Upcoming.matches(f: UpcomingFilter) = when (f) {
    UpcomingFilter.ALL -> true
    UpcomingFilter.BIRTHDAYS -> type == DateType.BIRTHDAY && !remembering
    UpcomingFilter.ANNIVERSARIES -> type == DateType.ANNIVERSARY
    UpcomingFilter.OTHER -> type == DateType.CUSTOM || type == DateType.DEATH || remembering
}

@HiltViewModel
class UpcomingViewModel
@Inject
constructor(people: PersonRepository, settings: AppSettings) : ViewModel() {
    val state = combine(
        people.people(),
        people.dates(),
        settings.reminderOffsets,
        settings.rememberDeceased,
        settings.dateReminders
    ) { all, dates, defaults, remember, on ->
        // 366 so a 29 February a year away still shows.
        UpcomingState(upcoming(yearlyDates(all, dates, defaults, remember), LocalDate.now(), 366), on)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UpcomingState())
}

@Composable
fun UpcomingScreen(onBack: () -> Unit, onOpenPerson: (String) -> Unit, viewModel: UpcomingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    UpcomingContent(state, onBack, onOpenPerson)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpcomingContent(state: UpcomingState, onBack: () -> Unit, onOpenPerson: (String) -> Unit, today: LocalDate = LocalDate.now()) {
    var filter by rememberSaveable { mutableStateOf(UpcomingFilter.ALL) }
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Upcoming") },
                    navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    colors = pageTopAppBarColors()
                )
                BarEdge()
            }
        }
    ) { padding ->
        val shown = state.items.filter { it.matches(filter) }
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(UpcomingFilter.entries) { f -> FilterChip(filter == f, { filter = f }, { Text(f.label) }) }
                }
            }
            if (shown.isEmpty()) {
                item {
                    Text(
                        if (state.items.isEmpty()) "Add birthdays and anniversaries on someone's profile." else "Nothing in the next year.",
                        Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            shown.groupBy { it.date.withDayOfMonth(1) }.forEach { (month, rows) ->
                item(key = month.toString()) {
                    val name = month.month.getDisplayName(TextStyle.FULL, LocalConfiguration.current.locales[0]).uppercase()
                    Text(
                        if (month.year == today.year) name else "$name ${month.year}",
                        Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(rows, key = { it.key }) { u ->
                    val faded = MaterialTheme.colorScheme.onSurfaceVariant
                    ListItem(
                        headlineContent = { Text(u.title, color = if (u.remembering) faded else Color.Unspecified) },
                        supportingContent = { Text("${u.kind}, ${whenLabel(u.date, today)}") },
                        leadingContent = { DateTile(u.date) },
                        trailingContent = if (state.remindersOn && u.offsets.isEmpty()) {
                            { Icon(BellOffIcon, "No reminder", tint = faded) }
                        } else {
                            null
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { onOpenPerson(u.personIds.first()) }
                    )
                }
            }
        }
    }
}
