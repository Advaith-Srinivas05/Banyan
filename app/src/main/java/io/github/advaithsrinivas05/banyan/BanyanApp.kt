package io.github.advaithsrinivas05.banyan

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.backup.dropOldUndo
import io.github.advaithsrinivas05.banyan.work.AutoBackupJob
import io.github.advaithsrinivas05.banyan.work.Reminders
import javax.inject.Inject

@HiltAndroidApp
class BanyanApp : Application() {
    @Inject lateinit var settings: AppSettings

    override fun onCreate() {
        super.onCreate()
        Reminders.schedule(this, settings)
        dropOldUndo(this)
        AutoBackupJob.schedule(this, settings)
    }
}
