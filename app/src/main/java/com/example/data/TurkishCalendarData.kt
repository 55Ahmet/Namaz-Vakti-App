package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

data class ReligiousDayItem(
    val isoDate: String,
    val shortDate: String,
    val title: String,
    val dayOfWeek: String = "",
    val isBayramOrArefe: Boolean = false
)

data class OfficialHolidayItem(
    val isoDate: String,
    val shortDate: String,
    val title: String,
    val dayOfWeek: String = "",
    val isHalfDay: Boolean = false,
    val isReligious: Boolean = false
)

/**
 * Official Diyanet İşleri Başkanlığı religious days and Republic of Turkey public holidays
 * for 2025, 2026, 2027, and 2028.
 */
object TurkishCalendarData {

    val supportedYears: List<Int> = listOf(2025, 2026, 2027, 2028)

    private val religiousByYear: Map<Int, List<ReligiousDayItem>> = mapOf(
        2025 to listOf(
            ReligiousDayItem("2025-01-01", "1 Oca", "Üç Ayların Başlangıcı", "Çarşamba"),
            ReligiousDayItem("2025-01-02", "2 Oca", "Regaib Gecesi", "Perşembe"),
            ReligiousDayItem("2025-01-26", "26 Oca", "Miraç Gecesi", "Pazar"),
            ReligiousDayItem("2025-02-13", "13 Şub", "Berat Gecesi", "Perşembe"),
            ReligiousDayItem("2025-03-01", "1 Mar", "Ramazan Başlangıcı", "Cumartesi"),
            ReligiousDayItem("2025-03-26", "26 Mar", "Kadir Gecesi", "Çarşamba"),
            ReligiousDayItem("2025-03-29", "29 Mar", "Arefe", "Cumartesi", isBayramOrArefe = true),
            ReligiousDayItem("2025-03-30", "30 Mar", "Ramazan Bay. 1", "Pazar", isBayramOrArefe = true),
            ReligiousDayItem("2025-03-31", "31 Mar", "Ramazan Bay. 2", "Pazartesi", isBayramOrArefe = true),
            ReligiousDayItem("2025-04-01", "1 Nis", "Ramazan Bay. 3", "Salı", isBayramOrArefe = true),
            ReligiousDayItem("2025-06-05", "5 Haz", "Arefe", "Perşembe", isBayramOrArefe = true),
            ReligiousDayItem("2025-06-06", "6 Haz", "Kurban Bay. 1", "Cuma", isBayramOrArefe = true),
            ReligiousDayItem("2025-06-07", "7 Haz", "Kurban Bay. 2", "Cumartesi", isBayramOrArefe = true),
            ReligiousDayItem("2025-06-08", "8 Haz", "Kurban Bay. 3", "Pazar", isBayramOrArefe = true),
            ReligiousDayItem("2025-06-09", "9 Haz", "Kurban Bay. 4", "Pazartesi", isBayramOrArefe = true),
            ReligiousDayItem("2025-06-26", "26 Haz", "Hicri Yılbaşı", "Perşembe", isBayramOrArefe = true),
            ReligiousDayItem("2025-07-05", "5 Tem", "Aşure Günü", "Cumartesi", isBayramOrArefe = true),
            ReligiousDayItem("2025-09-03", "3 Eyl", "Mevlid", "Çarşamba"),
            ReligiousDayItem("2025-12-21", "21 Ara", "Üç Ayların Başlangıcı", "Pazar"),
            ReligiousDayItem("2025-12-25", "25 Ara", "Regaib Gecesi", "Perşembe")
        ),
        2026 to listOf(
            ReligiousDayItem("2026-01-15", "15 Oca", "Miraç Gecesi", "Perşembe"),
            ReligiousDayItem("2026-02-02", "2 Şub", "Berat Gecesi", "Pazartesi"),
            ReligiousDayItem("2026-02-19", "19 Şub", "Ramazan Başlangıcı", "Perşembe"),
            ReligiousDayItem("2026-03-16", "16 Mar", "Kadir Gecesi", "Pazartesi"),
            ReligiousDayItem("2026-03-19", "19 Mar", "Arefe", "Perşembe", isBayramOrArefe = true),
            ReligiousDayItem("2026-03-20", "20 Mar", "Ramazan Bay. 1", "Cuma", isBayramOrArefe = true),
            ReligiousDayItem("2026-03-21", "21 Mar", "Ramazan Bay. 2", "Cumartesi", isBayramOrArefe = true),
            ReligiousDayItem("2026-03-22", "22 Mar", "Ramazan Bay. 3", "Pazar", isBayramOrArefe = true),
            ReligiousDayItem("2026-05-26", "26 May", "Arefe", "Salı", isBayramOrArefe = true),
            ReligiousDayItem("2026-05-27", "27 May", "Kurban Bay. 1", "Çarşamba", isBayramOrArefe = true),
            ReligiousDayItem("2026-05-28", "28 May", "Kurban Bay. 2", "Perşembe", isBayramOrArefe = true),
            ReligiousDayItem("2026-05-29", "29 May", "Kurban Bay. 3", "Cuma", isBayramOrArefe = true),
            ReligiousDayItem("2026-05-30", "30 May", "Kurban Bay. 4", "Cumartesi", isBayramOrArefe = true),
            ReligiousDayItem("2026-06-16", "16 Haz", "Hicri Yılbaşı", "Salı", isBayramOrArefe = true),
            ReligiousDayItem("2026-06-25", "25 Haz", "Aşure Günü", "Perşembe", isBayramOrArefe = true),
            ReligiousDayItem("2026-08-24", "24 Ağu", "Mevlid", "Pazartesi"),
            ReligiousDayItem("2026-12-10", "10 Ara", "Regaib Gecesi", "Perşembe")
        ),
        2027 to listOf(
            ReligiousDayItem("2027-01-04", "4 Oca", "Miraç Gecesi", "Pazartesi"),
            ReligiousDayItem("2027-01-22", "22 Oca", "Berat Gecesi", "Cuma"),
            ReligiousDayItem("2027-02-08", "8 Şub", "Ramazan Başlangıcı", "Pazartesi"),
            ReligiousDayItem("2027-03-05", "5 Mar", "Kadir Gecesi", "Cuma"),
            ReligiousDayItem("2027-03-08", "8 Mar", "Arefe", "Pazartesi", isBayramOrArefe = true),
            ReligiousDayItem("2027-03-09", "9 Mar", "Ramazan Bay. 1", "Salı", isBayramOrArefe = true),
            ReligiousDayItem("2027-03-10", "10 Mar", "Ramazan Bay. 2", "Çarşamba", isBayramOrArefe = true),
            ReligiousDayItem("2027-03-11", "11 Mar", "Ramazan Bay. 3", "Perşembe", isBayramOrArefe = true),
            ReligiousDayItem("2027-05-15", "15 May", "Arefe", "Cumartesi", isBayramOrArefe = true),
            ReligiousDayItem("2027-05-16", "16 May", "Kurban Bay. 1", "Pazar", isBayramOrArefe = true),
            ReligiousDayItem("2027-05-17", "17 May", "Kurban Bay. 2", "Pazartesi", isBayramOrArefe = true),
            ReligiousDayItem("2027-05-18", "18 May", "Kurban Bay. 3", "Salı", isBayramOrArefe = true),
            ReligiousDayItem("2027-05-19", "19 May", "Kurban Bay. 4", "Çarşamba", isBayramOrArefe = true),
            ReligiousDayItem("2027-06-06", "6 Haz", "Hicri Yılbaşı", "Pazar", isBayramOrArefe = true),
            ReligiousDayItem("2027-06-15", "15 Haz", "Aşure Günü", "Salı", isBayramOrArefe = true),
            ReligiousDayItem("2027-08-13", "13 Ağu", "Mevlid", "Cuma"),
            ReligiousDayItem("2027-11-29", "29 Kas", "Üç Ayların Başlangıcı", "Pazartesi"),
            ReligiousDayItem("2027-12-02", "2 Ara", "Regaib Gecesi", "Perşembe"),
            ReligiousDayItem("2027-12-24", "24 Ara", "Miraç Gecesi", "Cuma")
        ),
        2028 to listOf(
            ReligiousDayItem("2028-01-12", "12 Oca", "Berat Gecesi", "Çarşamba"),
            ReligiousDayItem("2028-01-28", "28 Oca", "Ramazan Başlangıcı", "Cuma"),
            ReligiousDayItem("2028-02-23", "23 Şub", "Kadir Gecesi", "Çarşamba"),
            ReligiousDayItem("2028-02-25", "25 Şub", "Arefe", "Cuma", isBayramOrArefe = true),
            ReligiousDayItem("2028-02-26", "26 Şub", "Ramazan Bay. 1", "Cumartesi", isBayramOrArefe = true),
            ReligiousDayItem("2028-02-27", "27 Şub", "Ramazan Bay. 2", "Pazar", isBayramOrArefe = true),
            ReligiousDayItem("2028-02-28", "28 Şub", "Ramazan Bay. 3", "Pazartesi", isBayramOrArefe = true),
            ReligiousDayItem("2028-05-04", "4 May", "Arefe", "Perşembe", isBayramOrArefe = true),
            ReligiousDayItem("2028-05-05", "5 May", "Kurban Bay. 1", "Cuma", isBayramOrArefe = true),
            ReligiousDayItem("2028-05-06", "6 May", "Kurban Bay. 2", "Cumartesi", isBayramOrArefe = true),
            ReligiousDayItem("2028-05-07", "7 May", "Kurban Bay. 3", "Pazar", isBayramOrArefe = true),
            ReligiousDayItem("2028-05-08", "8 May", "Kurban Bay. 4", "Pazartesi", isBayramOrArefe = true),
            ReligiousDayItem("2028-05-25", "25 May", "Hicri Yılbaşı", "Perşembe", isBayramOrArefe = true),
            ReligiousDayItem("2028-06-03", "3 Haz", "Aşure Günü", "Cumartesi", isBayramOrArefe = true),
            ReligiousDayItem("2028-08-03", "3 Ağu", "Mevlid", "Perşembe"),
            ReligiousDayItem("2028-11-18", "18 Kas", "Üç Ayların Başlangıcı", "Cumartesi"),
            ReligiousDayItem("2028-11-23", "23 Kas", "Regaib Gecesi", "Perşembe"),
            ReligiousDayItem("2028-12-13", "13 Ara", "Miraç Gecesi", "Çarşamba"),
            ReligiousDayItem("2028-12-30", "30 Ara", "Berat Gecesi", "Cumartesi")
        )
    )

    fun religiousDaysForYear(year: Int): List<ReligiousDayItem> {
        return religiousByYear[year].orEmpty()
    }

    /**
     * Dates to highlight with the warm amber/orange band in Yıllık Namaz Vakitleri.
     */
    fun highlightedDatesForYear(year: Int): Map<String, String> {
        return religiousDaysForYear(year)
            .filter { it.isBayramOrArefe }
            .associate { it.isoDate to it.title }
    }

    fun allReligiousDatesMap(year: Int): Map<String, ReligiousDayItem> {
        return religiousDaysForYear(year).associateBy { it.isoDate }
    }

    fun nextUpcomingReligiousDay(nowMillis: Long = System.currentTimeMillis()): Pair<ReligiousDayItem, Long>? {
        val todayIso = PrayerTimeUtils.todayIso(nowMillis)
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val year = cal.get(Calendar.YEAR)
        val candidates = supportedYears
            .filter { it >= year }
            .flatMap { religiousDaysForYear(it) }
        val next = candidates.firstOrNull { it.isoDate >= todayIso } ?: return null
        val diff = daysBetweenIso(todayIso, next.isoDate)
        return next to diff
    }

    fun officialHolidaysForYear(year: Int): List<OfficialHolidayItem> {
        val fixed = listOf(
            "$year-01-01" to OfficialHolidayItem("$year-01-01", "1 Oca", "Yılbaşı", dayNameTurkish("$year-01-01")),
            "$year-04-23" to OfficialHolidayItem("$year-04-23", "23 Nis", "Ulusal Egemenlik ve Çocuk Bayramı", dayNameTurkish("$year-04-23")),
            "$year-05-01" to OfficialHolidayItem("$year-05-01", "1 May", "Emek ve Dayanışma Günü", dayNameTurkish("$year-05-01")),
            "$year-05-19" to OfficialHolidayItem("$year-05-19", "19 May", "Atatürk'ü Anma, Gençlik ve Spor Bayramı", dayNameTurkish("$year-05-19")),
            "$year-07-15" to OfficialHolidayItem("$year-07-15", "15 Tem", "Demokrasi ve Milli Birlik Günü", dayNameTurkish("$year-07-15")),
            "$year-08-30" to OfficialHolidayItem("$year-08-30", "30 Ağu", "Zafer Bayramı", dayNameTurkish("$year-08-30")),
            "$year-10-28" to OfficialHolidayItem("$year-10-28", "28 Eki", "Cumhuriyet Bayramı Arifesi", dayNameTurkish("$year-10-28"), isHalfDay = true),
            "$year-10-29" to OfficialHolidayItem("$year-10-29", "29 Eki", "Cumhuriyet Bayramı", dayNameTurkish("$year-10-29"))
        ).map { it.second }

        val religiousHolidays = religiousDaysForYear(year)
            .filter {
                it.title.startsWith("Arefe") ||
                    it.title.startsWith("Ramazan Bay.") ||
                    it.title.startsWith("Kurban Bay.")
            }
            .map { r ->
                OfficialHolidayItem(
                    isoDate = r.isoDate,
                    shortDate = r.shortDate,
                    title = when {
                        r.title == "Arefe" && r.isoDate.substring(5, 7).toInt() <= 4 -> "Ramazan Bayramı Arifesi"
                        r.title == "Arefe" -> "Kurban Bayramı Arifesi"
                        r.title.startsWith("Ramazan Bay.") -> r.title.replace("Ramazan Bay.", "Ramazan Bayramı") + ". Gün"
                        r.title.startsWith("Kurban Bay.") -> r.title.replace("Kurban Bay.", "Kurban Bayramı") + ". Gün"
                        else -> r.title
                    },
                    dayOfWeek = r.dayOfWeek.ifBlank { dayNameTurkish(r.isoDate) },
                    isHalfDay = r.title == "Arefe",
                    isReligious = true
                )
            }

        return (fixed + religiousHolidays).sortedBy { it.isoDate }
    }

    fun daysBetweenIso(fromIso: String, toIso: String): Long {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val d1 = fmt.parse(fromIso) ?: return 0L
            val d2 = fmt.parse(toIso) ?: return 0L
            TimeUnit.MILLISECONDS.toDays(d2.time - d1.time)
        } catch (_: Exception) {
            0L
        }
    }

    fun dayNameTurkish(isoDate: String): String {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val d = fmt.parse(isoDate) ?: return ""
            SimpleDateFormat("EEEE", Locale("tr", "TR")).format(d)
        } catch (_: Exception) {
            ""
        }
    }
}
