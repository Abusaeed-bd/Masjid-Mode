package com.abusaeedbd.masjidmode.feature.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abusaeedbd.masjidmode.ui.components.PageHeader
import com.abusaeedbd.masjidmode.ui.components.PreviewNotice
import com.abusaeedbd.masjidmode.ui.components.SettingGroupTitle
import com.abusaeedbd.masjidmode.ui.uiText

@Composable
fun SettingsScreen(
    contentPadding: PaddingValues,
    isBangla: Boolean,
    darkTheme: Boolean,
    latitude: Double?,
    longitude: Double?,
    locationStatus: String,
    calculationMethod: String,
    asrMethod: String,
    highLatitudeRule: String,
    hijriAdjustmentDays: Int,
    soundProfile: String,
    autoRestoreEnabled: Boolean,
    notificationPolicyAccessGranted: Boolean,
    prayerAutomationEnabled: Boolean,
    onPrayerAutomationChange: (Boolean) -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    onLanguageChange: (Boolean) -> Unit,
    onSetLocation: () -> Unit,
    onCalculationMethodChange: (String) -> Unit,
    onAsrMethodChange: (String) -> Unit,
    onHighLatitudeRuleChange: (String) -> Unit,
    onHijriAdjustmentChange: (Int) -> Unit,
    onSoundSettingsChange: (String, Boolean) -> Unit,
    onRequestNotificationPolicyAccess: () -> Unit,
    onOpenHealth: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PageHeader(
            uiText(isBangla, "Make it yours", "নিজের মতো সাজিয়ে নিন"),
            uiText(isBangla, "A calm experience, in your language and style.", "আপনার ভাষা ও পছন্দের সাজে একটি শান্ত অভিজ্ঞতা।")
        )

        SettingGroupTitle(uiText(isBangla, "PREFERENCES", "পছন্দসমূহ"))
        SettingsCard {
            SettingHeader(
                icon = Icons.Filled.Language,
                title = uiText(isBangla, "Language", "ভাষা"),
                subtitle = uiText(isBangla, "Choose your preferred language", "আপনার পছন্দের ভাষা বেছে নিন")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                FilterChip(selected = !isBangla, onClick = { onLanguageChange(false) }, label = { Text("English") })
                FilterChip(selected = isBangla, onClick = { onLanguageChange(true) }, label = { Text("বাংলা") })
            }
        }

        SettingsCard {
            SettingHeader(
                icon = Icons.Filled.DarkMode,
                title = uiText(isBangla, "Dark appearance", "ডার্ক মোড"),
                subtitle = uiText(isBangla, "Use a darker colour palette", "গাঢ় রঙের থিম ব্যবহার করুন")
            )
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    uiText(isBangla, if (darkTheme) "Dark theme is on" else "Light theme is on", if (darkTheme) "ডার্ক থিম চালু" else "লাইট থিম চালু"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Switch(checked = darkTheme, onCheckedChange = onDarkThemeChange)
            }
        }

        SettingGroupTitle(uiText(isBangla, "PRAYER CALCULATION", "নামাজের সময় গণনা"))
        SettingsCard {
            SettingHeader(
                icon = Icons.Filled.LocationOn,
                title = uiText(isBangla, "Prayer location", "নামাজের স্থান"),
                subtitle = if (latitude != null && longitude != null) {
                    String.format(java.util.Locale.ENGLISH, "%.5f, %.5f", latitude, longitude)
                } else {
                    uiText(isBangla, "Location not set", "লোকেশন নির্ধারণ করা হয়নি")
                }
            )
            Button(onClick = onSetLocation, modifier = Modifier.fillMaxWidth()) {
                androidx.compose.material3.Icon(Icons.Filled.LocationOn, contentDescription = null)
                Text(
                    uiText(isBangla, if (latitude == null) "Use current location" else "Refresh current location", if (latitude == null) "বর্তমান লোকেশন নিন" else "লোকেশন আপডেট করুন"),
                    modifier = Modifier.padding(start = 7.dp)
                )
            }
            if (locationStatus.isNotBlank()) {
                Text(locationStatus, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }
            Text(
                uiText(isBangla, "Calculation method", "ক্যালকুলেশন পদ্ধতি"),
                fontWeight = FontWeight.SemiBold
            )
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(
                    "KARACHI" to "Karachi",
                    "MUSLIM_WORLD_LEAGUE" to "Muslim World League",
                    "EGYPTIAN" to "Egyptian",
                    "UMM_AL_QURA" to "Umm al-Qura",
                    "MOON_SIGHTING_COMMITTEE" to "Moonsighting Committee",
                    "NORTH_AMERICA" to "North America"
                ).forEach { (value, label) ->
                    FilterChip(
                        selected = calculationMethod == value,
                        onClick = { onCalculationMethodChange(value) },
                        label = { Text(label) }
                    )
                }
            }
            Text(uiText(isBangla, "Asr calculation", "আসরের হিসাব"), fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = asrMethod == "HANAFI",
                    onClick = { onAsrMethodChange("HANAFI") },
                    label = { Text("Hanafi") }
                )
                FilterChip(
                    selected = asrMethod == "STANDARD",
                    onClick = { onAsrMethodChange("STANDARD") },
                    label = { Text("Standard") }
                )
            }
            Text(uiText(isBangla, "High-latitude rule", "উচ্চ অক্ষাংশের নিয়ম"), fontWeight = FontWeight.SemiBold)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    "MIDDLE_OF_THE_NIGHT" to uiText(isBangla, "Middle of the night", "মধ্যরাতের নিয়ম"),
                    "SEVENTH_OF_THE_NIGHT" to uiText(isBangla, "One-seventh of the night", "রাতের এক-সপ্তমাংশ"),
                    "TWILIGHT_ANGLE" to uiText(isBangla, "Twilight angle", "গোধূলি কোণের নিয়ম")
                ).forEach { (value, label) ->
                    FilterChip(
                        selected = highLatitudeRule == value,
                        onClick = { onHighLatitudeRuleChange(value) },
                        label = { Text(label) }
                    )
                }
            }
        }

        SettingGroupTitle(uiText(isBangla, "HIJRI CALENDAR", "হিজরি ক্যালেন্ডার"))
        SettingsCard {
            SettingHeader(
                icon = Icons.Filled.Tune,
                title = uiText(isBangla, "Hijri date adjustment", "হিজরি তারিখ সমন্বয়"),
                subtitle = uiText(isBangla, "Adjust the displayed Hijri date to match local moon sighting.", "স্থানীয় চাঁদ দেখার সঙ্গে মিলিয়ে হিজরি তারিখ সমন্বয় করুন।")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(-1, 0, 1).forEach { day ->
                    FilterChip(
                        selected = hijriAdjustmentDays == day,
                        onClick = { onHijriAdjustmentChange(day) },
                        label = { Text(if (day > 0) "+$day day" else if (day < 0) "$day day" else "0 day") }
                    )
                }
            }
        }

        SettingGroupTitle(uiText(isBangla, "SOUND & RESTORE", "সাউন্ড ও পুনরুদ্ধার"))
        SettingsCard {
            SettingHeader(
                icon = Icons.Filled.Security,
                title = uiText(isBangla, "Default sound profile", "ডিফল্ট সাউন্ড প্রোফাইল"),
                subtitle = uiText(
                    isBangla,
                    "Applied across prayer schedules and mosque sessions. You can customize individual prayers in the Prayer screen.",
                    "নামাজের সময়সূচি ও মসজিদ সেশনে এই প্রোফাইল ব্যবহার হবে। Prayer screen থেকে প্রতিটি নামাজ আলাদাভাবে সাজাতে পারবেন।"
                )
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = soundProfile == "SILENT",
                    onClick = { onSoundSettingsChange("SILENT", autoRestoreEnabled) },
                    label = { Text(uiText(isBangla, "Silent", "সাইলেন্ট")) }
                )
                FilterChip(
                    selected = soundProfile == "VIBRATE",
                    onClick = { onSoundSettingsChange("VIBRATE", autoRestoreEnabled) },
                    label = { Text(uiText(isBangla, "Vibrate", "ভাইব্রেট")) }
                )
            }
            Text(
                uiText(isBangla, "Silent-mode access", "সাইলেন্ট মোড নিয়ন্ত্রণের অনুমতি"),
                fontWeight = FontWeight.SemiBold
            )
            Text(
                uiText(
                    isBangla,
                    "Android requires Notification Policy Access when an app changes the ringer to or from Silent. This does not create a Do Not Disturb schedule.",
                    "Android-এ রিংগার Silent করা বা Silent থেকে ফেরানোর জন্য Notification Policy Access লাগে। এটি Do Not Disturb schedule চালু করে না।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (notificationPolicyAccessGranted) {
                Text(
                    uiText(isBangla, "Access granted", "অনুমতি দেওয়া আছে"),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Button(onClick = onRequestNotificationPolicyAccess, modifier = Modifier.fillMaxWidth()) {
                    Text(uiText(isBangla, "Open Silent-mode access settings", "সাইলেন্ট মোডের অনুমতি দিন"))
                }
            }
            androidx.compose.material3.HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(uiText(isBangla, "Automatic restore", "স্বয়ংক্রিয়ভাবে আগের সাউন্ড ফেরান"), fontWeight = FontWeight.SemiBold)
                    Text(
                        uiText(isBangla, "Required for safe automatic sessions.", "নিরাপদ অটোমেশন সেশনের জন্য প্রয়োজন।"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = autoRestoreEnabled,
                    onCheckedChange = { onSoundSettingsChange(soundProfile, it) }
                )
            }
            androidx.compose.material3.HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(uiText(isBangla, "Prayer-time automation", "নামাজের সময় অটোমেশন"), fontWeight = FontWeight.SemiBold)
                    Text(
                        uiText(
                            isBangla,
                            "Start a Silent/Vibrate session at the selected prayer trigger.",
                            "নির্বাচিত নামাজের সময়ে Silent/Vibrate session চালু হবে।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = prayerAutomationEnabled,
                    onCheckedChange = onPrayerAutomationChange,
                    enabled = autoRestoreEnabled && latitude != null && longitude != null
                )
            }
            Text(
                uiText(
                    isBangla,
                    "Requires a saved location, automatic restore, and Android exact-alarm access. If access is missing, allow it in Android settings and enable this switch again.",
                    "লোকেশন, স্বয়ংক্রিয় restore এবং Android exact-alarm অনুমতি প্রয়োজন। অনুমতি না থাকলে Android settings থেকে চালু করে আবার এই switch অন করুন।"
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SettingsCard {
            SettingHeader(
                icon = Icons.Filled.Security,
                title = uiText(isBangla, "Automation health", "অটোমেশন যাচাই"),
                subtitle = uiText(isBangla, "Check device access, exact alarms and sound control.", "ডিভাইসের অনুমতি, নির্দিষ্ট অ্যালার্ম ও সাউন্ড নিয়ন্ত্রণ যাচাই করুন।")
            )
            TextButton(onClick = onOpenHealth) {
                Text(uiText(isBangla, "Open automation health", "অটোমেশন অবস্থা দেখুন"))
            }
        }

        PreviewNotice(
            uiText(
                isBangla,
                "Settings are saved locally. Prayer calculation uses your selected method and location; device automation remains subject to Android permissions and testing.",
                "সেটিংস ডিভাইসেই সংরক্ষিত হয়। নামাজের সময় নির্ধারণে নির্বাচিত পদ্ধতি ও লোকেশন ব্যবহার হবে; অটোমেশন Android অনুমতি ও পরীক্ষার ওপর নির্ভরশীল।"
            )
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SettingHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        androidx.compose.material3.Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
