package com.abusaeedbd.masjidmode.feature.prayer

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abusaeedbd.masjidmode.domain.model.AsrMethod
import com.abusaeedbd.masjidmode.domain.model.CalculationMethodId
import com.abusaeedbd.masjidmode.domain.model.PrayerCalculationSettings
import com.abusaeedbd.masjidmode.domain.model.PrayerName
import com.abusaeedbd.masjidmode.domain.model.PrayerSchedule
import com.abusaeedbd.masjidmode.domain.model.ScheduleSource
import com.abusaeedbd.masjidmode.domain.model.SoundProfile
import com.abusaeedbd.masjidmode.domain.model.TriggerBasis
import com.abusaeedbd.masjidmode.service.prayer.PrayerAutomationManager
import com.abusaeedbd.masjidmode.service.prayer.PrayerTimeParser
import com.abusaeedbd.masjidmode.ui.PrayerScheduleUi
import com.abusaeedbd.masjidmode.ui.components.PageHeader
import com.abusaeedbd.masjidmode.ui.components.PreviewNotice
import com.abusaeedbd.masjidmode.ui.components.StatusPill
import com.abusaeedbd.masjidmode.ui.uiText
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PrayerScreen(
    contentPadding: PaddingValues,
    isBangla: Boolean,
    schedules: List<PrayerScheduleUi>,
    onUpdateSchedule: (PrayerScheduleUi) -> Unit
) {
    val context = LocalContext.current
    val automation = remember(context) { PrayerAutomationManager(context) }
    val scope = rememberCoroutineScope()

    var screenSchedules by remember { mutableStateOf(schedules) }
    var editingPrayer by remember { mutableStateOf<PrayerScheduleUi?>(null) }
    var latitude by rememberSaveable { mutableStateOf("") }
    var longitude by rememberSaveable { mutableStateOf("") }
    var calculationMethod by rememberSaveable { mutableStateOf(CalculationMethodId.KARACHI) }
    var asrMethod by rememberSaveable { mutableStateOf(AsrMethod.HANAFI) }
    var settingsMessage by remember { mutableStateOf<String?>(null) }
    var editError by remember { mutableStateOf<String?>(null) }
    var isSavingSettings by remember { mutableStateOf(false) }
    var isSavingPrayer by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var permissionRefresh by remember { mutableStateOf(0) }
    val alarmManager = remember(context) {
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    }
    val notificationManager = remember(context) {
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }
    val exactAlarmAllowed = remember(permissionRefresh) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
    }
    val notificationPolicyAllowed = remember(permissionRefresh) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.N || notificationManager.isNotificationPolicyAccessGranted
    }

    LaunchedEffect(automation) {
        val loaded = withContext(Dispatchers.IO) {
            val store = automation.settingsStore()
            val settings = store.load()
            if (settings != null) {
                automation.rebuildNextTwoDays()
            }
            val zone = ZoneId.of(settings?.timezoneId ?: ZoneId.systemDefault().id)
            val today = LocalDate.now(zone)
            val saved = automation.loadSchedules(today)
            Triple(settings, zone, saved)
        }

        loaded.first?.let { config ->
            latitude = config.latitude.toString()
            longitude = config.longitude.toString()
            calculationMethod = config.calculationMethod
            asrMethod = config.asrMethod
        }
        if (loaded.third.isNotEmpty()) {
            screenSchedules = loaded.third.map { it.toUi(loaded.second) }
            screenSchedules.forEach(onUpdateSchedule)
        }
        isLoading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(
            uiText(isBangla, "Prayer schedule", "নামাজের সময়সূচি"),
            uiText(
                isBangla,
                "Calculate Waqt times and manage local Jamaat times.",
                "ওয়াক্তের সময় হিসাব করুন এবং স্থানীয় জামাতের সময় নির্ধারণ করুন।"
            )
        )

        CalculationSettingsCard(
            isBangla = isBangla,
            latitude = latitude,
            longitude = longitude,
            calculationMethod = calculationMethod,
            asrMethod = asrMethod,
            isSaving = isSavingSettings,
            message = settingsMessage,
            onLatitudeChange = { latitude = it; settingsMessage = null },
            onLongitudeChange = { longitude = it; settingsMessage = null },
            onMethodChange = { calculationMethod = it },
            onAsrChange = { asrMethod = it },
            onSave = {
                val config = runCatching {
                    PrayerCalculationSettings(
                        latitude = latitude.trim().toDouble(),
                        longitude = longitude.trim().toDouble(),
                        timezoneId = ZoneId.systemDefault().id,
                        calculationMethod = calculationMethod,
                        asrMethod = asrMethod
                    )
                }.getOrElse {
                    settingsMessage = uiText(
                        isBangla,
                        "Enter valid latitude and longitude first.",
                        "আগে সঠিক অক্ষাংশ ও দ্রাঘিমাংশ লিখুন।"
                    )
                    return@CalculationSettingsCard
                }

                isSavingSettings = true
                settingsMessage = null
                scope.launch {
                    try {
                        val result = withContext(Dispatchers.IO) {
                            automation.settingsStore().save(config)
                            val rebuild = automation.rebuildNextTwoDays()
                            val today = LocalDate.now(ZoneId.of(config.timezoneId))
                            rebuild to automation.loadSchedules(today)
                        }
                        screenSchedules = result.second.map { it.toUi(ZoneId.of(config.timezoneId)) }
                        screenSchedules.forEach(onUpdateSchedule)
                        settingsMessage = if (result.first.status.name == "SCHEDULED") {
                            uiText(
                                isBangla,
                                "Prayer times calculated. Exact alarms: ${result.first.exactAlarms}; inexact: ${result.first.inexactAlarms}.",
                                "নামাজের সময় হিসাব হয়েছে। Exact alarm: ${result.first.exactAlarms}; inexact: ${result.first.inexactAlarms}।"
                            )
                        } else {
                            uiText(isBangla, "Location is required.", "লোকেশন প্রয়োজন।")
                        }
                    } catch (error: Exception) {
                        settingsMessage = error.message ?: uiText(isBangla, "Could not calculate prayer times.", "নামাজের সময় হিসাব করা যায়নি।")
                    } finally {
                        isSavingSettings = false
                    }
                }
            }
        )

        AccessSettingsCard(
            isBangla = isBangla,
            exactAlarmAllowed = exactAlarmAllowed,
            notificationPolicyAllowed = notificationPolicyAllowed,
            onOpenExactAlarm = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:" + context.packageName)
                            }
                        )
                    }
                }
            },
            onOpenNotificationPolicy = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                    }
                }
            },
            onRefresh = { permissionRefresh++ }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                uiText(isBangla, "Daily prayers", "পাঁচ ওয়াক্ত নামাজ"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            StatusPill(uiText(isBangla, "5 prayers", "৫ ওয়াক্ত"))
        }

        if (isLoading) {
            StatusPill(uiText(isBangla, "Loading saved schedule…", "সংরক্ষিত সময়সূচি লোড হচ্ছে…"))
        }

        screenSchedules.forEach { prayer ->
            PrayerScheduleCard(
                prayer = prayer,
                isBangla = isBangla,
                onEdit = {
                    editError = null
                    editingPrayer = prayer
                }
            )
        }

        PreviewNotice(
            uiText(
                isBangla,
                "Prayer schedules are stored on this device. Automatic calculation needs coordinates. Silent mode also needs Android Notification Policy Access; alarms may be inexact until exact-alarm access is granted.",
                "নামাজের সময়সূচি এই ফোনে সংরক্ষিত থাকে। স্বয়ংক্রিয় হিসাবের জন্য স্থানাঙ্ক প্রয়োজন। Silent চালাতে Android Notification Policy Access লাগতে পারে; exact-alarm access না থাকলে alarm দেরি করতে পারে।"
            )
        )
    }

    editingPrayer?.let { prayer ->
        PrayerEditorDialog(
            prayer = prayer,
            isBangla = isBangla,
            isSaving = isSavingPrayer,
            errorMessage = editError,
            onDismiss = { if (!isSavingPrayer) editingPrayer = null },
            onSave = { updated ->
                editError = null
                val settings = automation.settingsStore().load()
                val zone = ZoneId.of(settings?.timezoneId ?: ZoneId.systemDefault().id)
                val date = LocalDate.now(zone)

                isSavingPrayer = true
                scope.launch {
                    try {
                        val saved = withContext(Dispatchers.IO) {
                            val existing = automation.loadSchedules(date)
                                .firstOrNull { it.prayerName.name.equals(updated.name, ignoreCase = true) }
                            val timezoneId = settings?.timezoneId ?: zone.id

                            fun parseOptional(value: String) =
                                if (value.isBlank()) null
                                else PrayerTimeParser.toInstant(
                                    date,
                                    PrayerTimeParser.parseLocalTime(value),
                                    ZoneId.of(timezoneId)
                                )

                            val waqtChanged = updated.waqtStart.trim() != prayer.waqtStart.trim()
                            val waqt = if (waqtChanged || existing == null) {
                                parseOptional(updated.waqtStart)
                            } else {
                                existing.waqtStart
                            }
                            val jamaat = parseOptional(updated.jamaatTime)
                            val basis = if (updated.triggerBasis == "JAMAAT") TriggerBasis.JAMAAT_TIME else TriggerBasis.WAQT_START
                            require(
                                if (basis == TriggerBasis.JAMAAT_TIME) jamaat != null else waqt != null
                            ) {
                                if (basis == TriggerBasis.JAMAAT_TIME) {
                                    "Add a Jamaat Time or select Waqt Start as the trigger."
                                } else {
                                    "A Waqt Start time is required for this trigger."
                                }
                            }

                            val prayerName = PrayerName.valueOf(updated.name.uppercase(Locale.ENGLISH))
                            val source = if (waqtChanged) ScheduleSource.MANUAL
                                else existing?.source ?: ScheduleSource.MANUAL
                            val schedule = PrayerSchedule(
                                id = existing?.id ?: "prayer-${prayerName.name.lowercase()}-${date}",
                                prayerName = prayerName,
                                date = date,
                                timezoneId = timezoneId,
                                waqtStart = waqt,
                                jamaatTime = jamaat,
                                source = source,
                                isEnabled = true,
                                triggerBasis = basis,
                                triggerOffsetMinutes = updated.triggerOffsetMinutes,
                                silentDurationMinutes = updated.durationMinutes,
                                soundProfile = if (updated.soundProfile == "VIBRATE") SoundProfile.VIBRATE else SoundProfile.SILENT
                            )
                            automation.saveScheduleAndReschedule(schedule)
                            automation.loadSchedules(date)
                        }

                        screenSchedules = saved.map { it.toUi(zone) }
                        screenSchedules.forEach(onUpdateSchedule)
                        editingPrayer = null
                    } catch (error: Exception) {
                        editError = error.message ?: uiText(isBangla, "Could not save this schedule.", "সময়সূচি সংরক্ষণ করা যায়নি।")
                    } finally {
                        isSavingPrayer = false
                    }
                }
            }
        )
    }
}

@Composable
private fun CalculationSettingsCard(
    isBangla: Boolean,
    latitude: String,
    longitude: String,
    calculationMethod: CalculationMethodId,
    asrMethod: AsrMethod,
    isSaving: Boolean,
    message: String?,
    onLatitudeChange: (String) -> Unit,
    onLongitudeChange: (String) -> Unit,
    onMethodChange: (CalculationMethodId) -> Unit,
    onAsrChange: (AsrMethod) -> Unit,
    onSave: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    uiText(isBangla, "Prayer calculation settings", "নামাজের সময় গণনার সেটিংস"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            Text(
                uiText(
                    isBangla,
                    "Enter your prayer location coordinates. Automatic GPS detection will be added in a later milestone.",
                    "আপনার নামাজের স্থানের স্থানাঙ্ক দিন। স্বয়ংক্রিয় GPS শনাক্তকরণ পরবর্তী ধাপে যুক্ত হবে।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = latitude,
                    onValueChange = onLatitudeChange,
                    modifier = Modifier.weight(1f),
                    label = { Text(uiText(isBangla, "Latitude", "অক্ষাংশ")) },
                    placeholder = { Text("24.59") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = longitude,
                    onValueChange = onLongitudeChange,
                    modifier = Modifier.weight(1f),
                    label = { Text(uiText(isBangla, "Longitude", "দ্রাঘিমাংশ")) },
                    placeholder = { Text("88.27") },
                    singleLine = true
                )
            }
            Text(
                uiText(isBangla, "Calculation method", "হিসাবের পদ্ধতি"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    CalculationMethodId.KARACHI,
                    CalculationMethodId.MUSLIM_WORLD_LEAGUE,
                    CalculationMethodId.EGYPTIAN,
                    CalculationMethodId.UMM_AL_QURA,
                    CalculationMethodId.NORTH_AMERICA
                ).forEach { method ->
                    FilterChip(
                        selected = calculationMethod == method,
                        onClick = { onMethodChange(method) },
                        label = { Text(methodLabel(method)) }
                    )
                }
            }
            Text(
                uiText(isBangla, "Asr method", "আসরের পদ্ধতি"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = asrMethod == AsrMethod.HANAFI,
                    onClick = { onAsrChange(AsrMethod.HANAFI) },
                    label = { Text("Hanafi") }
                )
                FilterChip(
                    selected = asrMethod == AsrMethod.STANDARD,
                    onClick = { onAsrChange(AsrMethod.STANDARD) },
                    label = { Text(uiText(isBangla, "Standard", "স্ট্যান্ডার্ড")) }
                )
            }
            Button(onClick = onSave, enabled = !isSaving, modifier = Modifier.fillMaxWidth()) {
                Text(
                    if (isSaving) uiText(isBangla, "Calculating…", "হিসাব হচ্ছে…")
                    else uiText(isBangla, "Save & calculate prayer times", "সংরক্ষণ ও নামাজের সময় হিসাব")
                )
            }
            if (message != null) {
                Text(
                    message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun AccessSettingsCard(
    isBangla: Boolean,
    exactAlarmAllowed: Boolean,
    notificationPolicyAllowed: Boolean,
    onOpenExactAlarm: () -> Unit,
    onOpenNotificationPolicy: () -> Unit,
    onRefresh: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                uiText(isBangla, "Android automation access", "Android অটোমেশনের অনুমতি"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Silent / Notification Policy Access", style = MaterialTheme.typography.bodySmall)
                    Text(
                        uiText(
                            isBangla,
                            "Needed by Android to allow the app to switch to Silent.",
                            "ফোন Silent করার অনুমতি Android Settings থেকে দিতে হবে।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    if (notificationPolicyAllowed) uiText(isBangla, "Allowed", "অনুমোদিত")
                    else uiText(isBangla, "Needed", "প্রয়োজন"),
                    positive = notificationPolicyAllowed
                )
            }
            if (!notificationPolicyAllowed) {
                Button(onClick = onOpenNotificationPolicy, modifier = Modifier.fillMaxWidth()) {
                    Text(uiText(isBangla, "Grant Silent access", "Silent অনুমতি দিন"))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Exact Alarm Access", style = MaterialTheme.typography.bodySmall)
                    Text(
                        uiText(
                            isBangla,
                            "Without this access, Android may delay prayer and restore alarms.",
                            "এই অনুমতি না থাকলে নামাজ ও সাউন্ড ফেরানোর alarm দেরি হতে পারে।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    if (exactAlarmAllowed) uiText(isBangla, "Allowed", "অনুমোদিত")
                    else uiText(isBangla, "Needed", "প্রয়োজন"),
                    positive = exactAlarmAllowed
                )
            }
            if (!exactAlarmAllowed) {
                Button(onClick = onOpenExactAlarm, modifier = Modifier.fillMaxWidth()) {
                    Text(uiText(isBangla, "Grant exact alarm access", "Exact alarm অনুমতি দিন"))
                }
            }
            TextButton(onClick = onRefresh, modifier = Modifier.align(Alignment.End)) {
                Text(uiText(isBangla, "Refresh permission status", "অনুমতির অবস্থা আবার দেখুন"))
            }
        }
    }
}

@Composable
private fun PrayerScheduleCard(
    prayer: PrayerScheduleUi,
    isBangla: Boolean,
    onEdit: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(localPrayerName(prayer.name, isBangla), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (prayer.source == "AUTOMATIC") uiText(isBangla, "Calculated Waqt", "হিসাব করা ওয়াক্ত")
                        else uiText(isBangla, "Manual Waqt", "ম্যানুয়াল ওয়াক্ত"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onEdit) {
                    androidx.compose.material3.Icon(
                        Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 5.dp)
                    )
                    Text(uiText(isBangla, "Edit", "সম্পাদনা"))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TimeValue(
                    title = uiText(isBangla, "WAQT START", "ওয়াক্ত শুরু"),
                    value = prayer.waqtStart.ifBlank { "— — : — —" },
                    modifier = Modifier.weight(1f)
                )
                TimeValue(
                    title = uiText(isBangla, "JAMAAT TIME", "জামাতের সময়"),
                    value = prayer.jamaatTime.ifBlank { "— — : — —" },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    uiText(
                        isBangla,
                        if (prayer.triggerBasis == "WAQT") "Trigger: Waqt Start" else "Trigger: Jamaat Time",
                        if (prayer.triggerBasis == "WAQT") "ট্রিগার: ওয়াক্ত শুরু" else "ট্রিগার: জামাতের সময়"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    prayer.durationMinutes.toString() + " " + uiText(isBangla, "min", "মিনিট"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TimeValue(title: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(13.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun PrayerEditorDialog(
    prayer: PrayerScheduleUi,
    isBangla: Boolean,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (PrayerScheduleUi) -> Unit
) {
    var waqt by remember(prayer) { mutableStateOf(prayer.waqtStart) }
    var jamaat by remember(prayer) { mutableStateOf(prayer.jamaatTime) }
    var basis by remember(prayer) { mutableStateOf(prayer.triggerBasis) }
    var duration by remember(prayer) { mutableStateOf(prayer.durationMinutes) }
    var offset by remember(prayer) { mutableStateOf(prayer.triggerOffsetMinutes.toString()) }
    var soundProfile by remember(prayer) { mutableStateOf(prayer.soundProfile) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                localPrayerName(prayer.name, isBangla) + " " + uiText(isBangla, "schedule", "সময় নির্ধারণ"),
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = waqt,
                    onValueChange = { waqt = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(uiText(isBangla, "Waqt Start", "ওয়াক্ত শুরু")) },
                    placeholder = { Text("05:20") },
                    supportingText = { Text(uiText(isBangla, "24-hour format", "২৪ ঘণ্টার সময়")) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = jamaat,
                    onValueChange = { jamaat = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(uiText(isBangla, "Jamaat Time", "জামাতের সময়")) },
                    placeholder = { Text("05:45") },
                    supportingText = { Text(uiText(isBangla, "Optional; enter local mosque time", "ঐচ্ছিক; স্থানীয় মসজিদের সময় লিখুন")) },
                    singleLine = true
                )
                Text(
                    uiText(isBangla, "Trigger based on", "কোন সময় অনুযায়ী চালু হবে"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = basis == "WAQT",
                        onClick = { basis = "WAQT" },
                        label = { Text(uiText(isBangla, "Waqt Start", "ওয়াক্ত শুরু")) }
                    )
                    FilterChip(
                        selected = basis == "JAMAAT",
                        onClick = { basis = "JAMAAT" },
                        label = { Text(uiText(isBangla, "Jamaat", "জামাত")) }
                    )
                }
                OutlinedTextField(
                    value = offset,
                    onValueChange = { offset = it.filterIndexed { index, char -> char.isDigit() || (index == 0 && char == '-') } },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(uiText(isBangla, "Trigger offset (minutes)", "ট্রিগার সময়ের পার্থক্য (মিনিট)")) },
                    supportingText = { Text(uiText(isBangla, "Positive = earlier; negative = later", "ধনাত্মক = আগে; ঋণাত্মক = পরে")) },
                    singleLine = true
                )
                Text(
                    uiText(isBangla, "Silent duration", "নীরব থাকার সময়"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(20, 25, 30, 45, 60, 90).forEach { minutes ->
                        FilterChip(
                            selected = duration == minutes,
                            onClick = { duration = minutes },
                            label = { Text(minutes.toString() + " min") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = soundProfile == "SILENT",
                        onClick = { soundProfile = "SILENT" },
                        label = { Text(uiText(isBangla, "Silent", "নীরব")) }
                    )
                    FilterChip(
                        selected = soundProfile == "VIBRATE",
                        onClick = { soundProfile = "VIBRATE" },
                        label = { Text(uiText(isBangla, "Vibrate", "ভাইব্রেট")) }
                    )
                }
                if (errorMessage != null) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedOffset = offset.toIntOrNull()
                    if (parsedOffset != null) {
                        onSave(
                            prayer.copy(
                                waqtStart = waqt.trim(),
                                jamaatTime = jamaat.trim(),
                                triggerBasis = basis,
                                triggerOffsetMinutes = parsedOffset,
                                durationMinutes = duration,
                                soundProfile = soundProfile
                            )
                        )
                    }
                },
                enabled = !isSaving && offset.toIntOrNull() != null
            ) {
                Text(if (isSaving) uiText(isBangla, "Saving…", "সংরক্ষণ হচ্ছে…") else uiText(isBangla, "Save", "সংরক্ষণ"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(uiText(isBangla, "Cancel", "বাতিল"))
            }
        }
    )
}

private fun PrayerSchedule.toUi(zone: ZoneId): PrayerScheduleUi {
    val formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
    fun format(value: java.time.Instant?): String = value?.atZone(zone)?.format(formatter).orEmpty()
    return PrayerScheduleUi(
        name = prayerName.name.lowercase(Locale.ENGLISH).replaceFirstChar { it.uppercase(Locale.ENGLISH) }
            .let { if (it == "Dhuhr") "Dhuhr" else it },
        waqtStart = format(waqtStart),
        jamaatTime = format(jamaatTime),
        triggerBasis = if (triggerBasis == TriggerBasis.WAQT_START) "WAQT" else "JAMAAT",
        durationMinutes = silentDurationMinutes,
        soundProfile = soundProfile.name,
        source = source.name,
        triggerOffsetMinutes = triggerOffsetMinutes
    )
}

private fun methodLabel(method: CalculationMethodId): String = when (method) {
    CalculationMethodId.KARACHI -> "Karachi"
    CalculationMethodId.MUSLIM_WORLD_LEAGUE -> "MWL"
    CalculationMethodId.EGYPTIAN -> "Egyptian"
    CalculationMethodId.UMM_AL_QURA -> "Umm al-Qura"
    CalculationMethodId.NORTH_AMERICA -> "ISNA"
    else -> method.name.replace('_', ' ')
}

private fun localPrayerName(name: String, isBangla: Boolean): String {
    if (!isBangla) return name
    return when (name) {
        "Fajr" -> "ফজর"
        "Dhuhr" -> "জোহর"
        "Asr" -> "আসর"
        "Maghrib" -> "মাগরিব"
        "Isha" -> "এশা"
        else -> name
    }
}
