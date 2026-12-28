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
import com.abusaeedbd.masjidmode.data.local.entity.AutomationSessionEntity
import com.abusaeedbd.masjidmode.ui.components.PageHeader
import com.abusaeedbd.masjidmode.ui.prayerLabel
import com.abusaeedbd.masjidmode.ui.uiText
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ActiveSessionScreen(
    contentPadding: PaddingValues,
    isBangla: Boolean,
    sessions: List<AutomationSessionEntity>,
    onStartManual: () -> Unit,
    onEndSession: (Long) -> Unit,
    onOpenPrayer: () -> Unit,
    onOpenMosques: () -> Unit
) {
    val formatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
        .withZone(ZoneId.systemDefault())
    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding)
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(
            uiText(isBangla, "Sound sessions", "সাউন্ড সেশন"),
            uiText(isBangla, "See which automation is keeping your phone quiet.", "কোন অটোমেশনের কারণে ফোন নীরব আছে তা দেখুন।")
        )
        OutlinedButton(onClick = onStartManual, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.VolumeOff, contentDescription = null)
            Text(
                uiText(isBangla, "Start a 30-minute quiet session", "৩০ মিনিটের নীরব সেশন চালু করুন"),
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        if (sessions.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                        Icon(
                            imageVector = Icons.Filled.VolumeOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(17.dp)
                        )
                    }
                    Text(
                        uiText(isBangla, "No active session", "কোনো সক্রিয় সেশন নেই"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        uiText(isBangla, "Your current sound mode is not being controlled by an active Masjid Mode session.", "Masjid Mode-এর কোনো সক্রিয় সেশন এখন আপনার সাউন্ড মোড নিয়ন্ত্রণ করছে না।"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        } else {
            sessions.forEach { session ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (session.sourceType == "MOSQUE") Icons.Filled.LocationOn else Icons.Filled.AccessTime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(
                                modifier = Modifier.weight(1f).padding(start = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(prayerLabel(session.sourceLabel, isBangla), fontWeight = FontWeight.SemiBold)
                                Text(
                                    session.sourceType + " · " + session.soundProfile,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                uiText(isBangla, "ACTIVE", "চলমান"),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            uiText(
                                isBangla,
                                "Started " + formatter.format(Instant.ofEpochMilli(session.startedAtEpochMillis)) + " · restores at " + formatter.format(Instant.ofEpochMilli(session.expiresAtEpochMillis)),
                                "শুরু " + formatter.format(Instant.ofEpochMilli(session.startedAtEpochMillis)) + " · সাউন্ড ফিরবে " + formatter.format(Instant.ofEpochMilli(session.expiresAtEpochMillis))
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = { onEndSession(session.id) }, modifier = Modifier.fillMaxWidth()) {
                            Text(uiText(isBangla, "End this session", "এই সেশন শেষ করুন"))
                        }
                    }
                }
            }
        }
        Text(
            uiText(isBangla, "Session sources", "সেশনের উৎস"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onOpenPrayer, modifier = Modifier.weight(1f)) {
                Text(uiText(isBangla, "Prayer setup", "নামাজ সেটআপ"))
            }
            Button(onClick = onOpenMosques, modifier = Modifier.weight(1f)) {
                Text(uiText(isBangla, "Mosques", "মসজিদ"))
            }
        }
    }
}
