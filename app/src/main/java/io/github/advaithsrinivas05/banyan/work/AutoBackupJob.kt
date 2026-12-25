package io.github.advaithsrinivas05.banyan.work

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import dagger.hilt.android.AndroidEntryPoint
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.backup.AutoBackups
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Checks about once a day whether an automatic backup is due, and makes it. */
@AndroidEntryPoint
class AutoBackupJob : JobService() {
    @Inject lateinit var settings: AppSettings

    @Inject lateinit var auto: AutoBackups
    private var running: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        if (!settings.autoBackup.value.due(System.currentTimeMillis())) return false
        running = CoroutineScope(Dispatchers.Default).launch {
            // A failure is kept in the settings for the Backup page; the next day's check tries again.
            runCatching { auto.backUp() }.onFailure {
                // Android stopping the job part way isn't a failure.
                if (it !is CancellationException) Reminders.backupFailed(this@AutoBackupJob, settings)
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        running?.cancel()
        return true
    }

    companion object {
        // WorkManager, which the widgets bring in, numbers its jobs up from 0.
        private const val ID = Int.MAX_VALUE - 1
        private const val DAY = 24 * 60 * 60 * 1000L

        /** Sets the daily check to match the settings, leaving one that already runs alone. */
        fun schedule(context: Context, settings: AppSettings) {
            val jobs = context.getSystemService(JobScheduler::class.java)
            val s = settings.autoBackup.value
            if (!s.on || s.folder == null) return jobs.cancel(ID)
            // Setting it again starts its day over, which would put it off for ever on a phone that opens Banyan daily.
            if (jobs.getPendingJob(ID) != null) return
            jobs.schedule(
                JobInfo.Builder(ID, ComponentName(context, AutoBackupJob::class.java)).setPeriodic(DAY).setPersisted(true).build()
            )
        }
    }
}
