package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class AladhanCalendarResponse(
    @Json(name = "code") val code: Int,
    @Json(name = "data") val data: List<AladhanDayData>
)

@JsonClass(generateAdapter = true)
data class AladhanDayData(
    @Json(name = "timings") val timings: AladhanTimings,
    @Json(name = "date") val date: AladhanDate
)

@JsonClass(generateAdapter = true)
data class AladhanTimings(
    @Json(name = "Fajr") val fajr: String,
    @Json(name = "Sunrise") val sunrise: String,
    @Json(name = "Dhuhr") val dhuhr: String,
    @Json(name = "Asr") val asr: String,
    @Json(name = "Maghrib") val maghrib: String,
    @Json(name = "Isha") val isha: String,
    @Json(name = "Imsak") val imsak: String? = null
)

@JsonClass(generateAdapter = true)
data class AladhanDate(
    @Json(name = "gregorian") val gregorian: AladhanGregorian,
    @Json(name = "hijri") val hijri: AladhanHijri? = null
)

@JsonClass(generateAdapter = true)
data class AladhanGregorian(
    @Json(name = "date") val date: String // DD-MM-YYYY
)

@JsonClass(generateAdapter = true)
data class AladhanHijri(
    @Json(name = "day") val day: String,
    @Json(name = "month") val month: AladhanHijriMonth?,
    @Json(name = "year") val year: String
)

@JsonClass(generateAdapter = true)
data class AladhanHijriMonth(
    @Json(name = "number") val number: Int,
    @Json(name = "en") val en: String?
)

interface AladhanApi {
    /**
     * method=13 corresponds to Diyanet İşleri Başkanlığı, Turkey.
     */
    @GET("v1/calendar/{year}/{month}")
    suspend fun getMonthlyCalendar(
        @Path("year") year: Int,
        @Path("month") month: Int,
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int = 13
    ): AladhanCalendarResponse
}
