package com.example.data

import android.content.Context
import android.util.Log
import com.example.data.local.CityEntity
import com.example.data.local.DistrictEntity
import com.example.data.local.NamazDatabase
import com.example.data.local.PrayerDayEntity
import com.example.data.local.TurkeyCitiesCatalog
import com.example.data.local.UserPreferences
import com.example.data.local.UserSettings
import com.example.data.remote.AladhanApi
import com.example.data.remote.EzanVaktiApi
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

sealed class RefreshResult {
    data class Success(val source: String, val dayCount: Int) : RefreshResult()
    data class OfflineFallback(val cachedDays: Int, val message: String) : RefreshResult()
    data class Error(val message: String) : RefreshResult()
}

class PrayerRepository(
    context: Context,
    private val database: NamazDatabase = NamazDatabase.getInstance(context),
    val preferences: UserPreferences = UserPreferences(context)
) {
    private val dao = database.prayerDao()

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val ezanApi: EzanVaktiApi = Retrofit.Builder()
        .baseUrl("https://ezanvakti.emushaf.net/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(EzanVaktiApi::class.java)

    private val aladhanApi: AladhanApi = Retrofit.Builder()
        .baseUrl("https://api.aladhan.com/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(AladhanApi::class.java)

    fun observeUpcomingDays(districtId: String): Flow<List<PrayerDay>> {
        val today = PrayerTimeUtils.todayIso()
        return dao.observeUpcomingDays(districtId, today).map { list ->
            list.map { it.toDomain() }
        }
    }

    suspend fun getTodayAndTomorrow(districtId: String): Pair<PrayerDay?, PrayerDay?> =
        withContext(Dispatchers.IO) {
            val todayIso = PrayerTimeUtils.todayIso()
            val tomorrowIso = PrayerTimeUtils.tomorrowIso()
            val today = dao.getDay(districtId, todayIso)?.toDomain()
            val tomorrow = dao.getDay(districtId, tomorrowIso)?.toDomain()
            today to tomorrow
        }

    suspend fun getCities(): List<CityOption> = withContext(Dispatchers.IO) {
        val cached = dao.getCities()
        if (cached.isNotEmpty()) {
            return@withContext cached.map { entity ->
                val ref = TurkeyCitiesCatalog.findByNormalizedName(entity.name)
                CityOption(
                    id = entity.id,
                    name = PrayerTimeUtils.turkishTitleCase(entity.name),
                    nameEn = entity.nameEn,
                    lat = ref?.lat ?: 39.9334,
                    lon = ref?.lon ?: 32.8597
                )
            }.sortedBy { it.name.lowercase(Locale("tr", "TR")) }
        }

        // Try fetching live Diyanet cities list from ezanvakti.emushaf.net
        try {
            val remote = ezanApi.getTurkeyCities()
            if (remote.isNotEmpty()) {
                val entities = remote.map {
                    CityEntity(
                        id = it.sehirId,
                        name = PrayerTimeUtils.turkishTitleCase(it.sehirAdi),
                        nameEn = it.sehirAdiEn ?: it.sehirAdi
                    )
                }
                dao.insertCities(entities)
                return@withContext entities.map { entity ->
                    val ref = TurkeyCitiesCatalog.findByNormalizedName(entity.name)
                    CityOption(
                        id = entity.id,
                        name = entity.name,
                        nameEn = entity.nameEn,
                        lat = ref?.lat ?: 39.9334,
                        lon = ref?.lon ?: 32.8597
                    )
                }.sortedBy { it.name.lowercase(Locale("tr", "TR")) }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch cities from EzanVakti API, using catalog", e)
        }

        TurkeyCitiesCatalog.allProvinces
    }

    suspend fun getDistricts(city: CityOption): List<DistrictOption> = withContext(Dispatchers.IO) {
        val cached = dao.getDistricts(city.id)
        if (cached.isNotEmpty()) {
            return@withContext cached.map {
                DistrictOption(it.id, it.cityId, it.name, it.nameEn)
            }.sortedBy { it.name.lowercase(Locale("tr", "TR")) }
        }

        // Resolve real cityId if needed by matching name against live cities list
        val effectiveCityId = resolveRealCityId(city)
        try {
            val remote = ezanApi.getDistricts(effectiveCityId)
            if (remote.isNotEmpty()) {
                val entities = remote.map {
                    DistrictEntity(
                        id = it.ilceId,
                        cityId = effectiveCityId,
                        name = PrayerTimeUtils.turkishTitleCase(it.ilceAdi),
                        nameEn = it.ilceAdiEn ?: it.ilceAdi
                    )
                }
                dao.insertDistricts(entities)
                return@withContext entities.map {
                    DistrictOption(it.id, it.cityId, it.name, it.nameEn)
                }.sortedBy { it.name.lowercase(Locale("tr", "TR")) }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch districts for city ${city.name} ($effectiveCityId)", e)
        }

        // Offline fallback: single central district option so the user can still use Aladhan/cache
        listOf(
            DistrictOption(
                id = "city_${city.id}",
                cityId = city.id,
                name = "${city.name} (Merkez)",
                nameEn = city.nameEn
            )
        )
    }

    private suspend fun resolveRealCityId(city: CityOption): String {
        val cities = dao.getCities()
        if (cities.isNotEmpty()) {
            val target = PrayerTimeUtils.normalizeTurkish(city.name)
            cities.firstOrNull { PrayerTimeUtils.normalizeTurkish(it.name) == target }?.let {
                return it.id
            }
        }
        return try {
            val remote = ezanApi.getTurkeyCities()
            if (remote.isNotEmpty()) {
                dao.insertCities(
                    remote.map {
                        CityEntity(
                            id = it.sehirId,
                            name = PrayerTimeUtils.turkishTitleCase(it.sehirAdi),
                            nameEn = it.sehirAdiEn ?: it.sehirAdi
                        )
                    }
                )
                val target = PrayerTimeUtils.normalizeTurkish(city.name)
                remote.firstOrNull {
                    PrayerTimeUtils.normalizeTurkish(it.sehirAdi) == target
                }?.sehirId ?: city.id
            } else {
                city.id
            }
        } catch (_: Exception) {
            city.id
        }
    }

    /**
     * Fetches Diyanet prayer times from ezanvakti.emushaf.net first; if unavailable, falls back
     * to Aladhan API using Diyanet İşleri Başkanlığı method=13; if offline, keeps Room cache.
     */
    suspend fun refreshPrayerTimes(settings: UserSettings): RefreshResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val todayIso = PrayerTimeUtils.todayIso(now)

        // 1. Primary: ezanvakti.emushaf.net (official Diyanet mirror)
        if (!settings.districtId.startsWith("city_")) {
            try {
                val remote = ezanApi.getPrayerTimes(settings.districtId)
                if (remote.isNotEmpty()) {
                    val entities = remote.mapNotNull { dto ->
                        val iso = extractIsoDate(dto.miladiTarihUzunIso8601, dto.miladiTarihKisa)
                            ?: return@mapNotNull null
                        PrayerDayEntity(
                            districtId = settings.districtId,
                            isoDate = iso,
                            miladiUzun = dto.miladiTarihUzun ?: PrayerTimeUtils.formatTurkishDateLong(iso),
                            hicriKisa = dto.hicriTarihKisa ?: "",
                            imsak = cleanTime(dto.imsak),
                            gunes = cleanTime(dto.gunes),
                            ogle = cleanTime(dto.ogle),
                            ikindi = cleanTime(dto.ikindi),
                            aksam = cleanTime(dto.aksam),
                            yatsi = cleanTime(dto.yatsi),
                            kibleSaati = dto.kibleSaati ?: "",
                            source = "Diyanet Verisi",
                            fetchedAtMillis = now
                        )
                    }
                    if (entities.isNotEmpty()) {
                        dao.insertDays(entities)
                        val minKeepIso = "${Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.YEAR) - 1}-01-01"
                        dao.deleteOlderThan(minKeepIso)
                        preferences.setLastFetchInfo(now, "Diyanet Verisi")
                        return@withContext RefreshResult.Success("Diyanet Verisi", entities.size)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Primary EzanVakti API failed for ${settings.districtId}", e)
            }
        }

        // 2. Fallback: Aladhan API (method=13 = Diyanet İşleri Başkanlığı)
        try {
            val cal = Calendar.getInstance().apply { timeInMillis = now }
            val thisYear = cal.get(Calendar.YEAR)
            val thisMonth = cal.get(Calendar.MONTH) + 1
            val nextCal = (cal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
            val nextYear = nextCal.get(Calendar.YEAR)
            val nextMonth = nextCal.get(Calendar.MONTH) + 1

            val collected = mutableListOf<PrayerDayEntity>()
            listOf(thisYear to thisMonth, nextYear to nextMonth).forEach { (yr, mo) ->
                val resp = aladhanApi.getMonthlyCalendar(
                    year = yr,
                    month = mo,
                    latitude = settings.latitude,
                    longitude = settings.longitude,
                    method = 13
                )
                if (resp.code == 200) {
                    resp.data.forEach { d ->
                        val iso = convertDdMmYyyyToIso(d.date.gregorian.date) ?: return@forEach
                        if (iso >= todayIso) {
                            val hijriText = d.date.hijri?.let { h ->
                                "${h.day} ${turkishHijriMonth(h.month?.number)} ${h.year}"
                            } ?: ""
                            collected.add(
                                PrayerDayEntity(
                                    districtId = settings.districtId,
                                    isoDate = iso,
                                    miladiUzun = PrayerTimeUtils.formatTurkishDateLong(iso),
                                    hicriKisa = hijriText,
                                    imsak = cleanTime(d.timings.imsak ?: d.timings.fajr),
                                    gunes = cleanTime(d.timings.sunrise),
                                    ogle = cleanTime(d.timings.dhuhr),
                                    ikindi = cleanTime(d.timings.asr),
                                    aksam = cleanTime(d.timings.maghrib),
                                    yatsi = cleanTime(d.timings.isha),
                                    kibleSaati = "",
                                    source = "Diyanet Hesabı (Aladhan)",
                                    fetchedAtMillis = now
                                )
                            )
                        }
                    }
                }
            }
            if (collected.isNotEmpty()) {
                dao.insertDays(collected)
                val minKeepIso = "${Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.YEAR) - 1}-01-01"
                dao.deleteOlderThan(minKeepIso)
                preferences.setLastFetchInfo(now, "Diyanet Hesabı (Aladhan)")
                return@withContext RefreshResult.Success("Diyanet Hesabı (Aladhan)", collected.size)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Aladhan fallback API failed", e)
        }

        // 3. Offline: rely on cached Room data
        val cachedCount = dao.getAllForDistrict(settings.districtId).count { it.isoDate >= todayIso }
        return@withContext if (cachedCount > 0) {
            RefreshResult.OfflineFallback(
                cachedDays = cachedCount,
                message = "İnternet bağlantısı yok. Önbellekteki vakitler kullanılıyor."
            )
        } else {
            RefreshResult.Error("Vakitler alınamadı. Lütfen internet bağlantınızı kontrol edin.")
        }
    }

    suspend fun getYearPrayerDays(districtId: String, year: Int): List<PrayerDay> =
        withContext(Dispatchers.IO) {
            dao.getYearDays(districtId, "$year-01-01", "$year-12-31").map { it.toDomain() }
        }

    /**
     * Fetches all 12 months of prayer times for the given year using Aladhan API (method=13 =
     * Diyanet İşleri Başkanlığı), preserving any existing official "Diyanet Verisi" rows in Room.
     */
    suspend fun fetchFullYearPrayerTimes(
        settings: UserSettings,
        year: Int,
        forceRefresh: Boolean = false
    ): RefreshResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val startIso = "$year-01-01"
        val endIso = "$year-12-31"
        val existing = dao.getYearDays(settings.districtId, startIso, endIso)
        if (!forceRefresh && existing.size >= 360) {
            val sourceLabel = if (existing.any { it.source == "Diyanet Verisi" }) {
                "Diyanet Verisi + Önbellek"
            } else {
                "Diyanet Hesabı (Aladhan)"
            }
            return@withContext RefreshResult.Success(sourceLabel, existing.size)
        }

        val officialDiyanetDates = existing
            .filter { it.source == "Diyanet Verisi" }
            .map { it.isoDate }
            .toSet()

        val fetched = mutableListOf<PrayerDayEntity>()
        var succeededMonths = 0

        for (monthBatch in (1..12).chunked(4)) {
            val batchResults = coroutineScope {
                monthBatch.map { month ->
                    async {
                        try {
                            val resp = aladhanApi.getMonthlyCalendar(
                                year = year,
                                month = month,
                                latitude = settings.latitude,
                                longitude = settings.longitude,
                                method = 13
                            )
                            if (resp.code == 200 && resp.data.isNotEmpty()) {
                                val rows = resp.data.mapNotNull { d ->
                                    val iso = convertDdMmYyyyToIso(d.date.gregorian.date)
                                        ?: return@mapNotNull null
                                    if (!iso.startsWith("$year-")) return@mapNotNull null
                                    val hijriText = d.date.hijri?.let { h ->
                                        "${h.day} ${turkishHijriMonth(h.month?.number)} ${h.year}"
                                    } ?: ""
                                    PrayerDayEntity(
                                        districtId = settings.districtId,
                                        isoDate = iso,
                                        miladiUzun = PrayerTimeUtils.formatTurkishDateLong(iso),
                                        hicriKisa = hijriText,
                                        imsak = cleanTime(d.timings.imsak ?: d.timings.fajr),
                                        gunes = cleanTime(d.timings.sunrise),
                                        ogle = cleanTime(d.timings.dhuhr),
                                        ikindi = cleanTime(d.timings.asr),
                                        aksam = cleanTime(d.timings.maghrib),
                                        yatsi = cleanTime(d.timings.isha),
                                        kibleSaati = "",
                                        source = "Diyanet Hesabı (Aladhan)",
                                        fetchedAtMillis = now
                                    )
                                }
                                rows to true
                            } else {
                                emptyList<PrayerDayEntity>() to false
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "Failed to fetch Aladhan month $month/$year", e)
                            emptyList<PrayerDayEntity>() to false
                        }
                    }
                }.awaitAll()
            }
            batchResults.forEach { (rows, ok) ->
                if (ok) succeededMonths++
                fetched.addAll(rows)
            }
        }

        val toInsert = fetched.filter { it.isoDate !in officialDiyanetDates }
        if (toInsert.isNotEmpty()) {
            dao.insertDays(toInsert)
        }

        val totalAfter = dao.getYearDays(settings.districtId, startIso, endIso).size
        return@withContext when {
            succeededMonths == 12 -> {
                RefreshResult.Success("Diyanet Hesabı (Aladhan)", totalAfter)
            }
            succeededMonths > 0 -> {
                RefreshResult.OfflineFallback(
                    cachedDays = totalAfter,
                    message = "$year yılının $succeededMonths/12 ayı güncellendi. Kalan aylar için yeniden deneyin."
                )
            }
            totalAfter > 0 -> {
                RefreshResult.OfflineFallback(
                    cachedDays = totalAfter,
                    message = "İnternet bağlantısı yok. Kayıtlı $totalAfter gün gösteriliyor."
                )
            }
            else -> {
                RefreshResult.Error("$year yılı vakitleri alınamadı. İnternet bağlantınızı kontrol edin.")
            }
        }
    }

    suspend fun resolveCityAndDistrictFromCoordinates(
        lat: Double,
        lon: Double,
        geocodedCityName: String?,
        geocodedDistrictName: String?
    ): ResolvedLocation = withContext(Dispatchers.IO) {
        val allCities = getCities()
        val matchedCity = geocodedCityName?.let { geoName ->
            val target = PrayerTimeUtils.normalizeTurkish(geoName)
            allCities.firstOrNull { c ->
                val norm = PrayerTimeUtils.normalizeTurkish(c.name)
                norm == target || target.contains(norm) || norm.contains(target)
            }
        } ?: run {
            val nearest = TurkeyCitiesCatalog.findNearestProvince(lat, lon)
            allCities.firstOrNull {
                PrayerTimeUtils.normalizeTurkish(it.name) == PrayerTimeUtils.normalizeTurkish(nearest.name)
            } ?: nearest
        }

        val districts = getDistricts(matchedCity)
        val matchedDistrict = geocodedDistrictName?.let { geoDist ->
            val target = PrayerTimeUtils.normalizeTurkish(geoDist)
            districts.firstOrNull { d ->
                val norm = PrayerTimeUtils.normalizeTurkish(d.name)
                norm == target || norm.contains(target) || target.contains(norm)
            }
        } ?: districts.firstOrNull {
            PrayerTimeUtils.normalizeTurkish(it.name) == PrayerTimeUtils.normalizeTurkish(matchedCity.name)
        } ?: districts.first()

        ResolvedLocation(
            city = matchedCity.copy(lat = lat, lon = lon),
            district = matchedDistrict
        )
    }

    data class ResolvedLocation(
        val city: CityOption,
        val district: DistrictOption
    )

    private fun cleanTime(raw: String): String {
        return raw.trim().substringBefore(" ").take(5)
    }

    private fun extractIsoDate(iso8601: String?, ddMmYyyyDot: String?): String? {
        if (!iso8601.isNullOrBlank() && iso8601.length >= 10) {
            val candidate = iso8601.substring(0, 10)
            if (Regex("""\d{4}-\d{2}-\d{2}""").matches(candidate)) {
                return candidate
            }
        }
        if (!ddMmYyyyDot.isNullOrBlank()) {
            return try {
                val parser = SimpleDateFormat("dd.MM.yyyy", Locale.US)
                val out = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val d = parser.parse(ddMmYyyyDot.trim()) ?: return null
                out.format(d)
            } catch (_: Exception) {
                null
            }
        }
        return null
    }

    private fun convertDdMmYyyyToIso(raw: String): String? {
        val parts = raw.trim().split("-")
        if (parts.size != 3) return null
        return "${parts[2]}-${parts[1]}-${parts[0]}"
    }

    private fun turkishHijriMonth(number: Int?): String = when (number) {
        1 -> "Muharrem"
        2 -> "Safer"
        3 -> "Rebiülevvel"
        4 -> "Rebiülahir"
        5 -> "Cemaziyelevvel"
        6 -> "Cemaziyelahir"
        7 -> "Recep"
        8 -> "Şaban"
        9 -> "Ramazan"
        10 -> "Şevval"
        11 -> "Zilkade"
        12 -> "Zilhicce"
        else -> ""
    }

    companion object {
        private const val TAG = "PrayerRepository"
    }
}
