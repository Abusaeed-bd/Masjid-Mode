package com.abusaeedbd.masjidmode.feature.health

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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abusaeedbd.masjidmode.ui.components.PageHeader
import com.abusaeedbd.masjidmode.ui.components.StatusPill
import com.abusaeedbd.masjidmode.ui.uiText

@Composable
fun AutomationHealthScreen(
    contentPadding: PaddingValues,
    isBangla: Boolean,
    locationConfigured: Boolean,
    prayerAutomationEnabled: Boolean,
    autoRestoreEnabled: Boolean,
    exactAlarmsAllowed: Boolean,
    notificationPolicyAccessGranted: Boolean,
    fineLocationGranted: Boolean,
    backgroundLocationGranted: Boolean,
    gpsMosqueCount: Int,
    nfcAvailable: Boolean,
    nfcEnabled: Boolean,
    activeSessionCount: Int
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding)
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PageHeader(
            uiText(isBangla, "Automation health", "অটোমেশন অবস্থা"),
            uiText(isBangla, "Live checks for permissions and automation readiness.", "অনুমতি ও অটোমেশন প্রস্তুতির বর্তমান অবস্থা।")
        )
        HealthItem(
            icon = Icons.Filled.AccessTime,
            title = uiText(isBangla, "Prayer location", "নামাজের অবস্থান"),
            detail = uiText(isBangla, "A saved location is used for local prayer calculations.", "সংরক্ষিত অবস্থান থেকে স্থানীয় নামাজের সময় গণনা করা হয়।"),
            state = stateText(isBangla, locationConfigured, "Location saved", "লোকেশন সংরক্ষিত", "Not set", "সেট করা হয়নি")
        )
        HealthItem(
            icon = Icons.Filled.AccessTime,
            title = uiText(isBangla, "Prayer automation", "নামাজের অটোমেশন"),
            detail = uiText(isBangla, "Scheduled prayer triggers use your selected Waqt or Jamaat basis.", "আপনার নির্বাচিত ওয়াক্ত বা জামাত সময় অনুযায়ী trigger চলে।"),
            state = stateText(isBangla, prayerAutomationEnabled, "Enabled", "চালু", "Paused", "বন্ধ")
        )
        HealthItem(
            icon = Icons.Filled.Security,
            title = uiText(isBangla, "Automatic restoration", "স্বয়ংক্রিয় সাউন্ড ফেরত"),
            detail = uiText(isBangla, "The app must restore the previous ringer state after each session.", "প্রতিটি সেশন শেষে আগের রিংগার অবস্থা ফেরত দিতে হবে।"),
            state = stateText(isBangla, autoRestoreEnabled, "Enabled", "চালু", "Disabled", "বন্ধ")
        )
        HealthItem(
            icon = Icons.Filled.Security,
            title = uiText(isBangla, "Silent-mode access", "সাইলেন্ট মোডের অনুমতি"),
            detail = uiText(
                isBangla,
                "Android requires this special access when the app changes the ringer to or from Silent.",
                "অ্যাপ থেকে রিংগার Silent করা বা Silent থেকে ফেরানোর জন্য Android-এর এই বিশেষ অনুমতি প্রয়োজন।"
            ),
            state = stateText(
                isBangla,
                notificationPolicyAccessGranted,
                "Granted",
                "অনুমতি আছে",
                "Action needed",
                "অনুমতি প্রয়োজন"
            )
        )
        HealthItem(
            icon = Icons.Filled.AccessTime,
            title = uiText(isBangla, "Exact alarms", "Exact Alarm"),
            detail = uiText(isBangla, "Android may require separate exact-alarm access for punctual prayer triggers and restore alarms.", "সময়মতো নামাজের trigger ও সাউন্ড ফেরাতে Android-এর আলাদা Exact Alarm অনুমতি লাগতে পারে।"),
            state = stateText(isBangla, exactAlarmsAllowed, "Allowed", "অনুমতি আছে", "Action needed", "অনুমতি প্রয়োজন")
        )
        HealthItem(
            icon = Icons.Filled.LocationOn,
            title = uiText(isBangla, "GPS mosque detection", "GPS মসজিদ শনাক্তকরণ"),
            detail = uiText(
                isBangla,
                if (gpsMosqueCount == 0) "No GPS mosque is configured." else "Precise location: " + (if (fineLocationGranted) "granted" else "not granted") + ". Background location: " + (if (backgroundLocationGranted) "granted" else "not granted") + ".",
                if (gpsMosqueCount == 0) "কোনো GPS মসজিদ সেট করা হয়নি।" else "Precise location: " + (if (fineLocationGranted) "অনুমতি আছে" else "অনুমতি নেই") + "। Background location: " + (if (backgroundLocationGranted) "অনুমতি আছে" else "অনুমতি নেই") + "।"
            ),
            state = when {
                gpsMosqueCount == 0 -> uiText(isBangla, "Not configured", "সেট করা হয়নি")
                fineLocationGranted && backgroundLocationGranted -> uiText(isBangla, "Ready", "প্রস্তুত")
                else -> uiText(isBangla, "Permission needed", "অনুমতি প্রয়োজন")
            }
        )
        HealthItem(
            icon = Icons.Filled.Nfc,
            title = uiText(isBangla, "NFC reader", "NFC রিডার"),
            detail = uiText(isBangla, "NFC tag reading is available only while the app is in the foreground.", "NFC tag পড়ার জন্য অ্যাপটি সামনে খোলা থাকতে হবে।"),
            state = when {
                !nfcAvailable -> uiText(isBangla, "Not supported", "সমর্থিত নয়")
                nfcEnabled -> uiText(isBangla, "Ready", "প্রস্তুত")
                else -> uiText(isBangla, "Turn on NFC", "NFC চালু করুন")
            }
        )
        HealthItem(
            icon = Icons.Filled.VolumeUp,
            title = uiText(isBangla, "Active sound sessions", "চলমান সাউন্ড সেশন"),
            detail = uiText(isBangla, "Overlapping sessions keep the phone quiet until the final lease ends.", "একাধিক সেশন থাকলে শেষ সেশন শেষ না হওয়া পর্যন্ত ফোন নীরব থাকবে।"),
            state = activeSessionCount.toString()
        )
    }
}

private fun stateText(
    isBangla: Boolean,
    enabled: Boolean,
    yesEnglish: String,
    yesBangla: String,
    noEnglish: String,
    noBangla: String
): String = if (enabled) uiText(isBangla, yesEnglish, yesBangla) else uiText(isBangla, noEnglish, noBangla)

@Composable
private fun HealthItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    detail: String,
    state: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                StatusPill(state)
            }
        }
    }
}
