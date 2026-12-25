package io.github.advaithsrinivas05.banyan.work

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.advaithsrinivas05.banyan.MainActivity
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.NotifyKind
import io.github.advaithsrinivas05.banyan.data.NotifyStyle
import io.github.advaithsrinivas05.banyan.data.Sound
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouchRepository
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.domain.Reminder
import io.github.advaithsrinivas05.banyan.domain.headline
import io.github.advaithsrinivas05.banyan.domain.remindersOn
import io.github.advaithsrinivas05.banyan.domain.since
import io.github.advaithsrinivas05.banyan.domain.toRemind
import io.github.advaithsrinivas05.banyan.domain.whatsAppUrl
import io.github.advaithsrinivas05.banyan.ui.common.dial
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.message
import io.github.advaithsrinivas05.banyan.ui.common.yearlyDates
import io.github.advaithsrinivas05.banyan.widget.Widgets
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** The first moment at [minutes] past midnight that is after [now]. */
fun nextReminderAt(minutes: Int, now: ZonedDateTime): ZonedDateTime {
    val today = now.toLocalDate().atTime(minutes / 60, minutes % 60).atZone(now.zone)
    return if (today.isAfter(now)) today else now.toLocalDate().plusDays(1).atTime(minutes / 60, minutes % 60).atZone(now.zone)
}

/** One exact alarm, set for the next kind due, sends each kind of notification at its own time. */
object Reminders {
    const val OPEN = "open"
    const val OPEN_OVERDUE = "overdue"
    const val OPEN_UPCOMING = "upcoming"
    const val OPEN_PERSON = "person"
    const val OPEN_HOME = "home"
    const val OPEN_PICK_DATE = "pick_date"
    const val OPEN_BACKUP = "backup"
    const val PERSON = "person_id"
    const val MONTH = "month"
    const val DATE = "date"
    const val ACTIVITY = "activity"
    const val LOG = "log"
    internal const val FIRE = "io.github.advaithsrinivas05.banyan.REMIND"
    private const val PREFS = "reminders"
    private const val SUMMARY_ID = 1
    private const val DATES_SUMMARY_ID = 2
    private const val PERSON_ID = 3
    private const val BACKUP_ID = 4
    private const val TEST_ID = 5
    private const val DAY = 24 * 60 * 60 * 1000L

    // The channels from before each kind had its own.
    private val OLD_CHANNELS = listOf("dates", "keep_in_touch")

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Deps {
        fun keepInTouch(): KeepInTouchRepository

        fun people(): PersonRepository

        fun settings(): AppSettings

        fun phoneSync(): PhoneSync
    }

    fun deps(context: Context): Deps = EntryPointAccessors.fromApplication(context.applicationContext, Deps::class.java)

    /** Exact alarms need the "Alarms & reminders" permission from Android 12 on. */
    fun canSchedule(context: Context) =
        Build.VERSION.SDK_INT < 31 || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    /** A kind's time, in minutes after midnight. */
    fun timeOf(settings: AppSettings, k: NotifyKind) = settings.kind(k).time ?: settings.reminderTime.value

    /** The kinds that go out at a time of day: those on, while notifications are. Backup only when it nudges. */
    private fun timed(settings: AppSettings) = if (!settings.notificationsOn.value) {
        emptyList()
    } else {
        NotifyKind.entries.filter { settings.kind(it).on && (it != NotifyKind.BACKUP || settings.kind(it).days.isNotEmpty()) }
    }

    /** Sets the alarm for the next kind due, or clears it when none are on or alarms aren't allowed. */
    fun schedule(context: Context, settings: AppSettings) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val fire = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ReminderReceiver::class.java).setAction(FIRE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val kinds = timed(settings)
        if (kinds.isEmpty() || !canSchedule(context)) {
            alarms.cancel(fire)
            return
        }
        val now = ZonedDateTime.now()
        val at = kinds.minOf { nextReminderAt(timeOf(settings, it), now) }
        alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toInstant().toEpochMilli(), fire)
    }

    /** Sends each kind whose time today has come and that hasn't gone out today; all of them if [force]d (the debug button). */
    suspend fun run(context: Context, deps: Deps, now: Long = System.currentTimeMillis(), force: Boolean = false) {
        val settings = deps.settings()
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val at = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
        val today = at.toLocalDate()
        // A minute early still counts, in case the alarm is a touch ahead of the clock.
        val kinds = timed(settings).filter {
            force ||
                (
                    prefs.getLong("sent_${it.name}", -1) != today.toEpochDay() &&
                        !at.plusMinutes(1).toLocalTime().isBefore(clock(timeOf(settings, it)))
                    )
        }
        if (kinds.isEmpty()) return
        prefs.edit { kinds.forEach { putLong("sent_${it.name}", today.toEpochDay()) } }
        // Calls, texts and contact birthdays since the app was last opened count before deciding what to send.
        deps.phoneSync().run()
        dates(context, deps, today, kinds.filter { it.type != null })
        if (NotifyKind.KEEP_IN_TOUCH in kinds) keepInTouch(context, deps, now, today)
        if (NotifyKind.BACKUP in kinds) backupNudge(context, settings, now)
    }

    private fun clock(minutes: Int) = LocalTime.of(minutes / 60, minutes % 60)

    private suspend fun dates(context: Context, deps: Deps, today: LocalDate, kinds: List<NotifyKind>) {
        if (kinds.isEmpty()) return
        val s = deps.settings()
        val people = deps.people()
        val dates = yearlyDates(people.people().first(), people.dates().first(), people.partners().first(), s.reminderDefaultsNow())
        val due = remindersOn(dates, today)
        kinds.forEach { k -> due.filter { it.item.type == k.type }.takeIf { it.isNotEmpty() }?.let { dateKind(context, deps, k, it) } }
    }

    private suspend fun dateKind(context: Context, deps: Deps, k: NotifyKind, due: List<Reminder>) {
        val ch = channel(context, deps.settings(), k)
        fun body(r: Reminder) = "${r.item.kind}, ${r.item.date.format(DateTimeFormatter.ofPattern("EEEE d MMMM"))}"
        if (k.hasStyle && deps.settings().kind(k).style == NotifyStyle.SUMMARY) {
            val title = if (due.size == 1) due[0].headline() else "${due.size} ${k.title.lowercase()} coming up"
            val inbox = NotificationCompat.InboxStyle().also { st -> due.forEach { st.addLine(it.headline()) } }
            val n = builder(context, ch, title, if (due.size == 1) body(due[0]) else due.joinToString(", ") { it.headline() })
                .setStyle(if (due.size == 1) null else inbox)
                .setContentIntent(open(context, "upcoming") { putExtra(OPEN, OPEN_UPCOMING) })
                .build()
            post(context, "summary:${k.name}", DATES_SUMMARY_ID, n)
            return
        }
        due.forEach { r ->
            val id = r.item.personIds.first()
            val b = builder(context, ch, r.headline(), body(r))
                .setContentIntent(open(context, "date:$id") { putExtra(OPEN, OPEN_PERSON).putExtra(PERSON, id) })
            // Call and text only on the day, only when it's about one person, and not to remember someone.
            val single = r.item.personIds.singleOrNull()
            if (r.daysBefore == 0 && single != null && k != NotifyKind.REMEMBRANCE) contactActions(context, deps.people(), single, b)
            post(context, "date:${r.item.key}:${r.daysBefore}", PERSON_ID, b.build())
        }
    }

    /**
     * Notifies about everyone due a keep-in-touch reminder and remembers when each was included. The weekly roundup
     * goes out on Sundays and lists everyone due.
     */
    private suspend fun keepInTouch(context: Context, deps: Deps, now: Long, today: LocalDate) {
        val kind = deps.settings().kind(NotifyKind.KEEP_IN_TOUCH)
        if (kind.weekly && today.dayOfWeek != DayOfWeek.SUNDAY) return
        val style = if (kind.weekly) NotifyStyle.SUMMARY else kind.style
        val prefs = context.getSharedPreferences("keep_in_touch_reminded", Context.MODE_PRIVATE)
        val state = deps.keepInTouch().state.first()
        val due = state.overdue(now)
        val reminded = prefs.all.mapNotNull { (k, v) -> (v as? Long)?.let { k to it } }.toMap()
        val people = if (kind.weekly) due else toRemind(due, reminded, now)
        val overdueIds = due.map { it.personId }.toSet()
        prefs.edit {
            // People who caught up start afresh next time they fall behind.
            reminded.keys.filter { it !in overdueIds }.forEach { remove(it) }
            people.forEach { putLong(it.personId, now) }
        }
        if (people.isEmpty()) return
        val ch = channel(context, deps.settings(), NotifyKind.KEEP_IN_TOUCH)
        if (style == NotifyStyle.PER_PERSON) {
            people.forEach { d ->
                val p = state.people[d.personId] ?: return@forEach
                val text =
                    d.last?.let {
                        since(it, now).let { s ->
                            if (s == "today" ||
                                s == "yesterday"
                            ) {
                                "Last talked $s"
                            } else {
                                "Last talked $s ago"
                            }
                        }
                    }
                        ?: "Nothing logged yet"
                val b = builder(context, ch, "Catch up with ${p.displayName.substringBefore(' ')}", text)
                    .setContentIntent(open(context, "keep:${p.id}") { personExtras(p.id).putExtra(ACTIVITY, true) })
                contactActions(context, deps.people(), p.id, b)
                b.addAction(0, "Log", open(context, "log:${p.id}") { personExtras(p.id).putExtra(LOG, true) })
                post(context, "keep:${p.id}", PERSON_ID, b.build())
            }
            return
        }
        val names = people.mapNotNull { state.people[it.personId]?.displayName?.substringBefore(' ') }
        val title = if (names.size == 1) "Catch up with ${names[0]}" else "${names.size} people to catch up with"
        val text = when {
            names.size == 1 -> "It's been a while since you talked."
            names.size <= 3 -> names.dropLast(1).joinToString(", ") + " and " + names.last()
            else -> names.take(2).joinToString(", ") + " and ${names.size - 2} more"
        }
        post(
            context,
            null,
            SUMMARY_ID,
            builder(context, ch, title, text).setContentIntent(
                open(context, "overdue") {
                    putExtra(OPEN, OPEN_OVERDUE)
                }
            ).build()
        )
    }

    private fun Intent.personExtras(id: String) = putExtra(OPEN, OPEN_PERSON).putExtra(PERSON, id)

    private suspend fun contactActions(context: Context, people: PersonRepository, id: String, b: NotificationCompat.Builder) {
        val number = people.details(id).first()?.phones?.firstOrNull()?.number ?: return
        b.addAction(0, "Call", activity(context, dial(number)))
        whatsAppUrl(number)?.let { b.addAction(0, "WhatsApp", activity(context, Intent(Intent.ACTION_VIEW, it.toUri()))) }
        b.addAction(0, "Message", activity(context, message(number)))
    }

    /** Nudges once every so often while there's been no backup for the days Backup is set to. */
    private fun backupNudge(context: Context, settings: AppSettings, now: Long) {
        val days = settings.kind(NotifyKind.BACKUP).days.firstOrNull() ?: return
        val last = listOfNotNull(settings.lastBackup.value, settings.autoBackup.value.last).maxOrNull()
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (last != null && now - last < days * DAY) return
        if (now - prefs.getLong("backup_nudged", 0) < days * DAY) return
        prefs.edit { putLong("backup_nudged", now) }
        val title = if (last == null) "No backup yet" else "No backup for ${since(last, now)}"
        backupNotice(context, settings, title, "Save one in case something happens to this phone.")
    }

    /** Says an automatic backup failed, if Backup notifications are on. */
    fun backupFailed(context: Context, settings: AppSettings) {
        if (!settings.anyOn(listOf(NotifyKind.BACKUP)) || !NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        backupNotice(context, settings, "Couldn't save the backup", "Open Backup to check its folder.")
    }

    private fun backupNotice(context: Context, settings: AppSettings, title: String, text: String) = post(
        context,
        null,
        BACKUP_ID,
        builder(context, channel(context, settings, NotifyKind.BACKUP), title, text)
            .setContentIntent(open(context, "backup") { putExtra(OPEN, OPEN_BACKUP) })
            .build()
    )

    /** Posts a sample on the first kind that's on, and says whether notifications are allowed at all. */
    fun sendTest(context: Context, settings: AppSettings): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        val k = NotifyKind.entries.firstOrNull { settings.kind(it).on } ?: NotifyKind.BIRTHDAYS
        val n = builder(context, channel(context, settings, k), "Notifications work", "${k.title} arrive like this.")
            .setContentIntent(open(context, "home") { putExtra(OPEN, OPEN_HOME) })
            .build()
        post(context, null, TEST_ID, n)
        return true
    }

    private val NotifyKind.hasStyle get() = this == NotifyKind.BIRTHDAYS || this == NotifyKind.ANNIVERSARIES

    private fun channelId(context: Context, k: NotifyKind) =
        "kind_${k.name.lowercase()}_${context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("channel_${k.name}", 0)}"

    private fun importance(s: Sound) = when (s) {
        Sound.POP_UP -> NotificationManager.IMPORTANCE_HIGH
        Sound.SOUND -> NotificationManager.IMPORTANCE_DEFAULT
        Sound.SILENT -> NotificationManager.IMPORTANCE_LOW
    }

    /** Makes [k]'s channel if it isn't there, with its sound, and gives its id. */
    private fun channel(context: Context, settings: AppSettings, k: NotifyKind): String {
        val manager = context.getSystemService(NotificationManager::class.java)
        OLD_CHANNELS.forEach(manager::deleteNotificationChannel)
        val id = channelId(context, k)
        manager.createNotificationChannel(NotificationChannel(id, k.title, importance(settings.kind(k).sound)))
        return id
    }

    /** The sound [k]'s channel has now, which Android's settings may have changed; null before it's made. */
    fun channelSound(context: Context, k: NotifyKind): Sound? =
        context.getSystemService(NotificationManager::class.java).getNotificationChannel(channelId(context, k))?.importance?.let {
            when {
                it >= NotificationManager.IMPORTANCE_HIGH -> Sound.POP_UP
                it == NotificationManager.IMPORTANCE_DEFAULT -> Sound.SOUND
                else -> Sound.SILENT
            }
        }

    /** Android won't change a channel's sound once it's made, so a new sound replaces the channel with one under a new id. */
    fun changeSound(context: Context, settings: AppSettings, k: NotifyKind, sound: Sound) {
        settings.setKind(k) { it.copy(sound = sound) }
        val manager = context.getSystemService(NotificationManager::class.java)
        val old = channelId(context, k)
        if (manager.getNotificationChannel(old) != null) {
            manager.deleteNotificationChannel(old)
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs.edit { putInt("channel_${k.name}", prefs.getInt("channel_${k.name}", 0) + 1) }
        }
        channel(context, settings, k)
    }

    private fun builder(context: Context, channel: String, title: String, text: String) = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_stat_banyan)
        .setContentTitle(title)
        .setContentText(text)
        .setAutoCancel(true)

    /** Opens the app; [identifier] keeps each notification's intent distinct, since extras don't. */
    private fun open(context: Context, identifier: String, extras: Intent.() -> Intent) =
        activity(context, intent(context).setIdentifier(identifier).extras())

    /** Opens the app afresh, on whatever [OPEN] says. */
    fun intent(context: Context): Intent =
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

    private fun activity(context: Context, intent: Intent) =
        PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    @Suppress("MissingPermission") // run() returns early when notifications aren't allowed.
    private fun post(context: Context, tag: String?, id: Int, n: Notification) = NotificationManagerCompat.from(context).notify(tag, id, n)
}

/** Fires the daily alarm, and sets it again after a reboot, a clock change, an update or the alarm permission arriving. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val deps = Reminders.deps(context)
        when (intent.action) {
            Reminders.FIRE -> Unit
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                Reminders.schedule(context, deps.settings())
                return
            }
            else -> return
        }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Reminders.run(context, deps)
                // Reminders may have read new calls.
                Widgets.redraw(context)
            } finally {
                Reminders.schedule(context, deps.settings())
                pending.finish()
            }
        }
    }
}
