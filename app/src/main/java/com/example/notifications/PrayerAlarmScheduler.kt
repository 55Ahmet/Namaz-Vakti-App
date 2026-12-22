package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.PrayerRepository
import com.example.data.PrayerTimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Low-battery scheduler that sets a single alarm for the chronologically earliest upcoming event:
 * exact prayer transition, pre-prayer reminder, auto-mute window start/end, or Friday Öğle mute/reminder.
 */
object PrayerAlarmScheduler {

    private const val REQUEST_CODE_NEXT_EVENT = 4001
    const val EXTRA_EVENT_KIND = "extra_event_kind"
    const val EXTRA_PRAYER_TYPE_NAME = "extra_prayer_type_name"
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    const val EXTRA_PRAYER_TIME = "extra_prayer_time"
    const val EXTRA_LOCATION_LABEL = "extra_location_label"
    const val EXTRA_REMINDER_MINUTES = "extra_reminder_minutes"
    const val EXTRA_EVENT_MILLIS = "extra_event_millis"

    suspend fun scheduleNext(
        context: Context,
        minAfterMillis: Long = System.currentTimeMillis() + 500L
    ) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val repo = PrayerRepository(appCtx)
        val settings = repo.preferences.current()
        val (today, tomorrow) = repo.getTodayAndTomorrow(settings.districtId)
        val now = System.currentTimeMillis()
        val searchBase = maxOf(now, minAfterMillis)

        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val events = today?.let {
            PrayerTimeUtils.findUpcomingAlertEvents(
                today = it,
                tomorrow = tomorrow,
                alerts = settings.prayerAlerts,
                nowMillis = searchBase
            )
        }.orEmpty()

        val nextEvent = events.firstOrNull() ?: if (settings.ongoingNotificationEnabled && today != null) {
            PrayerTimeUtils.computeNextPrayer(today, tomorrow, searchBase)?.let { next ->
                com.example.data.ScheduledPrayerEvent(
                    kind = com.example.data.ScheduledEventKind.EXACT_ALERT,
                    prayerType = next.type,
                    prayerTimeText = next.timeText,
                    triggerAtMillis = next.targetMillis,
                    reminderMinutes = 0
                )
            }
        } else {
            null
        }
        if (nextEvent == null) {
            cancel(appCtx)
            return@withContext
        }

        val buffer = when (nextEvent.kind) {
            com.example.data.ScheduledEventKind.EXACT_ALERT -> 1000L
            else -> 0L
        }
        val triggerAt = (nextEvent.triggerAtMillis + buffer).coerceAtLeast(now + 4_000L)
        val locationLabel = "${settings.districtName}, ${settings.cityName}"

        val intent = Intent(appCtx, PrayerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_EVENT_KIND, nextEvent.kind.name)
            putExtra(EXTRA_PRAYER_TYPE_NAME, nextEvent.prayerType.name)
            putExtra(EXTRA_PRAYER_NAME, nextEvent.prayerType.turkishName)
            putExtra(EXTRA_PRAYER_TIME, nextEvent.prayerTimeText)
            putExtra(EXTRA_LOCATION_LABEL, locationLabel)
            putExtra(EXTRA_REMINDER_MINUTES, nextEvent.reminderMinutes)
            putExtra(EXTRA_EVENT_MILLIS, nextEvent.triggerAtMillis)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            appCtx,
            REQUEST_CODE_NEXT_EVENT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        try {
            if (canUseExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
        }
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, PrayerAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_NEXT_EVENT,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
        }
    }
}
