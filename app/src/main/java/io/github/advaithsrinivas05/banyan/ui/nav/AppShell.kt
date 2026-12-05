package io.github.advaithsrinivas05.banyan.ui.nav

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.ui.common.BanyanLogo
import io.github.advaithsrinivas05.banyan.ui.common.ComingLater
import io.github.advaithsrinivas05.banyan.ui.edit.EditPersonScreen
import io.github.advaithsrinivas05.banyan.ui.edit.EditPersonViewModel
import io.github.advaithsrinivas05.banyan.ui.home.HomeScreen
import io.github.advaithsrinivas05.banyan.ui.people.PeopleScreen
import io.github.advaithsrinivas05.banyan.ui.person.PersonScreen
import io.github.advaithsrinivas05.banyan.ui.person.PersonViewModel
import io.github.advaithsrinivas05.banyan.ui.settings.SettingsScreen
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.tree.TreeScreen
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Tabs keep Home underneath so back from any tab returns home before leaving the app. */
private fun NavBackStack<NavKey>.selectTab(tab: NavKey) {
    clear()
    add(HomeRoute)
    if (tab != HomeRoute) add(tab)
}

@HiltViewModel
class ShellViewModel @Inject constructor(people: PersonRepository) : ViewModel() {
    /** Null while loading; true until the user has created their own profile. */
    val needsMe = people.me().map { it == null }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
}

@Composable
fun AppShell(shell: ShellViewModel = hiltViewModel()) {
    when (shell.needsMe.collectAsStateWithLifecycle().value) {
        null -> Unit
        true ->
            EditPersonScreen(
                hiltViewModel<EditPersonViewModel, EditPersonViewModel.Factory>(
                    key = "onboarding",
                    creationCallback = { it.create(EditPersonRoute(asMe = true)) }
                ),
                onBack = {},
                onSaved = {},
                onboarding = true
            )
        false -> Tabs()
    }
}

@Composable
private fun Tabs() {
    val backStack = rememberNavBackStack(HomeRoute)
    val current = backStack.last()
    val onTab = current in tabRoutes
    // The edit page's espresso top bar needs light status bar icons; elsewhere they follow the theme.
    val espressoTop = current is EditPersonRoute
    val lightPage = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val activity = LocalActivity.current
    val view = LocalView.current
    LaunchedEffect(espressoTop, lightPage) {
        activity?.window?.let { WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = lightPage && !espressoTop }
    }
    val open: (NavKey) -> Unit = { backStack.add(it) }
    val back: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }

    Scaffold(
        topBar = { if (onTab) TopBar(onSearch = { open(SearchRoute) }, onSettings = { open(SettingsRoute) }) },
        bottomBar = { if (onTab) BottomBar(current) { backStack.selectTab(it) } },
        // Screens outside the tabs draw their own app bars and insets.
        contentWindowInsets = WindowInsets(0)
    ) { padding ->
        NavDisplay(
            backStack = backStack,
            onBack = back,
            modifier = Modifier.padding(padding),
            entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            entryProvider =
            entryProvider {
                entry<HomeRoute> {
                    HomeScreen(
                        onOpenTree = { backStack.selectTab(TreeRoute) },
                        onOpenGroups = { backStack.selectTab(GroupsRoute) },
                        onAddPerson = { open(EditPersonRoute()) }
                    )
                }
                entry<TreeRoute> { TreeScreen(onOpenPerson = { open(PersonRoute(it)) }) }
                entry<GroupsRoute> { ComingLater("Groups arrive in Stage 4.") }
                entry<PeopleRoute> { PeopleScreen(onOpen = { open(PersonRoute(it)) }, onAdd = { open(EditPersonRoute(tagId = it)) }) }
                entry<SearchRoute> { PeopleScreen(onOpen = { open(PersonRoute(it)) }, onAdd = {}, onBack = back) }
                entry<SettingsRoute> { SettingsScreen(onBack = back, onOpenPerson = { open(PersonRoute(it)) }) }
                entry<PersonRoute> { key ->
                    PersonScreen(
                        hiltViewModel<PersonViewModel, PersonViewModel.Factory>(creationCallback = { it.create(key) }),
                        onBack = back,
                        onEdit = { open(EditPersonRoute(it)) },
                        onOpenPerson = { open(PersonRoute(it)) },
                        onAddPerson = { open(EditPersonRoute(tagId = if (it.type.isFamily) FAMILY_TAG_ID else null, link = it)) }
                    )
                }
                entry<EditPersonRoute> { key ->
                    EditPersonScreen(
                        hiltViewModel<EditPersonViewModel, EditPersonViewModel.Factory>(creationCallback = { it.create(key) }),
                        onBack = back,
                        onSaved = { id ->
                            back()
                            if (key.id == null) open(PersonRoute(id))
                        }
                    )
                }
            }
        )
    }
}

@Composable
private fun TopBar(onSearch: () -> Unit, onSettings: () -> Unit) {
    val bar = LocalContrast.current.bar ?: MaterialTheme.colorScheme.surfaceContainerHigh
    Surface(color = bar, shadowElevation = 4.dp) {
        Column {
            Row(
                Modifier.statusBarsPadding().fillMaxWidth().height(56.dp).padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BanyanLogo(30.dp)
                Spacer(Modifier.size(10.dp))
                Text(
                    "Banyan",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.weight(1f))
                IconButton(onSearch) { Icon(Icons.Default.Search, "Search") }
                IconButton(onSettings) { Icon(Icons.Default.Settings, "Settings") }
            }
            BarEdge()
        }
    }
}

@Composable
private fun BottomBar(current: NavKey, onSelect: (NavKey) -> Unit) {
    val items: List<Triple<NavKey, String, Painter>> =
        listOf(
            Triple(HomeRoute, "Home", rememberVectorPainter(Icons.Default.Home)),
            Triple(TreeRoute, "Tree", painterResource(R.drawable.ic_nav_tree)),
            Triple(GroupsRoute, "Groups", painterResource(R.drawable.ic_nav_groups)),
            Triple(PeopleRoute, "People", rememberVectorPainter(Icons.Default.Person))
        )
    val bar = LocalContrast.current.bar ?: MaterialTheme.colorScheme.surfaceContainerHigh
    Surface(color = bar, shadowElevation = 8.dp) {
        Column {
            BarEdge()
            NavigationBar(containerColor = bar, tonalElevation = 0.dp) {
                items.forEach { (route, label, icon) ->
                    NavigationBarItem(
                        selected = current == route,
                        onClick = { onSelect(route) },
                        icon = { Icon(icon, null) },
                        label = { Text(label) }
                    )
                }
            }
        }
    }
}
