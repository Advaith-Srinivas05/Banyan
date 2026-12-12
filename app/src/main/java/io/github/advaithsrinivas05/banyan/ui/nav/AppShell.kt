package io.github.advaithsrinivas05.banyan.ui.nav

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.ui.edit.EditPersonScreen
import io.github.advaithsrinivas05.banyan.ui.edit.EditPersonViewModel
import io.github.advaithsrinivas05.banyan.ui.groups.AddMembersScreen
import io.github.advaithsrinivas05.banyan.ui.groups.AddMembersViewModel
import io.github.advaithsrinivas05.banyan.ui.groups.GroupScreen
import io.github.advaithsrinivas05.banyan.ui.groups.GroupViewModel
import io.github.advaithsrinivas05.banyan.ui.groups.GroupsScreen
import io.github.advaithsrinivas05.banyan.ui.home.HomeScreen
import io.github.advaithsrinivas05.banyan.ui.home.UpcomingScreen
import io.github.advaithsrinivas05.banyan.ui.people.PeopleScreen
import io.github.advaithsrinivas05.banyan.ui.person.PersonScreen
import io.github.advaithsrinivas05.banyan.ui.person.PersonViewModel
import io.github.advaithsrinivas05.banyan.ui.phone.CalendarsScreen
import io.github.advaithsrinivas05.banyan.ui.phone.DatesToMatchScreen
import io.github.advaithsrinivas05.banyan.ui.phone.PermissionsScreen
import io.github.advaithsrinivas05.banyan.ui.settings.ReminderOptionsScreen
import io.github.advaithsrinivas05.banyan.ui.settings.SettingsScreen
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.LocalBrand
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.touch.OverdueScreen
import io.github.advaithsrinivas05.banyan.ui.tree.TreeScreen
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Every page sits on the theme's page colour; without it a page shows the window colour, which follows the phone's
// dark mode rather than the app's theme setting.
private val pageBackground = NavEntryDecorator<NavKey>(decorate = { entry ->
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { entry.Content() }
})

/** A tab replaces the history: back never switches tabs, only leaves the pages opened from one. */
private fun NavBackStack<NavKey>.selectTab(tab: NavKey) {
    clear()
    add(tab)
}

@HiltViewModel
class ShellViewModel @Inject constructor(people: PersonRepository, settings: AppSettings, sync: PhoneSync) : ViewModel() {
    /** Writes to Contacts that failed, to tell the user about. */
    val problems = sync.problems

    /** Null while loading; true until the user has created their own profile. */
    val needsMe = people.me().map { it == null }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Whether the permissions step after setup has been done. */
    val contactsOffered = settings.contactsOffered
}

/** [openRoute] is a screen a notification asked for, opened over Home; [onRouteOpened] clears it. */
@Composable
fun AppShell(openRoute: NavKey? = null, onRouteOpened: () -> Unit = {}, shell: ShellViewModel = hiltViewModel()) {
    val offered by shell.contactsOffered.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(Unit) { shell.problems.collect { Toast.makeText(context, it, Toast.LENGTH_LONG).show() } }
    // After the permissions step the app opens on People, where the phonebook now shows.
    var peopleNext by rememberSaveable { mutableStateOf(false) }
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
        false ->
            if (!offered) {
                PermissionsScreen(onDone = { peopleNext = true })
            } else {
                Tabs(openRoute ?: PeopleRoute.takeIf { peopleNext }) {
                    peopleNext = false
                    onRouteOpened()
                }
            }
    }
}

@Composable
private fun Tabs(openRoute: NavKey?, onRouteOpened: () -> Unit) {
    val backStack = rememberNavBackStack(HomeRoute)
    LaunchedEffect(openRoute) {
        if (openRoute == PeopleRoute) {
            backStack.selectTab(PeopleRoute)
            onRouteOpened()
        } else if (openRoute != null) {
            backStack.selectTab(HomeRoute)
            backStack.add(openRoute)
            onRouteOpened()
        }
    }
    val current = backStack.last()
    // Status bar icons follow whatever is under them: the brand band on Home and the edit page, else the page.
    val onBrand = current is HomeRoute || current is EditPersonRoute
    val lightUnder = (if (onBrand) LocalBrand.current.container else MaterialTheme.colorScheme.background).luminance() > 0.5f
    val activity = LocalActivity.current
    val view = LocalView.current
    LaunchedEffect(lightUnder) {
        activity?.window?.let { WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = lightUnder }
    }
    val open: (NavKey) -> Unit = { backStack.add(it) }
    // Someone picked in the Tree tab's search, for the tree to jump to.
    var jump by rememberSaveable { mutableStateOf<String?>(null) }
    // Someone just added from the tree, for it to glide to and name.
    var added by rememberSaveable { mutableStateOf<String?>(null) }
    val back: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
    // On a tab the first back only warns, so an edge swipe while panning the tree can't close the app. A second back
    // within two seconds goes to the system, which leaves with its usual animation.
    var exitArmed by remember { mutableStateOf(false) }
    val context = LocalContext.current
    BackHandler(enabled = backStack.size == 1 && !exitArmed) {
        exitArmed = true
        Toast.makeText(context, "Go back again to exit", Toast.LENGTH_SHORT).show()
    }
    LaunchedEffect(exitArmed) {
        if (exitArmed) {
            delay(2_000)
            exitArmed = false
        }
    }

    // Each tab brings its own bottom bar, so a back-swipe preview of a tab shows it too. Tabs draw their own headers.
    @Composable
    fun TabFrame(tab: NavKey, content: @Composable () -> Unit) = Scaffold(
        bottomBar = { BottomBar(tab) { backStack.selectTab(it) } },
        contentWindowInsets = WindowInsets(0)
    ) { padding -> Box(Modifier.padding(padding)) { content() } }

    NavDisplay(
        backStack = backStack,
        onBack = back,
        entryDecorators =
        listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
            pageBackground
        ),
        entryProvider =
        entryProvider {
            entry<HomeRoute> {
                TabFrame(HomeRoute) {
                    HomeScreen(
                        onOpenPerson = { open(PersonRoute(it)) },
                        onSeeOverdue = { open(OverdueRoute) },
                        onSeeUpcoming = { open(UpcomingRoute) },
                        onMatchDates = { open(DatesToMatchRoute) }
                    )
                }
            }
            entry<TreeRoute> {
                TabFrame(TreeRoute) {
                    TreeScreen(
                        onOpenPerson = { open(PersonRoute(it)) },
                        onNewPerson = { open(EditPersonRoute(tagId = if (it.type.isFamily) FAMILY_TAG_ID else null, link = it)) },
                        onOpenActivity = { open(PersonRoute(it, activity = true)) },
                        onFind = { open(SearchRoute(pick = true)) },
                        jumpTo = jump,
                        onJumpHandled = { jump = null },
                        added = added,
                        onAddedHandled = { added = null }
                    )
                }
            }
            entry<GroupsRoute> {
                TabFrame(GroupsRoute) {
                    GroupsScreen(
                        onOpenGroup = { open(GroupRoute(it)) },
                        onOpenPerson = { open(PersonRoute(it)) },
                        onOpenActivity = { open(PersonRoute(it, activity = true)) }
                    )
                }
            }
            entry<GroupRoute> { key ->
                GroupScreen(
                    hiltViewModel<GroupViewModel, GroupViewModel.Factory>(creationCallback = { it.create(key) }),
                    onBack = back,
                    onOpenPerson = { open(PersonRoute(it)) },
                    onAddPeople = { open(AddMembersRoute(it)) }
                )
            }
            entry<AddMembersRoute> { key ->
                AddMembersScreen(
                    hiltViewModel<AddMembersViewModel, AddMembersViewModel.Factory>(creationCallback = {
                        it.create(key)
                    }),
                    onBack = back
                )
            }
            entry<PeopleRoute> {
                TabFrame(PeopleRoute) {
                    PeopleScreen(
                        onOpen = { open(PersonRoute(it)) },
                        onAdd = { open(EditPersonRoute(tagId = it)) }
                    )
                }
            }
            entry<SearchRoute> { key ->
                PeopleScreen(
                    onOpen = { id ->
                        if (key.pick) {
                            jump = id
                            back()
                        } else {
                            open(PersonRoute(id))
                        }
                    },
                    onAdd = {},
                    onBack = back
                )
            }
            entry<UpcomingRoute> { UpcomingScreen(onBack = back, onOpenPerson = { open(PersonRoute(it)) }) }
            entry<OverdueRoute> { OverdueScreen(onBack = back, onOpenPerson = { open(PersonRoute(it)) }) }
            entry<SettingsRoute> {
                TabFrame(SettingsRoute) { SettingsScreen(onOpenPerson = { open(PersonRoute(it)) }, onOpen = open) }
            }
            entry<ReminderOptionsRoute> { ReminderOptionsScreen(onBack = back) }
            entry<CalendarsRoute> { CalendarsScreen(onBack = back) }
            entry<DatesToMatchRoute> { DatesToMatchScreen(onBack = back) }
            entry<PersonRoute> { key ->
                PersonScreen(
                    hiltViewModel<PersonViewModel, PersonViewModel.Factory>(creationCallback = { it.create(key) }),
                    onBack = back,
                    onEdit = { open(EditPersonRoute(it)) },
                    onOpenPerson = { open(PersonRoute(it)) },
                    onAddPerson = { open(EditPersonRoute(tagId = if (it.type.isFamily) FAMILY_TAG_ID else null, link = it)) },
                    onOpenGroup = { open(GroupRoute(it)) },
                    startActivity = key.activity,
                    startLogging = key.log
                )
            }
            entry<EditPersonRoute> { key ->
                EditPersonScreen(
                    hiltViewModel<EditPersonViewModel, EditPersonViewModel.Factory>(creationCallback = { it.create(key) }),
                    onBack = back,
                    onSaved = { id ->
                        back()
                        // A relative added from the tree goes back to the tree, which shows them.
                        when {
                            key.id != null -> Unit
                            backStack.last() == TreeRoute -> added = id
                            else -> open(PersonRoute(id))
                        }
                    }
                )
            }
        }
    )
}

@Composable
private fun BottomBar(current: NavKey, onSelect: (NavKey) -> Unit) {
    val items: List<Triple<NavKey, String, Painter>> =
        listOf(
            Triple(HomeRoute, "Home", rememberVectorPainter(Icons.Default.Home)),
            Triple(TreeRoute, "Tree", painterResource(R.drawable.ic_nav_tree)),
            Triple(GroupsRoute, "Groups", painterResource(R.drawable.ic_nav_groups)),
            Triple(PeopleRoute, "People", rememberVectorPainter(Icons.Default.Person)),
            Triple(SettingsRoute, "Settings", rememberVectorPainter(Icons.Default.Settings))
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
