package com.abusaeedbd.masjidmode.feature.mosque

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.abusaeedbd.masjidmode.ui.MosqueUi
import com.abusaeedbd.masjidmode.ui.components.PageHeader
import com.abusaeedbd.masjidmode.ui.components.PreviewNotice
import com.abusaeedbd.masjidmode.ui.components.StatusPill
import com.abusaeedbd.masjidmode.ui.uiText

@Composable
fun MosquesScreen(
    contentPadding: PaddingValues,
    isBangla: Boolean,
    mosques: List<MosqueUi>,
    onAddMosque: (MosqueUi) -> Unit,
    onRemoveMosque: (Long) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(
            uiText(isBangla, "Your mosques", "আপনার মসজিদ"),
            uiText(isBangla, "Choose how Masjid Mode should recognise a mosque.", "মসজিদ শনাক্ত করার পদ্ধতি বেছে নিন।")
        )

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    uiText(isBangla, "Mosque detection", "মসজিদ শনাক্তকরণ"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    uiText(
                        isBangla,
                        "Use a nearby geofence, a mosque QR code, or an NFC tag to start a quiet session.",
                        "নিকটবর্তী GPS geofence, মসজিদের QR code অথবা NFC tag দিয়ে নীরব সেশন শুরু করা যাবে।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Button(onClick = { showAddDialog = true }) {
                    androidx.compose.material3.Icon(Icons.Filled.Add, contentDescription = null)
                    Text(
                        uiText(isBangla, "Add a mosque", "মসজিদ যোগ করুন"),
                        modifier = Modifier.padding(start = 7.dp)
                    )
                }
            }
        }

        Text(
            uiText(isBangla, "Detection methods", "শনাক্তকরণ পদ্ধতি"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            MethodCard("GPS", uiText(isBangla, "Location boundary", "অবস্থান সীমানা"), Modifier.weight(1f))
            MethodCard("QR", uiText(isBangla, "Scan a code", "কোড স্ক্যান"), Modifier.weight(1f))
            MethodCard("NFC", uiText(isBangla, "Tap a tag", "ট্যাগ স্পর্শ"), Modifier.weight(1f))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                uiText(isBangla, "Saved mosques", "সংরক্ষিত মসজিদ"),
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            StatusPill(mosques.size.toString())
        }

        if (mosques.isEmpty()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(5.dp)
                    )
                    Text(
                        uiText(isBangla, "No mosque added yet", "এখনো কোনো মসজিদ যোগ করা হয়নি"),
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        uiText(isBangla, "Add your local mosque to prepare its detection settings.", "আপনার এলাকার মসজিদ যোগ করে শনাক্তকরণ সেটিংস প্রস্তুত করুন।"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { showAddDialog = true }) {
                        Text(uiText(isBangla, "Add first mosque", "প্রথম মসজিদ যোগ করুন"))
                    }
                }
            }
        } else {
            mosques.forEach { mosque ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        androidx.compose.material3.Icon(
                            Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(mosque.name, fontWeight = FontWeight.SemiBold)
                            Text(mosque.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            StatusPill(mosque.detectionMethod + " · " + uiText(isBangla, "Preview", "প্রিভিউ"))
                        }
                        TextButton(onClick = { onRemoveMosque(mosque.id) }) {
                            androidx.compose.material3.Icon(Icons.Filled.DeleteOutline, contentDescription = uiText(isBangla, "Remove", "মুছুন"))
                        }
                    }
                }
            }
        }

        PreviewNotice(
            uiText(
                isBangla,
                "Mosque details are saved locally. GPS geofence registration, QR scanning and NFC tag reading will be enabled in the next detection milestone.",
                "মসজিদের তথ্য ডিভাইসে সংরক্ষিত হয়। GPS geofence, QR স্ক্যান ও NFC শনাক্তকরণ পরবর্তী detection milestone-এ চালু হবে।"
            )
        )
    }

    if (showAddDialog) {
        AddMosqueDialog(
            isBangla = isBangla,
            onDismiss = { showAddDialog = false },
            onSave = { name, address, method ->
                onAddMosque(MosqueUi(mosques.size.toLong() + 1L, name, address, method))
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun MethodCard(
    method: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(method, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            StatusPill("Soon")
        }
    }
}

@Composable
private fun AddMosqueDialog(
    isBangla: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("GPS") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(uiText(isBangla, "Add a mosque", "মসজিদ যোগ করুন")) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(uiText(isBangla, "Mosque name", "মসজিদের নাম")) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(uiText(isBangla, "Area or address", "এলাকা বা ঠিকানা")) },
                    singleLine = true
                )
                Text(
                    uiText(isBangla, "Preferred detection", "শনাক্তকরণ পদ্ধতি"),
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    listOf("GPS", "QR", "NFC").forEach { option ->
                        FilterChip(
                            selected = method == option,
                            onClick = { method = option },
                            label = { Text(option) }
                        )
                    }
                }
                Text(
                    uiText(isBangla, "You can change this method later. This form saves a temporary preview entry only.", "পরে পদ্ধতি পরিবর্তন করা যাবে। এই ফর্মে আপাতত শুধু প্রিভিউ তথ্য সংরক্ষিত হবে।"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = { onSave(name.trim(), address.trim(), method) }
            ) {
                Text(uiText(isBangla, "Add", "যোগ করুন"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(uiText(isBangla, "Cancel", "বাতিল"))
            }
        }
    )
}
