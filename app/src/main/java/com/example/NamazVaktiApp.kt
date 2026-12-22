package com.example

import android.app.Application
import com.example.notifications.PrayerAlarmScheduler
import com.example.notifications.PrayerNotificationHelper
import com.example.widget.NamazWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NamazVaktiApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        PrayerNotificationHelper.createChannels(this)
        appScope.launch {
            NamazWidgetUpdater.updateAllWidgets(this@NamazVaktiApp)
            PrayerAlarmScheduler.scheduleNext(this@NamazVaktiApp)
        }
    }
}
