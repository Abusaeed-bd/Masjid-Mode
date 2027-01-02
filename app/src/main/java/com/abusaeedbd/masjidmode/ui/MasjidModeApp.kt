package com.abusaeedbd.masjidmode.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.AlarmClock
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.abusaeedbd.masjidmode.MainActivity
import com.abusaeedbd.masjidmode.automation.automationProblemText
import com.abusaeedbd.masjidmode.data.AppContainer
import com.abusaeedbd.masjidmode.data.backup.Backup
import com.abusaeedbd.masjidmode.data.local.entity.MosqueEntity
import com.abusaeedbd.masjidmode.data.local.entity.isGeofenced
import com.abusaeedbd.masjidmode.data.local.entity.sessionSourceId
import com.abusaeedbd.masjidmode.data.preferences.UserSettings
import com.abusaeedbd.masjidmode.data.repository.PrayerScheduleRepository
import com.abusaeedbd.masjidmode.domain.calendar.RamadanMonth
import com.abusaeedbd.masjidmode.domain.prayer.AsrMethod
import com.abusaeedbd.masjidmode.domain.prayer.HighLatitudeRuleOption
import com.abusaeedbd.masjidmode.domain.prayer.PrayerCalculationMethod
import com.abusaeedbd.masjidmode.domain.prayer.PrayerTimeCalculator
import com.abusaeedbd.masjidmode.domain.qibla.Qibla
import com.abusaeedbd.masjidmode.domain.ramadan.FastDay
import com.abusaeedbd.masjidmode.domain.share.SharedTimes
import com.abusaeedbd.masjidmode.feature.history.HistoryScreen
import com.abusaeedbd.masjidmode.feature.home.HomeScreen
import com.abusaeedbd.masjidmode.feature.mosque.DetectionProblem
import com.abusaeedbd.masjidmode.feature.mosque.MosqueActions
import com.abusaeedbd.masjidmode.feature.mosque.MosquesScreen
import com.abusaeedbd.masjidmode.feature.prayer.PrayerEditorScreen
import com.abusaeedbd.masjidmode.feature.prayer.PrayerScreen
import com.abusaeedbd.masjidmode.feature.qibla.Heading
import com.abusaeedbd.masjidmode.feature.qibla.QiblaScreen
import com.abusaeedbd.masjidmode.feature.qibla.directionText
import com.abusaeedbd.masjidmode.feature.qibla.rememberHeading
import com.abusaeedbd.masjidmode.feature.quiet.QuietScreen
import com.abusaeedbd.masjidmode.feature.settings.SettingsActions
import com.abusaeedbd.masjidmode.feature.settings.SettingsScreen
import com.abusaeedbd.masjidmode.feature.calendar.CalendarScreen
import com.abusaeedbd.masjidmode.feature.ramadan.RamadanActions
import com.abusaeedbd.masjidmode.feature.ramadan.RamadanScreen
import com.abusaeedbd.masjidmode.feature.setup.SetupScreen
import com.abusaeedbd.masjidmode.feature.setup.SetupStep
import com.abusaeedbd.masjidmode.feature.share.ReceivedTimesScreen
import com.abusaeedbd.masjidmode.feature.share.ShareScreen
import com.abusaeedbd.masjidmode.feature.welcome.OpeningScreen
import com.abusaeedbd.masjidmode.feature.welcome.WelcomeScreen
import com.abusaeedbd.masjidmode.ui.components.BottomNavigation
import com.abusaeedbd.masjidmode.ui.components.TitleText
import com.abusaeedbd.masjidmode.ui.theme.LocalAppColors
import com.abusaeedbd.masjidmode.ui.theme.MasjidModeTheme
import com.abusaeedbd.masjidmode.update.UpdateProblem
import com.abusaeedbd.masjidmode.update.UpdateState
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val OPENING_MILLIS = 1_200L

@Composable
fun MasjidModeApp(container: AppContainer) {
    // Wait for the saved settings, so the wrong language or the welcome page never flashes.
    val settings = container.settings.settings.collectAsState(initial = null).value ?: return
    val activity = LocalContext.current as ComponentActivity
    val scope = rememberCoroutineScope()
    val isBangla = settings.language == "bn"
    var page by rememberSaveable { mutableStateOf(AppPage.HOME) }

    // Shown while the app starts, but never to someone who may be opening it to get the sound back.
    val alreadyQuiet by produceState<Boolean?>(null) { value = container.sessions.activeSessionSnapshot().isNotEmpty() }
    var opening by rememberSaveable { mutableStateOf(settings.welcomeSeen) }
    LaunchedEffect(Unit) {
        delay(OPENING_MILLIS)
        opening = false
    }
    val showOpening = opening && alreadyQuiet == false

    // Every page is green behind the status bar; only the morning scene is light there.
    val lightIcons = settings.welcomeSeen && (settings.isDarkTheme || !showOpening)
    SideEffect {
        WindowCompat.getInsetsController(activity.window, activity.window.decorView).apply {
            isAppearanceLightStatusBars = !lightIcons
            isAppearanceLightNavigationBars = !(settings.isDarkTheme || page == AppPage.QUIET) || !settings.welcomeSeen
        }
    }

    MasjidModeTheme(settings.isDarkTheme) {
        if (settings.welcomeSeen) {
            Box {
                MainContent(container, settings, isBangla, activity, page) { page = it }
                AnimatedVisibility(showOpening, enter = EnterTransition.None, exit = fadeOut(tween(350))) {
                    OpeningScreen(isBangla, settings.isDarkTheme) { opening = false }
                }
            }
        } else {
            WelcomeScreen(
                isBangla,
                onStart = {
                    page = AppPage.SETUP
                    scope.launch { container.settings.markWelcomeSeen() }
                },
                onSwitchLanguage = { scope.launch { container.settings.updateLanguage(if (isBangla) "en" else "bn") } }
            )
        }
    }
}

@Composable
private fun MainContent(
    container: AppContainer,
    settings: UserSettings,
    isBangla: Boolean,
    context: ComponentActivity,
    page: AppPage,
    goTo: (AppPage) -> Unit
) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val say: (String) -> Unit = { message ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message)
        }
    }
    fun text(english: String, bangla: String) = uiText(isBangla, english, bangla)

    var editingKey by rememberSaveable { mutableStateOf("FAJR") }
    var waitingForNfc by rememberSaveable { mutableStateOf<Long?>(null) }

    // Permissions are changed in Android settings, so read them again each time the user comes back.
    var resumeCount by remember { mutableIntStateOf(0) }
    DisposableEffect(context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeCount++
                scope.launch { runCatching { container.silentSessions.recover() } }
            }
        }
        context.lifecycle.addObserver(observer)
        onDispose { context.lifecycle.removeObserver(observer) }
    }
    val policyAllowed = remember(resumeCount) {
        context.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
    }
    val alarmsAllowed = remember(resumeCount) { container.prayerTriggerAlarms.canScheduleExactAlarms() }
    val notificationsAllowed = remember(resumeCount) { container.sessionNotifier.canNotify() }
    val detectionProblem = remember(resumeCount) {
        when {
            !container.mosqueGeofences.hasPermissions() -> DetectionProblem.PERMISSION
            !context.getSystemService(LocationManager::class.java).isLocationEnabled -> DetectionProblem.LOCATION_OFF
            else -> null
        }
    }
    val batteryAllowed = remember(resumeCount) {
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
    }

    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(10_000)
        }
    }
    val today = now.toLocalDate()

    val prayerRows by remember(today) { container.prayerSchedules.observeForDate(today) }.collectAsState(emptyList())
    val mosques by container.mosques.mosques.collectAsState(emptyList())
    val updateState by container.updater.state.collectAsState()
    LaunchedEffect(Unit) { container.updater.checkDaily() }
    val activeSessions by container.sessions.activeSessions.collectAsState(emptyList())
    val recentSessions by container.sessions.recentSessions.collectAsState(emptyList())
    val recentEvents by container.sessions.recentEvents.collectAsState(emptyList())
    val session = activeSessions.maxByOrNull { it.expiresAtEpochMillis }

    LaunchedEffect(mosques, resumeCount) { runCatching { container.mosqueGeofences.registerSaved(mosques) } }
    // Dark mode, language and the khatam count are left out: they do not change any alarm.
    LaunchedEffect(settings.copy(language = "", isDarkTheme = false, khatamYear = null, khatamJuz = 0), today, resumeCount) {
        runCatching { container.prayerAutomationPlanner.rebuildNextDays() }
    }

    fun open(intent: Intent) {
        runCatching { context.startActivity(intent) }
            .onFailure { say(text("Could not open Android settings.", "Android সেটিংস খোলা যায়নি।")) }
    }
    val openPolicySettings = { open(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
    val openAlarmSettings = { open(container.prayerTriggerAlarms.exactAlarmSettingsIntent()) }
    val openNotificationSettings = {
        open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
    }
    @SuppressLint("BatteryLife") // Silencing the phone on time is the whole purpose of the app.
    val openBatterySettings = {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + context.packageName))
            )
        }.onFailure { open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
        Unit
    }

    val saveBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val json = container.backups.create().toJson()
                withContext(Dispatchers.IO) {
                    checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(json.toByteArray()) }
                }
            }
                .onSuccess { say(text("Backup saved.", "ব্যাকআপ রাখা হয়েছে।")) }
                .onFailure { say(text("Could not save the backup.", "ব্যাকআপ রাখা যায়নি।")) }
        }
    }
    var backupToRestore by remember { mutableStateOf<Backup?>(null) }
    val openBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    checkNotNull(context.contentResolver.openInputStream(uri)).use { Backup.parse(it.readBytes().decodeToString()) }
                }
            }
                .onSuccess { backupToRestore = it }
                .onFailure { say(text("This is not a Masjid Mode backup.", "এটা Masjid Mode-এর ব্যাকআপ ফাইল নয়।")) }
        }
    }
    val pickBackup = {
        runCatching { openBackup.launch(arrayOf("*/*")) }
            .onFailure { say(text("No file app could be opened.", "ফাইল খোলার অ্যাপ পাওয়া যায়নি।")) }
        Unit
    }

    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        resumeCount++
        if (!granted) openNotificationSettings()
    }

    fun saveLocation() {
        say(text("Finding your location…", "লোকেশন খোঁজা হচ্ছে…"))
        scope.launch {
            runCatching {
                val location = container.locationProvider.currentLocation()
                container.settings.updateLocation(location.latitude, location.longitude, ZoneId.systemDefault().id)
            }.onSuccess {
                say(text("Location saved.", "লোকেশন সেভ হয়েছে।"))
            }.onFailure {
                say(text("Could not find your location. Turn on Location and try again.", "লোকেশন পাওয়া যায়নি। ফোনের Location চালু করে আবার চেষ্টা করুন।"))
            }
        }
    }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) saveLocation()
        else say(text("Location permission was not granted.", "লোকেশনের অনুমতি দেওয়া হয়নি।"))
    }
    val locationPermissions = arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
    val refreshLocation = {
        if (locationPermissions.any { context.has(it) }) saveLocation() else locationLauncher.launch(locationPermissions)
    }

    val setAutomation: (Boolean) -> Unit = { enabled ->
        when {
            enabled && !settings.autoRestoreEnabled ->
                say(text("Turn on Restore sound in Settings first.", "আগে সেটিংসে \"শেষে সাউন্ড ফেরানো\" চালু করুন।"))
            enabled && settings.latitude == null -> say(text("Set your location first.", "আগে লোকেশন দিন।"))
            enabled && !policyAllowed -> openPolicySettings()
            enabled && !alarmsAllowed -> openAlarmSettings()
            else -> scope.launch {
                container.settings.updatePrayerAutomationEnabled(enabled)
                val count = container.prayerAutomationPlanner.rebuildNextDays()
                say(
                    when {
                        !enabled -> text("Prayer automation is off.", "নামাজের অটোমেশন বন্ধ।")
                        count == 0 -> text("On, but no prayer has a time yet.", "চালু হয়েছে, কিন্তু কোনো নামাজের সময় দেওয়া নেই।")
                        else -> text("On for the next $count prayers.", "চালু হয়েছে। পরের ${count.localDigits(true)}টি নামাজ প্রস্তুত।")
                    }
                )
            }
        }
    }

    fun beginQuiet(sourceType: String, sourceId: String, label: String, minutes: Int) {
        scope.launch {
            if (activeSessions.any { it.sourceType == sourceType && it.sourceId == sourceId }) {
                goTo(AppPage.QUIET)
                return@launch
            }
            runCatching { container.silentSessions.begin(sourceType, sourceId, label, settings.defaultSoundProfile, minutes) }
                .onSuccess { goTo(AppPage.QUIET) }
                .onFailure { say(automationProblemText(it, isBangla)) }
        }
    }
    fun quietFor(minutes: Int) =
        beginQuiet("MANUAL", "manual:" + System.currentTimeMillis(), "MANUAL", minutes)

    fun quietAt(mosque: MosqueEntity) = beginQuiet("MOSQUE", mosque.sessionSourceId, mosque.name, 60)

    var received by rememberSaveable { mutableStateOf<String?>(null) }
    /** Shows the times in a link or message, for the user to accept. */
    fun receive(message: String) {
        if (SharedTimes.parse(message) == null) {
            say(text("No Jamaat times found in it.", "এতে জামাতের সময় পাওয়া যায়নি।"))
        } else {
            received = message
            goTo(AppPage.RECEIVED)
        }
    }
    val openedLink = (context as? MainActivity)?.openedLink
    LaunchedEffect(openedLink) {
        openedLink?.collect {
            if (it != null) {
                openedLink.value = null
                receive(it)
            }
        }
    }

    fun scanCode(onCode: suspend (String) -> Unit) {
        val failed = { say(text("The QR scanner could not start.", "QR স্ক্যানার চালু করা যায়নি।")) }
        runCatching {
            GmsBarcodeScanning.getClient(context).startScan()
                .addOnSuccessListener { barcode -> scope.launch { onCode(barcode.rawValue.orEmpty().trim()) } }
                .addOnFailureListener { failed() }
        }.onFailure { failed() }
    }

    fun shareTimes(shared: SharedTimes) {
        val lines = shared.times.map { (prayer, time) -> prayerLabel(prayer, isBangla) + " " + clock(time, isBangla) }
        val title = shared.mosque.trim() + uiText(isBangla, ": Jamaat times", ": জামাতের সময়") + " (" + shortDate(shared.date, isBangla) + ")"
        val message = title + "\n\n" + lines.joinToString("\n") + "\n\n" +
            text("Tap to use them in the Masjid Mode app:", "Masjid Mode অ্যাপে বসাতে চাপুন:") + "\n" + shared.toLink()
        runCatching {
            context.startActivity(
                Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, message), null)
            )
        }.onFailure { say(text("Could not open sharing.", "শেয়ার খোলা যায়নি।")) }
    }

    /** Background detection needs precise location and "Allow all the time"; ask for whichever is missing. */
    fun enableDetection() {
        when {
            !context.has(Manifest.permission.ACCESS_FINE_LOCATION) -> locationLauncher.launch(locationPermissions)
            !context.has(Manifest.permission.ACCESS_BACKGROUND_LOCATION) -> {
                say(text("Choose Permissions, Location, Allow all the time.", "Permissions থেকে Location, তারপর Allow all the time বাছুন।"))
                open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName)))
            }
        }
    }

    val mosqueActions = MosqueActions(
        readLocation = { onResult ->
            if (!context.has(Manifest.permission.ACCESS_FINE_LOCATION)) {
                locationLauncher.launch(locationPermissions)
                onResult(null, null, text("Allow precise location, then try again.", "Precise location-এর অনুমতি দিয়ে আবার চেষ্টা করুন।"))
            } else {
                scope.launch {
                    runCatching { container.locationProvider.currentLocation() }
                        .onSuccess { onResult(it.latitude, it.longitude, "") }
                        .onFailure { onResult(null, null, text("Location not found. Turn on Location.", "লোকেশন পাওয়া যায়নি। ফোনের Location চালু করুন।")) }
                }
            }
        },
        add = { mosque ->
            scope.launch {
                runCatching { container.mosques.add(mosque) }
                    .onSuccess {
                        say(text("Mosque saved.", "মসজিদ সংরক্ষিত হয়েছে।"))
                        enableDetection()
                    }
                    .onFailure { say(text("Could not save the mosque.", "মসজিদ সংরক্ষণ করা যায়নি।")) }
            }
        },
        remove = { mosque ->
            scope.launch {
                runCatching { container.mosqueGeofences.remove(mosque.id) }
                activeSessions.filter { it.sourceId == mosque.sessionSourceId }
                    .forEach { runCatching { container.silentSessions.end(it.id) } }
                container.mosques.remove(mosque.id)
            }
        },
        setEnabled = { mosque, enabled ->
            scope.launch {
                container.mosques.update(mosque.copy(isEnabled = enabled))
                if (enabled) enableDetection() else runCatching { container.mosqueGeofences.remove(mosque.id) }
            }
        },
        registerNfc = { waitingForNfc = it.id },
        relocate = { mosque ->
            scope.launch {
                say(text("Finding your location…", "লোকেশন খোঁজা হচ্ছে…"))
                val place = runCatching { container.locationProvider.currentLocation() }.getOrNull()
                when {
                    place == null -> say(text("Location not found. Turn on Location.", "লোকেশন পাওয়া যায়নি। ফোনের Location চালু করুন।"))
                    place.accuracy > 100 -> say(text("The location is not precise enough. Try near a window.", "লোকেশন যথেষ্ট নিখুঁত নয়। জানালার কাছে গিয়ে আবার চেষ্টা করুন।"))
                    else -> {
                        container.mosques.update(mosque.copy(latitude = place.latitude, longitude = place.longitude))
                        say(text("Location saved.", "লোকেশন সেভ হয়েছে।"))
                    }
                }
            }
        },
        fixDetection = {
            if (detectionProblem == DetectionProblem.LOCATION_OFF) open(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) else enableDetection()
        },
        scanQr = {
            scanCode { code ->
                val mosque = container.mosques.getByQrCodeId(code.removePrefix("MASJIDMODE:"))
                when {
                    SharedTimes.parse(code) != null -> receive(code)
                    mosque != null -> quietAt(mosque)
                    else -> say(text("No saved mosque matches this code.", "এই কোডের কোনো সংরক্ষিত মসজিদ নেই।"))
                }
            }
        }
    )

    val onNfcTag: (String) -> Unit = { tagId ->
        scope.launch {
            val pending = waitingForNfc?.let { container.mosques.getById(it) }
            if (pending != null) {
                container.mosques.update(pending.copy(nfcTagId = tagId))
                waitingForNfc = null
                say(text("NFC tag added.", "NFC ট্যাগ যোগ হয়েছে।"))
            } else {
                container.mosques.getByNfcTagId(tagId)?.let(::quietAt)
            }
        }
    }
    // Re-set after every recomposition so the listener never uses old settings.
    SideEffect { (context as? MainActivity)?.setNfcTagListener(onNfcTag) }
    DisposableEffect(context) { onDispose { (context as? MainActivity)?.setNfcTagListener(null) } }

    val prayers = prayerRows.map { it.toUiModel() }
    val plan = settings.ramadanPlan(today)
    val todaysPrayers = prayerRows
        .filter { PrayerScheduleRepository.appliesOn(it.prayerName, today) }
        .map { plan.adjust(it, today).toUiModel() }
    val ramadanTimesInUse = today in plan.month && plan.jamaat.isNotEmpty()
    // Every Jamaat time, Jumu'ah as well as Dhuhr, as they are used now.
    fun jamaatTimes(ramadan: Boolean) = prayers.filter { it.usesJamaat && it.jamaat != null }.associate { it.key to it.jamaat!! } +
        if (ramadan) plan.jamaat.mapValues { LocalTime.parse(it.value) } else emptyMap()
    val jamaatTimes = jamaatTimes(ramadanTimesInUse)
    val receivedForRamadan = jamaatTimes(true)
    val fasts = remember(
        plan.month, settings.latitude, settings.longitude, settings.timezoneId,
        settings.calculationMethod, settings.asrMethod, settings.highLatitudeRule
    ) { container.prayerTimeCalculator.fastsOf(plan.month, settings) }
    val nextKey = nextPrayer(todaysPrayers, now.toLocalTime())?.key

    val quietToday = recentSessions
        .filter { it.sourceType == "PRAYER" && it.sourceId.startsWith("$today:") && it.status != "FAILED" }
        .map { it.sourceId.substringAfter(':') }
        .toSet()

    fun savePrayer(updated: PrayerScheduleUi) {
        val current = prayerRows.firstOrNull { it.prayerName == updated.key } ?: return
        scope.launch {
            runCatching {
                container.prayerSchedules.saveRecurring(
                    current.copy(
                        waqtTime = updated.waqt?.toString(),
                        jamaatTime = updated.jamaat?.toString(),
                        sourceType = if (updated.waqtIsManual) "MANUAL" else "AUTOMATIC",
                        triggerBasis = if (updated.usesJamaat) "JAMAAT_TIME" else "WAQT_START",
                        offsetMinutes = updated.offsetMinutes,
                        silentDurationMinutes = updated.durationMinutes,
                        soundProfile = updated.soundProfile,
                        isEnabled = updated.isEnabled
                    )
                )
                container.prayerAutomationPlanner.rebuildNextDays()
            }.onSuccess {
                val name = prayerLabel(updated.key, isBangla)
                say(
                    when {
                        !updated.isEnabled -> text("$name is off.", "$name বন্ধ করা হয়েছে।")
                        updated.needsJamaatTime -> text("$name still needs a Jamaat time.", "$name চালু করতে জামাতের সময় দিন।")
                        else -> text("$name saved for every day.", "$name প্রতিদিনের জন্য সংরক্ষিত হয়েছে।")
                    }
                )
            }.onFailure { say(text("Could not save.", "সংরক্ষণ করা যায়নি।")) }
        }
    }

    val qiblaBearing = remember(settings.latitude, settings.longitude) {
        val latitude = settings.latitude
        val longitude = settings.longitude
        if (latitude == null || longitude == null) null else Qibla.bearing(latitude, longitude)
    }

    // The widget follows every change of times, language or quiet session.
    LaunchedEffect(settings, todaysPrayers, session) { runCatching { container.widget.refresh() } }

    val khatamJuz = if (settings.khatamYear == plan.month.hijriYear) settings.khatamJuz else 0
    val ramadanActions = RamadanActions(
        setTarawih = { enabled, minutes -> scope.launch { container.settings.updateTarawih(enabled, minutes) } },
        setJamaat = { prayer, time -> scope.launch { container.settings.updateRamadanJamaat(prayer, time) } },
        setKhatam = { scope.launch { container.settings.updateKhatam(plan.month.hijriYear, it) } },
        // Seeing the moon a day later moves the Hijri calendar back a day.
        moveFirstFast = { days -> scope.launch { container.settings.updateHijriAdjustment(settings.hijriAdjustmentDays - days) } },
        setLength = { scope.launch { container.settings.updateRamadanLength(plan.month.hijriYear, it) } },
        setAlarm = { time ->
            runCatching {
                context.startActivity(
                    Intent(AlarmClock.ACTION_SET_ALARM)
                        .putExtra(AlarmClock.EXTRA_HOUR, time.hour)
                        .putExtra(AlarmClock.EXTRA_MINUTES, time.minute)
                        .putExtra(AlarmClock.EXTRA_MESSAGE, text("Sehri", "সেহরি"))
                )
            }.onFailure { say(text("No clock app could be opened.", "ফোনের ঘড়ি অ্যাপ খোলা যায়নি।")) }
        },
        onBack = { goTo(AppPage.HOME) }
    )

    val setupSteps = listOf(
        SetupStep(
            text("Your location", "আপনার লোকেশন"),
            text("To calculate prayer times. Stays on this phone.", "নামাজের সময় হিসাব করতে। এই ফোনেই থাকে।"),
            settings.latitude != null,
            text("Use current location", "বর্তমান লোকেশন নিন"),
            refreshLocation
        ),
        SetupStep(
            text("Permission to go quiet", "নীরব করার অনুমতি"),
            text("Find Masjid Mode in the list and turn it on.", "তালিকা থেকে Masjid Mode চালু করুন।"),
            policyAllowed,
            text("Allow going quiet", "নীরব করার অনুমতি দিন"),
            openPolicySettings
        ),
        SetupStep(
            text("Start on time", "ঠিক সময়ে চালু হওয়া"),
            text("To go quiet and restore sound on time.", "সময়মতো নীরব হতে ও ফিরতে।"),
            alarmsAllowed,
            text("Allow alarms", "সময়ের অনুমতি দিন"),
            openAlarmSettings
        ),
        SetupStep(
            text("Notifications", "নোটিফিকেশন"),
            text("To tell you when your phone is quiet.", "ফোন নীরব থাকলে জানাতে।"),
            notificationsAllowed,
            text("Allow notifications", "নোটিফিকেশন চালু করুন")
        ) {
            if (Build.VERSION.SDK_INT >= 33) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            else openNotificationSettings()
        },
        SetupStep(
            text("Battery permission", "ব্যাটারির অনুমতি"),
            text("So battery saving never stops the app.", "ব্যাটারি সেভার যেন অ্যাপ না থামায়।"),
            batteryAllowed,
            text("Allow in the background", "পেছনে চলার অনুমতি দিন"),
            openBatterySettings
        ),
        SetupStep(
            text("Jamaat times", "জামাতের সময়"),
            text("Enter your mosque's times once.", "আপনার মসজিদের সময় একবার দিন।"),
            prayers.isNotEmpty() && prayers.none { it.needsJamaatTime },
            text("Enter Jamaat times", "জামাতের সময় দিন")
        ) { goTo(AppPage.PRAYER) },
        SetupStep(
            text("Turn on automation", "অটোমেশন চালু"),
            text("The last step.", "সব শেষে একবার চালু করুন।"),
            settings.prayerAutomationEnabled,
            text("Turn on", "চালু করুন")
        ) { setAutomation(true) }
    )
    val stepsLeft = setupSteps.count { !it.done }

    // The quiet page has nothing to show once the session ends.
    LaunchedEffect(session == null, page) {
        if (page == AppPage.QUIET) {
            delay(1_500)
            if (session == null) goTo(AppPage.HOME)
        }
    }
    BackHandler(enabled = page != AppPage.HOME) {
        goTo(if (page in setOf(AppPage.EDITOR, AppPage.SHARE, AppPage.RECEIVED)) AppPage.PRAYER else AppPage.HOME)
    }

    backupToRestore?.let { backup ->
        AlertDialog(
            onDismissRequest = { backupToRestore = null },
            title = { TitleText(text("Restore this backup?", "এই ব্যাকআপ ফেরাবেন?"), size = 22.sp) },
            text = {
                Text(
                    text(
                        "Backup of ${fullDate(backup.date, false)}, with ${backup.mosques.size} mosques. It replaces your current times, settings and mosques.",
                        "${fullDate(backup.date, true)}-এর ব্যাকআপ, মসজিদ ${backup.mosques.size.localDigits(true)}টি। এখনকার সময়, সেটিংস ও মসজিদের জায়গায় এগুলো বসবে।"
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    backupToRestore = null
                    scope.launch {
                        runCatching { container.backups.restore(backup) }
                            .onSuccess { say(text("Backup restored.", "ব্যাকআপ ফিরে এসেছে।")) }
                            .onFailure { say(text("Could not restore everything.", "সবকিছু ফেরানো যায়নি।")) }
                    }
                }) { Text(text("Restore", "ফেরান")) }
            },
            dismissButton = { TextButton(onClick = { backupToRestore = null }) { Text(text("Cancel", "বাতিল")) } }
        )
    }

    Scaffold(
        containerColor = LocalAppColors.current.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar, Modifier.navigationBarsPadding()) },
        bottomBar = { if (page != AppPage.QUIET) BottomNavigation(page, isBangla, goTo) }
    ) { padding ->
        val bottom = padding.calculateBottomPadding()
        when (page) {
            AppPage.HOME -> HomeScreen(
                bottom, isBangla, now, todaysPrayers, quietToday, settings.moon, ramadanSummary(now, plan.month, fasts, isBangla),
                automationOn = settings.prayerAutomationEnabled,
                setupStepsLeft = stepsLeft,
                session = session,
                onOpenSetup = { goTo(AppPage.SETUP) },
                onOpenPrayer = { goTo(AppPage.PRAYER) },
                onOpenQuiet = { goTo(AppPage.QUIET) },
                onOpenRamadan = { goTo(AppPage.RAMADAN) },
                onOpenCalendar = { goTo(AppPage.CALENDAR) },
                qiblaText = qiblaBearing?.let { directionText(it, isBangla) } ?: text("Set location", "লোকেশন দিন"),
                onOpenQibla = { goTo(AppPage.QIBLA) },
                onQuietFor = ::quietFor,
                updateReady = updateState is UpdateState.Available,
                onOpenUpdate = { goTo(AppPage.SETTINGS) }
            )
            AppPage.PRAYER -> PrayerScreen(
                bottom, isBangla, prayers, nextKey, settings.latitude != null,
                ramadanTimesInUse = ramadanTimesInUse,
                onOpenRamadan = { goTo(AppPage.RAMADAN) },
                onOpenShare = { goTo(AppPage.SHARE) },
                onEdit = {
                    editingKey = it
                    goTo(AppPage.EDITOR)
                },
                onEnabledChange = { prayer, enabled -> savePrayer(prayer.copy(isEnabled = enabled)) }
            )
            AppPage.EDITOR -> prayers.firstOrNull { it.key == editingKey }?.let { prayer ->
                PrayerEditorScreen(bottom, isBangla, prayer, onBack = { goTo(AppPage.PRAYER) }) {
                    savePrayer(it)
                    goTo(AppPage.PRAYER)
                }
            }
            AppPage.RAMADAN -> RamadanScreen(
                bottom, isBangla, now, plan, fasts, prayers, khatamJuz,
                canMoveEarlier = settings.hijriAdjustmentDays < 2,
                canMoveLater = settings.hijriAdjustmentDays > -2,
                actions = ramadanActions
            )
            AppPage.QIBLA -> {
                val heading = if (qiblaBearing == null) Heading.Missing else rememberHeading(settings.latitude!!, settings.longitude!!).value
                QiblaScreen(bottom, isBangla, qiblaBearing, heading, refreshLocation) { goTo(AppPage.HOME) }
            }
            AppPage.CALENDAR -> CalendarScreen(bottom, isBangla, today, settings.moon) { goTo(AppPage.HOME) }
            AppPage.SHARE -> ShareScreen(
                bottom, isBangla, jamaatTimes, ramadanTimesInUse, today, mosques.map { it.name },
                onShare = ::shareTimes,
                onScan = {
                    scanCode { receive(it) }
                },
                onPaste = {
                    val clip = context.getSystemService(ClipboardManager::class.java).primaryClip
                    receive(clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty())
                },
                onBack = { goTo(AppPage.PRAYER) }
            )
            AppPage.RECEIVED -> received?.let(SharedTimes::parse)?.let { shared ->
                ReceivedTimesScreen(
                    bottom, isBangla, shared, if (shared.isRamadan) receivedForRamadan else jamaatTimes, today,
                    onApply = {
                        scope.launch {
                            runCatching { container.useSharedTimes(shared) }
                                .onSuccess {
                                    say(
                                        if (settings.prayerAutomationEnabled) text("New times are in use.", "নতুন সময় বসানো হয়েছে।")
                                        else text("Times saved. Turn on the automation in Settings.", "সময় বসেছে। এখন সেটিংস থেকে অটোমেশন চালু করুন।")
                                    )
                                }
                                .onFailure { say(text("Could not save.", "সংরক্ষণ করা যায়নি।")) }
                            goTo(AppPage.PRAYER)
                        }
                    },
                    onBack = { goTo(AppPage.PRAYER) }
                )
            }
            AppPage.MOSQUES -> MosquesScreen(
                bottom, isBangla, mosques, waitingForNfc,
                nfcAvailable = context.packageManager.hasSystemFeature(PackageManager.FEATURE_NFC),
                actions = mosqueActions,
                today = today,
                events = recentEvents,
                problem = detectionProblem
            )
            AppPage.HISTORY -> HistoryScreen(bottom, isBangla, today, recentSessions, recentEvents)
            AppPage.SETTINGS -> SettingsScreen(
                bottom, isBangla, settings,
                mosqueGpsOk = detectionProblem == null || mosques.none { it.isGeofenced },
                permissionsOk = policyAllowed && alarmsAllowed && notificationsAllowed && batteryAllowed && settings.latitude != null,
                installedVersion = container.updater.installedName,
                update = updateState,
                actions = SettingsActions(
                    setAutomation = setAutomation,
                    setSound = { profile, restore ->
                        if (!restore && activeSessions.isNotEmpty()) {
                            say(text("Restore the sound first.", "আগে চলমান নীরব সেশন শেষ করুন।"))
                        } else {
                            scope.launch {
                                if (profile != settings.defaultSoundProfile) container.prayerSchedules.updateSoundProfileForAll(profile)
                                container.settings.updateSoundSettings(profile, restore)
                            }
                        }
                    },
                    refreshLocation = refreshLocation,
                    setCalculation = { method, asr -> scope.launch { container.settings.updateCalculation(method, asr) } },
                    setHighLatitudeRule = { scope.launch { container.settings.updateHighLatitudeRule(it) } },
                    setHijriAdjustment = { scope.launch { container.settings.updateHijriAdjustment(it) } },
                    setLanguage = { scope.launch { container.settings.updateLanguage(it) } },
                    setDarkTheme = { scope.launch { container.settings.updateDarkTheme(it) } },
                    openSetup = { goTo(AppPage.SETUP) },
                    setReminders = { enabled, off -> scope.launch { container.settings.updateReminders(enabled, off) } },
                    addWidget = {
                        if (!runCatching { container.widget.askToAdd() }.getOrDefault(false)) {
                            say(text("Hold an empty place on the home screen, tap Widgets and choose Masjid Mode.", "হোম স্ক্রিনের ফাঁকা জায়গা চেপে ধরে Widgets থেকে Masjid Mode বাছুন।"))
                        }
                    },
                    saveBackup = {
                        runCatching { saveBackup.launch("masjid-mode-backup-$today.json") }
                            .onFailure { say(text("No file app could be opened.", "ফাইল রাখার অ্যাপ পাওয়া যায়নি।")) }
                    },
                    restoreBackup = pickBackup,
                    checkUpdate = { container.updater.check() },
                    installUpdate = {
                        val otherKey = (updateState as? UpdateState.Failed)?.problem == UpdateProblem.OTHER_KEY
                        if (otherKey) {
                            // Android cannot replace the app here, so the browser keeps the file for after its removal.
                            open(Intent(Intent.ACTION_VIEW, Uri.parse(it.url)))
                        } else if (container.updater.canInstall()) {
                            container.updater.install(it)
                        } else {
                            say(text("Allow Masjid Mode here, then tap Update again.", "এখানে Masjid Mode-কে অনুমতি দিয়ে আবার আপডেট চাপুন।"))
                            open(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName)))
                        }
                    }
                )
            )
            AppPage.SETUP -> SetupScreen(
                bottom, isBangla, setupSteps,
                canTest = policyAllowed && alarmsAllowed,
                onTest = { quietFor(1) },
                onRestoreBackup = pickBackup,
                onBack = { goTo(AppPage.HOME) }
            )
            AppPage.QUIET -> if (session != null) {
                QuietScreen(isBangla, session) {
                    scope.launch {
                        runCatching { container.silentSessions.endAll() }
                            .onSuccess { goTo(AppPage.HOME) }
                            .onFailure { say(automationProblemText(it, isBangla)) }
                    }
                }
            } else {
                Box(Modifier.fillMaxSize().background(LocalAppColors.current.hero))
            }
        }
    }
}

private fun Context.has(permission: String) = checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

private fun PrayerTimeCalculator.fastsOf(month: RamadanMonth, settings: UserSettings): List<FastDay> {
    val latitude = settings.latitude ?: return emptyList()
    val longitude = settings.longitude ?: return emptyList()
    return runCatching {
        (0 until month.length).map { index ->
            FastDay.from(
                index + 1,
                calculate(
                    latitude, longitude, month.first.plusDays(index.toLong()), settings.timezoneId,
                    PrayerCalculationMethod.valueOf(settings.calculationMethod),
                    AsrMethod.valueOf(settings.asrMethod),
                    HighLatitudeRuleOption.valueOf(settings.highLatitudeRule)
                )
            )
        }
    }.getOrDefault(emptyList())
}

/** The line on Home: days to go, or the next Sehri or Iftar. */
internal fun ramadanSummary(now: LocalDateTime, month: RamadanMonth, fasts: List<FastDay>, isBangla: Boolean): String {
    val today = now.toLocalDate()
    if (today == month.eid) return uiText(isBangla, "Eid Mubarak", "ঈদ মোবারক")
    val number = month.fastNumber(today)
    if (number == null) {
        val days = (month.first.toEpochDay() - today.toEpochDay()).toInt()
        return uiText(isBangla, "In $days days", "আর ${days.localDigits(true)} দিন")
    }
    val day = fasts.getOrNull(number - 1) ?: return uiText(isBangla, "Fast $number", "রোজা ${number.localDigits(true)}")
    val tomorrow = fasts.getOrNull(number)
    return when {
        now.toLocalTime() < day.sehriEnds -> uiText(isBangla, "Sehri ends ${shortClock(day.sehriEnds, false)}", "সেহরি শেষ ${shortClock(day.sehriEnds, true)}")
        now.toLocalTime() < day.iftar -> uiText(isBangla, "Iftar ${shortClock(day.iftar, false)}", "ইফতার ${shortClock(day.iftar, true)}")
        tomorrow != null -> uiText(isBangla, "Sehri ends ${shortClock(tomorrow.sehriEnds, false)}", "সেহরি শেষ ${shortClock(tomorrow.sehriEnds, true)}")
        else -> uiText(isBangla, "Fast $number", "রোজা ${number.localDigits(true)}")
    }
}
