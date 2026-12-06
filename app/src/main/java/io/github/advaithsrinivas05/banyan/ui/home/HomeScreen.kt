package io.github.advaithsrinivas05.banyan.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.db.TagDao
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.ui.touch.KeepInTouchCard
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeState(val name: String = "", val people: Int = 0, val groups: Int = 0)

@HiltViewModel
class HomeViewModel
@Inject
constructor(people: PersonRepository, tags: TagDao) : ViewModel() {
    val state =
        combine(people.me(), people.people(), tags.observeAll()) { me, all, allTags ->
            HomeState(me?.displayName.orEmpty(), all.size, allTags.count { it.parentTagId == null })
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())
}

@Composable
fun HomeScreen(
    onOpenTree: () -> Unit,
    onOpenGroups: () -> Unit,
    onAddPerson: () -> Unit,
    onOpenPerson: (String) -> Unit,
    onSeeOverdue: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeContent(state, onOpenTree, onOpenGroups, onAddPerson) { KeepInTouchCard(onOpenPerson, onSeeOverdue) }
}

@Composable
fun HomeContent(
    state: HomeState,
    onOpenTree: () -> Unit,
    onOpenGroups: () -> Unit,
    onAddPerson: () -> Unit,
    now: LocalDateTime = LocalDateTime.now(),
    keepInTouch: @Composable () -> Unit = {}
) {
    val greeting =
        when (now.hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(Modifier.padding(horizontal = 4.dp)) {
            Text(
                now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                if (state.name.isBlank()) greeting else "$greeting, ${state.name.substringBefore(' ')}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        keepInTouch()
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Shortcut("Family tree", peopleLabel(state.people), onOpenTree, Modifier.weight(1f))
            Shortcut("Groups", if (state.groups == 1) "1 group" else "${state.groups} groups", onOpenGroups, Modifier.weight(1f))
        }
        Button(onAddPerson, Modifier.fillMaxWidth().height(52.dp), colors = accentButtonColors()) {
            Icon(Icons.Default.Add, null, Modifier.size(20.dp))
            Spacer(Modifier.size(8.dp))
            Text("Add a person")
        }
    }
}

private fun peopleLabel(n: Int) = if (n == 1) "1 person" else "$n people"

@Composable
private fun Shortcut(title: String, subtitle: String, onClick: () -> Unit, modifier: Modifier) {
    Card(
        onClick,
        modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = LocalContrast.current.cardBorder
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
