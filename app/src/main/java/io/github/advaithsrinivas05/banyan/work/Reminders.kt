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
import io.github.advaithsrinivas05.banyan.data.NotifyStyle
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouchRepository
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.domain.Reminder
import io.github.advaithsrinivas05.banyan.domain.headline
import io.github.advaithsrinivas05.banyan.domain.remindersOn
import io.github.advaithsrinivas05.banyan.domain.since
import io.github.advaithsrinivas05.banyan.domain.toRemind
import io.github.advaithsrinivas05.banyan.domain.whatsAppUrl
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.common.yearlyDates
import io.github.advaithsrinivas05.banyan.widget.Widgets
import java.time.Instant
import java.time.LocalDate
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

/** One exact alarm a day, at the time set in Settings, sends date and keep-in-touch reminders. */
object Reminders {
    const val OPEN = "open"
    const val OPEN_OVERDUE = "overdue"
    const val OPEN_UPCOMING = "upcoming"
    const val OPEN_PERSON = "person"
    const val OPEN_HOME = "home"
    const val OPEN_PICK_DATE = "pick_date"
    const val PERSON = "person_id"
    const val ACTIVITY = "activity"
    const val LOG = "log"
    internal const val FIRE = "io.github.advaithsrinivas05.banyan.REMIND"
    private const val DATES = "dates"
    private const val KEEP = "keep_in_touch"
    private const val SUMMARY_ID = 1
    private const val DATES_SUMMARY_ID = 2
    private const val PERSON_ID = 3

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

    /** Sets the next alarm, or clears it when no reminders are on or alarms aren't allowed. */
    fun schedule(context: Context, settings: AppSettings) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val fire = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ReminderReceiver::class.java).setAction(FIRE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val on = settings.dateReminders.value || settings.keepInTouchReminders.value
        if (!on || !canSchedule(context)) {
            alarms.cancel(fire)
            return
        }
        val at = nextReminderAt(settings.reminderTime.value, ZonedDateTime.now())
        alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toInstant().toEpochMilli(), fire)
    }

    /** Sends today's reminders. Date reminders go out once a day unless [force]d (the debug button). */
    suspend fun run(context: Context, deps: Deps, now: Long = System.currentTimeMillis(), force: Boolean = false) {
        val settings = deps.settings()
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        // Calls, texts and contact birthdays since the app was last opened count before deciding what to send.
        deps.phoneSync().run()
        val style = settings.notifyStyle.value
        val prefs = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
        val today = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate()
        if (settings.dateReminders.value && (force || prefs.getLong("dates_day", -1) != today.toEpochDay())) {
            prefs.edit { putLong("dates_day", today.toEpochDay()) }
            dates(context, deps, today, style)
        }
        if (settings.keepInTouchReminders.value) keepInTouch(context, deps, now, style)
    }

    private suspend fun dates(context: Context, deps: Deps, today: LocalDate, style: NotifyStyle) {
        val s = deps.settings()
        val people = deps.people()
        val due = remindersOn(
            yearlyDates(people.people().first(), people.dates().first(), s.reminderOffsets.value, s.rememberDeceased.value),
            today
        )
        if (due.isEmpty()) return
        channel(context, DATES, "Birthdays and dates")
        fun body(r: Reminder) = "${r.item.kind}, ${r.item.date.format(DateTimeFormatter.ofPattern("EEEE d MMMM"))}"
        if (style == NotifyStyle.SUMMARY) {
            val title = if (due.size == 1) due[0].headline() else "${due.size} dates coming up"
            val inbox = NotificationCompat.InboxStyle().also { st -> due.forEach { st.addLine(it.headline()) } }
            val n = builder(context, DATES, title, if (due.size == 1) body(due[0]) else due.joinToString(", ") { it.headline() })
                .setStyle(if (due.size == 1) null else inbox)
                .setContentIntent(open(context, "upcoming") { putExtra(OPEN, OPEN_UPCOMING) })
                .build()
            post(context, null, DATES_SUMMARY_ID, n)
            return
        }
        due.forEach { r ->
            val id = r.item.personIds.first()
            val b = builder(context, DATES, r.headline(), body(r))
                .setContentIntent(open(context, "date:$id") { putExtra(OPEN, OPEN_PERSON).putExtra(PERSON, id) })
            // Call and text only on the day, and only when it's about one person.
            val single = r.item.personIds.singleOrNull()
            if (r.daysBefore == 0 && single != null) contactActions(context, people, single, b)
            post(context, "date:${r.item.key}:${r.daysBefore}", PERSON_ID, b.build())
        }
    }

    /** Notifies about everyone due a keep-in-touch reminder and remembers when each was included. */
    private suspend fun keepInTouch(context: Context, deps: Deps, now: Long, style: NotifyStyle) {
        val prefs = context.getSharedPreferences("keep_in_touch_reminded", Context.MODE_PRIVATE)
        val state = deps.keepInTouch().state.first()
        val due = state.overdue(now)
        val reminded = prefs.all.mapNotNull { (k, v) -> (v as? Long)?.let { k to it } }.toMap()
        val people = toRemind(due, reminded, now)
        val overdueIds = due.map { it.personId }.toSet()
        prefs.edit {
            // People who caught up start afresh next time they fall behind.
            reminded.keys.filter { it !in overdueIds }.forEach { remove(it) }
            people.forEach { putLong(it.personId, now) }
        }
        if (people.isEmpty()) return
        channel(context, KEEP, "Keep in touch")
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
                val b = builder(context, KEEP, "Catch up with ${p.displayName.substringBefore(' ')}", text)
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
            builder(context, KEEP, title, text).setContentIntent(
                open(context, "overdue") {
                    putExtra(OPEN, OPEN_OVERDUE)
                }
            ).build()
        )
    }

    private fun Intent.personExtras(id: String) = putExtra(OPEN, OPEN_PERSON).putExtra(PERSON, id)

    private suspend fun contactActions(context: Context, people: PersonRepository, id: String, b: NotificationCompat.Builder) {
        val number = people.details(id).first()?.phones?.firstOrNull()?.number ?: return
        b.addAction(0, "Call", activity(context, Intent(Intent.ACTION_DIAL, "tel:$number".toUri())))
        whatsAppUrl(number)?.let { b.addAction(0, "WhatsApp", activity(context, Intent(Intent.ACTION_VIEW, it.toUri()))) }
        b.addAction(0, "Message", activity(context, Intent(Intent.ACTION_SENDTO, "smsto:$number".toUri())))
    }

    private fun channel(context: Context, id: String, name: String) = context.getSystemService(NotificationManager::class.java)
        .createNotificationChannel(NotificationChannel(id, name, NotificationManager.IMPORTANCE_DEFAULT))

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
