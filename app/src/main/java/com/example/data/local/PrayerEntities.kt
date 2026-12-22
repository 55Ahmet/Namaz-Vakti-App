package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(
    tableName = "prayer_days",
    primaryKeys = ["districtId", "isoDate"]
)
data class PrayerDayEntity(
    val districtId: String,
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
    val source: String,
    val fetchedAtMillis: Long
)

@Entity(tableName = "cities")
data class CityEntity(
    @PrimaryKey val id: String,
    val name: String,
    val nameEn: String
)

@Entity(tableName = "districts")
data class DistrictEntity(
    @PrimaryKey val id: String,
    val cityId: String,
    val name: String,
    val nameEn: String
)
