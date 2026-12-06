package io.github.advaithsrinivas05.banyan.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.advaithsrinivas05.banyan.MainActivity
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouchRepository
import io.github.advaithsrinivas05.banyan.domain.toRemind
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

/** Once a day, notifies about people it's time to catch up with, if keep-in-touch reminders are on. */
class KeepInTouchWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Deps {
        fun keepInTouch(): KeepInTouchRepository

        fun settings(): AppSettings
    }

    override suspend fun doWork(): Result {
        val deps = EntryPointAccessors.fromApplication(applicationContext, Deps::class.java)
        if (deps.settings().keepInTouchReminders.value) check(applicationContext, deps.keepInTouch())
        return Result.success()
    }

    companion object {
        private const val WORK = "keep-in-touch"
        private const val CHANNEL = "keep_in_touch"
        private const val NOTIFICATION = 1
        const val OPEN_OVERDUE = "open_overdue"

        /** Runs the check about once a day, first at the next 10:00. */
        fun schedule(context: Context, replace: Boolean = false) {
            val now = LocalDateTime.now()
            val next = now.with(LocalTime.of(10, 0)).let { if (it.isAfter(now)) it else it.plusDays(1) }
            val request = PeriodicWorkRequestBuilder<KeepInTouchWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(Duration.between(now, next).toMinutes(), TimeUnit.MINUTES)
                .build()
            val policy = if (replace) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, policy, request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK)
        }

        /** Notifies about everyone due a reminder today and remembers when each was included. */
        suspend fun check(context: Context, repo: KeepInTouchRepository, now: Long = System.currentTimeMillis()) {
            val prefs = context.getSharedPreferences("keep_in_touch_reminded", Context.MODE_PRIVATE)
            val state = repo.state.first()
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
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
            val names = people.mapNotNull { state.people[it.personId]?.displayName?.substringBefore(' ') }
            val title = if (names.size == 1) "Catch up with ${names[0]}" else "${names.size} people to catch up with"
            val text = when {
                names.size == 1 -> "It's been a while since you talked."
                names.size <= 3 -> names.dropLast(1).joinToString(", ") + " and " + names.last()
                else -> names.take(2).joinToString(", ") + " and ${names.size - 2} more"
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Keep in touch", NotificationManager.IMPORTANCE_DEFAULT))
            val open = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java)
                    .putExtra(OPEN_OVERDUE, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_banyan)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(NOTIFICATION, notification)
        }
    }
}
