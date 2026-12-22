package com.example.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.R
import com.example.data.PrayerSoundMode

/**
 * Plays prayer alert sounds (Bip, Ezan tone, or user-selected SAF audio file)
 * at the exact chosen volume (0..100), optionally bypassing silent mode using USAGE_ALARM.
 */
object PrayerAudioHelper {

    private val playerLock = Any()

    @Volatile
    private var activePlayer: MediaPlayer? = null

    fun playAlert(
        context: Context,
        soundMode: PrayerSoundMode,
        volumePercent: Int,
        customAudioUri: String,
        overrideSilentMode: Boolean
    ) {
        when (soundMode) {
            PrayerSoundMode.VIBRATE -> triggerVibration(context)
            PrayerSoundMode.BIP -> playMedia(
                context = context,
                rawResId = R.raw.bip,
                uriString = "",
                volumePercent = volumePercent,
                overrideSilentMode = overrideSilentMode
            )
            PrayerSoundMode.EZAN -> playMedia(
                context = context,
                rawResId = R.raw.ezan_ton,
                uriString = "",
                volumePercent = volumePercent,
                overrideSilentMode = overrideSilentMode
            )
            PrayerSoundMode.AUDIO_FILE -> {
                if (customAudioUri.isNotBlank()) {
                    playMedia(
                        context = context,
                        rawResId = null,
                        uriString = customAudioUri,
                        volumePercent = volumePercent,
                        overrideSilentMode = overrideSilentMode
                    )
                } else {
                    playMedia(
                        context = context,
                        rawResId = R.raw.bip,
                        uriString = "",
                        volumePercent = volumePercent,
                        overrideSilentMode = overrideSilentMode
                    )
                }
            }
        }
    }

    fun stopCurrent() {
        synchronized(playerLock) {
            val player = activePlayer
            activePlayer = null
            if (player != null) {
                runCatching {
                    if (player.isPlaying) {
                        player.stop()
                    }
                }
                runCatching { player.reset() }
                runCatching { player.release() }
            }
        }
    }

    fun stopAll(context: Context) {
        stopCurrent()
        runCatching {
            getVibrator(context).cancel()
        }
    }

    private fun playMedia(
        context: Context,
        rawResId: Int?,
        uriString: String,
        volumePercent: Int,
        overrideSilentMode: Boolean
    ) {
        stopCurrent()
        val appCtx = context.applicationContext
        val linearVol = (volumePercent.coerceIn(0, 100) / 100f)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(
                if (overrideSilentMode) AudioAttributes.USAGE_ALARM
                else AudioAttributes.USAGE_NOTIFICATION
            )
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(audioAttributes)
                if (rawResId != null) {
                    val afd = appCtx.resources.openRawResourceFd(rawResId)
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                } else {
                    setDataSource(appCtx, Uri.parse(uriString))
                }
                setVolume(linearVol, linearVol)
                setOnCompletionListener { player ->
                    synchronized(playerLock) {
                        runCatching { player.reset() }
                        runCatching { player.release() }
                        if (activePlayer === player) {
                            activePlayer = null
                        }
                    }
                }
                setOnErrorListener { player, _, _ ->
                    synchronized(playerLock) {
                        runCatching { player.reset() }
                        runCatching { player.release() }
                        if (activePlayer === player) {
                            activePlayer = null
                        }
                    }
                    true
                }
                prepare()
                start()
            }
            synchronized(playerLock) {
                activePlayer = mp
            }
        }.onFailure {
            // If custom URI became inaccessible, safely vibrate so alert isn't silently lost
            triggerVibration(appCtx)
        }
    }

    private fun getVibrator(context: Context): Vibrator {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    fun triggerVibration(context: Context) {
        val pattern = longArrayOf(0L, 220L, 120L, 220L)
        runCatching {
            val vibrator = getVibrator(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1)
            }
        }
    }
}
