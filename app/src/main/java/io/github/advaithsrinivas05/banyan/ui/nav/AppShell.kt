package io.github.advaithsrinivas05.banyan.ui.nav

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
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
import io.github.advaithsrinivas05.banyan.data.repo.OrgRepository
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.ui.common.LocalBarHidden
import io.github.advaithsrinivas05.banyan.ui.common.TabBar
import io.github.advaithsrinivas05.banyan.ui.edit.EditPersonScreen
import io.github.advaithsrinivas05.banyan.ui.edit.EditPersonViewModel
import io.github.advaithsrinivas05.banyan.ui.groups.GroupScreen
import io.github.advaithsrinivas05.banyan.ui.groups.GroupViewModel
import io.github.advaithsrinivas05.banyan.ui.groups.GroupsScreen
import io.github.advaithsrinivas05.banyan.ui.home.HomeScreen
import io.github.advaithsrinivas05.banyan.ui.home.UpcomingScreen
import io.github.advaithsrinivas05.banyan.ui.orgs.OrgScreen
import io.github.advaithsrinivas05.banyan.ui.orgs.OrgViewModel
import io.github.advaithsrinivas05.banyan.ui.people.PeoplePick
import io.github.advaithsrinivas05.banyan.ui.people.PeopleScreen
import io.github.advaithsrinivas05.banyan.ui.person.PersonScreen
import io.github.advaithsrinivas05.banyan.ui.person.PersonViewModel
import io.github.advaithsrinivas05.banyan.ui.phone.AddDatesScreen
import io.github.advaithsrinivas05.banyan.ui.phone.CalendarsScreen
import io.github.advaithsrinivas05.banyan.ui.phone.DatesToMatchScreen
import io.github.advaithsrinivas05.banyan.ui.phone.PermissionsScreen
import io.github.advaithsrinivas05.banyan.ui.settings.BackupViewModel
import io.github.advaithsrinivas05.banyan.ui.settings.HelpTopicScreen
import io.github.advaithsrinivas05.banyan.ui.settings.LicenceScreen
import io.github.advaithsrinivas05.banyan.ui.settings.NotifyKindScreen
import io.github.advaithsrinivas05.banyan.ui.settings.RestoreDialogs
import io.github.advaithsrinivas05.banyan.ui.settings.RestoredScreen
import io.github.advaithsrinivas05.banyan.ui.settings.SettingsPageScreen
import io.github.advaithsrinivas05.banyan.ui.settings.SettingsScreen
import io.github.advaithsrinivas05.banyan.ui.settings.rememberBackupPicker
import io.github.advaithsrinivas05.banyan.ui.start.StartScreen
import io.github.advaithsrinivas05.banyan.ui.start.ThemeScreen
import io.github.advaithsrinivas05.banyan.ui.theme.LocalBrand
import io.github.advaithsrinivas05.banyan.ui.touch.KeepInTouchScreen
import io.github.advaithsrinivas05.banyan.ui.tree.TreeScreen
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
class ShellViewModel @Inject constructor(
    people: PersonRepository,
    settings: AppSettings,
    sync: PhoneSync,
    private val orgs: OrgRepository
) : ViewModel() {
    /** Writes to Contacts that failed, to tell the user about. */
    val problems = sync.problems

    /** Null while loading; true until the user has created their own profile. */
    val needsMe = people.me().map { it == null }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Whether the permissions step after setup has been done. */
    val contactsOffered = settings.contactsOffered

    fun join(unit: String, person: String) {
        viewModelScope.launch { orgs.addMembers(unit, listOf(person)) }
    }
}

/** [openRoute] is a screen a notification or widget asked for, opened over Home; [onRouteOpened] clears it. */
@Composable
fun AppShell(
    openRoute: NavKey? = null,
    onRouteOpened: () -> Unit = {},
    shell: ShellViewModel = hiltViewModel(),
    backup: BackupViewModel = hiltViewModel()
) {
    val offered by shell.contactsOffered.collectAsStateWithLifecycle()
    // Setup is the start page, your name, the theme, then permissions. Once your name is saved it resumes at the theme.
    var begun by rememberSaveable { mutableStateOf(false) }
    var themed by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    LaunchedEffect(Unit) { shell.problems.collect { Toast.makeText(context, it, Toast.LENGTH_LONG).show() } }
    LaunchedEffect(Unit) { backup.messages.collect { Toast.makeText(context, it.text, Toast.LENGTH_LONG).show() } }
    when (shell.needsMe.collectAsStateWithLifecycle().value) {
        null -> Unit
        true ->
            if (!begun) {
                StatusBarOver(LocalBrand.current.container)
                StartScreen(onRestore = rememberBackupPicker(backup), onBegin = { begun = true })
                RestoreDialogs(backup)
            } else {
                StatusBarOver(MaterialTheme.colorScheme.background)
                BackHandler { begun = false }
                EditPersonScreen(
                    hiltViewModel<EditPersonViewModel, EditPersonViewModel.Factory>(
                        key = "onboarding",
                        creationCallback = { it.create(EditPersonRoute(asMe = true)) }
                    ),
                    onBack = {},
                    onSaved = {},
                    onboarding = true
                )
            }
        false ->
            if (offered) {
                // Set when a backup was restored from the start page.
                val restored by backup.restored.collectAsStateWithLifecycle()
                Tabs(openRoute ?: restored, shell) {
                    onRouteOpened()
                    backup.restoredShown()
                }
            } else {
                StatusBarOver(MaterialTheme.colorScheme.background)
                if (!themed) {
                    ThemeScreen(onLeave = { themed = true })
                } else {
                    BackHandler { themed = false }
                    PermissionsScreen()
                }
            }
    }
}

/** Makes the status bar icons light or dark to suit [under], the colour behind them. */
@Composable
private fun StatusBarOver(under: Color) {
    val lightUnder = under.luminance() > 0.5f
    val activity = LocalActivity.current
    val view = LocalView.current
    LaunchedEffect(lightUnder) {
        activity?.window?.let { WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = lightUnder }
    }
}

@Composable
private fun Tabs(openRoute: NavKey?, shell: ShellViewModel, onRouteOpened: () -> Unit) {
    val backStack = rememberNavBackStack(HomeRoute)
    var pickDate by remember { mutableStateOf(false) }
    LaunchedEffect(openRoute) {
        if (openRoute != null) {
            backStack.selectTab(HomeRoute)
            when (openRoute) {
                HomeRoute -> Unit
                PickDateRoute -> pickDate = true
                else -> backStack.add(openRoute)
            }
            onRouteOpened()
        }
    }
    val current = backStack.last()
    // Status bar icons follow whatever is under them: the brand colour on a banner and the edit page, else the
    // page. People's search and the Groups map and search have no banner.
    var peopleBanner by remember { mutableStateOf(true) }
    var groupsBanner by remember { mutableStateOf(true) }
    val onBrand = when (current) {
        is HomeRoute, is SettingsRoute, is EditPersonRoute, is UpcomingRoute, is KeepInTouchRoute -> true
        is PeopleRoute -> peopleBanner
        is GroupsRoute -> groupsBanner
        else -> false
    }
    StatusBarOver(if (onBrand) LocalBrand.current.container else MaterialTheme.colorScheme.background)
    val open: (NavKey) -> Unit = { backStack.add(it) }
    // Someone picked in the Tree tab's search, for the tree to jump to.
    var jump by rememberSaveable { mutableStateOf<String?>(null) }
    // Who is on the tree, for its search to list. Not saved: after the app is killed, the search lists everyone.
    var findIn by remember { mutableStateOf<Set<String>?>(null) }
    // Someone just added from the tree, for it to glide to and name.
    var added by rememberSaveable { mutableStateOf<String?>(null) }
    // Going back up an organisation closes the pages under it, so back never goes down again.
    val openUnit: (String) -> Unit = { id ->
        val at = backStack.indexOfLast { it == OrgRoute(id) }
        if (at < 0) backStack.add(OrgRoute(id)) else while (backStack.lastIndex > at) backStack.removeAt(backStack.lastIndex)
    }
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
    // The bottom of the stack is always a tab. Every bar draws its highlight from this one position, so the
    // outgoing and incoming bars of a tab switch agree while they crossfade.
    val tab = TABS.indexOf(backStack.first()).coerceAtLeast(0)
    val highlight = animateFloatAsState(tab.toFloat(), spring(stiffness = 800f), label = "tab")
    val barHidden = remember { mutableStateOf(false) }

    @Composable
    fun TabFrame(content: @Composable () -> Unit) = CompositionLocalProvider(LocalBarHidden provides barHidden) {
        Scaffold(
            bottomBar = { if (!barHidden.value) BottomBar(tab, { highlight.value }) { backStack.selectTab(TABS[it]) } },
            contentWindowInsets = WindowInsets(0)
        ) { padding -> Box(Modifier.padding(padding).consumeWindowInsets(padding)) { content() } }
    }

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
            entry<HomeRoute>(metadata = tabFade) {
                TabFrame {
                    HomeScreen(
                        onOpenDate = { open(UpcomingRoute(YearMonth.from(it.date).toString(), it.key)) },
                        onEditPerson = { open(EditPersonRoute(it)) },
                        onAddPerson = { open(EditPersonRoute()) },
                        onKeepInTouch = { open(KeepInTouchRoute) },
                        onSeeUpcoming = { open(UpcomingRoute()) },
                        onMatchDates = { open(DatesToMatchRoute) },
                        onCalendars = { open(CalendarsRoute) },
                        pickDate = pickDate,
                        onPickDate = { pickDate = false }
                    )
                }
            }
            entry<TreeRoute>(metadata = tabFade) {
                TabFrame {
                    TreeScreen(
                        onOpenPerson = { open(PersonRoute(it)) },
                        onNewPerson = { open(EditPersonRoute(tagId = if (it.type.isFamily) FAMILY_TAG_ID else null, link = it)) },
                        onOpenActivity = { open(PersonRoute(it, activity = true)) },
                        onFind = {
                            findIn = it
                            open(SearchRoute)
                        },
                        jumpTo = jump,
                        onJumpHandled = { jump = null },
                        added = added,
                        onAddedHandled = { added = null }
                    )
                }
            }
            entry<GroupsRoute>(metadata = tabFade) {
                TabFrame {
                    GroupsScreen(
                        onOpenGroup = { open(GroupRoute(it)) },
                        onOpenPerson = { open(PersonRoute(it)) },
                        onOpenActivity = { open(PersonRoute(it, activity = true)) },
                        onAddPeople = { open(AddMembersRoute(it, new = true)) },
                        onOpenOrg = openUnit,
                        onBanner = { groupsBanner = it }
                    )
                }
            }
            entry<GroupRoute> { key ->
                GroupScreen(
                    hiltViewModel<GroupViewModel, GroupViewModel.Factory>(creationCallback = { it.create(key) }),
                    onBack = back,
                    onOpenPerson = { open(PersonRoute(it)) },
                    onAddPeople = { id, new -> open(AddMembersRoute(id, new)) }
                )
            }
            entry<OrgRoute> { key ->
                OrgScreen(
                    hiltViewModel<OrgViewModel, OrgViewModel.Factory>(creationCallback = { it.create(key) }),
                    onBack = back,
                    onOpenUnit = openUnit,
                    onOpenPerson = { open(PersonRoute(it)) },
                    onNewPerson = { open(EditPersonRoute(unitId = it)) }
                )
            }
            entry<AddMembersRoute> { key ->
                PeopleScreen(onOpen = {}, onAdd = {}, onBack = back, pick = PeoplePick.Group(key.tagId, withMe = key.new))
            }
            entry<PeopleRoute>(metadata = tabFade) {
                TabFrame {
                    PeopleScreen(
                        onOpen = { open(PersonRoute(it)) },
                        onAdd = { open(EditPersonRoute(tagId = it)) },
                        onBanner = { peopleBanner = it }
                    )
                }
            }
            entry<SearchRoute> {
                PeopleScreen(
                    onOpen = { id ->
                        jump = id
                        back()
                    },
                    onAdd = {},
                    onBack = back,
                    pick = PeoplePick.Find(findIn)
                )
            }
            entry<UpcomingRoute> { route ->
                UpcomingScreen(
                    onBack = back,
                    onOpenPerson = { open(PersonRoute(it)) },
                    month = route.month,
                    date = route.date
                )
            }
            entry<KeepInTouchRoute> { KeepInTouchScreen(onBack = back, onOpenPerson = { open(PersonRoute(it)) }) }
            entry<SettingsRoute>(metadata = tabFade) {
                TabFrame { SettingsScreen(onOpenPerson = { open(PersonRoute(it)) }, onOpen = open) }
            }
            entry<SettingsPageRoute> { SettingsPageScreen(it.page, onBack = back, onOpen = open) }
            entry<NotifyKindRoute> { NotifyKindScreen(it.kind, onBack = back) }
            entry<HelpTopicRoute> { HelpTopicScreen(it.topic, onBack = back) }
            entry<LicenceRoute> { LicenceScreen(it.licence, onBack = back) }
            entry<RestoredRoute> { RestoredScreen(it, onBack = back, onDone = { backStack.selectTab(HomeRoute) }, onOpen = open) }
            entry<CalendarsRoute> { CalendarsScreen(onBack = back) }
            entry<AddDatesRoute> { AddDatesScreen(onBack = back) }
            entry<DatesToMatchRoute> { DatesToMatchScreen(onBack = back) }
            entry<PersonRoute> { key ->
                PersonScreen(
                    hiltViewModel<PersonViewModel, PersonViewModel.Factory>(creationCallback = { it.create(key) }),
                    onBack = back,
                    onEdit = { open(EditPersonRoute(it)) },
                    onOpenPerson = { open(PersonRoute(it)) },
                    onAddPerson = { open(EditPersonRoute(tagId = if (it.type.isFamily) FAMILY_TAG_ID else null, link = it)) },
                    onOpenGroup = { open(GroupRoute(it)) },
                    onOpenOrg = openUnit,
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
                            key.unitId != null -> shell.join(key.unitId, id)
                            backStack.last() == TreeRoute -> added = id
                            else -> open(PersonRoute(id))
                        }
                    }
                )
            }
        }
    )
}

private val TABS = listOf(HomeRoute, TreeRoute, GroupsRoute, PeopleRoute, SettingsRoute)

// Switching tabs fades quicker than the library's 700 ms, which felt slow; pages opened over a tab keep the default.
// The old tab stays solid until the new one has faded in over it: with both see-through, the window shows between them
// and the banner they share flickers.
internal val tabFade = NavDisplay.transitionSpec { fadeIn(tween(250)) togetherWith fadeOut(snap(250)) }

@Composable
internal fun BottomBar(selected: Int, highlight: () -> Float, onSelect: (Int) -> Unit) {
    val items =
        listOf(
            "Home" to rememberVectorPainter(Icons.Default.Home),
            "Tree" to painterResource(R.drawable.ic_nav_tree),
            "Groups" to painterResource(R.drawable.ic_nav_groups),
            "People" to rememberVectorPainter(Icons.Default.Person),
            "Settings" to rememberVectorPainter(Icons.Default.Settings)
        )
    TabBar(items, selected, highlight, onSelect)
}
