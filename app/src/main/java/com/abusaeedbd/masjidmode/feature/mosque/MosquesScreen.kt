package com.abusaeedbd.masjidmode.feature.mosque

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abusaeedbd.masjidmode.ui.MosqueUi
import com.abusaeedbd.masjidmode.ui.components.PageHeader
import com.abusaeedbd.masjidmode.ui.components.StatusPill
import com.abusaeedbd.masjidmode.ui.uiText
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.util.UUID

@Composable
fun MosquesScreen(
    contentPadding: PaddingValues,
    isBangla: Boolean,
    mosques: List<MosqueUi>,
    pendingNfcRegistrationId: Long?,
    locationStatus: String,
    onAddMosque: (MosqueUi) -> Unit,
    onRemoveMosque: (Long) -> Unit,
    onEnableGps: (Long) -> Unit,
    onRegisterNfc: (Long) -> Unit,
    onScanQrCode: () -> Unit,
    onReadLocation: ((latitude: Double?, longitude: Double?, message: String) -> Unit) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(
            uiText(isBangla, "Your mosques", "আপনার মসজিদ"),
            uiText(isBangla, "Quiet sessions can start when a saved mosque is detected.", "সংরক্ষিত মসজিদ শনাক্ত হলে নীরব সেশন শুরু হতে পারে।")
        )

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    uiText(isBangla, "Mosque detection", "মসজিদ শনাক্তকরণ"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    uiText(
                        isBangla,
                        "GPS works in the background after location access is granted. QR scanning uses Google Play services. NFC tag reading works while this app is open.",
                        "লোকেশন অনুমতি দিলে GPS ব্যাকগ্রাউন্ডেও কাজ করবে। QR স্ক্যান Google Play services ব্যবহার করে। NFC ট্যাগ পড়া যাবে অ্যাপ খোলা থাকা অবস্থায়।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { showAddDialog = true }, modifier = Modifier.weight(1f)) {
                        androidx.compose.material3.Icon(Icons.Filled.Add, contentDescription = null)
                        Text(uiText(isBangla, "Add mosque", "মসজিদ যোগ করুন"), modifier = Modifier.padding(start = 6.dp))
                    }
                    OutlinedButton(onClick = onScanQrCode, modifier = Modifier.weight(1f)) {
                        androidx.compose.material3.Icon(Icons.Filled.QrCodeScanner, contentDescription = null)
                        Text(uiText(isBangla, "Scan QR", "QR স্ক্যান"), modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }

        if (locationStatus.isNotBlank()) {
            Text(locationStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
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
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    androidx.compose.material3.Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(uiText(isBangla, "No mosque added yet", "এখনো কোনো মসজিদ যোগ করা হয়নি"), fontWeight = FontWeight.SemiBold)
                    Text(
                        uiText(isBangla, "Add your local mosque and choose how it should be recognised.", "আপনার এলাকার মসজিদ যোগ করে শনাক্তকরণের পদ্ধতি বেছে নিন।"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            mosques.forEach { mosque ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(Modifier.weight(1f).padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(mosque.name, fontWeight = FontWeight.SemiBold)
                                if (mosque.address.isNotBlank()) {
                                    Text(mosque.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(mosque.detectionMethod)
                            }
                            TextButton(onClick = { onRemoveMosque(mosque.id) }) {
                                androidx.compose.material3.Icon(Icons.Filled.DeleteOutline, contentDescription = uiText(isBangla, "Remove", "মুছুন"))
                            }
                        }
                        if (mosque.detectionMethod == "GPS") {
                            Text(
                                if (mosque.latitude != null && mosque.longitude != null) {
                                    String.format(java.util.Locale.ENGLISH, "%.5f, %.5f · %dm", mosque.latitude, mosque.longitude, mosque.geofenceRadiusMeters.toInt())
                                } else {
                                    uiText(isBangla, "GPS coordinates are missing.", "GPS স্থানাঙ্ক দেওয়া হয়নি।")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { onEnableGps(mosque.id) },
                                enabled = mosque.latitude != null && mosque.longitude != null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(uiText(isBangla, "Enable GPS geofence", "GPS geofence চালু করুন"))
                            }
                        }
                        if (!mosque.qrCodeId.isNullOrBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                val qrBitmap = remember(mosque.qrCodeId) { createQrBitmap("MASJIDMODE:" + mosque.qrCodeId) }
                                if (qrBitmap != null) {
                                    Image(
                                        bitmap = qrBitmap.asImageBitmap(),
                                        contentDescription = uiText(isBangla, "Mosque QR code", "মসজিদের QR কোড"),
                                        modifier = Modifier.size(88.dp)
                                    )
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(uiText(isBangla, "Mosque QR code", "মসজিদের QR কোড"), fontWeight = FontWeight.SemiBold)
                                    Text(
                                        uiText(isBangla, "Show this code to scan and start a quiet session.", "নীরব সেশন চালু করতে এই কোড স্ক্যান করুন।"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (mosque.nfcTagId.isNullOrBlank()) {
                            OutlinedButton(onClick = { onRegisterNfc(mosque.id) }, modifier = Modifier.fillMaxWidth()) {
                                androidx.compose.material3.Icon(Icons.Filled.Nfc, contentDescription = null)
                                Text(
                                    if (pendingNfcRegistrationId == mosque.id) {
                                        uiText(isBangla, "Waiting for NFC tag…", "NFC ট্যাগের অপেক্ষায়…")
                                    } else {
                                        uiText(isBangla, "Register NFC tag", "NFC ট্যাগ নিবন্ধন করুন")
                                    },
                                    modifier = Modifier.padding(start = 7.dp)
                                )
                            }
                        } else {
                            Text(
                                uiText(isBangla, "NFC tag registered · " + mosque.nfcTagId, "NFC ট্যাগ নিবন্ধিত · " + mosque.nfcTagId),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddMosqueDialog(
            isBangla = isBangla,
            onReadLocation = onReadLocation,
            onDismiss = { showAddDialog = false },
            onSave = {
                onAddMosque(it)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddMosqueDialog(
    isBangla: Boolean,
    onReadLocation: ((latitude: Double?, longitude: Double?, message: String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (MosqueUi) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("GPS") }
    var latitude by remember { mutableStateOf("") }
    var longitude by remember { mutableStateOf("") }
    var radius by remember { mutableStateOf("100") }
    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(uiText(isBangla, "Add a mosque", "মসজিদ যোগ করুন")) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(name, { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text(uiText(isBangla, "Mosque name", "মসজিদের নাম")) }, singleLine = true)
                OutlinedTextField(address, { address = it }, modifier = Modifier.fillMaxWidth(), label = { Text(uiText(isBangla, "Area or address", "এলাকা বা ঠিকানা")) }, singleLine = true)
                Text(uiText(isBangla, "Detection method", "শনাক্তকরণ পদ্ধতি"), fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf("GPS", "QR", "NFC").forEach { option ->
                        FilterChip(selected = method == option, onClick = { method = option }, label = { Text(option) })
                    }
                }
                if (method == "GPS") {
                    Button(
                        onClick = {
                            error = uiText(isBangla, "Finding your location…", "লোকেশন খোঁজা হচ্ছে…")
                            onReadLocation { lat, lon, message ->
                                if (lat != null && lon != null) {
                                    latitude = String.format(java.util.Locale.ENGLISH, "%.6f", lat)
                                    longitude = String.format(java.util.Locale.ENGLISH, "%.6f", lon)
                                }
                                error = message
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(uiText(isBangla, "I am at the mosque now", "আমি এখন এই মসজিদে আছি")) }
                    OutlinedTextField(latitude, { latitude = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Latitude") }, singleLine = true)
                    OutlinedTextField(longitude, { longitude = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Longitude") }, singleLine = true)
                    OutlinedTextField(radius, { radius = it }, modifier = Modifier.fillMaxWidth(), label = { Text(uiText(isBangla, "Radius in metres (50–1000)", "ব্যাসার্ধ মিটার (৫০–১০০০)")) }, singleLine = true)
                    Text(
                        uiText(isBangla, "Use the button inside the mosque, or enter its map coordinates. Location access must be Allow all the time.", "মসজিদে থাকলে বাটনটি চাপুন, নয়তো ম্যাপের স্থানাঙ্ক লিখুন। লোকেশন অনুমতি Allow all the time হতে হবে।"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (method == "NFC") {
                    Text(
                        uiText(isBangla, "Save this mosque, then tap Register NFC tag and hold the phone near its NFC sticker.", "মসজিদটি সংরক্ষণ করে Register NFC tag চাপুন, তারপর ফোনটি NFC স্টিকারের কাছে ধরুন।"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        uiText(isBangla, "A unique QR code will be generated for this mosque. Print or share it at the mosque entrance.", "এই মসজিদের জন্য আলাদা QR কোড তৈরি হবে। মসজিদের প্রবেশপথে এটি প্রিন্ট বা শেয়ার করতে পারবেন।"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    val lat = latitude.toDoubleOrNull()
                    val lon = longitude.toDoubleOrNull()
                    val r = radius.toFloatOrNull() ?: 100f
                    if (method == "GPS" && (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0 || r !in 50f..1000f)) {
                        error = uiText(isBangla, "Enter valid coordinates and a radius from 50 to 1000 metres.", "সঠিক স্থানাঙ্ক ও ৫০ থেকে ১০০০ মিটারের ব্যাসার্ধ দিন।")
                    } else {
                        onSave(
                            MosqueUi(
                                id = 0L,
                                name = name.trim(),
                                address = address.trim(),
                                detectionMethod = method,
                                latitude = if (method == "GPS") lat else null,
                                longitude = if (method == "GPS") lon else null,
                                geofenceRadiusMeters = r,
                                qrCodeId = UUID.randomUUID().toString()
                            )
                        )
                    }
                }
            ) { Text(uiText(isBangla, "Save mosque", "সংরক্ষণ করুন")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(uiText(isBangla, "Cancel", "বাতিল")) } }
    )
}

private fun createQrBitmap(payload: String): Bitmap? = runCatching {
    val size = 320
    val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, size, size)
    Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
        for (x in 0 until size) {
            for (y in 0 until size) {
                setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }
    }
}.getOrNull()
