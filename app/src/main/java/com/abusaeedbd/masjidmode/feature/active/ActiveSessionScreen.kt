package com.abusaeedbd.masjidmode.feature.active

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
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abusaeedbd.masjidmode.ui.components.PageHeader
import com.abusaeedbd.masjidmode.ui.components.PreviewNotice
import com.abusaeedbd.masjidmode.ui.uiText

@Composable
fun ActiveSessionScreen(
    contentPadding: PaddingValues,
    isBangla: Boolean,
    onOpenPrayer: () -> Unit,
    onOpenMosques: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        PageHeader(
            uiText(isBangla, "Sound session", "সাউন্ড সেশন"),
            uiText(isBangla, "See what is keeping your phone quiet.", "কোন কারণে ফোন নীরব থাকার কথা তা দেখুন।")
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Icon(
                        imageVector = Icons.Filled.VolumeOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
                Text(
                    uiText(isBangla, "No active session", "কোনো সক্রিয় সেশন নেই"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    uiText(isBangla, "Your phone's current sound setting has not been changed by Masjid Mode.", "Masjid Mode আপনার ফোনের বর্তমান সাউন্ড সেটিংস পরিবর্তন করেনি।"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Text(
            uiText(isBangla, "Session sources", "সেশনের উৎস"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        SessionSourceRow(
            icon = Icons.Filled.AccessTime,
            title = uiText(isBangla, "Prayer session", "নামাজের সেশন"),
            description = uiText(isBangla, "Starts from your selected Waqt or Jamaat time.", "নির্বাচিত ওয়াক্ত বা জামাতের সময় থেকে শুরু হবে।")
        )
        SessionSourceRow(
            icon = Icons.Filled.LocationOn,
            title = uiText(isBangla, "Mosque session", "মসজিদ সেশন"),
            description = uiText(isBangla, "Starts when an enabled mosque detection method recognises a mosque.", "সক্রিয় শনাক্তকরণ পদ্ধতিতে মসজিদ চেনা হলে শুরু হবে।")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onOpenPrayer, modifier = Modifier.weight(1f)) {
                Text(uiText(isBangla, "Prayer setup", "নামাজ সেটআপ"))
            }
            Button(onClick = onOpenMosques, modifier = Modifier.weight(1f)) {
                Text(uiText(isBangla, "Mosques", "মসজিদ"))
            }
        }
        PreviewNotice(
            uiText(
                isBangla,
                "Session controls are intentionally inactive until the Sound State Manager is implemented and tested.",
                "Sound State Manager তৈরি ও পরীক্ষা না হওয়া পর্যন্ত সেশন কন্ট্রোল নিষ্ক্রিয় রাখা হয়েছে।"
            )
        )
    }
}

@Composable
private fun SessionSourceRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
