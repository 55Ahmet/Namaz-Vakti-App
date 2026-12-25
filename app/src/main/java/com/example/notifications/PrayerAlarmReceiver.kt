package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.AutoMuteMode
import com.example.data.PrayerRepository
import com.example.data.PrayerTimeUtils
import com.example.data.PrayerType
import com.example.data.ScheduledEventKind
import com.example.widget.NamazWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext

        if (intent.action == PrayerNotificationHelper.ACTION_STOP_ALARM) {
            PrayerAudioHelper.stopAll(appCtx)
            val notifId = intent.getIntExtra(PrayerNotificationHelper.EXTRA_NOTIFICATION_ID, -1)
            if (notifId != -1) {
                NotificationManagerCompat.from(appCtx).cancel(notifId)
            }
            return
        }

        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = PrayerRepository(appCtx)
                val settings = repo.preferences.current()

                val kindName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_EVENT_KIND)
                val kind = kindName?.let {
                    runCatching { ScheduledEventKind.valueOf(it) }.getOrNull()
                } ?: ScheduledEventKind.EXACT_ALERT

                val prayerTypeName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TYPE_NAME)
                val prayerType = prayerTypeName?.let {
                    runCatching { PrayerType.valueOf(it) }.getOrNull()
                }
                val prayerName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME)
                    ?: prayerType?.turkishName.orEmpty()
                val prayerTime = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME).orEmpty()
                val locationLabel = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_LOCATION_LABEL)
                    ?: "${settings.districtName}, ${settings.cityName}"
                val reminderMinutes = intent.getIntExtra(PrayerAlarmScheduler.EXTRA_REMINDER_MINUTES, 0)
                val eventMillis = intent.getLongExtra(
                    PrayerAlarmScheduler.EXTRA_EVENT_MILLIS,
                    System.currentTimeMillis()
                )
                val dayCode = PrayerTimeUtils.dayOfWeekFromMillis(eventMillis)

                if (prayerType != null) {
                    val config = settings.alertFor(prayerType)
                    when (kind) {
                        ScheduledEventKind.EXACT_ALERT -> {
                            if (config.enabled && dayCode in config.activeDays) {
                                PrayerNotificationHelper.showPrayerNotification(
                                    context = appCtx,
                                    prayerName = prayerName,
                                    prayerTime = prayerTime,
                                    locationLabel = locationLabel,
                                    soundMode = config.soundMode,
                                    isReminder = false,
                                    playAudioManually = true,
                                    notificationId = 1000 + prayerType.ordinal
                                )
                                PrayerAudioHelper.playAlert(
                                    context = appCtx,
                                    soundMode = config.soundMode,
                                    volumePercent = config.volume,
                                    customAudioUri = config.audioUri,
                                    overrideSilentMode = config.overrideSilentMode
                                )
                            }
                            NamazWidgetUpdater.updateAllWidgets(appCtx)
                            OngoingPrayerNotification.refresh(appCtx)
                        }

                        ScheduledEventKind.PRE_ALERT -> {
                            if (config.preEnabled && dayCode in config.preActiveDays) {
                                PrayerNotificationHelper.showPrayerNotification(
                                    context = appCtx,
                                    prayerName = prayerName,
                                    prayerTime = prayerTime,
                                    locationLabel = locationLabel,
                                    soundMode = config.preSoundMode,
                                    isReminder = true,
                                    reminderMinutes = reminderMinutes,
                                    playAudioManually = true,
                                    notificationId = 2000 + prayerType.ordinal
                                )
                                PrayerAudioHelper.playAlert(
                                    context = appCtx,
                                    soundMode = config.preSoundMode,
                                    volumePercent = config.preVolume,
                                    customAudioUri = config.preAudioUri,
                                    overrideSilentMode = config.overrideSilentMode
                                )
                            }
                        }

                        ScheduledEventKind.AUTO_MUTE_START -> {
                            if (config.autoMuteEnabled) {
                                AutoMuteController.applyMute(appCtx, repo.preferences, config.autoMuteMode)
                            }
                        }

                        ScheduledEventKind.AUTO_MUTE_END -> {
                            AutoMuteController.restoreMute(appCtx, repo.preferences)
                        }

                        ScheduledEventKind.FRIDAY_MUTE_START -> {
                            if (config.fridayMuteEnabled) {
                                AutoMuteController.applyMute(appCtx, repo.preferences, config.fridayMuteMode)
                            }
                        }

                        ScheduledEventKind.FRIDAY_MUTE_END -> {
                            AutoMuteController.restoreMute(appCtx, repo.preferences)
                        }

                        ScheduledEventKind.FRIDAY_REMINDER -> {
                            if (config.fridayReminderEnabled) {
                                PrayerNotificationHelper.showPrayerNotification(
                                    context = appCtx,
                                    prayerName = "Cuma",
                                    prayerTime = prayerTime,
                                    locationLabel = locationLabel,
                                    soundMode = config.soundMode,
                                    customTitle = "Cuma Namazı Hatırlatma",
                                    customBody = "$locationLabel · Cuma namazına $reminderMinutes dk kaldı ($prayerTime)",
                                    playAudioManually = true,
                                    notificationId = 3005
                                )
                                PrayerAudioHelper.playAlert(
                                    context = appCtx,
                                    soundMode = config.soundMode,
                                    volumePercent = config.volume,
                                    customAudioUri = config.audioUri,
                                    overrideSilentMode = config.overrideSilentMode
                                )
                            }
                        }
                    }
                }

                // Chain next event strictly after this one
                PrayerAlarmScheduler.scheduleNext(
                    context = appCtx,
                    minAfterMillis = eventMillis + 1500L
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
