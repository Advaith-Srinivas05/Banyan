package io.github.advaithsrinivas05.banyan.data.backup

import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.NotifyStyle
import io.github.advaithsrinivas05.banyan.data.ThemeColors
import io.github.advaithsrinivas05.banyan.data.ThemeMode
import io.github.advaithsrinivas05.banyan.data.TreeLines
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.Tables
import io.github.advaithsrinivas05.banyan.domain.isValidDate
import java.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The newest backup format this version reads, and the one it writes. */
internal const val FORMAT = 1

/** Why a file can't be restored or imported. */
sealed class BackupProblem(message: String, cause: Throwable? = null) : IOException(message, cause) {
    class NotABackup : BackupProblem("That file isn't a Banyan backup.")

    class Damaged(cause: Throwable? = null) : BackupProblem("That backup is damaged and can't be opened.", cause)

    class TooNew : BackupProblem("That backup was made by a newer version of Banyan. Update Banyan and try again.")

    class NeedsPassword : BackupProblem("That backup needs a password.")

    class WrongPassword(cause: Throwable? = null) : BackupProblem("That password doesn't open this file.", cause)

    class NotAFamilyTree : BackupProblem("That file isn't a family tree. Pick a .ged file.")

    class OldText : BackupProblem("That file is in an old text format. In the app it came from, save it as UTF-8 and try again.")

    class TooBig : BackupProblem("That file is too big to open.")
}

/** The contents of `backup.json`. Photos are file names in the zip's `photos` folder. */
@Serializable
data class Backup(
    val format: Int = FORMAT,
    val appVersion: String = "",
    val madeAt: Long = 0,
    val settings: BackupSettings = BackupSettings(),
    val tables: Tables = Tables()
)

/** Something that was on when a backup was made, and stays on after a restore only where Android allows it. */
enum class WasOn { DATE_REMINDERS, KEEP_IN_TOUCH, CONTACTS, CALL_LOG, TEXTS, CALENDARS, APP_LOCK, DRIVE, ADD_DATES }

/** The settings that go from phone to phone. [dateSources] names this phone's calendars, so only the undo copy has it. */
@Serializable
data class BackupSettings(
    val theme: ThemeMode = ThemeMode.LIGHT,
    val colors: ThemeColors = ThemeColors.ESPRESSO,
    val treeLines: TreeLines = TreeLines.CURVED,
    val groupsMap: Boolean = false,
    val hiddenGroups: Set<String> = emptySet(),
    val reminderOffsets: Set<Int> = setOf(0, 1),
    val rememberDeceased: Boolean = false,
    val reminderTime: Int = 10 * 60,
    val notifyStyle: NotifyStyle = NotifyStyle.PER_PERSON,
    val saveNewToContacts: Boolean = true,
    val on: Set<WasOn> = emptySet(),
    val dateSources: Set<String>? = null
)

internal val backupJson = Json {
    encodeDefaults = true
    explicitNulls = false
    ignoreUnknownKeys = true
    // A theme that was dropped since falls back to the default rather than refusing the file.
    coerceInputValues = true
}

internal fun AppSettings.forBackup(undo: Boolean) = BackupSettings(
    themeMode.value,
    themeColors.value,
    treeLines.value,
    groupsMap.value,
    hiddenGroups.value,
    reminderOffsets.value,
    rememberDeceased.value,
    reminderTime.value,
    notifyStyle.value,
    saveNewToContacts,
    nowOn(),
    dateSources.value.takeIf { undo }
)

internal fun AppSettings.nowOn() = buildSet {
    if (dateReminders.value) add(WasOn.DATE_REMINDERS)
    if (keepInTouchReminders.value) add(WasOn.KEEP_IN_TOUCH)
    if (contacts.value) add(WasOn.CONTACTS)
    if (callLog.value) add(WasOn.CALL_LOG)
    if (texts.value) add(WasOn.TEXTS)
    if (dateSources.value.isNotEmpty()) add(WasOn.CALENDARS)
    if (appLock.value) add(WasOn.APP_LOCK)
    if (drive.value.account != null) add(WasOn.DRIVE)
    if (sending.value.on) add(WasOn.ADD_DATES)
}

/**
 * Takes on [s]. What was on stays on if this phone has [allowed] it; [undo] puts everything back as it was. Calendars
 * are this phone's own, so its picks are kept. The app lock and Drive are left alone, so a
 * restore can't turn them off.
 */
internal fun AppSettings.take(s: BackupSettings, undo: Boolean, allowed: (WasOn) -> Boolean) {
    fun on(w: WasOn) = w in s.on && (undo || allowed(w))
    setThemeMode(s.theme)
    setThemeColors(s.colors)
    setTreeLines(s.treeLines)
    setGroupsMap(s.groupsMap)
    setHiddenGroups(s.hiddenGroups)
    setReminderOffsets(s.reminderOffsets)
    setRememberDeceased(s.rememberDeceased)
    setReminderTime(s.reminderTime)
    setNotifyStyle(s.notifyStyle)
    setSaveNewToContacts(s.saveNewToContacts)
    setDateReminders(on(WasOn.DATE_REMINDERS))
    setKeepInTouchReminders(on(WasOn.KEEP_IN_TOUCH))
    setContacts(on(WasOn.CONTACTS))
    setCallLog(on(WasOn.CALL_LOG))
    setTexts(on(WasOn.TEXTS))
    setDateSources(
        when {
            undo -> s.dateSources.orEmpty()
            on(WasOn.CALENDARS) -> dateSources.value
            else -> emptySet()
        }
    )
}

/** Refuses values that would crash the app once stored, which no backup Banyan wrote has. */
internal fun Backup.check() {
    val t = tables
    val parents = t.tags.associate { it.id to it.parentTagId }
    val sound = t.people.count { it.isMe } == 1 &&
        FAMILY_TAG_ID in parents &&
        t.dates.all { isValidDate(it.day, it.month, it.year) } &&
        t.nudgeRules.all { (it.intervalDays ?: 1) > 0 } &&
        settings.reminderTime in 0 until 24 * 60 &&
        // A group inside itself would never end.
        parents.keys.all { id -> generateSequence(id) { parents[it] }.take(parents.size + 1).count() <= parents.size }
    if (!sound) throw BackupProblem.Damaged()
}
