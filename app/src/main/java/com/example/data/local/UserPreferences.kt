package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.AppThemeMode
import com.example.data.AutoMuteMode
import com.example.data.PrayerAlertConfig
import com.example.data.PrayerSoundMode
import com.example.data.PrayerType
import com.example.data.WeekDays
import com.example.data.WidgetThemeMode
import com.example.data.defaultPrayerAlerts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "namaz_vakti_prefs")

data class UserSettings(
    val cityId: String = "539",
    val cityName: String = "İstanbul",
    val districtId: String = "9541",
    val districtName: String = "Kadıköy",
    val latitude: Double = 40.9901,
    val longitude: Double = 29.0291,
    val appTheme: AppThemeMode = AppThemeMode.SYSTEM,
    val autoNightTheme: Boolean = true,
    val widgetTheme: WidgetThemeMode = WidgetThemeMode.DARK,
    val widgetTransparencyPercent: Int = 8,
    val widgetAutoNightTheme: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val ongoingNotificationEnabled: Boolean = false,
    val prayerAlerts: Map<PrayerType, PrayerAlertConfig> = defaultPrayerAlerts(),
    val lastUpdatedMillis: Long = 0L,
    val lastSource: String = "Diyanet Verisi"
) {
    fun alertFor(type: PrayerType): PrayerAlertConfig = prayerAlerts[type] ?: PrayerAlertConfig()
}

class UserPreferences(private val context: Context) {

    private object Keys {
        val CITY_ID = stringPreferencesKey("city_id")
        val CITY_NAME = stringPreferencesKey("city_name")
        val DISTRICT_ID = stringPreferencesKey("district_id")
        val DISTRICT_NAME = stringPreferencesKey("district_name")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val APP_THEME = stringPreferencesKey("app_theme")
        val AUTO_NIGHT = booleanPreferencesKey("auto_night_theme")
        val WIDGET_THEME = stringPreferencesKey("widget_theme")
        val WIDGET_TRANSPARENCY = intPreferencesKey("widget_transparency_percent")
        val WIDGET_AUTO_NIGHT = booleanPreferencesKey("widget_auto_night_theme")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val ONGOING_NOTIFICATION = booleanPreferencesKey("ongoing_notification_enabled")
        val LAST_UPDATED = longPreferencesKey("last_updated_millis")
        val LAST_SOURCE = stringPreferencesKey("last_source")
        val SAVED_RINGER_MODE = intPreferencesKey("saved_ringer_mode")
        val SAVED_DND_FILTER = intPreferencesKey("saved_dnd_filter")
        val AUTO_MUTE_ACTIVE = booleanPreferencesKey("auto_mute_active")

        fun overrideSilent(t: PrayerType) = booleanPreferencesKey("pa_${t.name.lowercase()}_override_silent")
        fun exactEnabled(t: PrayerType) = booleanPreferencesKey("alert_enabled_${t.name.lowercase()}")
        fun exactSound(t: PrayerType) = stringPreferencesKey("alert_sound_${t.name.lowercase()}")
        fun exactVolume(t: PrayerType) = intPreferencesKey("pa_${t.name.lowercase()}_exact_vol")
        fun exactDays(t: PrayerType) = stringPreferencesKey("pa_${t.name.lowercase()}_exact_days")
        fun exactAudioUri(t: PrayerType) = stringPreferencesKey("pa_${t.name.lowercase()}_exact_uri")
        fun exactAudioName(t: PrayerType) = stringPreferencesKey("pa_${t.name.lowercase()}_exact_audio_name")

        fun preEnabled(t: PrayerType) = booleanPreferencesKey("pa_${t.name.lowercase()}_pre_enabled")
        fun preMinutes(t: PrayerType) = intPreferencesKey("reminder_min_${t.name.lowercase()}")
        fun preSound(t: PrayerType) = stringPreferencesKey("pa_${t.name.lowercase()}_pre_sound")
        fun preVolume(t: PrayerType) = intPreferencesKey("pa_${t.name.lowercase()}_pre_vol")
        fun preDays(t: PrayerType) = stringPreferencesKey("pa_${t.name.lowercase()}_pre_days")
        fun preAudioUri(t: PrayerType) = stringPreferencesKey("pa_${t.name.lowercase()}_pre_uri")
        fun preAudioName(t: PrayerType) = stringPreferencesKey("pa_${t.name.lowercase()}_pre_audio_name")

        fun autoMuteEnabled(t: PrayerType) = booleanPreferencesKey("pa_${t.name.lowercase()}_mute_enabled")
        fun autoMuteMode(t: PrayerType) = stringPreferencesKey("pa_${t.name.lowercase()}_mute_mode")
        fun autoMuteStart(t: PrayerType) = intPreferencesKey("pa_${t.name.lowercase()}_mute_start")
        fun autoMuteEnd(t: PrayerType) = intPreferencesKey("pa_${t.name.lowercase()}_mute_end")

        fun fridayMuteEnabled(t: PrayerType) = booleanPreferencesKey("pa_${t.name.lowercase()}_fri_mute_enabled")
        fun fridayMuteMode(t: PrayerType) = stringPreferencesKey("pa_${t.name.lowercase()}_fri_mute_mode")
        fun fridayMuteStart(t: PrayerType) = intPreferencesKey("pa_${t.name.lowercase()}_fri_mute_start")
        fun fridayMuteEnd(t: PrayerType) = intPreferencesKey("pa_${t.name.lowercase()}_fri_mute_end")
        fun fridayReminder(t: PrayerType) = booleanPreferencesKey("pa_${t.name.lowercase()}_fri_reminder")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val globalSound = prefs[Keys.SOUND_ENABLED] ?: true
        val defaultExactSound = if (globalSound) PrayerSoundMode.BIP else PrayerSoundMode.VIBRATE

        val alerts = PrayerType.entries.associateWith { type ->
            val oldReminder = prefs[Keys.preMinutes(type)] ?: 0
            PrayerAlertConfig(
                overrideSilentMode = prefs[Keys.overrideSilent(type)] ?: false,
                enabled = prefs[Keys.exactEnabled(type)] ?: true,
                soundMode = decodeSoundMode(prefs[Keys.exactSound(type)], defaultExactSound),
                volume = (prefs[Keys.exactVolume(type)] ?: 70).coerceIn(0, 100),
                activeDays = WeekDays.decode(prefs[Keys.exactDays(type)]),
                audioUri = prefs[Keys.exactAudioUri(type)] ?: "",
                audioFileName = prefs[Keys.exactAudioName(type)] ?: "",
                preEnabled = prefs[Keys.preEnabled(type)] ?: (oldReminder > 0),
                reminderMinutesBefore = if (oldReminder > 0) oldReminder else 20,
                preSoundMode = decodeSoundMode(prefs[Keys.preSound(type)], PrayerSoundMode.VIBRATE),
                preVolume = (prefs[Keys.preVolume(type)] ?: 70).coerceIn(0, 100),
                preActiveDays = WeekDays.decode(prefs[Keys.preDays(type)]),
                preAudioUri = prefs[Keys.preAudioUri(type)] ?: "",
                preAudioFileName = prefs[Keys.preAudioName(type)] ?: "",
                autoMuteEnabled = prefs[Keys.autoMuteEnabled(type)] ?: false,
                autoMuteMode = runCatching {
                    prefs[Keys.autoMuteMode(type)]?.let { AutoMuteMode.valueOf(it) } ?: AutoMuteMode.SILENT
                }.getOrDefault(AutoMuteMode.SILENT),
                autoMuteStartMinutesBefore = (prefs[Keys.autoMuteStart(type)] ?: 0).coerceIn(0, 120),
                autoMuteEndMinutesAfter = (prefs[Keys.autoMuteEnd(type)] ?: 20).coerceIn(1, 180),
                fridayMuteEnabled = prefs[Keys.fridayMuteEnabled(type)] ?: false,
                fridayMuteMode = runCatching {
                    prefs[Keys.fridayMuteMode(type)]?.let { AutoMuteMode.valueOf(it) } ?: AutoMuteMode.SILENT
                }.getOrDefault(AutoMuteMode.SILENT),
                fridayMuteStartMinutesBefore = (prefs[Keys.fridayMuteStart(type)] ?: 7).coerceIn(0, 120),
                fridayMuteEndMinutesAfter = (prefs[Keys.fridayMuteEnd(type)] ?: 30).coerceIn(1, 180),
                fridayReminderEnabled = prefs[Keys.fridayReminder(type)] ?: true
            )
        }

        UserSettings(
            cityId = prefs[Keys.CITY_ID] ?: "539",
            cityName = prefs[Keys.CITY_NAME] ?: "İstanbul",
            districtId = prefs[Keys.DISTRICT_ID] ?: "9541",
            districtName = prefs[Keys.DISTRICT_NAME] ?: "Kadıköy",
            latitude = prefs[Keys.LATITUDE] ?: 40.9901,
            longitude = prefs[Keys.LONGITUDE] ?: 29.0291,
            appTheme = runCatching {
                AppThemeMode.valueOf(prefs[Keys.APP_THEME] ?: AppThemeMode.SYSTEM.name)
            }.getOrDefault(AppThemeMode.SYSTEM),
            autoNightTheme = prefs[Keys.AUTO_NIGHT] ?: true,
            widgetTheme = runCatching {
                WidgetThemeMode.valueOf(prefs[Keys.WIDGET_THEME] ?: WidgetThemeMode.DARK.name)
            }.getOrDefault(WidgetThemeMode.DARK),
            widgetTransparencyPercent = (prefs[Keys.WIDGET_TRANSPARENCY]
                ?: if (prefs[Keys.WIDGET_THEME] == WidgetThemeMode.TRANSPARENT.name) 80 else 8
            ).coerceIn(0, 100),
            widgetAutoNightTheme = prefs[Keys.WIDGET_AUTO_NIGHT] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            soundEnabled = globalSound,
            ongoingNotificationEnabled = prefs[Keys.ONGOING_NOTIFICATION] ?: false,
            prayerAlerts = alerts,
            lastUpdatedMillis = prefs[Keys.LAST_UPDATED] ?: 0L,
            lastSource = prefs[Keys.LAST_SOURCE] ?: "Diyanet Verisi"
        )
    }

    private fun decodeSoundMode(raw: String?, fallback: PrayerSoundMode): PrayerSoundMode {
        if (raw == null) return fallback
        return when (raw) {
            "SILENT" -> PrayerSoundMode.VIBRATE
            else -> runCatching { PrayerSoundMode.valueOf(raw) }.getOrDefault(fallback)
        }
    }

    suspend fun current(): UserSettings = settingsFlow.first()

    suspend fun savePrayerAlert(type: PrayerType, config: PrayerAlertConfig) {
        context.dataStore.edit { p ->
            p[Keys.overrideSilent(type)] = config.overrideSilentMode
            p[Keys.exactEnabled(type)] = config.enabled
            p[Keys.exactSound(type)] = config.soundMode.name
            p[Keys.exactVolume(type)] = config.volume.coerceIn(0, 100)
            p[Keys.exactDays(type)] = WeekDays.encode(config.activeDays)
            p[Keys.exactAudioUri(type)] = config.audioUri
            p[Keys.exactAudioName(type)] = config.audioFileName

            p[Keys.preEnabled(type)] = config.preEnabled
            p[Keys.preMinutes(type)] = if (config.preEnabled) config.reminderMinutesBefore.coerceIn(1, 180) else 0
            p[Keys.preSound(type)] = config.preSoundMode.name
            p[Keys.preVolume(type)] = config.preVolume.coerceIn(0, 100)
            p[Keys.preDays(type)] = WeekDays.encode(config.preActiveDays)
            p[Keys.preAudioUri(type)] = config.preAudioUri
            p[Keys.preAudioName(type)] = config.preAudioFileName

            p[Keys.autoMuteEnabled(type)] = config.autoMuteEnabled
            p[Keys.autoMuteMode(type)] = config.autoMuteMode.name
            p[Keys.autoMuteStart(type)] = config.autoMuteStartMinutesBefore.coerceIn(0, 120)
            p[Keys.autoMuteEnd(type)] = config.autoMuteEndMinutesAfter.coerceIn(1, 180)

            p[Keys.fridayMuteEnabled(type)] = config.fridayMuteEnabled
            p[Keys.fridayMuteMode(type)] = config.fridayMuteMode.name
            p[Keys.fridayMuteStart(type)] = config.fridayMuteStartMinutesBefore.coerceIn(0, 120)
            p[Keys.fridayMuteEnd(type)] = config.fridayMuteEndMinutesAfter.coerceIn(1, 180)
            p[Keys.fridayReminder(type)] = config.fridayReminderEnabled
        }
    }

    suspend fun savePreviousMuteState(ringerMode: Int, dndFilter: Int) {
        context.dataStore.edit { p ->
            if (!(p[Keys.AUTO_MUTE_ACTIVE] ?: false)) {
                p[Keys.SAVED_RINGER_MODE] = ringerMode
                p[Keys.SAVED_DND_FILTER] = dndFilter
                p[Keys.AUTO_MUTE_ACTIVE] = true
            }
        }
    }

    suspend fun consumePreviousMuteState(): Pair<Int, Int>? {
        var result: Pair<Int, Int>? = null
        context.dataStore.edit { p ->
            val active = p[Keys.AUTO_MUTE_ACTIVE] ?: false
            if (active) {
                val ringer = p[Keys.SAVED_RINGER_MODE] ?: -1
                val dnd = p[Keys.SAVED_DND_FILTER] ?: -1
                result = ringer to dnd
                p[Keys.AUTO_MUTE_ACTIVE] = false
            }
        }
        return result
    }

    suspend fun saveLocation(
        cityId: String,
        cityName: String,
        districtId: String,
        districtName: String,
        latitude: Double,
        longitude: Double
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CITY_ID] = cityId
            prefs[Keys.CITY_NAME] = cityName
            prefs[Keys.DISTRICT_ID] = districtId
            prefs[Keys.DISTRICT_NAME] = districtName
            prefs[Keys.LATITUDE] = latitude
            prefs[Keys.LONGITUDE] = longitude
        }
    }

    suspend fun setAppTheme(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.APP_THEME] = mode.name }
    }

    suspend fun setAutoNightTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_NIGHT] = enabled }
    }

    suspend fun setWidgetTheme(mode: WidgetThemeMode) {
        context.dataStore.edit { it[Keys.WIDGET_THEME] = mode.name }
    }

    suspend fun setWidgetTransparencyPercent(percent: Int) {
        context.dataStore.edit { it[Keys.WIDGET_TRANSPARENCY] = percent.coerceIn(0, 100) }
    }

    suspend fun setWidgetAutoNightTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WIDGET_AUTO_NIGHT] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setOngoingNotificationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ONGOING_NOTIFICATION] = enabled }
    }

    suspend fun setLastFetchInfo(timestampMillis: Long, source: String) {
        context.dataStore.edit {
            it[Keys.LAST_UPDATED] = timestampMillis
            it[Keys.LAST_SOURCE] = source
        }
    }
}
