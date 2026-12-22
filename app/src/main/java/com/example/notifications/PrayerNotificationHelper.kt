package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.PrayerSoundMode

object PrayerNotificationHelper {

    const val CHANNEL_BEEP_ID = "namaz_vakti_beep_v1"
    const val CHANNEL_VIBRATE_ID = "namaz_vakti_vibrate_v1"
    const val CHANNEL_SILENT_ID = "namaz_vakti_silent_v1"

    const val ACTION_STOP_ALARM = "com.aistudio.namazvakti.trqkmz.ACTION_STOP_ALARM"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val beepUri = Uri.parse(
            "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.bip}"
        )
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val beepChannel = NotificationChannel(
            CHANNEL_BEEP_ID,
            context.getString(R.string.notif_channel_beep_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_beep_desc)
            setSound(beepUri, audioAttributes)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 180L, 120L, 180L)
            enableLights(true)
        }

        val vibrateChannel = NotificationChannel(
            CHANNEL_VIBRATE_ID,
            "Namaz Vakti (Titreşim)",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Vakit girdiğinde veya hatırlatıcı zamanında yalnızca titreşimle uyarır."
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 220L, 120L, 220L)
        }

        val silentChannel = NotificationChannel(
            CHANNEL_SILENT_ID,
            context.getString(R.string.notif_channel_silent_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_silent_desc)
            setSound(null, null)
            enableVibration(false)
        }

        nm.createNotificationChannel(beepChannel)
        nm.createNotificationChannel(vibrateChannel)
        nm.createNotificationChannel(silentChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Posts the prayer notification. When [playAudioManually] is true (e.g. custom volume,
     * Ezan tone, SAF audio file, or override-silent mode), posts on the silent channel so
     * audio is played cleanly once via [PrayerAudioHelper] without double sound.
     */
    fun showPrayerNotification(
        context: Context,
        prayerName: String,
        prayerTime: String,
        locationLabel: String,
        soundMode: PrayerSoundMode,
        isReminder: Boolean = false,
        reminderMinutes: Int = 0,
        customTitle: String? = null,
        customBody: String? = null,
        playAudioManually: Boolean = false,
        showStopAction: Boolean = true,
        notificationId: Int = (prayerName + if (isReminder) "_rem" else "").hashCode()
    ) {
        createChannels(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = if (playAudioManually) {
            CHANNEL_SILENT_ID
        } else when (soundMode) {
            PrayerSoundMode.BIP -> CHANNEL_BEEP_ID
            PrayerSoundMode.VIBRATE -> CHANNEL_VIBRATE_ID
            PrayerSoundMode.EZAN, PrayerSoundMode.AUDIO_FILE -> CHANNEL_SILENT_ID
        }

        val title = customTitle ?: if (isReminder) {
            "$prayerName vaktine $reminderMinutes dk kaldı"
        } else {
            context.getString(R.string.notif_title_format, prayerName)
        }

        val body = customBody ?: if (isReminder) {
            "$locationLabel · $prayerName vakti $prayerTime"
        } else {
            context.getString(R.string.notif_body_format, locationLabel, prayerName, prayerTime)
        }

        val stopIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = ACTION_STOP_ALARM
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 50_000,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notif_crescent)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .setDeleteIntent(stopPendingIntent)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        if (showStopAction) {
            builder.addAction(
                R.drawable.ic_notif_stop,
                context.getString(R.string.notif_action_stop),
                stopPendingIntent
            )
        }

        if (playAudioManually || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            builder.setSilent(playAudioManually)
        }

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked at runtime; fail safely without crashing.
        }
    }

    fun playPreviewBeep(context: Context) {
        PrayerAudioHelper.playAlert(
            context = context,
            soundMode = PrayerSoundMode.BIP,
            volumePercent = 80,
            customAudioUri = "",
            overrideSilentMode = false
        )
    }
}
