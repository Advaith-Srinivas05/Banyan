package io.github.advaithsrinivas05.banyan.data

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.domain.DEFAULT_OFFSETS
import io.github.advaithsrinivas05.banyan.domain.SendKind
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Light or dark, whatever the phone is set to. [BLACK] (AMOLED) is dark on true black, for OLED screens. */
enum class ThemeMode(val label: String) { LIGHT("Light"), DARK("Dark"), BLACK("AMOLED") }

/** The colour themes; each has a light and a dark mode. */
enum class ThemeColors(val label: String) {
    ESPRESSO("Espresso"),
    GRAPHITE("Graphite"),
    SLATE("Slate"),
    FOREST("Forest"),
    BERRY("Berry"),
    LAVENDER("Lavender"),
    SUNSET("Sunset"),
    MATERIAL_YOU("Material You")
}

enum class TreeLines(val label: String) { CURVED("Curved"), SQUARE("Square") }

enum class NotifyStyle(val label: String, val detail: String) {
    PER_PERSON("One per person", "With Call and WhatsApp"),
    SUMMARY("One daily summary", "Everyone in a single notification")
}

enum class BackupOften(val label: String, val days: Int) { DAILY("Daily", 1), WEEKLY("Weekly", 7), MONTHLY("Monthly", 30) }

private const val DAY = 24 * 60 * 60 * 1000L

/**
 * Backing up by itself into [folder], a tree picked in Android's file picker, keeping the newest [keep]. [last] and
 * [size] describe the last one that got there; [failed] when the last try didn't. Stays on this phone, never in a backup.
 */
@Serializable
data class AutoBackup(
    val on: Boolean = false,
    val often: BackupOften = BackupOften.WEEKLY,
    val folder: String? = null,
    val keep: Int = 5,
    val last: Long? = null,
    val size: Long = 0,
    val failed: Boolean = false
) {
    /** Whether one is due at [now]. Half a day early, as the check runs about once a day and not at a fixed time. */
    fun due(now: Long) = on && folder != null && (last == null || now - last >= often.days * DAY - DAY / 2)
}

/** An event Banyan added: where it is, and the text it was last written with. */
@Serializable
data class SentEvent(val calendar: Long, val event: Long, val text: String)

/**
 * Adding dates to the phone's calendars. [calendar] is the usual one, as a [io.github.advaithsrinivas05.banyan.data.system.PhoneCalendar.key]. [sent] is
 * what is there now, by the key of the dates behind it.
 */
@Serializable
data class CalendarSending(
    val on: Boolean = false,
    val calendar: String? = null,
    val kinds: Set<SendKind> = setOf(SendKind.BIRTHDAYS, SendKind.ANNIVERSARIES),
    val sent: Map<String, SentEvent> = emptyMap()
)

/** Small app preferences that live outside the database. */
@Singleton
class AppSettings
@Inject
constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val theme = MutableStateFlow(
        // Before Black was a look of its own, it was Dark plus a separate pure black switch.
        if (prefs.getString(THEME, null) == ThemeMode.DARK.name && prefs.getBoolean(OLD_PURE_BLACK, false)) {
            ThemeMode.BLACK
        } else {
            ThemeMode.entries.firstOrNull { it.name == prefs.getString(THEME, null) } ?: ThemeMode.LIGHT
        }
    )

    val themeMode: StateFlow<ThemeMode> = theme

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit {
            putString(THEME, mode.name)
            remove(OLD_PURE_BLACK)
        }
        theme.value = mode
    }

    private val colorsFlow = MutableStateFlow(
        // Ocean was dropped; Slate is its nearest.
        prefs.getString(THEME_COLORS, null).let { stored ->
            ThemeColors.entries.firstOrNull { it.name == stored } ?: if (stored == "OCEAN") ThemeColors.SLATE else ThemeColors.ESPRESSO
        }
    )

    val themeColors: StateFlow<ThemeColors> = colorsFlow

    fun setThemeColors(colors: ThemeColors) {
        prefs.edit { putString(THEME_COLORS, colors.name) }
        colorsFlow.value = colors
    }

    private val lockFlow = MutableStateFlow(prefs.getBoolean(APP_LOCK, false))

    /** Whether Banyan asks for the phone's unlock when opened. Off until turned on. */
    val appLock: StateFlow<Boolean> = lockFlow

    fun setAppLock(on: Boolean) {
        prefs.edit { putBoolean(APP_LOCK, on) }
        lockFlow.value = on
    }

    private val widgetNamesFlow = MutableStateFlow(prefs.getBoolean(WIDGET_NAMES, false))

    /** Whether home screen widgets say who people are while the app lock is on. Like the lock, it's never in a backup. */
    val widgetNames: StateFlow<Boolean> = widgetNamesFlow

    fun setWidgetNames(on: Boolean) {
        prefs.edit { putBoolean(WIDGET_NAMES, on) }
        widgetNamesFlow.value = on
    }

    private val lines = MutableStateFlow(TreeLines.entries.firstOrNull { it.name == prefs.getString(TREE_LINES, null) } ?: TreeLines.CURVED)

    /** How the tree draws the lines from parents to children. */
    val treeLines: StateFlow<TreeLines> = lines

    fun setTreeLines(style: TreeLines) {
        prefs.edit { putString(TREE_LINES, style.name) }
        lines.value = style
    }

    private val map = MutableStateFlow(prefs.getBoolean(GROUPS_MAP, false))

    /** Whether the Groups tab shows the map rather than the cards. */
    val groupsMap: StateFlow<Boolean> = map

    fun setGroupsMap(on: Boolean) {
        prefs.edit { putBoolean(GROUPS_MAP, on) }
        map.value = on
    }

    private val hidden = MutableStateFlow(prefs.getStringSet(HIDDEN_GROUPS, null).orEmpty().toSet())

    /** Groups turned off on the groups map. */
    val hiddenGroups: StateFlow<Set<String>> = hidden

    fun setHiddenGroups(ids: Set<String>) {
        prefs.edit { putStringSet(HIDDEN_GROUPS, ids) }
        hidden.value = ids
    }

    private val reminders = MutableStateFlow(prefs.getBoolean(KEEP_IN_TOUCH, false))

    /** Whether a daily notification lists people it's time to catch up with. Off until turned on. */
    val keepInTouchReminders: StateFlow<Boolean> = reminders

    fun setKeepInTouchReminders(on: Boolean) {
        prefs.edit { putBoolean(KEEP_IN_TOUCH, on) }
        reminders.value = on
    }

    private val dates = MutableStateFlow(prefs.getBoolean(DATE_REMINDERS, false))

    /** Whether birthdays and anniversaries get notifications. Off until turned on. */
    val dateReminders: StateFlow<Boolean> = dates

    fun setDateReminders(on: Boolean) {
        prefs.edit { putBoolean(DATE_REMINDERS, on) }
        dates.value = on
    }

    private val offsets = MutableStateFlow(
        prefs.getStringSet(OFFSETS, null)?.mapNotNull { it.toIntOrNull() }?.toSet() ?: DEFAULT_OFFSETS
    )

    /** Days before a birthday or anniversary to remind, unless a date says otherwise. */
    val reminderOffsets: StateFlow<Set<Int>> = offsets

    fun setReminderOffsets(days: Set<Int>) {
        prefs.edit { putStringSet(OFFSETS, days.map(Int::toString).toSet()) }
        offsets.value = days
    }

    private val remember = MutableStateFlow(prefs.getBoolean(REMEMBER_DECEASED, false))

    /** Whether birthdays of people who have passed away get reminders too. */
    val rememberDeceased: StateFlow<Boolean> = remember

    fun setRememberDeceased(on: Boolean) {
        prefs.edit { putBoolean(REMEMBER_DECEASED, on) }
        remember.value = on
    }

    private val time = MutableStateFlow(prefs.getInt(REMINDER_TIME, 10 * 60))

    /** Minutes after midnight when the day's reminders go out. */
    val reminderTime: StateFlow<Int> = time

    fun setReminderTime(minutes: Int) {
        prefs.edit { putInt(REMINDER_TIME, minutes) }
        time.value = minutes
    }

    private val style = MutableStateFlow(
        NotifyStyle.entries.firstOrNull { it.name == prefs.getString(STYLE, null) } ?: NotifyStyle.PER_PERSON
    )

    val notifyStyle: StateFlow<NotifyStyle> = style

    fun setNotifyStyle(value: NotifyStyle) {
        prefs.edit { putString(STYLE, value.name) }
        style.value = value
    }

    private val linkHint = MutableStateFlow(prefs.getBoolean(LINK_HINT_SEEN, false))

    /** Whether the groups map's how-to-link card has been dismissed. */
    val linkHintSeen: StateFlow<Boolean> = linkHint

    fun setLinkHintSeen() {
        prefs.edit { putBoolean(LINK_HINT_SEEN, true) }
        linkHint.value = true
    }

    private val contactsFlow = MutableStateFlow(prefs.getBoolean(CONTACTS, false))

    /** Whether linked contacts are synced and contacts can be imported. Off until turned on. */
    val contacts: StateFlow<Boolean> = contactsFlow

    fun setContacts(on: Boolean) {
        prefs.edit { putBoolean(CONTACTS, on) }
        contactsFlow.value = on
    }

    private val accountFlow = MutableStateFlow(prefs.getString(CONTACTS_ACCOUNT, null))

    /** The account new phone contacts go in, as "type/name" (either part may be empty); null until picked. */
    val contactsAccount: StateFlow<String?> = accountFlow

    fun setContactsAccount(id: String) {
        prefs.edit { putString(CONTACTS_ACCOUNT, id) }
        accountFlow.value = id
    }

    /** The new-person form's last "Save to phone contacts" choice. */
    val saveNewToContacts get() = prefs.getBoolean(SAVE_NEW_TO_CONTACTS, true)

    fun setSaveNewToContacts(on: Boolean) = prefs.edit { putBoolean(SAVE_NEW_TO_CONTACTS, on) }

    private val callsFlow = MutableStateFlow(prefs.getBoolean(CALL_LOG, false))

    /** Whether calls from the phone's log become Activity entries (foss build only). */
    val callLog: StateFlow<Boolean> = callsFlow

    fun setCallLog(on: Boolean) {
        prefs.edit { putBoolean(CALL_LOG, on) }
        callsFlow.value = on
    }

    private val textsFlow = MutableStateFlow(prefs.getBoolean(TEXTS, false))

    /** Whether texts become Activity entries (foss build only). */
    val texts: StateFlow<Boolean> = textsFlow

    fun setTexts(on: Boolean) {
        prefs.edit { putBoolean(TEXTS, on) }
        textsFlow.value = on
    }

    private val sources = MutableStateFlow(prefs.getStringSet(DATE_SOURCES, null).orEmpty().toSet())

    /** Where yearly dates are synced from: "cal:<calendar id>" for a phone calendar, [CONTACT_BIRTHDAYS] for contacts. */
    val dateSources: StateFlow<Set<String>> = sources

    fun setDateSources(value: Set<String>) {
        prefs.edit { putStringSet(DATE_SOURCES, value) }
        sources.value = value
    }

    private val offered = MutableStateFlow(prefs.getBoolean(CONTACTS_OFFERED, false))

    /** Whether first-run setup has offered contacts yet. */
    val contactsOffered: StateFlow<Boolean> = offered

    fun setContactsOffered(value: Boolean) {
        prefs.edit { putBoolean(CONTACTS_OFFERED, value) }
        offered.value = value
    }

    private val backupFlow = MutableStateFlow(prefs.getLong(LAST_BACKUP, 0).takeIf { it > 0 })

    /** When a backup was last saved, in millis; null if never. */
    val lastBackup: StateFlow<Long?> = backupFlow

    fun setLastBackup(at: Long) {
        prefs.edit { putLong(LAST_BACKUP, at) }
        backupFlow.value = at
    }

    private val sendingFlow = MutableStateFlow(
        prefs.getString(SENDING, null)?.let { runCatching { Json.decodeFromString(CalendarSending.serializer(), it) }.getOrNull() }
            ?: CalendarSending()
    )

    val sending: StateFlow<CalendarSending> = sendingFlow

    fun setSending(change: (CalendarSending) -> CalendarSending) {
        val new = sendingFlow.updateAndGet(change)
        prefs.edit { putString(SENDING, Json.encodeToString(CalendarSending.serializer(), new)) }
    }

    private val autoFlow = MutableStateFlow(
        prefs.getString(AUTO_BACKUP, null)?.let { runCatching { Json.decodeFromString(AutoBackup.serializer(), it) }.getOrNull() }
            ?: AutoBackup()
    )

    val autoBackup: StateFlow<AutoBackup> = autoFlow

    fun setAutoBackup(change: (AutoBackup) -> AutoBackup) {
        val new = autoFlow.updateAndGet(change)
        prefs.edit { putString(AUTO_BACKUP, Json.encodeToString(AutoBackup.serializer(), new)) }
    }

    companion object {
        const val CONTACT_BIRTHDAYS = "contacts"

        private const val THEME = "theme"
        private const val THEME_COLORS = "theme_colors"
        private const val OLD_PURE_BLACK = "pure_black"
        private const val APP_LOCK = "app_lock"
        private const val WIDGET_NAMES = "widget_names"
        private const val TREE_LINES = "tree_lines"
        private const val KEEP_IN_TOUCH = "keep_in_touch_reminders"
        private const val GROUPS_MAP = "groups_map"
        private const val HIDDEN_GROUPS = "hidden_groups"
        private const val LINK_HINT_SEEN = "link_hint_seen"
        private const val DATE_REMINDERS = "date_reminders"
        private const val OFFSETS = "reminder_offsets"
        private const val REMEMBER_DECEASED = "remember_deceased"
        private const val REMINDER_TIME = "reminder_time"
        private const val STYLE = "notify_style"
        private const val CONTACTS = "contacts"
        private const val CONTACTS_ACCOUNT = "contacts_account"
        private const val SAVE_NEW_TO_CONTACTS = "save_new_to_contacts"
        private const val CALL_LOG = "call_log"
        private const val TEXTS = "texts"
        private const val DATE_SOURCES = "date_sources"
        private const val CONTACTS_OFFERED = "contacts_offered"
        private const val LAST_BACKUP = "last_backup"
        private const val SENDING = "calendar_sending"
        private const val AUTO_BACKUP = "auto_backup"
    }
}
