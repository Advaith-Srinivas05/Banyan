package io.github.advaithsrinivas05.banyan.data.backup

import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.KindSettings
import io.github.advaithsrinivas05.banyan.data.NotifyKind
import io.github.advaithsrinivas05.banyan.data.NotifyStyle
import io.github.advaithsrinivas05.banyan.data.ThemeColors
import io.github.advaithsrinivas05.banyan.data.ThemeMode
import io.github.advaithsrinivas05.banyan.data.TreeLines
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.Tables
import io.github.advaithsrinivas05.banyan.data.startingKinds
import io.github.advaithsrinivas05.banyan.domain.DEFAULT_OFFSETS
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
enum class WasOn { DATE_REMINDERS, KEEP_IN_TOUCH, CONTACTS, CALL_LOG, TEXTS, CALENDARS, APP_LOCK, ADD_DATES }

/** The settings that go from phone to phone. [dateSources] names this phone's calendars, so only the undo copy has it. */
@Serializable
data class BackupSettings(
    val theme: ThemeMode = ThemeMode.LIGHT,
    val colors: ThemeColors = ThemeColors.ESPRESSO,
    val treeLines: TreeLines = TreeLines.CURVED,
    val groupsMap: Boolean = false,
    val hiddenGroups: Set<String> = emptySet(),
    val rememberDeceased: Boolean = false,
    val reminderTime: Int = 10 * 60,
    val saveNewToContacts: Boolean = true,
    val unlinked: Set<String> = emptySet(),
    val on: Set<WasOn> = emptySet(),
    val dateSources: Set<String>? = null,
    val notificationsOn: Boolean = true,
    val kinds: Map<NotifyKind, KindSettings>? = null,
    // Backups made before notifications had kinds; read only.
    val reminderOffsets: Set<Int>? = null,
    val notifyStyle: NotifyStyle? = null
) {
    /** Each kind's settings, worked out from the older fields for a backup that has none. */
    val allKinds get() = kinds ?: startingKinds(
        WasOn.DATE_REMINDERS in on,
        reminderOffsets ?: DEFAULT_OFFSETS,
        notifyStyle ?: NotifyStyle.PER_PERSON,
        WasOn.KEEP_IN_TOUCH in on
    )
}

internal val backupJson = Json {
    encodeDefaults = true
    explicitNulls = false
    ignoreUnknownKeys = true
    // A theme that was dropped since falls back to the default rather than refusing the file.
    coerceInputValues = true
}

internal fun AppSettings.forBackup(undo: Boolean) = BackupSettings(
    theme = themeMode.value,
    colors = themeColors.value,
    treeLines = treeLines.value,
    groupsMap = groupsMap.value,
    hiddenGroups = hiddenGroups.value,
    rememberDeceased = rememberDeceased.value,
    reminderTime = reminderTime.value,
    saveNewToContacts = saveNewToContacts,
    unlinked = unlinked.value,
    on = nowOn(),
    dateSources = dateSources.value.takeIf { undo },
    notificationsOn = notificationsOn.value,
    kinds = kinds.value
)

private val DATE_KINDS = NotifyKind.entries.filter { it.type != null }

internal fun AppSettings.nowOn() = buildSet {
    if (anyOn(DATE_KINDS)) add(WasOn.DATE_REMINDERS)
    if (anyOn(listOf(NotifyKind.KEEP_IN_TOUCH))) add(WasOn.KEEP_IN_TOUCH)
    if (contacts.value) add(WasOn.CONTACTS)
    if (callLog.value) add(WasOn.CALL_LOG)
    if (texts.value) add(WasOn.TEXTS)
    if (dateSources.value.isNotEmpty()) add(WasOn.CALENDARS)
    if (appLock.value) add(WasOn.APP_LOCK)
    if (sending.value.on) add(WasOn.ADD_DATES)
}

/**
 * Takes on [s]. What was on stays on if this phone has [allowed] it; [undo] puts everything back as it was. Calendars
 * are this phone's own, so its picks are kept. The app lock is left alone, so a restore
 * can't turn it off.
 */
internal fun AppSettings.take(s: BackupSettings, undo: Boolean, allowed: (WasOn) -> Boolean) {
    fun on(w: WasOn) = w in s.on && (undo || allowed(w))
    setThemeMode(s.theme)
    setThemeColors(s.colors)
    setTreeLines(s.treeLines)
    setGroupsMap(s.groupsMap)
    setHiddenGroups(s.hiddenGroups)
    setRememberDeceased(s.rememberDeceased)
    setReminderTime(s.reminderTime)
    setSaveNewToContacts(s.saveNewToContacts)
    setUnlinked(s.unlinked)
    // Each kind keeps its switch; notifications as a whole stay on only where this phone allows them and exact alarms.
    setKinds(s.allKinds)
    setNotificationsOn(s.notificationsOn && (undo || allowed(WasOn.DATE_REMINDERS)))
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
    val units = t.orgUnits.associate { it.id to it.parentId }

    // A group or unit inside itself would never end.
    fun ends(parents: Map<String, String?>) =
        parents.keys.all { id -> generateSequence(id) { parents[it] }.take(parents.size + 1).count() <= parents.size }
    val sound = t.people.count { it.isMe } == 1 &&
        FAMILY_TAG_ID in parents &&
        t.dates.all { isValidDate(it.day, it.month, it.year) } &&
        t.nudgeRules.all { (it.intervalDays ?: 1) > 0 } &&
        settings.reminderTime in 0 until 24 * 60 &&
        settings.kinds.orEmpty().values.all { (it.time ?: 0) in 0 until 24 * 60 } &&
        ends(parents) &&
        ends(units)
    if (!sound) throw BackupProblem.Damaged()
}
