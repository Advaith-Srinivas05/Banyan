package io.github.advaithsrinivas05.banyan.data

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class ThemeMode(val label: String) { SYSTEM("Follow system"), LIGHT("Light"), DARK("Dark") }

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
    }
}
