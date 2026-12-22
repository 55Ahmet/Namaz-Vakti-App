package com.example.notifications

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import com.example.data.AutoMuteMode
import com.example.data.local.UserPreferences

/**
 * Switches ringer / DND mode for Otomatik Sessize Alma & Cuma Namazı Sessize Alma
 * when Notification Policy Access is granted, saving & restoring the user's prior mode.
 */
object AutoMuteController {

    fun hasPolicyAccess(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return nm.isNotificationPolicyAccessGranted
    }

    fun openPolicySettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    suspend fun applyMute(
        context: Context,
        preferences: UserPreferences,
        mode: AutoMuteMode
    ) {
        if (!hasPolicyAccess(context)) return
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        preferences.savePreviousMuteState(
            ringerMode = audioManager.ringerMode,
            dndFilter = nm.currentInterruptionFilter
        )

        runCatching {
            when (mode) {
                AutoMuteMode.SILENT -> {
                    audioManager.ringerMode = AudioManager.RINGER_MODE_SILENT
                }
                AutoMuteMode.VIBRATE -> {
                    audioManager.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                }
            }
        }
    }

    suspend fun restoreMute(
        context: Context,
        preferences: UserPreferences
    ) {
        if (!hasPolicyAccess(context)) return
        val saved = preferences.consumePreviousMuteState() ?: return
        val (prevRinger, prevDnd) = saved
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        runCatching {
            if (prevDnd >= NotificationManager.INTERRUPTION_FILTER_ALL) {
                nm.setInterruptionFilter(prevDnd)
            }
            if (prevRinger in setOf(
                    AudioManager.RINGER_MODE_NORMAL,
                    AudioManager.RINGER_MODE_VIBRATE,
                    AudioManager.RINGER_MODE_SILENT
                )
            ) {
                audioManager.ringerMode = prevRinger
            }
        }
    }
}
