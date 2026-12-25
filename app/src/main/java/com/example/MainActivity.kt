package com.example

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CompassCalibration
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.CompassCalibration
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.PrayerTimeUtils
import com.example.data.PrayerType
import com.example.location.GpsLocationHelper
import com.example.ui.NamazViewModel
import com.example.ui.screens.ExploreHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LocationPickerSheet
import com.example.ui.screens.OfficialHolidaysScreen
import com.example.ui.screens.PrayerAlertSettingsScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.ReligiousDaysScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WidgetStudioScreen
import com.example.ui.screens.YearlyPrayerTimesScreen
import com.example.ui.theme.NamazVaktiTheme
import kotlinx.coroutines.launch

enum class AppTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("home", R.string.nav_prayers, Icons.Rounded.Schedule, Icons.Outlined.Schedule, "tab_prayers"),
    QIBLA("qibla", R.string.nav_qibla, Icons.Rounded.CompassCalibration, Icons.Outlined.CompassCalibration, "tab_qibla"),
    WIDGETS("widgets", R.string.nav_widgets, Icons.Rounded.Widgets, Icons.Outlined.Widgets, "tab_widgets"),
    EXPLORE("explore", R.string.nav_explore, Icons.Rounded.Explore, Icons.Outlined.Explore, "tab_explore"),
    SETTINGS("settings", R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "tab_settings")
}

enum class ExplorePage {
    HUB, YEARLY, RELIGIOUS, HOLIDAYS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NamazVaktiRoot()
        }
    }
}

@Composable
private fun NamazVaktiRoot(vm: NamazViewModel = viewModel()) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var activeExplorePage by rememberSaveable { mutableStateOf(ExplorePage.HUB) }
    var showLocationSheet by rememberSaveable { mutableStateOf(false) }
    var editingPrayerTypeName by rememberSaveable { mutableStateOf<String?>(null) }
    var editingPrayerTime by rememberSaveable { mutableStateOf("") }

    val editingPrayerType = editingPrayerTypeName?.let {
        runCatching { PrayerType.valueOf(it) }.getOrNull()
    }

    val autoNightActive = remember(uiState.settings.autoNightTheme, uiState.today) {
        uiState.settings.autoNightTheme && PrayerTimeUtils.isNightPeriod(uiState.today)
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (granted) {
            vm.detectLocationWithGps()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Konum izni verilmedi. Şehri listeden manuel seçebilirsiniz.")
            }
        }
    }

    fun triggerGpsFlow() {
        if (GpsLocationHelper.hasLocationPermission(context)) {
            vm.detectLocationWithGps()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(uiState.statusMessage, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.consumeMessages()
        }
    }

    NamazVaktiTheme(
        themeMode = uiState.settings.appTheme,
        autoNightActive = autoNightActive
    ) {
        if (editingPrayerType != null) {
            PrayerAlertSettingsScreen(
                prayerType = editingPrayerType,
                prayerTimeText = editingPrayerTime,
                initialConfig = uiState.settings.alertFor(editingPrayerType),
                onUpdateConfig = { updated -> vm.savePrayerAlert(editingPrayerType, updated) },
                onTestAlert = { cfg -> vm.sendTestPrayerAlert(editingPrayerType, editingPrayerTime, cfg) },
                onBack = { editingPrayerTypeName = null }
            )
            return@NamazVaktiTheme
        }

        BackHandler(enabled = activeTab != AppTab.HOME && !(activeTab == AppTab.EXPLORE && activeExplorePage != ExplorePage.HUB)) {
            activeTab = AppTab.HOME
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            if (useRail) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = tab == activeTab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (tab == AppTab.EXPLORE && activeTab == AppTab.EXPLORE) {
                                            activeExplorePage = ExplorePage.HUB
                                        }
                                        activeTab = tab
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }

                        Box(
                            contentAlignment = Alignment.TopCenter,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            ActiveTabContent(
                                tab = activeTab,
                                activeExplorePage = activeExplorePage,
                                onExplorePageChange = { page ->
                                    activeExplorePage = page
                                    if (page == ExplorePage.YEARLY) {
                                        vm.loadYearPrayerTimes(uiState.selectedYear)
                                    }
                                },
                                uiState = uiState,
                                onOpenLocationPicker = {
                                    vm.loadCitiesForPicker()
                                    showLocationSheet = true
                                },
                                onRequestGps = { triggerGpsFlow() },
                                onRefresh = { vm.refreshPrayerTimes() },
                                onOpenPrayerAlertSettings = { type, timeText ->
                                    editingPrayerTime = timeText
                                    editingPrayerTypeName = type.name
                                },
                                vm = vm,
                                onShowMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                        }
                    }
                }
            } else {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = tab == activeTab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (tab == AppTab.EXPLORE && activeTab == AppTab.EXPLORE) {
                                            activeExplorePage = ExplorePage.HUB
                                        }
                                        activeTab = tab
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            maxLines = 1
                                        )
                                    },
                                    alwaysShowLabel = true,
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        ActiveTabContent(
                            tab = activeTab,
                            activeExplorePage = activeExplorePage,
                            onExplorePageChange = { page ->
                                activeExplorePage = page
                                if (page == ExplorePage.YEARLY) {
                                    vm.loadYearPrayerTimes(uiState.selectedYear)
                                }
                            },
                            uiState = uiState,
                            onOpenLocationPicker = {
                                vm.loadCitiesForPicker()
                                showLocationSheet = true
                            },
                            onRequestGps = { triggerGpsFlow() },
                            onRefresh = { vm.refreshPrayerTimes() },
                            onOpenPrayerAlertSettings = { type, timeText ->
                                editingPrayerTime = timeText
                                editingPrayerTypeName = type.name
                            },
                            vm = vm,
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }
                }
            }
        }

        if (showLocationSheet) {
            LocationPickerSheet(
                cities = uiState.cities,
                selectedCity = uiState.selectedPickerCity,
                districts = uiState.districts,
                isLoadingDistricts = uiState.isLoadingDistricts,
                isDetectingGps = uiState.isDetectingGps,
                currentCityName = uiState.settings.cityName,
                currentDistrictName = uiState.settings.districtName,
                onSelectCity = { vm.selectCityInPicker(it) },
                onBackToCities = { vm.clearSelectedPickerCity() },
                onSelectDistrict = { city, district -> vm.applyManualLocation(city, district) },
                onUseGps = { triggerGpsFlow() },
                onDismiss = { showLocationSheet = false }
            )
        }
    }
}

@Composable
private fun ActiveTabContent(
    tab: AppTab,
    activeExplorePage: ExplorePage,
    onExplorePageChange: (ExplorePage) -> Unit,
    uiState: com.example.ui.NamazUiState,
    onOpenLocationPicker: () -> Unit,
    onRequestGps: () -> Unit,
    onRefresh: () -> Unit,
    onOpenPrayerAlertSettings: (PrayerType, String) -> Unit,
    vm: NamazViewModel,
    onShowMessage: (String) -> Unit
) {
    when (tab) {
        AppTab.HOME -> HomeScreen(
            uiState = uiState,
            onOpenLocationPicker = onOpenLocationPicker,
            onRequestGps = onRequestGps,
            onRefresh = onRefresh,
            onOpenPrayerAlertSettings = onOpenPrayerAlertSettings
        )

        AppTab.QIBLA -> QiblaScreen(
            cityName = uiState.settings.cityName,
            districtName = uiState.settings.districtName,
            latitude = uiState.settings.latitude,
            longitude = uiState.settings.longitude
        )

        AppTab.WIDGETS -> WidgetStudioScreen(
            uiState = uiState,
            onSelectWidgetTheme = { vm.setWidgetTheme(it) },
            onChangeWidgetTransparency = { vm.setWidgetTransparencyPercent(it) },
            onToggleWidgetAutoNight = { vm.setWidgetAutoNightTheme(it) },
            onShowMessage = onShowMessage
        )

        AppTab.EXPLORE -> when (activeExplorePage) {
            ExplorePage.HUB -> ExploreHubScreen(
                cityName = uiState.settings.cityName,
                districtName = uiState.settings.districtName,
                onOpenYearlyTimes = { onExplorePageChange(ExplorePage.YEARLY) },
                onOpenReligiousDays = { onExplorePageChange(ExplorePage.RELIGIOUS) },
                onOpenOfficialHolidays = { onExplorePageChange(ExplorePage.HOLIDAYS) }
            )

            ExplorePage.YEARLY -> YearlyPrayerTimesScreen(
                cityName = uiState.settings.cityName,
                districtName = uiState.settings.districtName,
                selectedYear = uiState.selectedYear,
                yearlyDays = uiState.yearlyDays,
                isLoading = uiState.isLoadingYear,
                errorMessage = uiState.yearError,
                statusMessage = uiState.yearStatusMessage,
                onChangeYear = { vm.loadYearPrayerTimes(it) },
                onRefreshYear = { vm.loadYearPrayerTimes(uiState.selectedYear, forceRefresh = true) },
                onBack = { onExplorePageChange(ExplorePage.HUB) }
            )

            ExplorePage.RELIGIOUS -> ReligiousDaysScreen(
                onBack = { onExplorePageChange(ExplorePage.HUB) }
            )

            ExplorePage.HOLIDAYS -> OfficialHolidaysScreen(
                onBack = { onExplorePageChange(ExplorePage.HUB) }
            )
        }

        AppTab.SETTINGS -> SettingsScreen(
            uiState = uiState,
            onSelectAppTheme = { vm.setAppTheme(it) },
            onToggleAutoNight = { vm.setAutoNightTheme(it) },
            onToggleOngoingNotification = { vm.setOngoingNotificationEnabled(it) },
            onOpenLocationPicker = onOpenLocationPicker,
            onShowMessage = onShowMessage
        )
    }
}
