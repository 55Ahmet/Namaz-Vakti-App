package com.example

import com.example.data.PrayerDay
import com.example.data.PrayerTimeUtils
import com.example.data.PrayerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerTimeUtilsTest {

    private val sampleDay = PrayerDay(
        isoDate = "2026-12-21",
        miladiUzun = "21 Aralık 2026 Pazartesi",
        hicriKisa = "11 Recep 1448",
        imsak = "06:42",
        gunes = "08:16",
        ogle = "13:07",
        ikindi = "15:24",
        aksam = "17:45",
        yatsi = "19:11",
        kibleSaati = "11:46",
        districtId = "9541",
        source = "Diyanet Verisi"
    )

    private val nextDay = sampleDay.copy(isoDate = "2026-12-22", imsak = "06:43")

    @Test
    fun computeNextPrayer_midDay_returnsIkindi() {
        val now = PrayerTimeUtils.parseTimeTodayMillis("14:00", "2026-12-21")!!
        val next = PrayerTimeUtils.computeNextPrayer(sampleDay, nextDay, now)
        assertNotNull(next)
        assertEquals(PrayerType.IKINDI, next!!.type)
        assertEquals(PrayerType.OGLE, next.currentPrayer)
        assertFalse(next.isTomorrow)
    }

    @Test
    fun computeNextPrayer_afterYatsi_returnsTomorrowImsak() {
        val now = PrayerTimeUtils.parseTimeTodayMillis("22:30", "2026-12-21")!!
        val next = PrayerTimeUtils.computeNextPrayer(sampleDay, nextDay, now)
        assertNotNull(next)
        assertEquals(PrayerType.IMSAK, next!!.type)
        assertTrue(next.isTomorrow)
        assertEquals("06:43", next.timeText)
    }

    @Test
    fun isNightPeriod_respectsAksamAndImsak() {
        val noon = PrayerTimeUtils.parseTimeTodayMillis("12:30", "2026-12-21")!!
        val evening = PrayerTimeUtils.parseTimeTodayMillis("18:30", "2026-12-21")!!
        val preDawn = PrayerTimeUtils.parseTimeTodayMillis("04:15", "2026-12-21")!!
        assertFalse(PrayerTimeUtils.isNightPeriod(sampleDay, noon))
        assertTrue(PrayerTimeUtils.isNightPeriod(sampleDay, evening))
        assertTrue(PrayerTimeUtils.isNightPeriod(sampleDay, preDawn))
    }

    @Test
    fun qiblaAngle_istanbulIsSoutheast() {
        val angle = PrayerTimeUtils.calculateQiblaAngle(41.0082, 28.9784)
        assertTrue("Expected Istanbul Qibla ~151.6°, got $angle", angle in 150.0f..153.5f)
        val distance = PrayerTimeUtils.distanceToKaabaKm(41.0082, 28.9784)
        assertTrue("Expected distance ~2400 km, got $distance", distance in 2350.0..2460.0)
    }

    @Test
    fun normalizeTurkish_handlesSpecialLetters() {
        assertEquals("istanbul", PrayerTimeUtils.normalizeTurkish("İSTANBUL"))
        assertEquals("kadikoy", PrayerTimeUtils.normalizeTurkish("KADIKÖY"))
        assertEquals("sanliurfa", PrayerTimeUtils.normalizeTurkish("Şanlıurfa"))
    }

    @Test
    fun findUpcomingAlertEvents_ordersRemindersAndAutoMuteCorrectly() {
        val now = PrayerTimeUtils.parseTimeTodayMillis("15:00", "2026-12-21")!! // Monday
        val alerts = mapOf(
            PrayerType.IKINDI to com.example.data.PrayerAlertConfig(
                enabled = true,
                soundMode = com.example.data.PrayerSoundMode.VIBRATE,
                preEnabled = true,
                reminderMinutesBefore = 15,
                autoMuteEnabled = true,
                autoMuteStartMinutesBefore = 5,
                autoMuteEndMinutesAfter = 20
            ),
            PrayerType.AKSAM to com.example.data.PrayerAlertConfig(
                enabled = true,
                soundMode = com.example.data.PrayerSoundMode.BIP,
                preEnabled = true,
                reminderMinutesBefore = 30
            )
        )
        val events = PrayerTimeUtils.findUpcomingAlertEvents(sampleDay, nextDay, alerts, now)
        assertTrue(events.isNotEmpty())
        // 15:09 Ikindi pre-reminder
        assertEquals(com.example.data.ScheduledEventKind.PRE_ALERT, events[0].kind)
        assertEquals(PrayerType.IKINDI, events[0].prayerType)
        assertEquals(15, events[0].reminderMinutes)
        // 15:19 Ikindi auto-mute start
        assertEquals(com.example.data.ScheduledEventKind.AUTO_MUTE_START, events[1].kind)
        // 15:24 Ikindi exact alert
        assertEquals(com.example.data.ScheduledEventKind.EXACT_ALERT, events[2].kind)
        // 15:44 Ikindi auto-mute end
        assertEquals(com.example.data.ScheduledEventKind.AUTO_MUTE_END, events[3].kind)
        // 17:15 Aksam pre-reminder
        assertEquals(com.example.data.ScheduledEventKind.PRE_ALERT, events[4].kind)
        assertEquals(PrayerType.AKSAM, events[4].prayerType)
    }

    @Test
    fun findUpcomingAlertEvents_schedulesFridayMuteAndReminderForOgle() {
        // 2026-12-25 is a Friday
        val friday = sampleDay.copy(isoDate = "2026-12-25")
        val now = PrayerTimeUtils.parseTimeTodayMillis("12:00", "2026-12-25")!!
        val alerts = mapOf(
            PrayerType.OGLE to com.example.data.PrayerAlertConfig(
                enabled = false,
                fridayMuteEnabled = true,
                fridayMuteStartMinutesBefore = 7,
                fridayMuteEndMinutesAfter = 30,
                fridayReminderEnabled = true
            )
        )
        val events = PrayerTimeUtils.findUpcomingAlertEvents(friday, null, alerts, now)
        val kinds = events.map { it.kind }
        assertTrue(com.example.data.ScheduledEventKind.FRIDAY_MUTE_START in kinds)
        assertTrue(com.example.data.ScheduledEventKind.FRIDAY_REMINDER in kinds)
        assertTrue(com.example.data.ScheduledEventKind.FRIDAY_MUTE_END in kinds)
    }

    @Test
    fun turkishCalendarData_2026ReligiousDays_matchesDiyanetAndFixesTypo() {
        val list2026 = com.example.data.TurkishCalendarData.religiousDaysForYear(2026)
        assertEquals(17, list2026.size)
        assertEquals("Miraç Gecesi", list2026.first { it.isoDate == "2026-01-15" }.title)
        assertEquals("Ramazan Bay. 1", list2026.first { it.isoDate == "2026-03-20" }.title)
        assertEquals("Kurban Bay. 1", list2026.first { it.isoDate == "2026-05-27" }.title)
        assertEquals("Regaib Gecesi", list2026.first { it.isoDate == "2026-12-10" }.title)
    }

    @Test
    fun turkishCalendarData_2027HasTwoMiracEntries() {
        val list2027 = com.example.data.TurkishCalendarData.religiousDaysForYear(2027)
        val miracCount = list2027.count { it.title == "Miraç Gecesi" }
        assertEquals(2, miracCount)
    }

    @Test
    fun turkishCalendarData_highlightsAndOfficialHolidays_areAccurate() {
        val highlights2026 = com.example.data.TurkishCalendarData.highlightedDatesForYear(2026)
        assertTrue("2026-05-26" in highlights2026) // Arefe
        assertTrue("2026-05-27" in highlights2026) // Kurban Bay. 1
        assertTrue("2026-06-16" in highlights2026) // Hicri Yılbaşı
        assertTrue("2026-06-25" in highlights2026) // Aşure Günü
        assertFalse("2026-01-15" in highlights2026) // Miraç (not bayram band)

        val holidays2026 = com.example.data.TurkishCalendarData.officialHolidaysForYear(2026)
        assertTrue(holidays2026.any { it.isoDate == "2026-04-23" && !it.isHalfDay && !it.isReligious })
        assertTrue(holidays2026.any { it.isoDate == "2026-10-28" && it.isHalfDay })
        assertTrue(holidays2026.any { it.isoDate == "2026-03-19" && it.isHalfDay && it.isReligious })
        assertTrue(holidays2026.any { it.isoDate == "2026-05-27" && !it.isHalfDay && it.isReligious })
    }
}
