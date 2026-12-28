package com.abusaeedbd.masjidmode.ui

import android.Manifest
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.DisposableEffect
import com.abusaeedbd.masjidmode.MainActivity
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Checklist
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
import com.abusaeedbd.masjidmode.feature.activity.ActivityScreen
import com.abusaeedbd.masjidmode.feature.active.ActiveSessionScreen
import com.abusaeedbd.masjidmode.feature.setup.SetupScreen
import com.abusaeedbd.masjidmode.feature.setup.SetupStep
import com.abusaeedbd.masjidmode.automation.automationProblemText
import com.abusaeedbd.masjidmode.data.local.entity.sessionSourceId
import com.abusaeedbd.masjidmode.data.repository.PrayerScheduleRepository
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.abusaeedbd.masjidmode.feature.home.HomeScreen
import com.abusaeedbd.masjidmode.feature.mosque.MosquesScreen
import com.abusaeedbd.masjidmode.feature.prayer.PrayerScreen
import com.abusaeedbd.masjidmode.feature.settings.SettingsScreen
import com.abusaeedbd.masjidmode.ui.theme.MasjidModeTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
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
    var pendingNfcRegistrationId by rememberSaveable { mutableStateOf<Long?>(null) }
    // Permissions are changed in Android settings, so read them again each time the user comes back.
    var resumeCount by remember { mutableIntStateOf(0) }
    DisposableEffect(context) {
        val lifecycle = (context as ComponentActivity).lifecycle
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeCount++
                scope.launch { runCatching { container.silentSessions.recover() } }
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val notificationPolicyAccessGranted = remember(resumeCount) {
        context.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
    }
    val exactAlarmsAllowed = remember(resumeCount) { container.prayerTriggerAlarms.canScheduleExactAlarms() }
    val notificationsAllowed = remember(resumeCount) { container.sessionNotifier.canNotify() }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(locationStatus) {
        if (locationStatus.isNotBlank()) {
            snackbar.showSnackbar(locationStatus)
            locationStatus = ""
        }
    }
    val openPolicySettings: () -> Unit = {
        runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
            .onFailure { locationStatus = it.message ?: "Unable to open Android settings." }
    }
    val openNotificationSettings: () -> Unit = {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            )
        }
    }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        resumeCount++
        if (!granted) openNotificationSettings()
    }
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

    LaunchedEffect(mosqueRows, resumeCount) {
        runCatching { container.mosqueGeofences.registerSaved(mosqueRows) }
            .onFailure { locationStatus = it.message ?: "Could not restore GPS mosque detection." }
    }

    LaunchedEffect(
        settings.prayerAutomationEnabled,
        settings.autoRestoreEnabled,
        settings.defaultSoundProfile,
        settings.latitude,
        settings.longitude,
        settings.timezoneId,
        settings.calculationMethod,
        settings.asrMethod,
        settings.highLatitudeRule,
        today,
        resumeCount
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
            locationStatus = uiText(isBangla = settings.language == "bn", english = "Location permission was not granted.", bangla = "লোকেশন অনুমতি দেওয়া হয়নি।")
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

    val registerGpsGeofence: (Long) -> Unit = { mosqueId ->
        val hasFine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasBackground = Build.VERSION.SDK_INT < 29 ||
            context.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine) {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
            )
            locationStatus = uiText(isBangla = settings.language == "bn", english = "Grant precise location, then tap Enable GPS geofence again.", bangla = "Precise location অনুমতি দিন, তারপর আবার GPS geofence চালু করুন।")
        } else if (!hasBackground) {
            locationStatus = uiText(isBangla = settings.language == "bn", english = "Set location access to Allow all the time in App permissions.", bangla = "App permissions থেকে location access Allow all the time করুন।")
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        } else {
            scope.launch {
                val mosque = container.mosques.getById(mosqueId)
                if (mosque == null) {
                    locationStatus = "Mosque not found."
                } else {
                    runCatching {
                        container.mosqueGeofences.register(listOf(mosque))
                            .addOnSuccessListener {
                                locationStatus = uiText(settings.language == "bn", "GPS geofence enabled for " + mosque.name + ".", mosque.name + " মসজিদের GPS geofence চালু হয়েছে।")
                            }
                            .addOnFailureListener { error ->
                                locationStatus = error.message ?: "Could not register GPS geofence."
                            }
                    }.onFailure { locationStatus = it.message ?: "Could not register GPS geofence." }
                }
            }
        }
    }

    val setPrayerAutomation: (Boolean) -> Unit = { enabled ->
        val isBangla = settings.language == "bn"
        scope.launch {
            when {
                enabled && !settings.autoRestoreEnabled ->
                    locationStatus = uiText(isBangla, "Turn on automatic restore in Settings first.", "আগে সেটিংসে স্বয়ংক্রিয় সাউন্ড ফেরানো চালু করুন।")
                enabled && (settings.latitude == null || settings.longitude == null) ->
                    locationStatus = uiText(isBangla, "Set your location first.", "আগে লোকেশন সেট করুন।")
                enabled && !notificationPolicyAccessGranted -> openPolicySettings()
                enabled && !exactAlarmsAllowed ->
                    runCatching { context.startActivity(container.prayerTriggerAlarms.exactAlarmSettingsIntent()) }
                else -> {
                    container.settings.updatePrayerAutomationEnabled(enabled)
                    val count = container.prayerAutomationPlanner.rebuildNextDays()
                    locationStatus = when {
                        !enabled -> uiText(isBangla, "Prayer automation is off.", "নামাজের অটোমেশন বন্ধ।")
                        count == 0 -> uiText(isBangla, "On, but no prayer has a time yet.", "চালু হয়েছে, কিন্তু কোনো নামাজের সময় দেওয়া নেই।")
                        else -> uiText(isBangla, "On for the next $count prayers.", "চালু হয়েছে। পরের $count টি নামাজ প্রস্তুত।")
                    }
                }
            }
        }
    }

    val readLocation: ((Double?, Double?, String) -> Unit) -> Unit = { onResult ->
        val isBangla = settings.language == "bn"
        if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
            )
            onResult(null, null, uiText(isBangla, "Allow precise location, then tap again.", "Precise location-এর অনুমতি দিয়ে আবার চাপুন।"))
        } else {
            scope.launch {
                runCatching { container.locationProvider.currentLocation() }
                    .onSuccess { onResult(it.latitude, it.longitude, "") }
                    .onFailure {
                        onResult(null, null, uiText(isBangla, "Could not find your location. Turn on Location and try again.", "লোকেশন পাওয়া যায়নি। ফোনের Location চালু করে আবার চেষ্টা করুন।"))
                    }
            }
        }
    }

    val startManualSession: (Int) -> Unit = { minutes ->
        val isBangla = settings.language == "bn"
        scope.launch {
            runCatching {
                container.silentSessions.begin(
                    sourceType = "MANUAL",
                    sourceId = "manual:" + System.currentTimeMillis(),
                    sourceLabel = uiText(isBangla, "Manual quiet session", "ম্যানুয়াল নীরব সেশন"),
                    soundProfile = settings.defaultSoundProfile,
                    durationMinutes = minutes
                )
            }.onSuccess {
                locationStatus = uiText(isBangla, "Quiet for $minutes min.", "$minutes মিনিটের জন্য ফোন নীরব।")
            }.onFailure { locationStatus = automationProblemText(it, isBangla) }
        }
    }

    val scanMosqueQrCode: () -> Unit = {
        runCatching {
            GmsBarcodeScanning.getClient(context).startScan()
                .addOnSuccessListener { barcode ->
                    val raw = barcode.rawValue?.trim().orEmpty()
                    val token = raw.removePrefix("MASJIDMODE:").removePrefix("masjidmode://mosque/").trim()
                    if (token.isBlank()) {
                        locationStatus = uiText(settings.language == "bn", "This QR code is not a Masjid Mode mosque code.", "এটি Masjid Mode মসজিদের QR কোড নয়।")
                    } else {
                        scope.launch {
                            val mosque = container.mosques.getByQrCodeId(token)
                            if (mosque == null) {
                                locationStatus = uiText(settings.language == "bn", "No saved mosque matches this QR code.", "এই QR কোডের সঙ্গে মিলে এমন কোনো সংরক্ষিত মসজিদ নেই।")
                            } else {
                                val active = container.sessions.activeSessionSnapshot()
                                    .any { it.sourceType == "MOSQUE" && it.sourceId == mosque.sessionSourceId }
                                if (!active) {
                                    runCatching {
                                        container.silentSessions.begin(
                                            sourceType = "MOSQUE",
                                            sourceId = mosque.sessionSourceId,
                                            sourceLabel = mosque.name,
                                            soundProfile = settings.defaultSoundProfile,
                                            durationMinutes = 120
                                        )
                                    }.onSuccess {
                                        locationStatus = uiText(settings.language == "bn", "Quiet session started for " + mosque.name + ".", mosque.name + " মসজিদের জন্য নীরব সেশন শুরু হয়েছে।")
                                    }.onFailure { locationStatus = automationProblemText(it, settings.language == "bn") }
                                } else {
                                    locationStatus = uiText(settings.language == "bn", "A quiet session is already active for " + mosque.name + ".", mosque.name + " মসজিদের জন্য নীরব সেশন আগে থেকেই চালু আছে।")
                                }
                            }
                        }
                    }
                }
                .addOnFailureListener { error ->
                    locationStatus = error.message ?: "QR scanner could not start."
                }
                .addOnCanceledListener {
                    locationStatus = uiText(settings.language == "bn", "QR scan cancelled.", "QR স্ক্যান বাতিল হয়েছে।")
                }
        }.onFailure { locationStatus = it.message ?: "Google Code Scanner is unavailable on this device." }
    }

    val mainActivity = context as? MainActivity
    DisposableEffect(mainActivity, pendingNfcRegistrationId) {
        mainActivity?.setNfcTagListener { tagId ->
            scope.launch {
                val pendingId = pendingNfcRegistrationId
                if (pendingId != null) {
                    val mosque = container.mosques.getById(pendingId)
                    if (mosque != null) {
                        container.mosques.update(mosque.copy(nfcTagId = tagId))
                        pendingNfcRegistrationId = null
                        locationStatus = uiText(settings.language == "bn", "NFC tag registered for " + mosque.name + ".", mosque.name + " মসজিদের NFC ট্যাগ নিবন্ধিত হয়েছে।")
                    }
                } else {
                    val mosque = container.mosques.getByNfcTagId(tagId)
                    if (mosque != null) {
                        val sourceId = mosque.sessionSourceId
                        val active = container.sessions.activeSessionSnapshot()
                            .any { it.sourceType == "MOSQUE" && it.sourceId == sourceId }
                        if (!active) {
                            runCatching {
                                container.silentSessions.begin(
                                    sourceType = "MOSQUE",
                                    sourceId = sourceId,
                                    sourceLabel = mosque.name,
                                    soundProfile = settings.defaultSoundProfile,
                                    durationMinutes = 120
                                )
                            }.onSuccess {
                                locationStatus = uiText(settings.language == "bn", "Quiet session started for " + mosque.name + ".", mosque.name + " মসজিদের জন্য নীরব সেশন শুরু হয়েছে।")
                            }.onFailure { locationStatus = automationProblemText(it, settings.language == "bn") }
                        }
                    }
                }
            }
        }
        onDispose { mainActivity?.setNfcTagListener(null) }
    }

    val isBangla = settings.language == "bn"
    val schedules = prayerRows.map { it.toUiModel() }
    val todaysSchedules = prayerRows.filter { PrayerScheduleRepository.appliesOn(it.prayerName, today) }.map { it.toUiModel() }
    val setupSteps = listOf(
        SetupStep(
            uiText(isBangla, "Your location", "আপনার লোকেশন"),
            uiText(isBangla, "Used on this phone only, to calculate prayer times.", "নামাজের সময় হিসাব করতে লাগে। এই ফোনেই থাকে।"),
            settings.latitude != null && settings.longitude != null,
            uiText(isBangla, "Use current location", "বর্তমান লোকেশন নিন"),
            requestCurrentLocation
        ),
        SetupStep(
            uiText(isBangla, "Silent-mode access", "সাইলেন্ট করার অনুমতি"),
            uiText(isBangla, "Find Masjid Mode in the list and turn it on.", "তালিকা থেকে Masjid Mode খুঁজে চালু করুন।"),
            notificationPolicyAccessGranted,
            uiText(isBangla, "Open settings", "অনুমতি দিন"),
            openPolicySettings
        ),
        SetupStep(
            uiText(isBangla, "On-time alarms", "ঠিক সময়ে চালু হওয়ার অনুমতি"),
            uiText(isBangla, "Lets the phone go quiet and restore sound on time.", "সময়মতো নীরব হওয়া ও সাউন্ড ফেরার জন্য লাগে।"),
            exactAlarmsAllowed,
            uiText(isBangla, "Open settings", "অনুমতি দিন")
        ) { runCatching { context.startActivity(container.prayerTriggerAlarms.exactAlarmSettingsIntent()) } },
        SetupStep(
            uiText(isBangla, "Notifications", "নোটিফিকেশন"),
            uiText(isBangla, "Shows when the phone is quiet, with a button to restore sound.", "ফোন নীরব থাকলে জানাবে, সঙ্গে সাউন্ড ফেরানোর বাটন থাকবে।"),
            notificationsAllowed,
            uiText(isBangla, "Allow", "অনুমতি দিন")
        ) {
            if (Build.VERSION.SDK_INT >= 33) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            else openNotificationSettings()
        },
        SetupStep(
            uiText(isBangla, "Jamaat times", "জামাতের সময়"),
            uiText(isBangla, "Enter your mosque's times once. Turn off any prayer you do not need.", "আপনার মসজিদের সময় একবার দিন। যে ওয়াক্ত লাগবে না তা বন্ধ করুন।"),
            schedules.isNotEmpty() && schedules.none { it.needsJamaatTime },
            uiText(isBangla, "Enter times", "সময় দিন")
        ) { page = AppPage.PRAYER },
        SetupStep(
            uiText(isBangla, "Turn on automation", "অটোমেশন চালু করুন"),
            uiText(isBangla, "Your phone will go quiet at each prayer by itself.", "প্রতি নামাজে ফোন নিজে থেকেই নীরব হবে।"),
            settings.prayerAutomationEnabled,
            uiText(isBangla, "Turn on", "চালু করুন")
        ) { setPrayerAutomation(true) }
    )
    val mosques = mosqueRows.map {
        MosqueUi(
            id = it.id,
            name = it.name,
            address = it.address.orEmpty(),
            detectionMethod = it.detectionMethod,
            latitude = it.latitude,
            longitude = it.longitude,
            geofenceRadiusMeters = it.geofenceRadiusMeters,
            qrCodeId = it.qrCodeId,
            nfcTagId = it.nfcTagId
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
        AppPage.PRAYER -> uiText(isBangla, "Prayer Schedule", "নামাজের সময়সূচি")
        AppPage.MOSQUES -> uiText(isBangla, "My Mosques", "আমার মসজিদ")
        AppPage.ACTIVITY -> uiText(isBangla, "Activity History", "কার্যক্রমের ইতিহাস")
        AppPage.SETTINGS -> uiText(isBangla, "Settings", "সেটিংস")
        AppPage.ACTIVE_SESSION -> uiText(isBangla, "Active Session", "চলমান সেশন")
        AppPage.SETUP -> uiText(isBangla, "Setup", "সেটআপ")
    }

    // Keep the clock and battery icons readable in both themes.
    SideEffect {
        val window = (context as ComponentActivity).window
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !settings.isDarkTheme
            isAppearanceLightNavigationBars = !settings.isDarkTheme
        }
    }
    BackHandler(enabled = page != AppPage.HOME) { page = AppPage.HOME }

    MasjidModeTheme(darkTheme = settings.isDarkTheme) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                if (page != AppPage.HOME) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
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
                        IconButton(onClick = { page = AppPage.SETUP }) {
                            Icon(
                                Icons.Filled.Checklist,
                                contentDescription = uiText(isBangla, "Setup", "সেটআপ"),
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
                    prayerSchedules = todaysSchedules,
                    setupStepsLeft = setupSteps.count { !it.done },
                    hijriAdjustmentDays = settings.hijriAdjustmentDays,
                    onOpenPrayer = { page = AppPage.PRAYER },
                    onOpenMosques = { page = AppPage.MOSQUES },
                    onOpenSession = { page = AppPage.ACTIVE_SESSION },
                    onOpenHistory = { page = AppPage.ACTIVITY },
                    onOpenSetup = { page = AppPage.SETUP }
                )
                AppPage.PRAYER -> PrayerScreen(
                    contentPadding = innerPadding,
                    isBangla = isBangla,
                    schedules = schedules,
                    locationLabel = if (settings.latitude != null && settings.longitude != null) {
                        String.format(Locale.ENGLISH, "%.4f, %.4f", settings.latitude, settings.longitude)
                    } else {
                        uiText(isBangla, "Location not set", "লোকেশন সেট করা হয়নি")
                    },
                    calculationSummary = "${settings.calculationMethod.replace('_', ' ')} · ${settings.asrMethod}",
                    onOpenSettings = { page = AppPage.SETTINGS },
                    onUpdateSchedule = { updated ->
                        prayerRows.firstOrNull { it.prayerName == updated.key }?.let { current ->
                            val waqt = parseDisplayTime(updated.waqtStart)?.toString()
                            val manual = waqt != null && (waqt != current.waqtTime || current.sourceType == "MANUAL")
                            scope.launch {
                                runCatching {
                                    container.prayerSchedules.saveRecurring(
                                        current.copy(
                                            waqtTime = waqt,
                                            jamaatTime = parseDisplayTime(updated.jamaatTime)?.toString(),
                                            sourceType = if (manual) "MANUAL" else "AUTOMATIC",
                                            triggerBasis = if (updated.triggerBasis == "JAMAAT") "JAMAAT_TIME" else "WAQT_START",
                                            offsetMinutes = updated.offsetMinutes,
                                            silentDurationMinutes = updated.durationMinutes,
                                            soundProfile = updated.soundProfile,
                                            isEnabled = updated.isEnabled
                                        )
                                    )
                                    container.prayerAutomationPlanner.rebuildNextDays()
                                }.onSuccess {
                                    val name = prayerLabel(updated.key, isBangla)
                                    locationStatus = when {
                                        !updated.isEnabled -> uiText(isBangla, "$name is off.", "$name বন্ধ করা হয়েছে।")
                                        updated.needsJamaatTime -> uiText(isBangla, "$name still needs a Jamaat time.", "$name চালু করতে জামাতের সময় দিন।")
                                        else -> uiText(isBangla, "$name saved for every day.", "$name প্রতিদিনের জন্য সংরক্ষিত হয়েছে।")
                                    }
                                }.onFailure { locationStatus = it.message ?: "Could not save the schedule." }
                            }
                        }
                    }
                )
                AppPage.MOSQUES -> MosquesScreen(
                    contentPadding = innerPadding,
                    isBangla = isBangla,
                    mosques = mosques,
                    pendingNfcRegistrationId = pendingNfcRegistrationId,
                    locationStatus = locationStatus,
                    onAddMosque = { entry ->
                        scope.launch {
                            runCatching {
                                container.mosques.add(
                                    MosqueEntity(
                                        name = entry.name,
                                        address = entry.address.ifBlank { null },
                                        latitude = entry.latitude,
                                        longitude = entry.longitude,
                                        geofenceRadiusMeters = entry.geofenceRadiusMeters,
                                        detectionMethod = entry.detectionMethod,
                                        qrCodeId = entry.qrCodeId
                                    )
                                )
                            }.onSuccess { id ->
                                locationStatus = uiText(isBangla, "Mosque saved.", "মসজিদ সংরক্ষিত হয়েছে।")
                                if (entry.detectionMethod == "GPS") registerGpsGeofence(id)
                            }.onFailure { locationStatus = it.message ?: "Could not save mosque." }
                        }
                    },
                    onRemoveMosque = { id ->
                        scope.launch {
                            runCatching { container.mosqueGeofences.remove(id) }
                            container.sessions.activeSessionSnapshot()
                                .filter { it.sourceType == "MOSQUE" && it.sourceId == "mosque:" + id }
                                .forEach { runCatching { container.silentSessions.end(it.id) } }
                            container.mosques.remove(id)
                        }
                    },
                    onEnableGps = registerGpsGeofence,
                    onRegisterNfc = { id ->
                        pendingNfcRegistrationId = id
                        locationStatus = uiText(isBangla, "Hold this phone near the mosque's NFC tag.", "ফোনটি মসজিদের NFC ট্যাগের কাছে ধরুন।")
                    },
                    onScanQrCode = scanMosqueQrCode,
                    onReadLocation = readLocation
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
                    onPrayerAutomationChange = setPrayerAutomation,
                    latitude = settings.latitude,
                    longitude = settings.longitude,
                    locationStatus = locationStatus,
                    calculationMethod = settings.calculationMethod,
                    asrMethod = settings.asrMethod,
                    highLatitudeRule = settings.highLatitudeRule,
                    hijriAdjustmentDays = settings.hijriAdjustmentDays,
                    soundProfile = settings.defaultSoundProfile,
                    autoRestoreEnabled = settings.autoRestoreEnabled,
                    notificationPolicyAccessGranted = notificationPolicyAccessGranted,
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
                    onHighLatitudeRuleChange = { rule ->
                        scope.launch { container.settings.updateHighLatitudeRule(rule) }
                    },
                    onHijriAdjustmentChange = { days ->
                        scope.launch { container.settings.updateHijriAdjustment(days) }
                    },
                    onRequestNotificationPolicyAccess = openPolicySettings,
                    onSoundSettingsChange = { profile, restore ->
                        scope.launch {
                            val activeSessions = container.sessions.activeSessionSnapshot()
                            if (!restore && activeSessions.isNotEmpty()) {
                                locationStatus = uiText(isBangla, "End active silent sessions before disabling restore.", "Restore বন্ধ করার আগে চলমান Silent session শেষ করুন।")
                            } else {
                                if (profile != settings.defaultSoundProfile) {
                                    container.prayerSchedules.updateSoundProfileForAll(profile)
                                }
                                container.settings.updateSoundSettings(profile, restore)
                                if (!restore) container.settings.updatePrayerAutomationEnabled(false)
                            }
                        }
                    },
                    onOpenSetup = { page = AppPage.SETUP }
                )
                AppPage.ACTIVE_SESSION -> ActiveSessionScreen(
                    contentPadding = innerPadding,
                    isBangla = isBangla,
                    sessions = activeSessionRows,
                    onStartManual = { startManualSession(30) },
                    onEndSession = { sessionId ->
                        scope.launch {
                            runCatching { container.silentSessions.end(sessionId) }
                                .onFailure { locationStatus = automationProblemText(it, isBangla) }
                        }
                    },
                    onOpenPrayer = { page = AppPage.PRAYER },
                    onOpenMosques = { page = AppPage.MOSQUES }
                )
                AppPage.SETUP -> SetupScreen(
                    contentPadding = innerPadding,
                    isBangla = isBangla,
                    steps = setupSteps,
                    canTest = notificationPolicyAccessGranted && exactAlarmsAllowed,
                    onTest = { startManualSession(1) }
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
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.sp),
                    fontWeight = FontWeight.Medium,
                    color = mint,
                    maxLines = 1
                )
            }
        }
    }
}

private fun PrayerScheduleEntity.toUiModel() = PrayerScheduleUi(
    key = prayerName,
    waqtStart = waqtTime?.let(::displayTime).orEmpty(),
    jamaatTime = jamaatTime?.let(::displayTime).orEmpty(),
    triggerBasis = if (triggerBasis == "JAMAAT_TIME") "JAMAAT" else "WAQT",
    offsetMinutes = offsetMinutes,
    durationMinutes = silentDurationMinutes,
    soundProfile = soundProfile,
    isEnabled = isEnabled
)
