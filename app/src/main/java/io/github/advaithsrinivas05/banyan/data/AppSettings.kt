package io.github.advaithsrinivas05.banyan.data

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.domain.DEFAULT_OFFSETS
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class ThemeMode(val label: String) { SYSTEM("Follow system"), LIGHT("Light"), DARK("Dark") }

enum class NotifyStyle(val label: String, val detail: String) {
    PER_PERSON("One per person", "With Call and WhatsApp"),
    SUMMARY("One daily summary", "Everyone in a single notification")
}

/** Small app preferences that live outside the database. */
@Singleton
class AppSettings
@Inject
constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val theme = MutableStateFlow(ThemeMode.entries.firstOrNull { it.name == prefs.getString(THEME, null) } ?: ThemeMode.SYSTEM)

    val themeMode: StateFlow<ThemeMode> = theme

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putString(THEME, mode.name) }
        theme.value = mode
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

    private companion object {
        const val THEME = "theme"
        const val KEEP_IN_TOUCH = "keep_in_touch_reminders"
        const val GROUPS_MAP = "groups_map"
        const val HIDDEN_GROUPS = "hidden_groups"
        const val LINK_HINT_SEEN = "link_hint_seen"
        const val DATE_REMINDERS = "date_reminders"
        const val OFFSETS = "reminder_offsets"
        const val REMEMBER_DECEASED = "remember_deceased"
        const val REMINDER_TIME = "reminder_time"
        const val STYLE = "notify_style"
    }
}
