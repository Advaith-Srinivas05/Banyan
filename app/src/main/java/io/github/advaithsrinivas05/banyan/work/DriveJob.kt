package io.github.advaithsrinivas05.banyan.work

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import dagger.hilt.android.AndroidEntryPoint
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.backup.DriveBackups
import io.github.advaithsrinivas05.banyan.data.backup.DriveProblem
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Checks about once a day whether a Drive backup is due, and makes it. */
@AndroidEntryPoint
class DriveJob : JobService() {
    @Inject lateinit var settings: AppSettings

    @Inject lateinit var drive: DriveBackups
    private var running: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        if (!settings.drive.value.due(System.currentTimeMillis())) return false
        running = CoroutineScope(Dispatchers.Default).launch {
            val again = try {
                drive.backUp()
                false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // These need the person; anything else may work a little later.
                e !is DriveProblem || e is DriveProblem.Refused
            }
            jobFinished(params, again)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        running?.cancel()
        return true
    }

    companion object {
        // WorkManager, which the widgets bring in, numbers its jobs up from 0.
        private const val ID = Int.MAX_VALUE
        private const val DAY = 24 * 60 * 60 * 1000L

        /** Sets the daily check to match the settings, leaving one that already does alone. */
        fun schedule(context: Context, settings: AppSettings) {
            val jobs = context.getSystemService(JobScheduler::class.java)
            val s = settings.drive.value
            if (s.account == null || s.often.days == null) return jobs.cancel(ID)
            val network = if (s.mobileData) JobInfo.NETWORK_TYPE_ANY else JobInfo.NETWORK_TYPE_UNMETERED
            val job = JobInfo.Builder(ID, ComponentName(context, DriveJob::class.java))
                .setRequiredNetworkType(network)
                .setPeriodic(DAY)
                .setPersisted(true)
                .build()
            // Setting it again starts its day over, which would put it off for ever on a phone that opens Banyan daily.
            if (jobs.getPendingJob(ID)?.requiredNetwork != job.requiredNetwork) jobs.schedule(job)
        }
    }
}
