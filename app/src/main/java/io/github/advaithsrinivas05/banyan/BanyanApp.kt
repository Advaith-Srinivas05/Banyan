package io.github.advaithsrinivas05.banyan

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.work.KeepInTouchWorker
import javax.inject.Inject

@HiltAndroidApp
class BanyanApp : Application() {
    @Inject lateinit var settings: AppSettings

    override fun onCreate() {
        super.onCreate()
        if (settings.keepInTouchReminders.value) KeepInTouchWorker.schedule(this)
    }
}
