package com.example.data

import com.example.data.local.PrayerDayEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class PrayerType(val turkishName: String, val shortName: String) {
    IMSAK("İmsak", "İms"),
    GUNES("Güneş", "Gün"),
    OGLE("Öğle", "Öğl"),
    IKINDI("İkindi", "İkn"),
    AKSAM("Akşam", "Akş"),
    YATSI("Yatsı", "Yat");

    fun uppercaseTurkish(): String = turkishName.uppercase(Locale("tr", "TR"))
}

/**
 * Alert sound options shown as radio buttons in Uyarım Ayarları.
 */
enum class PrayerSoundMode(val turkishLabel: String) {
    VIBRATE("Titreşim"),
    EZAN("Ezan"),
    AUDIO_FILE("Ses Dosyası"),
    BIP("Bip")
}

enum class AutoMuteMode(val turkishLabel: String) {
    SILENT("Sessiz"),
    VIBRATE("Titreşim")
}

/**
 * Day-of-week codes matching Monday=1 .. Sunday=7.
 */
object WeekDays {
    val all: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7)
    val ordered: List<Pair<Int, String>> = listOf(
        1 to "Pzt",
        2 to "Sal",
        3 to "Çar",
        4 to "Per",
        5 to "Cum",
        6 to "Cmt",
        7 to "Pzr"
    )

    fun fromCalendar(dayOfWeek: Int): Int = when (dayOfWeek) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        Calendar.SUNDAY -> 7
        else -> 1
    }

    fun encode(days: Set<Int>): String = days.sorted().joinToString(",")

    fun decode(raw: String?): Set<Int> {
        if (raw == null) return all
        if (raw.isBlank()) return emptySet()
        return raw.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
    }
}

data class PrayerAlertConfig(
    val overrideSilentMode: Boolean = false,
    // Vaktinde Uyarım
    val enabled: Boolean = true,
    val soundMode: PrayerSoundMode = PrayerSoundMode.BIP,
    val volume: Int = 70,
    val activeDays: Set<Int> = WeekDays.all,
    val audioUri: String = "",
    val audioFileName: String = "",
    // Vakit Öncesi Uyarım
    val preEnabled: Boolean = false,
    val reminderMinutesBefore: Int = 20,
    val preSoundMode: PrayerSoundMode = PrayerSoundMode.VIBRATE,
    val preVolume: Int = 70,
    val preActiveDays: Set<Int> = WeekDays.all,
    val preAudioUri: String = "",
    val preAudioFileName: String = "",
    // Otomatik Sessize Alma
    val autoMuteEnabled: Boolean = false,
    val autoMuteMode: AutoMuteMode = AutoMuteMode.SILENT,
    val autoMuteStartMinutesBefore: Int = 0,
    val autoMuteEndMinutesAfter: Int = 20,
    // Cuma Namazı Sessize Alma (only for Öğle)
    val fridayMuteEnabled: Boolean = false,
    val fridayMuteMode: AutoMuteMode = AutoMuteMode.SILENT,
    val fridayMuteStartMinutesBefore: Int = 7,
    val fridayMuteEndMinutesAfter: Int = 30,
    val fridayReminderEnabled: Boolean = true
) {
    val hasAnyAlert: Boolean
        get() = enabled || preEnabled || autoMuteEnabled || fridayMuteEnabled
}

fun defaultPrayerAlerts(): Map<PrayerType, PrayerAlertConfig> =
    PrayerType.entries.associateWith { PrayerAlertConfig() }

enum class ScheduledEventKind {
    EXACT_ALERT,
    PRE_ALERT,
    AUTO_MUTE_START,
    AUTO_MUTE_END,
    FRIDAY_MUTE_START,
    FRIDAY_MUTE_END,
    FRIDAY_REMINDER
}

data class ScheduledPrayerEvent(
    val kind: ScheduledEventKind,
    val prayerType: PrayerType,
    val prayerTimeText: String,
    val triggerAtMillis: Long,
    val reminderMinutes: Int = 0
)

enum class AppThemeMode(val turkishLabel: String) {
    LIGHT("Açık"),
    DARK("Koyu"),
    BLACK("Siyah"),
    SYSTEM("Sistem")
}

enum class WidgetThemeMode(val turkishLabel: String) {
    TRANSPARENT("Şeffaf"),
    BLACK("Siyah"),
    LIGHT("Açık"),
    DARK("Koyu")
}

data class PrayerDay(
    val isoDate: String,
    val miladiUzun: String,
    val hicriKisa: String,
    val imsak: String,
    val gunes: String,
    val ogle: String,
    val ikindi: String,
    val aksam: String,
    val yatsi: String,
    val kibleSaati: String,
    val districtId: String,
    val source: String
) {
    fun timeFor(type: PrayerType): String = when (type) {
        PrayerType.IMSAK -> imsak
        PrayerType.GUNES -> gunes
        PrayerType.OGLE -> ogle
        PrayerType.IKINDI -> ikindi
        PrayerType.AKSAM -> aksam
        PrayerType.YATSI -> yatsi
    }

    fun allEntries(): List<Pair<PrayerType, String>> = listOf(
        PrayerType.IMSAK to imsak,
        PrayerType.GUNES to gunes,
        PrayerType.OGLE to ogle,
        PrayerType.IKINDI to ikindi,
        PrayerType.AKSAM to aksam,
        PrayerType.YATSI to yatsi
    )
}

fun PrayerDayEntity.toDomain(): PrayerDay = PrayerDay(
    isoDate = isoDate,
    miladiUzun = miladiUzun,
    hicriKisa = hicriKisa,
    imsak = imsak,
    gunes = gunes,
    ogle = ogle,
    ikindi = ikindi,
    aksam = aksam,
    yatsi = yatsi,
    kibleSaati = kibleSaati,
    districtId = districtId,
    source = source
)

data class NextPrayerInfo(
    val type: PrayerType,
    val timeText: String,
    val targetMillis: Long,
    val currentPrayer: PrayerType,
    val progressFraction: Float,
    val isTomorrow: Boolean
)

data class CityOption(
    val id: String,
    val name: String,
    val nameEn: String = name,
    val lat: Double = 0.0,
    val lon: Double = 0.0
)

data class DistrictOption(
    val id: String,
    val cityId: String,
    val name: String,
    val nameEn: String = name
)

object PrayerTimeUtils {

    private val isoFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayIso(nowMillis: Long = System.currentTimeMillis()): String {
        return isoFormat.format(Calendar.getInstance().apply { timeInMillis = nowMillis }.time)
    }

    fun tomorrowIso(nowMillis: Long = System.currentTimeMillis()): String {
        return isoFormat.format(
            Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, 1)
            }.time
        )
    }

    fun dayOfWeekFromMillis(millis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return WeekDays.fromCalendar(cal.get(Calendar.DAY_OF_WEEK))
    }

    fun parseTimeTodayMillis(hhmm: String, baseIsoDate: String): Long? {
        val clean = hhmm.trim().substringBefore(" ")
        val parts = clean.split(":")
        if (parts.size < 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        val dateParts = baseIsoDate.split("-")
        if (dateParts.size != 3) return null
        val year = dateParts[0].toIntOrNull() ?: return null
        val month = dateParts[1].toIntOrNull() ?: return null
        val day = dateParts[2].toIntOrNull() ?: return null
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun computeNextPrayer(
        today: PrayerDay,
        tomorrow: PrayerDay?,
        nowMillis: Long = System.currentTimeMillis()
    ): NextPrayerInfo? {
        val todayOrder = PrayerType.entries
        val todayMillis = todayOrder.mapNotNull { type ->
            parseTimeTodayMillis(today.timeFor(type), today.isoDate)?.let { type to it }
        }
        if (todayMillis.isEmpty()) return null

        val nextIdx = todayMillis.indexOfFirst { it.second > nowMillis }
        if (nextIdx >= 0) {
            val (nextType, targetMs) = todayMillis[nextIdx]
            val (prevType, prevMs) = if (nextIdx > 0) {
                todayMillis[nextIdx - 1]
            } else {
                PrayerType.YATSI to (targetMs - 7 * 3600_000L)
            }
            val total = (targetMs - prevMs).coerceAtLeast(1L)
            val progress = ((nowMillis - prevMs).toFloat() / total.toFloat()).coerceIn(0f, 1f)
            return NextPrayerInfo(
                type = nextType,
                timeText = today.timeFor(nextType),
                targetMillis = targetMs,
                currentPrayer = prevType,
                progressFraction = progress,
                isTomorrow = false
            )
        }

        val yatsiMs = todayMillis.last().second
        val targetDate = tomorrow?.isoDate ?: tomorrowIso(nowMillis)
        val nextImsakStr = tomorrow?.imsak ?: today.imsak
        val targetMs = parseTimeTodayMillis(nextImsakStr, targetDate) ?: return null
        val total = (targetMs - yatsiMs).coerceAtLeast(1L)
        val progress = ((nowMillis - yatsiMs).toFloat() / total.toFloat()).coerceIn(0f, 1f)
        return NextPrayerInfo(
            type = PrayerType.IMSAK,
            timeText = nextImsakStr,
            targetMillis = targetMs,
            currentPrayer = PrayerType.YATSI,
            progressFraction = progress,
            isTomorrow = true
        )
    }

    /**
     * Collects all future exact alerts, pre-prayer reminders, auto-mute windows,
     * and Friday Öğle mute/reminder events across today and tomorrow, sorted chronologically.
     */
    fun findUpcomingAlertEvents(
        today: PrayerDay,
        tomorrow: PrayerDay?,
        alerts: Map<PrayerType, PrayerAlertConfig>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ScheduledPrayerEvent> {
        val events = mutableListOf<ScheduledPrayerEvent>()
        val days = listOfNotNull(today, tomorrow)
        for (day in days) {
            for (type in PrayerType.entries) {
                val timeStr = day.timeFor(type)
                val exactMs = parseTimeTodayMillis(timeStr, day.isoDate) ?: continue
                val dayCode = dayOfWeekFromMillis(exactMs)
                val isFriday = dayCode == 5
                val config = alerts[type] ?: PrayerAlertConfig()

                // Always schedule exact time so widgets transition accurately even if alert disabled
                if (exactMs > nowMillis) {
                    events.add(
                        ScheduledPrayerEvent(
                            kind = ScheduledEventKind.EXACT_ALERT,
                            prayerType = type,
                            prayerTimeText = timeStr,
                            triggerAtMillis = exactMs
                        )
                    )
                }

                // Pre-prayer alert
                if (config.preEnabled && config.reminderMinutesBefore > 0 && dayCode in config.preActiveDays) {
                    val preMs = exactMs - config.reminderMinutesBefore * 60_000L
                    if (preMs > nowMillis) {
                        events.add(
                            ScheduledPrayerEvent(
                                kind = ScheduledEventKind.PRE_ALERT,
                                prayerType = type,
                                prayerTimeText = timeStr,
                                triggerAtMillis = preMs,
                                reminderMinutes = config.reminderMinutesBefore
                            )
                        )
                    }
                }

                // Friday mute & reminder (Öğle only)
                if (type == PrayerType.OGLE && isFriday && config.fridayMuteEnabled) {
                    val startMs = exactMs - config.fridayMuteStartMinutesBefore.coerceAtLeast(0) * 60_000L
                    val endMs = exactMs + config.fridayMuteEndMinutesAfter.coerceAtLeast(1) * 60_000L
                    if (startMs > nowMillis) {
                        events.add(
                            ScheduledPrayerEvent(
                                kind = ScheduledEventKind.FRIDAY_MUTE_START,
                                prayerType = type,
                                prayerTimeText = timeStr,
                                triggerAtMillis = startMs,
                                reminderMinutes = config.fridayMuteStartMinutesBefore
                            )
                        )
                    }
                    if (config.fridayReminderEnabled) {
                        val remMin = config.fridayMuteStartMinutesBefore.takeIf { it > 0 } ?: 15
                        val remMs = exactMs - remMin * 60_000L
                        if (remMs > nowMillis) {
                            events.add(
                                ScheduledPrayerEvent(
                                    kind = ScheduledEventKind.FRIDAY_REMINDER,
                                    prayerType = type,
                                    prayerTimeText = timeStr,
                                    triggerAtMillis = remMs,
                                    reminderMinutes = remMin
                                )
                            )
                        }
                    }
                    if (endMs > nowMillis) {
                        events.add(
                            ScheduledPrayerEvent(
                                kind = ScheduledEventKind.FRIDAY_MUTE_END,
                                prayerType = type,
                                prayerTimeText = timeStr,
                                triggerAtMillis = endMs
                            )
                        )
                    }
                } else if (config.autoMuteEnabled && dayCode in config.activeDays.ifEmpty { WeekDays.all }) {
                    // Auto-mute window
                    val startMs = exactMs - config.autoMuteStartMinutesBefore.coerceAtLeast(0) * 60_000L
                    val endMs = exactMs + config.autoMuteEndMinutesAfter.coerceAtLeast(1) * 60_000L
                    if (startMs > nowMillis) {
                        events.add(
                            ScheduledPrayerEvent(
                                kind = ScheduledEventKind.AUTO_MUTE_START,
                                prayerType = type,
                                prayerTimeText = timeStr,
                                triggerAtMillis = startMs,
                                reminderMinutes = config.autoMuteStartMinutesBefore
                            )
                        )
                    }
                    if (endMs > nowMillis) {
                        events.add(
                            ScheduledPrayerEvent(
                                kind = ScheduledEventKind.AUTO_MUTE_END,
                                prayerType = type,
                                prayerTimeText = timeStr,
                                triggerAtMillis = endMs
                            )
                        )
                    }
                }
            }
        }
        return events.sortedBy { it.triggerAtMillis }
    }

    fun isNightPeriod(today: PrayerDay?, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (today != null) {
            val imsakMs = parseTimeTodayMillis(today.imsak, today.isoDate)
            val aksamMs = parseTimeTodayMillis(today.aksam, today.isoDate)
            if (imsakMs != null && aksamMs != null) {
                return nowMillis < imsakMs || nowMillis >= aksamMs
            }
        }
        val hour = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
        return hour < 6 || hour >= 19
    }

    fun formatCountdown(remainingMillis: Long): String {
        val safeSec = (remainingMillis / 1000L).coerceAtLeast(0L)
        val h = safeSec / 3600L
        val m = (safeSec % 3600L) / 60L
        val s = safeSec % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    fun normalizeTurkish(input: String): String {
        return input
            .lowercase(Locale("tr", "TR"))
            .replace('ı', 'i')
            .replace('İ', 'i')
            .replace('ğ', 'g')
            .replace('ü', 'u')
            .replace('ş', 's')
            .replace('ö', 'o')
            .replace('ç', 'c')
            .replace(Regex("[^a-z0-9]"), "")
    }

    fun turkishTitleCase(input: String): String {
        val tr = Locale("tr", "TR")
        return input.lowercase(tr).split(" ").joinToString(" ") { word ->
            word.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(tr) else ch.toString()
            }
        }
    }

    fun calculateQiblaAngle(latDeg: Double, lonDeg: Double): Float {
        val kaabaLat = Math.toRadians(21.422487)
        val kaabaLon = Math.toRadians(39.826206)
        val userLat = Math.toRadians(latDeg)
        val userLon = Math.toRadians(lonDeg)
        val deltaLon = kaabaLon - userLon
        val y = sin(deltaLon) * cos(kaabaLat)
        val x = cos(userLat) * sin(kaabaLat) - sin(userLat) * cos(kaabaLat) * cos(deltaLon)
        val bearing = Math.toDegrees(atan2(y, x))
        return ((bearing + 360.0) % 360.0).toFloat()
    }

    fun distanceToKaabaKm(latDeg: Double, lonDeg: Double): Double {
        return haversineKm(latDeg, lonDeg, 21.422487, 39.826206)
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun formatTurkishDateLong(isoDate: String): String {
        return try {
            val date = isoFormat.parse(isoDate) ?: return isoDate
            SimpleDateFormat("d MMMM yyyy, EEEE", Locale("tr", "TR")).format(date)
        } catch (_: Exception) {
            isoDate
        }
    }

    fun formatWidgetGregorianDate(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)
        val dayShort = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "Pzt."
            Calendar.TUESDAY -> "Sal."
            Calendar.WEDNESDAY -> "Çar."
            Calendar.THURSDAY -> "Per."
            Calendar.FRIDAY -> "Cum."
            Calendar.SATURDAY -> "Cmt."
            Calendar.SUNDAY -> "Paz."
            else -> ""
        }
        return String.format(Locale.US, "%02d.%02d.%04d- %s", day, month, year, dayShort)
    }
}
