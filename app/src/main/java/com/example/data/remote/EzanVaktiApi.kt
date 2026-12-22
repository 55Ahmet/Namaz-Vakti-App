package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path

@JsonClass(generateAdapter = true)
data class EzanCityDto(
    @Json(name = "SehirAdi") val sehirAdi: String,
    @Json(name = "SehirAdiEn") val sehirAdiEn: String?,
    @Json(name = "SehirID") val sehirId: String
)

@JsonClass(generateAdapter = true)
data class EzanDistrictDto(
    @Json(name = "IlceAdi") val ilceAdi: String,
    @Json(name = "IlceAdiEn") val ilceAdiEn: String?,
    @Json(name = "IlceID") val ilceId: String
)

@JsonClass(generateAdapter = true)
data class EzanPrayerDto(
    @Json(name = "Imsak") val imsak: String,
    @Json(name = "Gunes") val gunes: String,
    @Json(name = "Ogle") val ogle: String,
    @Json(name = "Ikindi") val ikindi: String,
    @Json(name = "Aksam") val aksam: String,
    @Json(name = "Yatsi") val yatsi: String,
    @Json(name = "KibleSaati") val kibleSaati: String? = null,
    @Json(name = "HicriTarihKisa") val hicriTarihKisa: String? = null,
    @Json(name = "HicriTarihUzun") val hicriTarihUzun: String? = null,
    @Json(name = "MiladiTarihKisa") val miladiTarihKisa: String? = null,
    @Json(name = "MiladiTarihUzun") val miladiTarihUzun: String? = null,
    @Json(name = "MiladiTarihUzunIso8601") val miladiTarihUzunIso8601: String? = null
)

interface EzanVaktiApi {
    // Turkey UlkeID = 2
    @GET("sehirler/2")
    suspend fun getTurkeyCities(): List<EzanCityDto>

    @GET("ilceler/{cityId}")
    suspend fun getDistricts(@Path("cityId") cityId: String): List<EzanDistrictDto>

    @GET("vakitler/{districtId}")
    suspend fun getPrayerTimes(@Path("districtId") districtId: String): List<EzanPrayerDto>
}
