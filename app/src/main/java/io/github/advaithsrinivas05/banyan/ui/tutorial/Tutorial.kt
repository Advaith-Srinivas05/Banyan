package io.github.advaithsrinivas05.banyan.ui.tutorial

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import io.github.advaithsrinivas05.banyan.ui.common.BellIcon
import io.github.advaithsrinivas05.banyan.ui.groups.LinkIcon
import io.github.advaithsrinivas05.banyan.ui.groups.MapIcon
import io.github.advaithsrinivas05.banyan.ui.groups.SubGroupIcon
import io.github.advaithsrinivas05.banyan.ui.nav.AddDatesRoute
import io.github.advaithsrinivas05.banyan.ui.nav.CalendarsRoute
import io.github.advaithsrinivas05.banyan.ui.nav.DatesToMatchRoute
import io.github.advaithsrinivas05.banyan.ui.nav.EditPersonRoute
import io.github.advaithsrinivas05.banyan.ui.nav.GroupRoute
import io.github.advaithsrinivas05.banyan.ui.nav.GroupsRoute
import io.github.advaithsrinivas05.banyan.ui.nav.HomeRoute
import io.github.advaithsrinivas05.banyan.ui.nav.KeepInTouchRoute
import io.github.advaithsrinivas05.banyan.ui.nav.NotifyKindRoute
import io.github.advaithsrinivas05.banyan.ui.nav.PeopleRoute
import io.github.advaithsrinivas05.banyan.ui.nav.PersonRoute
import io.github.advaithsrinivas05.banyan.ui.nav.SettingsPageRoute
import io.github.advaithsrinivas05.banyan.ui.nav.SettingsRoute
import io.github.advaithsrinivas05.banyan.ui.nav.TreeRoute
import io.github.advaithsrinivas05.banyan.ui.nav.UpcomingRoute
import io.github.advaithsrinivas05.banyan.ui.people.NewPersonIcon
import io.github.advaithsrinivas05.banyan.ui.phone.AddToCalendarIcon
import io.github.advaithsrinivas05.banyan.ui.phone.CakeIcon
import io.github.advaithsrinivas05.banyan.ui.settings.CalendarIcon
import io.github.advaithsrinivas05.banyan.ui.settings.ClockIcon
import io.github.advaithsrinivas05.banyan.ui.settings.ContactIcon
import io.github.advaithsrinivas05.banyan.ui.settings.HelpScene
import io.github.advaithsrinivas05.banyan.ui.settings.LockIcon
import io.github.advaithsrinivas05.banyan.ui.settings.OpenIcon
import io.github.advaithsrinivas05.banyan.ui.settings.PaletteIcon
import io.github.advaithsrinivas05.banyan.ui.settings.SaveIcon
import io.github.advaithsrinivas05.banyan.ui.settings.SettingsPage
import io.github.advaithsrinivas05.banyan.ui.settings.ShieldIcon

/** One thing to know about a page, under a moving [scene] or, where none fits, an [icon]. */
internal class TutorialStep private constructor(val text: String, val scene: HelpScene?, val icon: ImageVector?) {
    constructor(scene: HelpScene, text: String = scene.caption) : this(text, scene, null)
    constructor(icon: ImageVector, text: String) : this(text, null, icon)
}

/** What a page shows the first time it's opened. The names are saved as seen, so renaming one shows it again. */
enum class Tutorial(val title: String, internal val steps: List<TutorialStep>) {
    HOME(
        "Welcome to Banyan",
        listOf(
            TutorialStep(CakeIcon, "The next birthday or anniversary is at the top, with what's coming up under it."),
            TutorialStep(NewPersonIcon, "Add a person, or log a catch-up with one person or several, with the buttons near the bottom."),
            TutorialStep(Icons.Default.Home, "The bar at the bottom takes you to your tree, groups, people and settings.")
        )
    ),
    TREE("Your tree", listOf(TutorialStep(HelpScene.TAP), TutorialStep(HelpScene.LINK), TutorialStep(HelpScene.ZOOM))),
    GROUPS(
        "Groups",
        listOf(
            TutorialStep(SubGroupIcon, "Make a group for school, work or anyone you like. Tap one to see who's in it."),
            TutorialStep(MapIcon, "Switch to Map to see groups as circles. People in two groups sit where the circles overlap.")
        )
    ),
    PEOPLE(
        "People",
        listOf(
            TutorialStep(NewPersonIcon, "Everyone you've added is here. Tap someone to open their page."),
            TutorialStep(HelpScene.PEOPLE)
        )
    ),
    SETTINGS(
        "Settings",
        listOf(
            TutorialStep(Icons.Default.Settings, "Notifications, backups, the app lock and Banyan's colours are all here."),
            TutorialStep(Icons.Default.Search, "Can't find something? Search for it at the top.")
        )
    ),
    UPCOMING(
        "Upcoming",
        listOf(
            TutorialStep(HelpScene.DATES),
            TutorialStep(CalendarIcon, "The button at the top right switches between the calendar and a list of the year ahead."),
            TutorialStep(BellIcon, "Hold a date to pick several, then set their reminders together.")
        )
    ),
    KEEP_IN_TOUCH(
        "Keep in touch",
        listOf(
            TutorialStep(ClockIcon, "On Reminders, switch on a group or a person and choose how often to catch up."),
            TutorialStep(HelpScene.LOG, "Whoever is due shows on Catch up. Tap the speech bubbles to log a call or a visit.")
        )
    ),
    PERSON(
        "Someone's page",
        listOf(
            TutorialStep(HelpScene.ADD_DATE),
            TutorialStep(LinkIcon, "Connections shows who they're related to and who they know. You can add more there."),
            TutorialStep(HelpScene.OFTEN, "Everyone but you has an Activity tab, to log catch-ups and choose how often to be reminded.")
        )
    ),
    EDIT_PERSON(
        "Someone's details",
        listOf(
            TutorialStep(Icons.Default.Create, "Only a name or nickname is needed. You can add the rest whenever you like."),
            TutorialStep(ContactIcon, "Birthdays are under Basics, phone numbers under Contact, and notes under More.")
        )
    ),
    GROUP(
        "Inside a group",
        listOf(
            TutorialStep(NewPersonIcon, "Tap the + button to add people. Hold someone to pick several at once."),
            TutorialStep(SubGroupIcon, "The + beside the tabs makes a sub-group, like a team at work."),
            TutorialStep(Icons.Default.Settings, "The gear changes the group's name and colour, and sets how often to keep in touch.")
        )
    ),
    LOOK("Look", listOf(TutorialStep(PaletteIcon, "Swipe to try the colour themes, and choose how light or dark Banyan is."))),
    NOTIFICATIONS(
        "Notifications",
        listOf(
            TutorialStep(BellIcon, "Turn each kind on or off with its switch. Tap a kind to choose when it comes and how it sounds."),
            TutorialStep(ClockIcon, "The card at the top sets the usual time, and can send a test.")
        )
    ),
    NOTIFY_KIND(
        "One kind of notification",
        listOf(TutorialStep(BellIcon, "What you set here is only for this kind. The preview at the bottom shows how it will look."))
    ),
    PHONE(
        "Contacts and Calendars",
        listOf(
            TutorialStep(ContactIcon, "Turn on Phone contacts to keep linked people up to date."),
            TutorialStep(CalendarIcon, "Banyan can read birthdays from your calendars, and add its own dates to one.")
        )
    ),
    BACKUP(
        "Backup",
        listOf(
            TutorialStep(SaveIcon, "Everything is only on this phone, so save a backup or turn on automatic ones."),
            TutorialStep(LockIcon, "Set a password if you like. Banyan can't recover it, so keep it somewhere safe."),
            TutorialStep(HelpScene.PHONE)
        )
    ),
    PRIVACY(
        "Privacy and Lock",
        listOf(
            TutorialStep(LockIcon, "App lock asks for your fingerprint or screen lock when you open Banyan."),
            TutorialStep(ShieldIcon, "The list shows what Android lets Banyan use. Tap an allowed one to take it back.")
        )
    ),
    CALENDARS(
        "Read dates from",
        listOf(TutorialStep(CalendarIcon, "Pick the calendars that have birthdays in them. What Banyan finds waits in Dates to match."))
    ),
    ADD_DATES(
        "Add dates to",
        listOf(TutorialStep(AddToCalendarIcon, "Turn this on and pick a calendar, and Banyan's dates show up there every year."))
    ),
    DATES_TO_MATCH(
        "Dates to match",
        listOf(
            TutorialStep(CakeIcon, "These came from your calendars. Tap one to say who it's for, then add it."),
            TutorialStep(OpenIcon, "Skipped one by mistake? It's under Matched, where you can change your mind.")
        )
    )
}

/** The tutorial for the page at [route]; null for pages that only pick, show or explain something. */
internal fun tutorialFor(route: NavKey): Tutorial? = when (route) {
    is HomeRoute -> Tutorial.HOME
    is TreeRoute -> Tutorial.TREE
    is GroupsRoute -> Tutorial.GROUPS
    is PeopleRoute -> Tutorial.PEOPLE
    is SettingsRoute -> Tutorial.SETTINGS
    is UpcomingRoute -> Tutorial.UPCOMING
    is KeepInTouchRoute -> Tutorial.KEEP_IN_TOUCH
    // Opened to log something, it has a sheet of its own up.
    is PersonRoute -> Tutorial.PERSON.takeUnless { route.log }
    is EditPersonRoute -> Tutorial.EDIT_PERSON
    is GroupRoute -> Tutorial.GROUP
    is NotifyKindRoute -> Tutorial.NOTIFY_KIND
    is CalendarsRoute -> Tutorial.CALENDARS
    is AddDatesRoute -> Tutorial.ADD_DATES
    is DatesToMatchRoute -> Tutorial.DATES_TO_MATCH
    is SettingsPageRoute -> when (route.page) {
        SettingsPage.LOOK -> Tutorial.LOOK
        SettingsPage.NOTIFICATIONS -> Tutorial.NOTIFICATIONS
        SettingsPage.PHONE -> Tutorial.PHONE
        SettingsPage.BACKUP -> Tutorial.BACKUP
        SettingsPage.PRIVACY -> Tutorial.PRIVACY
        SettingsPage.HELP, SettingsPage.ABOUT, SettingsPage.DEBUG -> null
    }
    else -> null
}
