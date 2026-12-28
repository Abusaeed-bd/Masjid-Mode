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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import com.abusaeedbd.masjidmode.ui.components.PageIntro
import com.abusaeedbd.masjidmode.ui.components.PreviewNotice
import com.abusaeedbd.masjidmode.ui.components.StatusPill
import com.abusaeedbd.masjidmode.ui.uiText
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material.icons.filled.Close
import com.abusaeedbd.masjidmode.ui.displayTime
import com.abusaeedbd.masjidmode.ui.parseDisplayTime
import com.abusaeedbd.masjidmode.ui.prayerLabel
import android.app.TimePickerDialog
import androidx.compose.ui.platform.LocalContext
import java.time.LocalTime
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.rememberCoroutineScope
import com.abusaeedbd.masjidmode.ui.correctHalfOfDay
import kotlinx.coroutines.launch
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
        PageIntro(
            uiText(isBangla, "Keep Waqt Start and Jamaat Time separate.", "ওয়াক্ত শুরু ও জামাতের সময় আলাদাভাবে রাখুন।")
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
                uiText(isBangla, "Daily prayers", "পাঁচ ওয়াক্ত নামাজ"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            StatusPill(uiText(isBangla, "5 prayers + Jumu'ah", "৫ ওয়াক্ত ও জুমা"))
        }

        schedules.forEach { prayer ->
            PrayerScheduleCard(
                prayer = prayer,
                isBangla = isBangla,
                onEdit = { editingPrayer = prayer },
                onEnabledChange = { onUpdateSchedule(prayer.copy(isEnabled = it)) }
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
                    uiText(isBangla, "Automatic calculation", "স্বয়ংক্রিয় সময় নির্ধারণ"),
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
                "Your changes apply to every day. Prayer times are calculated from your saved location.",
                "আপনার পরিবর্তন প্রতিদিনের জন্য সংরক্ষিত হয়। নামাজের সময় আপনার লোকেশন থেকে হিসাব করা হয়।"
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
    onEdit: () -> Unit,
    onEnabledChange: (Boolean) -> Unit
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
                    Text(prayerLabel(prayer.key, isBangla), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (prayer.key == "JUMUAH") uiText(isBangla, "Fridays, instead of Dhuhr", "শুক্রবার, যোহরের বদলে") else uiText(isBangla, "Every day", "প্রতিদিন"),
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
                Switch(checked = prayer.isEnabled, onCheckedChange = onEnabledChange)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TimeValue(
                    title = uiText(isBangla, "WAQT START", "ওয়াক্ত শুরু"),
                    value = prayer.waqtStart.ifBlank { "— — : — —" },
                    modifier = Modifier.weight(1f)
                )
                TimeValue(
                    title = uiText(isBangla, "JAMAAT TIME", "জামাতের সময়"),
                    value = prayer.jamaatTime.ifBlank { "— — : — —" },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when {
                        !prayer.isEnabled -> uiText(isBangla, "Off", "বন্ধ")
                        prayer.needsJamaatTime -> uiText(isBangla, "Add the Jamaat time to turn this on", "চালু করতে জামাতের সময় দিন")
                        prayer.triggerBasis == "WAQT" -> uiText(isBangla, "Quiet from Waqt start", "ওয়াক্ত শুরু অনুযায়ী নীরব হবে")
                        else -> uiText(isBangla, "Quiet from Jamaat time", "জামাতের সময় অনুযায়ী নীরব হবে")
                    },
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
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var timeError by remember(prayer) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                prayerLabel(prayer.key, isBangla) + " " + uiText(isBangla, "schedule", "সময় নির্ধারণ"),
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    uiText(isBangla, "Go quiet based on", "কোন সময় অনুযায়ী নীরব হবে"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = basis == "JAMAAT",
                        onClick = { basis = "JAMAAT" },
                        label = { Text(uiText(isBangla, "Jamaat", "জামাত")) }
                    )
                    FilterChip(
                        selected = basis == "WAQT",
                        onClick = {
                            basis = "WAQT"
                            timeError = false
                        },
                        label = { Text(uiText(isBangla, "Waqt start", "ওয়াক্ত শুরু")) }
                    )
                }
                // Only the time in use is shown, so it cannot be entered in the wrong field.
                if (basis == "JAMAAT") {
                    TimeField(
                        label = uiText(isBangla, "Jamaat time", "জামাতের সময়"),
                        value = jamaat,
                        emptyText = uiText(isBangla, "Tap to set the time", "সময় দিতে এখানে চাপুন"),
                        openAt = waqt,
                        prayerKey = prayer.key,
                        isBangla = isBangla,
                        onChange = {
                            jamaat = it
                            timeError = false
                        }
                    )
                    if (timeError) {
                        Text(
                            uiText(isBangla, "Set the Jamaat time first.", "আগে জামাতের সময় দিন।"),
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    TimeField(
                        label = uiText(isBangla, "Waqt start", "ওয়াক্ত শুরু"),
                        value = waqt,
                        emptyText = uiText(isBangla, "Automatic", "স্বয়ংক্রিয়"),
                        openAt = waqt,
                        prayerKey = prayer.key,
                        isBangla = isBangla,
                        onChange = { waqt = it }
                    )
                }
                Text(
                    uiText(isBangla, "Start offset", "চালু হওয়ার সময়ের ব্যবধান"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    when {
                        offsetMinutes > 0 -> uiText(isBangla, "${offsetMinutes} min earlier", "${offsetMinutes} মিনিট আগে")
                        offsetMinutes < 0 -> uiText(isBangla, "${-offsetMinutes} min later", "${-offsetMinutes} মিনিট পরে")
                        else -> uiText(isBangla, "At the selected time", "নির্ধারিত সময়েই")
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
                    uiText(isBangla, "Silent duration", "নীরব থাকার সময়"),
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
                            label = { Text(minutes.toString() + uiText(isBangla, " min", " মিনিট")) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    timeError = basis == "JAMAAT" && jamaat.isBlank()
                    if (timeError) {
                        scope.launch { scroll.animateScrollTo(0) }
                    } else {
                        onSave(
                            prayer.copy(
                                waqtStart = waqt,
                                jamaatTime = jamaat,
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

/** A tappable field that opens the phone's own clock picker, so no time is ever typed. */
@Composable
private fun TimeField(
    label: String,
    value: String,
    emptyText: String,
    openAt: String,
    prayerKey: String,
    isBangla: Boolean,
    onChange: (String) -> Unit
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = {
                    val start = parseDisplayTime(value) ?: parseDisplayTime(openAt) ?: LocalTime.NOON
                    TimePickerDialog(
                        context,
                        { _, hour, minute ->
                            onChange(displayTime(correctHalfOfDay(prayerKey, LocalTime.of(hour, minute)).toString()))
                        },
                        start.hour,
                        start.minute,
                        false
                    ).show()
                }
            ) { Text(value.ifBlank { emptyText }, style = MaterialTheme.typography.titleMedium) }
            if (value.isNotBlank()) {
                IconButton(onClick = { onChange("") }) {
                    Icon(Icons.Filled.Close, contentDescription = uiText(isBangla, "Clear", "মুছুন"))
                }
            }
        }
    }
}
