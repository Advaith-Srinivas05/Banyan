package io.github.advaithsrinivas05.banyan.ui.settings

/** The pages behind the main Settings list; [DEBUG] is only listed in debug builds. */
enum class SettingsPage(val title: String) {
    LOOK("Look"),
    NOTIFICATIONS("Notifications"),
    PHONE("Contacts and Calendars"),
    BACKUP("Backup"),
    PRIVACY("Privacy and Lock"),
    HELP("How to use Banyan"),
    ABOUT("About"),
    DEBUG("Debug")
}

/** A setting the search can find by its [title] or by [words] people might use for it. [logs] needs call and text reading. */
class SettingEntry(val page: SettingsPage, val title: String, private val words: String, val logs: Boolean = false) {
    fun matches(typed: List<String>) = typed.all { wordStart(it).containsMatchIn("$title $words") }
}

/** Every setting on the [SettingsPage]s; a new one needs a line here to be found. */
private val ENTRIES = listOf(
    SettingEntry(SettingsPage.LOOK, "Light or dark", "theme mode night amoled black"),
    SettingEntry(
        SettingsPage.LOOK,
        "Colours",
        "colors theme palette espresso graphite slate forest berry lavender sunset material you"
    ),
    SettingEntry(SettingsPage.NOTIFICATIONS, "Notifications on", "all reminders off pause"),
    SettingEntry(SettingsPage.NOTIFICATIONS, "Send a test", "try check notification"),
    SettingEntry(SettingsPage.NOTIFICATIONS, "Birthdays", "dates notifications reminders"),
    SettingEntry(SettingsPage.NOTIFICATIONS, "Anniversaries", "wedding dates reminders"),
    SettingEntry(SettingsPage.NOTIFICATIONS, "Remembrance", "death passed away died"),
    SettingEntry(SettingsPage.NOTIFICATIONS, "Other dates", "custom graduation reminders"),
    SettingEntry(SettingsPage.NOTIFICATIONS, "Keep in touch", "catch up weekly roundup sunday"),
    SettingEntry(SettingsPage.NOTIFICATIONS, "Backup notifications", "failed nudge no backup"),
    SettingEntry(SettingsPage.NOTIFICATIONS, "Remind me", "days week before on the day early"),
    SettingEntry(SettingsPage.NOTIFICATIONS, "Passed away too", "remember deceased died birthdays"),
    SettingEntry(SettingsPage.NOTIFICATIONS, "Time", "reminders when hour clock usual own"),
    SettingEntry(SettingsPage.NOTIFICATIONS, "Sound", "pop up silent banner priority quiet"),
    SettingEntry(SettingsPage.NOTIFICATIONS, "Show as", "one each daily summary call whatsapp style"),
    SettingEntry(SettingsPage.PHONE, "Phone contacts", "sync link"),
    SettingEntry(SettingsPage.PHONE, "Account for new people", "contacts google save"),
    SettingEntry(SettingsPage.PHONE, "Read dates from calendars", "sync google birthdays anniversaries"),
    SettingEntry(SettingsPage.PHONE, "Add dates to a calendar", "google send export birthdays anniversaries sync"),
    SettingEntry(SettingsPage.PHONE, "Dates to match", "calendars birthdays review"),
    SettingEntry(SettingsPage.PHONE, "Read call log", "calls activity", logs = true),
    SettingEntry(SettingsPage.PHONE, "Read texts", "sms messages activity", logs = true),
    SettingEntry(SettingsPage.PHONE, "Delete what was read", "calls texts remove data", logs = true),
    SettingEntry(SettingsPage.BACKUP, "Automatic backups", "auto schedule daily weekly monthly folder keep"),
    SettingEntry(SettingsPage.BACKUP, "Save a backup", "export copy data file"),
    SettingEntry(SettingsPage.BACKUP, "Backup password", "encrypt protect"),
    SettingEntry(SettingsPage.BACKUP, "Restore a backup", "import undo data file"),
    SettingEntry(SettingsPage.BACKUP, "Export contacts", "vcf vcard"),
    SettingEntry(SettingsPage.BACKUP, "Export a spreadsheet", "csv excel people"),
    SettingEntry(SettingsPage.BACKUP, "Export your family tree", "gedcom ged genealogy ancestry"),
    SettingEntry(SettingsPage.BACKUP, "Import a family tree", "gedcom ged genealogy ancestry add people"),
    SettingEntry(SettingsPage.PRIVACY, "App lock", "fingerprint pin password face security screen"),
    SettingEntry(SettingsPage.PRIVACY, "Show names on widgets", "home screen app lock hide private"),
    SettingEntry(
        SettingsPage.PRIVACY,
        "Permissions",
        "android allow access remove contacts calendar call log texts notifications alarms"
    ),
    SettingEntry(SettingsPage.HELP, "How to use Banyan", "help tutorial guide tips gestures drag link zoom widgets new phone"),
    SettingEntry(SettingsPage.ABOUT, "Source code on GitHub", "github about version open"),
    SettingEntry(SettingsPage.ABOUT, "Privacy policy", "data about collect share"),
    SettingEntry(SettingsPage.ABOUT, "Licences", "licenses open source libraries about version")
)

/** [word] at the start of any word, ignoring case. */
internal fun wordStart(word: String) = Regex("\\b" + Regex.escape(word), RegexOption.IGNORE_CASE)

internal fun typedWords(query: String) = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }

/** Settings with every word of [query]; [logs] is whether this build can read calls and texts. */
fun searchSettings(query: String, logs: Boolean): List<SettingEntry> {
    val typed = typedWords(query)
    return if (typed.isEmpty()) emptyList() else ENTRIES.filter { (logs || !it.logs) && it.matches(typed) }
}
