package com.abusaeedbd.masjidmode.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abusaeedbd.masjidmode.data.AppContainer
import com.abusaeedbd.masjidmode.data.local.entity.MosqueEntity
import com.abusaeedbd.masjidmode.data.local.entity.PrayerScheduleEntity
import com.abusaeedbd.masjidmode.data.preferences.UserSettings
import com.abusaeedbd.masjidmode.domain.prayer.AsrMethod
import com.abusaeedbd.masjidmode.domain.prayer.PrayerCalculationMethod
import com.abusaeedbd.masjidmode.feature.activity.ActivityScreen
import com.abusaeedbd.masjidmode.feature.active.ActiveSessionScreen
import com.abusaeedbd.masjidmode.feature.health.AutomationHealthScreen
import com.abusaeedbd.masjidmode.feature.home.HomeScreen
import com.abusaeedbd.masjidmode.feature.mosque.MosquesScreen
import com.abusaeedbd.masjidmode.feature.prayer.PrayerScreen
import com.abusaeedbd.masjidmode.feature.settings.SettingsScreen
import com.abusaeedbd.masjidmode.ui.theme.MasjidModeTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.time.LocalDate
import java.time.ZoneId

private data class MainTab(
    val page: AppPage,
    val label: String,
    val icon: ImageVector
)

@Composable
fun MasjidModeApp(container: AppContainer) {
    var page by rememberSaveable { mutableStateOf(AppPage.HOME) }
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsState(initial = UserSettings())
    val context = LocalContext.current
    var locationStatus by rememberSaveable { mutableStateOf("") }
    val today by produceState(initialValue = LocalDate.now()) {
        while (true) {
            value = LocalDate.now()
            delay(60_000L)
        }
    }
    val dateScheduleFlow = androidx.compose.runtime.remember(today) {
        container.prayerSchedules.observeForDate(today)
    }
    val prayerRows by dateScheduleFlow.collectAsState(initial = emptyList())
    val mosqueRows by container.mosques.mosques.collectAsState(initial = emptyList())
    val activeSessionRows by container.sessions.activeSessions.collectAsState(initial = emptyList())
    val recentEventRows by container.sessions.recentEvents.collectAsState(initial = emptyList())

    LaunchedEffect(Unit) {
        container.prayerSchedules.ensureDefaultSchedules()
    }

    LaunchedEffect(
        settings.latitude,
        settings.longitude,
        settings.timezoneId,
        settings.calculationMethod,
        settings.asrMethod,
        today
    ) {
        val latitude = settings.latitude
        val longitude = settings.longitude
        if (latitude != null && longitude != null) {
            container.prayerSchedules.ensureDefaultSchedules()
            runCatching {
                withContext(Dispatchers.Default) {
                    container.prayerTimeCalculator.calculate(
                        latitude = latitude,
                        longitude = longitude,
                        date = today,
                        timezoneId = settings.timezoneId,
                        method = PrayerCalculationMethod.valueOf(settings.calculationMethod),
                        asrMethod = AsrMethod.valueOf(settings.asrMethod)
                    )
                }
            }.onSuccess { calculated ->
                container.prayerSchedules.saveCalculatedTimes(today, calculated)
            }
        }
    }

    LaunchedEffect(
        settings.prayerAutomationEnabled,
        settings.autoRestoreEnabled,
        settings.latitude,
        settings.longitude,
        settings.timezoneId,
        settings.calculationMethod,
        settings.asrMethod,
        today
    ) {
        runCatching { container.prayerAutomationPlanner.rebuildNextDays() }
    }

    val saveCurrentLocation: suspend () -> Unit = {
        val location = container.locationProvider.currentLocation()
        container.settings.updateLocation(
            latitude = location.latitude,
            longitude = location.longitude,
            timezoneId = ZoneId.systemDefault().id
        )
        locationStatus = String.format(Locale.ENGLISH, "Location saved: %.4f, %.4f", location.latitude, location.longitude)
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                runCatching { saveCurrentLocation() }
                    .onFailure { locationStatus = it.message ?: "Unable to read location." }
            }
        } else {
            locationStatus = uiText(isBangla = settings.language == "bn", english = "Location permission was not granted.", bangla = "লোকেশন অনুমতি দেওয়া হয়নি।")
        }
    }

    val requestCurrentLocation: () -> Unit = {
        val hasFine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            scope.launch {
                runCatching { saveCurrentLocation() }
                    .onFailure { locationStatus = it.message ?: "Unable to read location." }
            }
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
        Unit
    }

    val isBangla = settings.language == "bn"
    val schedules = prayerRows.map { it.toUiModel() }
    val mosques = mosqueRows.map {
        MosqueUi(
            id = it.id,
            name = it.name,
            address = it.address.orEmpty(),
            detectionMethod = it.detectionMethod
        )
    }

    val tabs = listOf(
        MainTab(AppPage.HOME, uiText(isBangla, "Home", "হোম"), Icons.Filled.Home),
        MainTab(AppPage.PRAYER, uiText(isBangla, "Prayer", "নামাজ"), Icons.Filled.AccessTime),
        MainTab(AppPage.MOSQUES, uiText(isBangla, "Mosques", "মসজিদ"), Icons.Filled.LocationOn),
        MainTab(AppPage.ACTIVITY, uiText(isBangla, "History", "ইতিহাস"), Icons.Filled.History)
    )
    val isMainPage = page in listOf(
        AppPage.HOME, AppPage.PRAYER, AppPage.MOSQUES, AppPage.ACTIVITY, AppPage.SETTINGS
    )
    val pageTitle = when (page) {
        AppPage.HOME -> "Masjid Mode"
        AppPage.PRAYER -> uiText(isBangla, "Prayer Schedule", "নামাজের সময়সূচি")
        AppPage.MOSQUES -> uiText(isBangla, "My Mosques", "আমার মসজিদ")
        AppPage.ACTIVITY -> uiText(isBangla, "Activity History", "কার্যক্রমের ইতিহাস")
        AppPage.SETTINGS -> uiText(isBangla, "Settings", "সেটিংস")
        AppPage.ACTIVE_SESSION -> uiText(isBangla, "Active Session", "চলমান সেশন")
        AppPage.HEALTH -> uiText(isBangla, "Automation Health", "অটোমেশন অবস্থা")
    }

    MasjidModeTheme(darkTheme = settings.isDarkTheme) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                if (page != AppPage.HOME) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isMainPage) {
                            IconButton(onClick = { page = AppPage.HOME }) {
                                Icon(
                                    Icons.Filled.ArrowBack,
                                    contentDescription = uiText(isBangla, "Back", "ফিরে যান"),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                pageTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                uiText(isBangla, "Your Prayer Companion", "আপনার নামাজের সঙ্গী"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { page = AppPage.HEALTH }) {
                            Icon(
                                Icons.Filled.Notifications,
                                contentDescription = uiText(isBangla, "Automation health", "অটোমেশন অবস্থা"),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            },
            bottomBar = {
                if (isMainPage) {
                    FloatingGlassNavigation(
                        selectedPage = page,
                        tabs = tabs,
                        settingsLabel = uiText(isBangla, "Settings", "সেটিংস"),
                        onSelect = { page = it }
                    )
                }
            }
        ) { innerPadding ->
            when (page) {
                AppPage.HOME -> HomeScreen(
                    contentPadding = innerPadding,
                    isBangla = isBangla,
                    mosqueCount = mosques.size,
                    prayerSchedules = schedules,
                    hijriAdjustmentDays = settings.hijriAdjustmentDays,
                    onOpenPrayer = { page = AppPage.PRAYER },
                    onOpenMosques = { page = AppPage.MOSQUES },
                    onOpenSession = { page = AppPage.ACTIVE_SESSION },
                    onOpenHealth = { page = AppPage.HEALTH }
                )
                AppPage.PRAYER -> PrayerScreen(
                    contentPadding = innerPadding,
                    isBangla = isBangla,
                    schedules = schedules,
                    locationLabel = if (settings.latitude != null && settings.longitude != null) {
                        String.format(Locale.ENGLISH, "%.4f, %.4f", settings.latitude, settings.longitude)
                    } else {
                        uiText(isBangla, "Location not set", "লোকেশন সেট করা হয়নি")
                    },
                    calculationSummary = "${settings.calculationMethod.replace('_', ' ')} · ${settings.asrMethod}",
                    onOpenSettings = { page = AppPage.SETTINGS },
                    onUpdateSchedule = { updated ->
                        val current = prayerRows.firstOrNull { it.id == updated.id }
                        if (current != null) {
                            val waqt = parseTimeOrNull(updated.waqtStart)
                            val jamaat = parseTimeOrNull(updated.jamaatTime)
                            if ((updated.waqtStart.isBlank() || waqt != null) &&
                                (updated.jamaatTime.isBlank() || jamaat != null)
                            ) {
                                scope.launch {
                                    container.prayerSchedules.update(
                                        current.copy(
                                            waqtTime = waqt,
                                            jamaatTime = jamaat,
                                            sourceType = if (waqt != current.waqtTime) "MANUAL" else current.sourceType,
                                            triggerBasis = if (updated.triggerBasis == "JAMAAT") "JAMAAT_TIME" else "WAQT_START",
                                            silentDurationMinutes = updated.durationMinutes,
                                            soundProfile = updated.soundProfile
                                        )
                                    )
                                    if (settings.prayerAutomationEnabled) {
                                        runCatching { container.prayerAutomationPlanner.rebuildNextDays() }
                                            .onFailure { locationStatus = it.message ?: "Could not rebuild prayer alarms." }
                                    }
                                }
                            }
                        }
                    }
                )
                AppPage.MOSQUES -> MosquesScreen(
                    contentPadding = innerPadding,
                    isBangla = isBangla,
                    mosques = mosques,
                    onAddMosque = { entry ->
                        scope.launch {
                            container.mosques.add(
                                MosqueEntity(
                                    name = entry.name,
                                    address = entry.address.ifBlank { null },
                                    detectionMethod = entry.detectionMethod
                                )
                            )
                        }
                    },
                    onRemoveMosque = { id ->
                        scope.launch { container.mosques.remove(id) }
                    }
                )
                AppPage.ACTIVITY -> ActivityScreen(
                    contentPadding = innerPadding,
                    isBangla = isBangla,
                    events = recentEventRows
                )
                AppPage.SETTINGS -> SettingsScreen(
                    contentPadding = innerPadding,
                    isBangla = isBangla,
                    darkTheme = settings.isDarkTheme,
                    prayerAutomationEnabled = settings.prayerAutomationEnabled,
                    onPrayerAutomationChange = { enabled ->
                        scope.launch {
                            when {
                                enabled && !settings.autoRestoreEnabled -> {
                                    locationStatus = uiText(isBangla, "Enable automatic restore first.", "আগে Automatic Restore চালু করুন।")
                                }
                                enabled && (settings.latitude == null || settings.longitude == null) -> {
                                    locationStatus = uiText(isBangla, "Set your prayer location first.", "আগে নামাজের লোকেশন সেট করুন।")
                                }
                                enabled && !container.prayerTriggerAlarms.canScheduleExactAlarms() -> {
                                    locationStatus = uiText(isBangla, "Allow exact alarms in Android settings, then enable automation again.", "Android settings-এ Exact Alarm অনুমতি দিয়ে আবার চালু করুন।")
                                    runCatching { context.startActivity(container.prayerTriggerAlarms.exactAlarmSettingsIntent()) }
                                }
                                else -> {
                                    container.settings.updatePrayerAutomationEnabled(enabled)
                                    val count = container.prayerAutomationPlanner.rebuildNextDays()
                                    locationStatus = if (enabled) {
                                        uiText(isBangla, "$count prayer triggers scheduled.", "${count}টি নামাজের trigger নির্ধারিত হয়েছে।")
                                    } else {
                                        uiText(isBangla, "Prayer automation paused.", "নামাজের অটোমেশন বন্ধ রাখা হয়েছে।")
                                    }
                                }
                            }
                        }
                    },
                    latitude = settings.latitude,
                    longitude = settings.longitude,
                    locationStatus = locationStatus,
                    calculationMethod = settings.calculationMethod,
                    asrMethod = settings.asrMethod,
                    hijriAdjustmentDays = settings.hijriAdjustmentDays,
                    soundProfile = settings.defaultSoundProfile,
                    autoRestoreEnabled = settings.autoRestoreEnabled,
                    onDarkThemeChange = { enabled ->
                        scope.launch { container.settings.updateDarkTheme(enabled) }
                    },
                    onLanguageChange = { bangla ->
                        scope.launch { container.settings.updateLanguage(if (bangla) "bn" else "en") }
                    },
                    onSetLocation = requestCurrentLocation,
                    onCalculationMethodChange = { method ->
                        scope.launch { container.settings.updateCalculation(method, settings.asrMethod) }
                    },
                    onAsrMethodChange = { method ->
                        scope.launch { container.settings.updateCalculation(settings.calculationMethod, method) }
                    },
                    onHijriAdjustmentChange = { days ->
                        scope.launch { container.settings.updateHijriAdjustment(days) }
                    },
                    onSoundSettingsChange = { profile, restore ->
                        scope.launch {
                            val activeSessions = container.sessions.activeSessionSnapshot()
                            if (!restore && activeSessions.isNotEmpty()) {
                                locationStatus = uiText(isBangla, "End active silent sessions before disabling restore.", "Restore বন্ধ করার আগে চলমান Silent session শেষ করুন।")
                            } else {
                                container.settings.updateSoundSettings(profile, restore)
                                if (!restore) container.settings.updatePrayerAutomationEnabled(false)
                            }
                        }
                    },
                    onOpenHealth = { page = AppPage.HEALTH }
                )
                AppPage.ACTIVE_SESSION -> ActiveSessionScreen(
                    contentPadding = innerPadding,
                    isBangla = isBangla,
                    sessions = activeSessionRows,
                    onEndSession = { sessionId ->
                        scope.launch {
                            runCatching { container.silentSessions.end(sessionId) }
                                .onFailure { locationStatus = it.message ?: "Could not end the session." }
                        }
                    },
                    onOpenPrayer = { page = AppPage.PRAYER },
                    onOpenMosques = { page = AppPage.MOSQUES }
                )
                AppPage.HEALTH -> AutomationHealthScreen(
                    contentPadding = innerPadding,
                    isBangla = isBangla
                )
            }
        }
    }
}

@Composable
private fun FloatingGlassNavigation(
    selectedPage: AppPage,
    tabs: List<MainTab>,
    settingsLabel: String,
    onSelect: (AppPage) -> Unit
) {
    val base = Color(0xE8114D39)
    val mint = Color(0xFFD0F2DF)
    val activeFill = Color(0xC52B8A63)
    val mutedBorder = Color(0x997FC2A0)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .shadow(16.dp, RoundedCornerShape(50)),
            color = base,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, Color(0x6686BDA0))
        ) {
            Row(
                modifier = Modifier.padding(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                tabs.forEach { tab ->
                    val active = selectedPage == tab.page
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = if (active) activeFill else Color.Transparent,
                        contentColor = mint,
                        shape = RoundedCornerShape(50),
                        border = if (active) BorderStroke(1.dp, mutedBorder) else null,
                        shadowElevation = if (active) 7.dp else 0.dp,
                        onClick = { onSelect(tab.page) }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 2.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                tab.icon,
                                contentDescription = tab.label,
                                tint = if (active) Color(0xFFE0F7E9) else Color(0xFFADD5BF),
                                modifier = Modifier.size(23.dp)
                            )
                            Text(
                                tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color(0xFFE0F7E9) else Color(0xFFADD5BF),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .size(62.dp)
                .shadow(14.dp, CircleShape),
            shape = CircleShape,
            color = if (selectedPage == AppPage.SETTINGS) activeFill else base,
            contentColor = mint,
            border = BorderStroke(1.dp, mutedBorder),
            onClick = { onSelect(AppPage.SETTINGS) }
        ) {
            Column(
                modifier = Modifier.padding(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Filled.Settings,
                    contentDescription = settingsLabel,
                    tint = mint,
                    modifier = Modifier.size(23.dp)
                )
                Text(
                    settingsLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = mint,
                    maxLines = 1
                )
            }
        }
    }
}

private fun PrayerScheduleEntity.toUiModel(): PrayerScheduleUi {
    val display = when (prayerName) {
        "FAJR" -> "Fajr"
        "DHUHR" -> "Dhuhr"
        "ASR" -> "Asr"
        "MAGHRIB" -> "Maghrib"
        "ISHA" -> "Isha"
        else -> prayerName
    }
    return PrayerScheduleUi(
        id = id,
        name = display,
        waqtStart = waqtTime?.let(::displayTime).orEmpty(),
        jamaatTime = jamaatTime?.let(::displayTime).orEmpty(),
        triggerBasis = if (triggerBasis == "JAMAAT_TIME") "JAMAAT" else "WAQT",
        durationMinutes = silentDurationMinutes,
        soundProfile = soundProfile
    )
}

private fun displayTime(value: String): String {
    val parsed = LocalTime.parse(value, DateTimeFormatter.ofPattern("HH:mm"))
    return parsed.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH))
}

private fun parseTimeOrNull(value: String): String? {
    if (value.isBlank()) return null
    val formats = listOf(
        DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("H:mm", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
    )
    val parsed = formats.firstNotNullOfOrNull { formatter ->
        runCatching { LocalTime.parse(value.trim().uppercase(Locale.ENGLISH), formatter) }.getOrNull()
    } ?: return null
    return parsed.format(DateTimeFormatter.ofPattern("HH:mm"))
}
