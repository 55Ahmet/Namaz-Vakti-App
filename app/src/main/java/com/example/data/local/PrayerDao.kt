package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerDao {

    @Query("SELECT * FROM prayer_days WHERE districtId = :districtId AND isoDate >= :fromIso ORDER BY isoDate ASC LIMIT 35")
    fun observeUpcomingDays(districtId: String, fromIso: String): Flow<List<PrayerDayEntity>>

    @Query("SELECT * FROM prayer_days WHERE districtId = :districtId AND isoDate = :isoDate LIMIT 1")
    suspend fun getDay(districtId: String, isoDate: String): PrayerDayEntity?

    @Query("SELECT * FROM prayer_days WHERE districtId = :districtId ORDER BY isoDate ASC")
    suspend fun getAllForDistrict(districtId: String): List<PrayerDayEntity>

    @Query("SELECT * FROM prayer_days WHERE districtId = :districtId AND isoDate BETWEEN :startIso AND :endIso ORDER BY isoDate ASC")
    fun observeYearDays(districtId: String, startIso: String, endIso: String): Flow<List<PrayerDayEntity>>

    @Query("SELECT * FROM prayer_days WHERE districtId = :districtId AND isoDate BETWEEN :startIso AND :endIso ORDER BY isoDate ASC")
    suspend fun getYearDays(districtId: String, startIso: String, endIso: String): List<PrayerDayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDays(days: List<PrayerDayEntity>)

    @Query("DELETE FROM prayer_days WHERE isoDate < :cutoffIso")
    suspend fun deleteOlderThan(cutoffIso: String)

    @Query("SELECT * FROM cities ORDER BY name ASC")
    fun observeCities(): Flow<List<CityEntity>>

    @Query("SELECT * FROM cities ORDER BY name ASC")
    suspend fun getCities(): List<CityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCities(cities: List<CityEntity>)

    @Query("SELECT * FROM districts WHERE cityId = :cityId ORDER BY name ASC")
    fun observeDistricts(cityId: String): Flow<List<DistrictEntity>>

    @Query("SELECT * FROM districts WHERE cityId = :cityId ORDER BY name ASC")
    suspend fun getDistricts(cityId: String): List<DistrictEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDistricts(districts: List<DistrictEntity>)
}
