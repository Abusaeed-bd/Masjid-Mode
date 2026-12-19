package com.abusaeedbd.masjidmode.feature.prayer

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
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abusaeedbd.masjidmode.ui.PrayerScheduleUi
import com.abusaeedbd.masjidmode.ui.components.PageHeader
import com.abusaeedbd.masjidmode.ui.components.PreviewNotice
import com.abusaeedbd.masjidmode.ui.components.StatusPill
import com.abusaeedbd.masjidmode.ui.uiText
import kotlin.math.roundToInt

@Composable
fun PrayerScreen(
    contentPadding: PaddingValues,
    isBangla: Boolean,
    schedules: List<PrayerScheduleUi>,
    locationLabel: String,
    calculationSummary: String,
    onOpenSettings: () -> Unit,
    onUpdateSchedule: (PrayerScheduleUi) -> Unit
) {
    var editingPrayer by remember { mutableStateOf<PrayerScheduleUi?>(null) }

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
            uiText(isBangla, "Keep Waqt Start and Jamaat Time separate.", "ওয়াক্ত শুরু ও জামাতের সময় আলাদাভাবে রাখুন।")
        )

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(11.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        uiText(isBangla, "Prayer location", "নামাজের স্থান"),
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        locationLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onOpenSettings) {
                    Text(uiText(isBangla, "Set up", "সেট করুন"))
                }
            }
        }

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

        schedules.forEach { prayer ->
            PrayerScheduleCard(
                prayer = prayer,
                isBangla = isBangla,
                onEdit = { editingPrayer = prayer }
            )
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    uiText(isBangla, "Automatic calculation", "স্বয়ংক্রিয় সময় নির্ধারণ"),
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    calculationSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onOpenSettings) {
                    Text(uiText(isBangla, "Calculation settings", "গণনার সেটিংস"))
                }
            }
        }

        PreviewNotice(
            uiText(
                isBangla,
                "Prayer schedule edits are saved on this device. Automatic prayer calculation uses your saved location; automatic sound sessions still require final setup and testing.",
                "নামাজের সময়সূচি এই ডিভাইসে সংরক্ষিত হয়। স্বয়ংক্রিয় সময় গণনার জন্য লোকেশন প্রয়োজন; সাউন্ড অটোমেশন এখনো চূড়ান্ত সংযোগ ও পরীক্ষার অপেক্ষায়।"
            )
        )
    }

    editingPrayer?.let { prayer ->
        PrayerEditorDialog(
            prayer = prayer,
            isBangla = isBangla,
            onDismiss = { editingPrayer = null },
            onSave = {
                onUpdateSchedule(it)
                editingPrayer = null
            }
        )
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
                        uiText(isBangla, "Daily prayer", "দৈনিক নামাজ"),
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
private fun TimeValue(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(13.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun PrayerEditorDialog(
    prayer: PrayerScheduleUi,
    isBangla: Boolean,
    onDismiss: () -> Unit,
    onSave: (PrayerScheduleUi) -> Unit
) {
    var waqt by remember(prayer) { mutableStateOf(prayer.waqtStart) }
    var jamaat by remember(prayer) { mutableStateOf(prayer.jamaatTime) }
    var basis by remember(prayer) { mutableStateOf(prayer.triggerBasis) }
    var offsetMinutes by remember(prayer) { mutableStateOf(prayer.offsetMinutes) }
    var duration by remember(prayer) { mutableStateOf(prayer.durationMinutes) }
    var soundProfile by remember(prayer) { mutableStateOf(prayer.soundProfile) }
    var timeError by remember(prayer) { mutableStateOf(false) }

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
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = waqt,
                    onValueChange = { waqt = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(uiText(isBangla, "Waqt Start", "ওয়াক্ত শুরু")) },
                    placeholder = { Text("e.g. 05:20 AM") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = jamaat,
                    onValueChange = { jamaat = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(uiText(isBangla, "Jamaat Time", "জামাতের সময়")) },
                    placeholder = { Text("e.g. 05:45 AM") },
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
                Text(
                    uiText(isBangla, "Start offset", "চালু হওয়ার সময়ের ব্যবধান"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    when {
                        offsetMinutes > 0 -> uiText(isBangla, "${offsetMinutes} min earlier", "${offsetMinutes} মিনিট আগে")
                        offsetMinutes < 0 -> uiText(isBangla, "${-offsetMinutes} min later", "${-offsetMinutes} মিনিট পরে")
                        else -> uiText(isBangla, "At the selected time", "নির্ধারিত সময়েই")
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Slider(
                    value = offsetMinutes.toFloat(),
                    onValueChange = { value ->
                        offsetMinutes = (value / 5f).roundToInt().times(5).coerceIn(-120, 120)
                    },
                    valueRange = -120f..120f,
                    steps = 47
                )
                Text(
                    uiText(
                        isBangla,
                        "Positive = earlier; negative = later. Range: 2 hours before to 2 hours after.",
                        "ধনাত্মক মানে আগে, ঋণাত্মক মানে পরে। সীমা: ২ ঘণ্টা আগে থেকে ২ ঘণ্টা পরে।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    uiText(isBangla, "Sound profile", "সাউন্ড প্রোফাইল"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = soundProfile == "SILENT",
                        onClick = { soundProfile = "SILENT" },
                        label = { Text(uiText(isBangla, "Silent", "সাইলেন্ট")) }
                    )
                    FilterChip(
                        selected = soundProfile == "VIBRATE",
                        onClick = { soundProfile = "VIBRATE" },
                        label = { Text(uiText(isBangla, "Vibrate", "ভাইব্রেট")) }
                    )
                }
                Text(
                    uiText(isBangla, "Silent duration", "নীরব থাকার সময়"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(20, 25, 30, 45, 60).forEach { minutes ->
                        FilterChip(
                            selected = duration == minutes,
                            onClick = { duration = minutes },
                            label = { Text(minutes.toString() + " min") }
                        )
                    }
                }
                if (timeError) {
                    Text(
                        uiText(
                            isBangla,
                            "Enter a valid time (e.g. 05:20 AM). The selected trigger time cannot be blank.",
                            "সঠিক সময় লিখুন (যেমন 05:20 AM)। নির্বাচিত ট্রিগারের সময় খালি রাখা যাবে না।"
                        ),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text(
                    uiText(
                        isBangla,
                        "Use 12-hour time with AM/PM, or 24-hour HH:mm.",
                        "AM/PM-সহ ১২ ঘণ্টার সময় অথবা ২৪ ঘণ্টার HH:mm ব্যবহার করুন।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val triggerMissing = if (basis == "WAQT") waqt.isBlank() else jamaat.isBlank()
                    val invalidWaqt = waqt.isNotBlank() && !isValidTime(waqt)
                    val invalidJamaat = jamaat.isNotBlank() && !isValidTime(jamaat)
                    timeError = triggerMissing || invalidWaqt || invalidJamaat
                    if (!timeError) {
                        onSave(
                            prayer.copy(
                                waqtStart = waqt.trim(),
                                jamaatTime = jamaat.trim(),
                                triggerBasis = basis,
                                offsetMinutes = offsetMinutes,
                                durationMinutes = duration,
                                soundProfile = soundProfile
                            )
                        )
                    }
                }
            ) {
                Text(uiText(isBangla, "Save", "সংরক্ষণ"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(uiText(isBangla, "Cancel", "বাতিল"))
            }
        }
    )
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


private fun isValidTime(value: String): Boolean {
    val formats = listOf(
        java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.ENGLISH),
        java.time.format.DateTimeFormatter.ofPattern("hh:mm a", java.util.Locale.ENGLISH),
        java.time.format.DateTimeFormatter.ofPattern("H:mm", java.util.Locale.ENGLISH),
        java.time.format.DateTimeFormatter.ofPattern("HH:mm", java.util.Locale.ENGLISH)
    )
    return formats.any { formatter ->
        runCatching {
            java.time.LocalTime.parse(value.trim().uppercase(java.util.Locale.ENGLISH), formatter)
        }.isSuccess
    }
}
