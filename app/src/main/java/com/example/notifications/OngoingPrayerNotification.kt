package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.PrayerDay
import com.example.data.PrayerRepository
import com.example.data.PrayerTimeUtils
import com.example.data.PrayerType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Manages the optional silent ongoing expandable prayer-times notification.
 * Uses native RemoteViews Chronometer countdowns (zero background CPU wakeups per second)
 * and DecoratedCustomViewStyle so SystemUI renders the expand/collapse chevron cleanly.
 */
object OngoingPrayerNotification {

    const val CHANNEL_ONGOING_ID = "namaz_vakti_ongoing_v1"
    const val NOTIFICATION_ID = 7001

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ONGOING_ID,
            "Genişletilebilir Vakit Çubuğu",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Bildirim panelinde günlük namaz vakitlerini ve canlı geri sayımı sessizce gösterir."
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    fun cancel(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }

    suspend fun refresh(context: Context) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val repo = PrayerRepository(appCtx)
        val settings = repo.preferences.current()

        if (!settings.ongoingNotificationEnabled) {
            cancel(appCtx)
            return@withContext
        }

        if (!PrayerNotificationHelper.hasNotificationPermission(appCtx)) {
            return@withContext
        }

        val (today, tomorrow) = repo.getTodayAndTomorrow(settings.districtId)
        if (today == null) {
            return@withContext
        }

        ensureChannel(appCtx)
        postNotification(
            context = appCtx,
            today = today,
            tomorrow = tomorrow,
            cityName = settings.cityName,
            districtName = settings.districtName
        )
    }

    private fun postNotification(
        context: Context,
        today: PrayerDay,
        tomorrow: PrayerDay?,
        cityName: String,
        districtName: String
    ) {
        val now = System.currentTimeMillis()
        val next = PrayerTimeUtils.computeNextPrayer(today, tomorrow, now)
        val remainingMs = next?.let { (it.targetMillis - now).coerceAtLeast(0L) } ?: 0L
        val baseElapsed = SystemClock.elapsedRealtime() + remainingMs

        val collapsed = RemoteViews(context.packageName, R.layout.notif_prayer_collapsed).apply {
            if (next != null) {
                setTextViewText(R.id.notif_collapsed_prayer, next.type.turkishName)
                setTextViewText(R.id.notif_collapsed_time, next.timeText)
                setChronometer(R.id.notif_collapsed_countdown, baseElapsed, null, true)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    setChronometerCountDown(R.id.notif_collapsed_countdown, true)
                }
            } else {
                setTextViewText(R.id.notif_collapsed_prayer, "Namaz Vakti")
                setTextViewText(R.id.notif_collapsed_time, "--:--")
                setChronometer(R.id.notif_collapsed_countdown, SystemClock.elapsedRealtime(), "--:--", false)
            }
        }

        val expanded = RemoteViews(context.packageName, R.layout.notif_prayer_expanded).apply {
            val slots = listOf(
                Triple(PrayerType.IMSAK, R.id.notif_slot_imsak, R.id.notif_lbl_imsak to R.id.notif_time_imsak),
                Triple(PrayerType.GUNES, R.id.notif_slot_gunes, R.id.notif_lbl_gunes to R.id.notif_time_gunes),
                Triple(PrayerType.OGLE, R.id.notif_slot_ogle, R.id.notif_lbl_ogle to R.id.notif_time_ogle),
                Triple(PrayerType.IKINDI, R.id.notif_slot_ikindi, R.id.notif_lbl_ikindi to R.id.notif_time_ikindi),
                Triple(PrayerType.AKSAM, R.id.notif_slot_aksam, R.id.notif_lbl_aksam to R.id.notif_time_aksam),
                Triple(PrayerType.YATSI, R.id.notif_slot_yatsi, R.id.notif_lbl_yatsi to R.id.notif_time_yatsi)
            )
            slots.forEach { (type, slotId, textIds) ->
                val (lblId, timeId) = textIds
                setTextViewText(lblId, type.turkishName)
                setTextViewText(timeId, today.timeFor(type))
                if (next?.type == type) {
                    setInt(slotId, "setBackgroundResource", R.drawable.notif_active_prayer_pill)
                    setTextColor(lblId, Color.WHITE)
                    setTextColor(timeId, Color.WHITE)
                }
            }

            if (next != null) {
                setChronometer(R.id.notif_expanded_countdown, baseElapsed, null, true)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    setChronometerCountDown(R.id.notif_expanded_countdown, true)
                }
            } else {
                setChronometer(R.id.notif_expanded_countdown, SystemClock.elapsedRealtime(), "--:--", false)
            }

            val trLocale = Locale("tr", "TR")
            val locationLabel = if (districtName.isNotBlank() &&
                !districtName.equals(cityName, ignoreCase = true)
            ) {
                "${cityName.uppercase(trLocale)} · ${districtName.uppercase(trLocale)}"
            } else {
                cityName.uppercase(trLocale)
            }
            setTextViewText(R.id.notif_expanded_location, locationLabel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ONGOING_ID)
            .setSmallIcon(R.drawable.ic_notif_crescent)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(collapsed)
            .setCustomBigContentView(expanded)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setContentIntent(contentPendingIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked; fail safely.
        }
    }
}
