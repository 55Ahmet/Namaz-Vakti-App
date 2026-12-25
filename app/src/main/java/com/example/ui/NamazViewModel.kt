package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppThemeMode
import com.example.data.CityOption
import com.example.data.DistrictOption
import com.example.data.PrayerDay
import com.example.data.PrayerRepository
import com.example.data.PrayerTimeUtils
import com.example.data.RefreshResult
import com.example.data.WidgetThemeMode
import com.example.data.local.TurkeyCitiesCatalog
import com.example.data.local.UserSettings
import com.example.location.GpsLocationHelper
import com.example.notifications.OngoingPrayerNotification
import com.example.notifications.PrayerAlarmScheduler
import com.example.notifications.PrayerAudioHelper
import com.example.notifications.PrayerNotificationHelper
import com.example.widget.NamazWidgetUpdater
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class NamazUiState(
    val settings: UserSettings = UserSettings(),
    val upcomingDays: List<PrayerDay> = emptyList(),
    val isRefreshing: Boolean = false,
    val isDetectingGps: Boolean = false,
    val isOfflineFallback: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val cities: List<CityOption> = TurkeyCitiesCatalog.allProvinces,
    val districts: List<DistrictOption> = emptyList(),
    val isLoadingDistricts: Boolean = false,
    val selectedPickerCity: CityOption? = null,
    val selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val yearlyDays: List<PrayerDay> = emptyList(),
    val isLoadingYear: Boolean = false,
    val yearError: String? = null,
    val yearStatusMessage: String? = null,
    val yearSourceInfo: String? = null
) {
    val today: PrayerDay?
        get() {
            val todayIso = PrayerTimeUtils.todayIso()
            return upcomingDays.firstOrNull { it.isoDate == todayIso } ?: upcomingDays.firstOrNull()
        }

    val tomorrow: PrayerDay?
        get() {
            val tomorrowIso = PrayerTimeUtils.tomorrowIso()
            return upcomingDays.firstOrNull { it.isoDate == tomorrowIso }
        }
}

class NamazViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = PrayerRepository(appContext)

    private val _uiState = MutableStateFlow(NamazUiState())
    val uiState: StateFlow<NamazUiState> = _uiState.asStateFlow()

    private var daysObserverJob: Job? = null
    private var yearLoadJob: Job? = null
    private var initialRefreshDone = false

    init {
        viewModelScope.launch {
            repository.preferences.settingsFlow.collectLatest { settings ->
                val districtChanged = _uiState.value.settings.districtId != settings.districtId
                _uiState.update { it.copy(settings = settings) }

                if (daysObserverJob == null || districtChanged) {
                    observeDaysForDistrict(settings.districtId)
                    if (districtChanged && _uiState.value.yearlyDays.isNotEmpty()) {
                        loadYearPrayerTimes(_uiState.value.selectedYear, forceRefresh = false)
                    }
                }

                if (!initialRefreshDone) {
                    initialRefreshDone = true
                    val isStale = System.currentTimeMillis() - settings.lastUpdatedMillis > 12 * 3600_000L
                    val (todayCached, _) = repository.getTodayAndTomorrow(settings.districtId)
                    if (todayCached == null || isStale) {
                        refreshPrayerTimes(silentIfCached = todayCached != null)
                    } else {
                        NamazWidgetUpdater.updateAllWidgets(appContext)
                        OngoingPrayerNotification.refresh(appContext)
                        PrayerAlarmScheduler.scheduleNext(appContext)
                    }
                }
            }
        }
        viewModelScope.launch {
            val list = repository.getCities()
            _uiState.update { it.copy(cities = list) }
        }
    }

    private fun observeDaysForDistrict(districtId: String) {
        daysObserverJob?.cancel()
        daysObserverJob = viewModelScope.launch {
            repository.observeUpcomingDays(districtId).collectLatest { days ->
                _uiState.update { it.copy(upcomingDays = days) }
            }
        }
    }

    fun refreshPrayerTimes(silentIfCached: Boolean = false) {
        if (_uiState.value.isRefreshing) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRefreshing = true,
                    errorMessage = null,
                    statusMessage = if (silentIfCached) it.statusMessage else null
                )
            }
            val currentSettings = repository.preferences.current()
            when (val result = repository.refreshPrayerTimes(currentSettings)) {
                is RefreshResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            isOfflineFallback = false,
                            errorMessage = null,
                            statusMessage = if (silentIfCached) null else "Vakitler güncellendi (${result.source})."
                        )
                    }
                    NamazWidgetUpdater.updateAllWidgets(appContext)
                    OngoingPrayerNotification.refresh(appContext)
                    PrayerAlarmScheduler.scheduleNext(appContext)
                }

                is RefreshResult.OfflineFallback -> {
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            isOfflineFallback = true,
                            errorMessage = null,
                            statusMessage = result.message
                        )
                    }
                    NamazWidgetUpdater.updateAllWidgets(appContext)
                    OngoingPrayerNotification.refresh(appContext)
                    PrayerAlarmScheduler.scheduleNext(appContext)
                }

                is RefreshResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            isOfflineFallback = true,
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }

    fun loadCitiesForPicker() {
        viewModelScope.launch {
            val cities = repository.getCities()
            _uiState.update { it.copy(cities = cities, selectedPickerCity = null, districts = emptyList()) }
        }
    }

    fun selectCityInPicker(city: CityOption) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(selectedPickerCity = city, isLoadingDistricts = true, districts = emptyList())
            }
            val list = repository.getDistricts(city)
            _uiState.update { it.copy(districts = list, isLoadingDistricts = false) }
        }
    }

    fun clearSelectedPickerCity() {
        _uiState.update { it.copy(selectedPickerCity = null, districts = emptyList()) }
    }

    fun applyManualLocation(city: CityOption, district: DistrictOption) {
        viewModelScope.launch {
            repository.preferences.saveLocation(
                cityId = district.cityId,
                cityName = city.name,
                districtId = district.id,
                districtName = district.name,
                latitude = city.lat,
                longitude = city.lon
            )
            _uiState.update {
                it.copy(
                    selectedPickerCity = null,
                    districts = emptyList(),
                    statusMessage = "${city.name} · ${district.name} seçildi."
                )
            }
            refreshPrayerTimes(silentIfCached = false)
        }
    }

    fun detectLocationWithGps() {
        if (_uiState.value.isDetectingGps) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDetectingGps = true, errorMessage = null) }
            val location = GpsLocationHelper.getCurrentLocation(appContext)
            if (location == null) {
                _uiState.update {
                    it.copy(
                        isDetectingGps = false,
                        errorMessage = "GPS konumu alınamadı. Konum servislerinin açık olduğundan emin olun veya manuel seçim yapın."
                    )
                }
                return@launch
            }
            val geocoded = GpsLocationHelper.reverseGeocode(appContext, location)
            val resolved = repository.resolveCityAndDistrictFromCoordinates(
                lat = geocoded.latitude,
                lon = geocoded.longitude,
                geocodedCityName = geocoded.cityName,
                geocodedDistrictName = geocoded.districtName
            )
            repository.preferences.saveLocation(
                cityId = resolved.district.cityId,
                cityName = resolved.city.name,
                districtId = resolved.district.id,
                districtName = resolved.district.name,
                latitude = resolved.city.lat,
                longitude = resolved.city.lon
            )
            _uiState.update {
                it.copy(
                    isDetectingGps = false,
                    statusMessage = "Konum bulundu: ${resolved.city.name} · ${resolved.district.name}"
                )
            }
            refreshPrayerTimes(silentIfCached = false)
        }
    }

    fun setAppTheme(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.preferences.setAppTheme(mode)
        }
    }

    fun setAutoNightTheme(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setAutoNightTheme(enabled)
        }
    }

    fun setWidgetTheme(mode: WidgetThemeMode) {
        viewModelScope.launch {
            repository.preferences.setWidgetTheme(mode)
            if (mode == WidgetThemeMode.TRANSPARENT &&
                _uiState.value.settings.widgetTransparencyPercent < 40
            ) {
                repository.preferences.setWidgetTransparencyPercent(75)
            }
            NamazWidgetUpdater.updateAllWidgets(appContext)
        }
    }

    fun setWidgetTransparencyPercent(percent: Int) {
        viewModelScope.launch {
            repository.preferences.setWidgetTransparencyPercent(percent)
            NamazWidgetUpdater.updateAllWidgets(appContext)
        }
    }

    fun setWidgetAutoNightTheme(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setWidgetAutoNightTheme(enabled)
            NamazWidgetUpdater.updateAllWidgets(appContext)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setNotificationsEnabled(enabled)
            // Keep scheduling so home screen widgets still refresh at exact prayer transitions
            PrayerAlarmScheduler.scheduleNext(appContext)
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setSoundEnabled(enabled)
            PrayerAlarmScheduler.scheduleNext(appContext)
        }
    }

    fun setOngoingNotificationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setOngoingNotificationEnabled(enabled)
            if (enabled) {
                OngoingPrayerNotification.refresh(appContext)
            } else {
                OngoingPrayerNotification.cancel(appContext)
            }
            PrayerAlarmScheduler.scheduleNext(appContext)
        }
    }

    fun savePrayerAlert(
        type: com.example.data.PrayerType,
        config: com.example.data.PrayerAlertConfig,
        showToast: Boolean = false
    ) {
        viewModelScope.launch {
            repository.preferences.savePrayerAlert(type, config)
            PrayerAlarmScheduler.scheduleNext(appContext)
            if (showToast) {
                _uiState.update { it.copy(statusMessage = "${type.turkishName} uyarım ayarları kaydedildi.") }
            }
        }
    }

    fun playTestBeep() {
        PrayerNotificationHelper.playPreviewBeep(appContext)
    }

    fun sendTestPrayerAlert(
        type: com.example.data.PrayerType,
        timeText: String,
        config: com.example.data.PrayerAlertConfig
    ) {
        val state = _uiState.value
        val isRem = !config.enabled && config.preEnabled
        val mode = if (isRem) config.preSoundMode else config.soundMode
        val vol = if (isRem) config.preVolume else config.volume
        val uri = if (isRem) config.preAudioUri else config.audioUri

        PrayerNotificationHelper.showPrayerNotification(
            context = appContext,
            prayerName = type.turkishName,
            prayerTime = timeText,
            locationLabel = "${state.settings.districtName}, ${state.settings.cityName}",
            soundMode = mode,
            isReminder = isRem,
            reminderMinutes = config.reminderMinutesBefore,
            playAudioManually = true,
            notificationId = 9000 + type.ordinal
        )
        PrayerAudioHelper.playAlert(
            context = appContext,
            soundMode = mode,
            volumePercent = vol,
            customAudioUri = uri,
            overrideSilentMode = config.overrideSilentMode
        )
    }

    fun sendTestNotification() {
        val state = _uiState.value
        val next = state.today?.let { PrayerTimeUtils.computeNextPrayer(it, state.tomorrow) }
        val mode = if (state.settings.soundEnabled) {
            com.example.data.PrayerSoundMode.BIP
        } else {
            com.example.data.PrayerSoundMode.VIBRATE
        }
        PrayerNotificationHelper.showPrayerNotification(
            context = appContext,
            prayerName = next?.type?.turkishName ?: "Akşam",
            prayerTime = next?.timeText ?: "18:30",
            locationLabel = "${state.settings.districtName}, ${state.settings.cityName}",
            soundMode = mode,
            playAudioManually = true,
            notificationId = 9999
        )
        PrayerAudioHelper.playAlert(
            context = appContext,
            soundMode = mode,
            volumePercent = 80,
            customAudioUri = "",
            overrideSilentMode = false
        )
    }

    fun loadYearPrayerTimes(year: Int, forceRefresh: Boolean = false) {
        yearLoadJob?.cancel()
        yearLoadJob = viewModelScope.launch {
            val currentSettings = repository.preferences.current()
            val cached = repository.getYearPrayerDays(currentSettings.districtId, year)
            _uiState.update {
                it.copy(
                    selectedYear = year,
                    yearlyDays = cached,
                    yearError = null,
                    yearStatusMessage = null,
                    isLoadingYear = forceRefresh || cached.size < 360
                )
            }

            if (!forceRefresh && cached.size >= 360) {
                val label = if (cached.any { it.source == "Diyanet Verisi" }) {
                    "Diyanet Verisi + Önbellek"
                } else {
                    "Diyanet Hesabı (Önbellek)"
                }
                _uiState.update {
                    it.copy(isLoadingYear = false, yearSourceInfo = label)
                }
                return@launch
            }

            when (val result = repository.fetchFullYearPrayerTimes(currentSettings, year, forceRefresh)) {
                is RefreshResult.Success -> {
                    val reloaded = repository.getYearPrayerDays(currentSettings.districtId, year)
                    _uiState.update {
                        it.copy(
                            yearlyDays = reloaded,
                            isLoadingYear = false,
                            yearError = null,
                            yearStatusMessage = null,
                            yearSourceInfo = result.source
                        )
                    }
                }

                is RefreshResult.OfflineFallback -> {
                    val reloaded = repository.getYearPrayerDays(currentSettings.districtId, year)
                    _uiState.update {
                        it.copy(
                            yearlyDays = reloaded,
                            isLoadingYear = false,
                            yearError = null,
                            yearStatusMessage = result.message
                        )
                    }
                }

                is RefreshResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoadingYear = false,
                            yearError = result.message
                        )
                    }
                }
            }
        }
    }

    fun consumeMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }
}
