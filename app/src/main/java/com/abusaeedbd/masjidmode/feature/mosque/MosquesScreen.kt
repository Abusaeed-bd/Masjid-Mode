package com.abusaeedbd.masjidmode.feature.mosque

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abusaeedbd.masjidmode.data.local.MasjidModeDatabase
import com.abusaeedbd.masjidmode.domain.model.Mosque
import com.abusaeedbd.masjidmode.domain.model.SessionSource
import com.abusaeedbd.masjidmode.domain.model.SoundProfile
import com.abusaeedbd.masjidmode.service.geofence.MosqueGeofenceManager
import com.abusaeedbd.masjidmode.service.sound.SoundSessionManager
import com.abusaeedbd.masjidmode.ui.MosqueUi
import com.abusaeedbd.masjidmode.ui.components.PageHeader
import com.abusaeedbd.masjidmode.ui.components.PreviewNotice
import com.abusaeedbd.masjidmode.ui.components.StatusPill
import com.abusaeedbd.masjidmode.ui.uiText
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

@Composable
fun MosquesScreen(
    contentPadding: PaddingValues,
    isBangla: Boolean,
    mosques: List<MosqueUi>,
    onMosquesChanged: (List<MosqueUi>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val database = remember(context) { MasjidModeDatabase(context) }
    val geofenceManager = remember(context) { MosqueGeofenceManager(context) }

    var savedMosques by remember { mutableStateOf(mosques) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showBackgroundPermissionDialog by remember { mutableStateOf(false) }
    var pendingGpsMosqueId by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    fun hasFineLocation(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun hasBackgroundLocation(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            context.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun refreshMosques() {
        scope.launch {
            val updated = withContext(Dispatchers.IO) {
                database.getMosques().map { it.toUiModel() }
            }
            savedMosques = updated
            onMosquesChanged(updated)
        }
    }

    fun enableGps(mosqueId: String) {
        val existing = savedMosques.firstOrNull { it.id == mosqueId } ?: return
        val latitude = existing.latitude
        val longitude = existing.longitude
        if (latitude == null || longitude == null) {
            statusMessage = uiText(
                isBangla,
                "This mosque needs valid latitude and longitude before GPS can be enabled.",
                "GPS চালু করতে এই মসজিদের সঠিক অক্ষাংশ ও দ্রাঘিমাংশ প্রয়োজন।"
            )
            return
        }

        val updated = Mosque(
            id = existing.id,
            name = existing.name,
            address = existing.address,
            latitude = latitude,
            longitude = longitude,
            radiusMeters = existing.radiusMeters,
            gpsEnabled = true,
            preferredDetectionMethod = "GPS"
        )

        scope.launch {
            try {
                withContext(Dispatchers.IO) { database.saveMosque(updated) }
                geofenceManager.registerMosque(updated)
                    .addOnSuccessListener {
                        scope.launch {
                            statusMessage = uiText(
                                isBangla,
                                "GPS geofence enabled for " + existing.name + ".",
                                existing.name + " মসজিদের GPS geofence চালু হয়েছে।"
                            )
                            refreshMosques()
                        }
                    }
                    .addOnFailureListener { error ->
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                database.saveMosque(updated.copy(gpsEnabled = false))
                            }
                            statusMessage = error.localizedMessage
                                ?: uiText(isBangla, "GPS geofence could not be registered.", "GPS geofence চালু করা যায়নি।")
                            refreshMosques()
                        }
                    }
            } catch (error: Exception) {
                statusMessage = error.localizedMessage
                    ?: uiText(isBangla, "GPS could not be enabled.", "GPS চালু করা যায়নি।")
            }
        }
    }

    val foregroundPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true || hasFineLocation()
        val mosqueId = pendingGpsMosqueId
        if (!granted) {
            statusMessage = uiText(
                isBangla,
                "Precise location was not granted. GPS detection remains off.",
                "Precise location অনুমতি পাওয়া যায়নি। GPS detection বন্ধই আছে।"
            )
        } else if (mosqueId != null && !hasBackgroundLocation()) {
            showBackgroundPermissionDialog = true
        } else if (mosqueId != null) {
            enableGps(mosqueId)
        }
    }

    val backgroundSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val mosqueId = pendingGpsMosqueId
        if (mosqueId != null && hasFineLocation() && hasBackgroundLocation()) {
            enableGps(mosqueId)
        } else {
            statusMessage = uiText(
                isBangla,
                "Allow location access all the time in Android settings to enable mosque geofencing.",
                "মসজিদ GPS detection চালু করতে Android Settings-এ Location access-এর Allow all the time নির্বাচন করুন।"
            )
        }
    }

    fun requestGpsForMosque(mosqueId: String) {
        pendingGpsMosqueId = mosqueId
        statusMessage = null
        when {
            !hasFineLocation() -> foregroundPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
            !hasBackgroundLocation() -> showBackgroundPermissionDialog = true
            else -> enableGps(mosqueId)
        }
    }

    fun scanQr(mosqueId: String, registerCode: Boolean) {
        val mosque = savedMosques.firstOrNull { it.id == mosqueId } ?: return
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        val scanner = GmsBarcodeScanning.getClient(context, options)

        scanner.startScan()
            .addOnSuccessListener { barcode ->
                val payload = barcode.rawValue?.trim()
                if (payload.isNullOrBlank() || payload.length > 2048) {
                    statusMessage = uiText(isBangla, "The QR code is empty or too large.", "QR code খালি অথবা অতিরিক্ত বড়।")
                    return@addOnSuccessListener
                }

                if (registerCode) {
                    scope.launch {
                        val duplicate = withContext(Dispatchers.IO) {
                            database.getMosques().any { it.id != mosqueId && it.qrPayload == payload }
                        }
                        if (duplicate) {
                            statusMessage = uiText(
                                isBangla,
                                "This QR code is already assigned to another mosque.",
                                "এই QR code অন্য একটি মসজিদে যুক্ত আছে।"
                            )
                        } else {
                            withContext(Dispatchers.IO) {
                                database.getMosque(mosqueId)?.let { current ->
                                    database.saveMosque(current.copy(qrPayload = payload, preferredDetectionMethod = "QR"))
                                }
                            }
                            statusMessage = uiText(
                                isBangla,
                                "QR code registered. Scan it again when you enter this mosque.",
                                "QR code নিবন্ধিত হয়েছে। মসজিদে প্রবেশের সময় আবার স্ক্যান করুন।"
                            )
                            refreshMosques()
                        }
                    }
                } else {
                    if (mosque.qrPayload.isNullOrBlank() || payload != mosque.qrPayload) {
                        statusMessage = uiText(
                            isBangla,
                            "This QR code does not match the selected mosque.",
                            "এই QR code নির্বাচিত মসজিদের সঙ্গে মেলে না।"
                        )
                        return@addOnSuccessListener
                    }
                    scope.launch {
                        val alreadyActive = withContext(Dispatchers.IO) {
                            database.getActiveSoundLeases().any {
                                it.source == SessionSource.MOSQUE_QR && it.sourceId == mosqueId
                            }
                        }
                        if (alreadyActive) {
                            statusMessage = uiText(
                                isBangla,
                                "A QR-based Silent session is already active.",
                                "QR-এর মাধ্যমে Silent session ইতিমধ্যে চালু আছে।"
                            )
                        } else {
                            val result = withContext(Dispatchers.IO) {
                                SoundSessionManager(context).startSession(
                                    sessionId = "mosque-qr:" + mosqueId + ":" + UUID.randomUUID(),
                                    source = SessionSource.MOSQUE_QR,
                                    sourceId = mosqueId,
                                    profile = SoundProfile.SILENT,
                                    durationMinutes = 120
                                )
                            }
                            statusMessage = if (result.outcome.name == "APPLIED") {
                                uiText(
                                    isBangla,
                                    "Silent session started for 120 minutes.",
                                    "১২০ মিনিটের Silent session শুরু হয়েছে।"
                                )
                            } else {
                                result.errorCode ?: result.outcome.name
                            }
                        }
                    }
                }
            }
            .addOnCanceledListener {
                statusMessage = uiText(isBangla, "QR scan cancelled.", "QR scan বাতিল হয়েছে।")
            }
            .addOnFailureListener { error ->
                statusMessage = error.localizedMessage
                    ?: uiText(isBangla, "QR scanner is unavailable on this device.", "এই ডিভাইসে QR scanner পাওয়া যাচ্ছে না।")
            }
    }

    fun disableGps(mosque: MosqueUi) {
        geofenceManager.removeMosque(mosque.id).addOnCompleteListener { task ->
            scope.launch {
                if (task.isSuccessful) {
                    withContext(Dispatchers.IO) {
                        database.getMosque(mosque.id)?.let { current ->
                            database.saveMosque(current.copy(gpsEnabled = false, isInside = false, activeSessionId = null, exitPendingSinceMillis = null))
                            current.activeSessionId?.let {
                                SoundSessionManager(context).releaseSession(it)
                            }
                        }
                    }
                    statusMessage = uiText(isBangla, "GPS detection disabled.", "GPS detection বন্ধ হয়েছে।")
                    refreshMosques()
                } else {
                    statusMessage = task.exception?.localizedMessage
                        ?: uiText(isBangla, "GPS geofence could not be removed.", "GPS geofence বন্ধ করা যায়নি।")
                }
            }
        }
    }

    fun deleteMosque(mosque: MosqueUi) {
        geofenceManager.removeMosque(mosque.id).addOnCompleteListener {
            scope.launch {
                withContext(Dispatchers.IO) {
                    database.getMosque(mosque.id)?.activeSessionId?.let {
                        SoundSessionManager(context).releaseSession(it)
                    }
                    database.deleteMosque(mosque.id)
                }
                refreshMosques()
            }
        }
    }

    LaunchedEffect(database) {
        refreshMosques()
        isLoading = false
    }

    LaunchedEffect(mosques) {
        savedMosques = mosques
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
                        "GPS geofencing can start a Silent session when you enter a saved mosque boundary. QR and NFC setup are next.",
                        "সংরক্ষিত মসজিদের GPS সীমানায় প্রবেশ করলে Silent session শুরু হতে পারে। QR ও NFC setup পরবর্তী ধাপ।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Button(onClick = { showAddDialog = true }) {
                    androidx.compose.material3.Icon(Icons.Filled.Add, contentDescription = null)
                    Text(uiText(isBangla, "Add a mosque", "মসজিদ যোগ করুন"), modifier = Modifier.padding(start = 7.dp))
                }
            }
        }

        Text(
            uiText(isBangla, "Detection methods", "শনাক্তকরণ পদ্ধতি"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            MethodCard("GPS", uiText(isBangla, "Geofence", "অবস্থান সীমানা"), "Available", Modifier.weight(1f))
            MethodCard("QR", uiText(isBangla, "Scan a code", "কোড স্ক্যান"), "Next", Modifier.weight(1f))
            MethodCard("NFC", uiText(isBangla, "Tap a tag", "ট্যাগ স্পর্শ"), "Next", Modifier.weight(1f))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                uiText(isBangla, "Saved mosques", "সংরক্ষিত মসজিদ"),
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            StatusPill(savedMosques.size.toString())
        }

        if (isLoading) {
            StatusPill(uiText(isBangla, "Loading saved mosques…", "সংরক্ষিত মসজিদ লোড হচ্ছে…"))
        } else if (savedMosques.isEmpty()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(5.dp)
                    )
                    Text(uiText(isBangla, "No mosque added yet", "এখনো কোনো মসজিদ যোগ করা হয়নি"), fontWeight = FontWeight.SemiBold)
                    Text(
                        uiText(isBangla, "Add your local mosque and enter its GPS coordinates to enable detection.", "মসজিদ যোগ করে GPS detection-এর জন্য স্থানাঙ্ক দিন।"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { showAddDialog = true }) {
                        Text(uiText(isBangla, "Add first mosque", "প্রথম মসজিদ যোগ করুন"))
                    }
                }
            }
        } else {
            savedMosques.forEach { mosque ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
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
                                Text(
                                    mosque.address.ifBlank { uiText(isBangla, "Address not set", "ঠিকানা দেওয়া হয়নি") },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    mosque.latitude?.let { lat ->
                                        mosque.longitude?.let { lon -> String.format(Locale.US, "%.5f, %.5f", lat, lon) }
                                    } ?: uiText(isBangla, "Coordinates not set", "স্থানাঙ্ক দেওয়া হয়নি"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { deleteMosque(mosque) }) {
                                androidx.compose.material3.Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = uiText(isBangla, "Remove", "মুছুন")
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (mosque.gpsEnabled) uiText(isBangla, "GPS geofence active", "GPS geofence চালু")
                                    else uiText(isBangla, "GPS geofence disabled", "GPS geofence বন্ধ"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (mosque.gpsEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    uiText(isBangla, "Radius: ", "সীমানা: ") + mosque.radiusMeters.toInt() + " m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                                                        when (mosque.detectionMethod) {
                                "GPS" -> {
                                    if (mosque.gpsEnabled) {
                                        TextButton(onClick = { disableGps(mosque) }) {
                                            Text(uiText(isBangla, "Disable GPS", "GPS বন্ধ করুন"))
                                        }
                                    } else {
                                        Button(onClick = { requestGpsForMosque(mosque.id) }) {
                                            Text(uiText(isBangla, "Enable GPS", "GPS চালু করুন"))
                                        }
                                    }
                                }
                                "QR" -> {
                                    if (!mosque.qrPayload.isNullOrBlank()) {
                                        Button(onClick = { scanQr(mosque.id, false) }) {
                                            Text(uiText(isBangla, "Scan to silence", "Silent করতে স্ক্যান"))
                                        }
                                    } else {
                                        Button(onClick = { scanQr(mosque.id, true) }) {
                                            Text(uiText(isBangla, "Register QR", "QR নিবন্ধন"))
                                        }
                                    }
                                }
                                else -> StatusPill(uiText(isBangla, "NFC next", "NFC পরবর্তী ধাপ"))
                            }
                        }
                    }
                }
            }
        }

        if (statusMessage != null) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(statusMessage!!, modifier = Modifier.padding(13.dp), style = MaterialTheme.typography.bodySmall)
            }
        }

        PreviewNotice(
            uiText(
                isBangla,
                "GPS needs precise location and Android 'Allow all the time' access. Geofence events can be delayed by Android battery and location policies. QR and NFC are not wired in this milestone.",
                "GPS-এর জন্য Precise location এবং Android-এর 'Allow all the time' অনুমতি প্রয়োজন। Battery ও location policy-র কারণে geofence event দেরি হতে পারে। QR ও NFC পরবর্তী ধাপে যুক্ত হবে।"
            )
        )
    }

    if (showAddDialog) {
        AddMosqueDialog(
            isBangla = isBangla,
            onDismiss = { showAddDialog = false },
            onSave = { name, address, method, latitude, longitude, radius ->
                val lat = latitude.toDoubleOrNull()
                val lon = longitude.toDoubleOrNull()
                val radiusValue = radius.toDoubleOrNull() ?: 150.0
                if (method == "GPS" && (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0)) {
                    statusMessage = uiText(
                        isBangla,
                        "Enter valid latitude and longitude for GPS detection.",
                        "GPS detection-এর জন্য সঠিক অক্ষাংশ ও দ্রাঘিমাংশ লিখুন।"
                    )
                } else if (radiusValue !in 50.0..2000.0) {
                    statusMessage = uiText(
                        isBangla,
                        "Radius must be between 50 and 2000 metres.",
                        "সীমানার ব্যাসার্ধ ৫০ থেকে ২০০০ মিটারের মধ্যে হতে হবে।"
                    )
                } else {
                    val entity = Mosque(
                        id = UUID.randomUUID().toString(),
                        name = name,
                        address = address.ifBlank { null },
                        latitude = lat,
                        longitude = lon,
                        radiusMeters = radiusValue,
                        gpsEnabled = false,
                        preferredDetectionMethod = method
                    )
                    scope.launch {
                        withContext(Dispatchers.IO) { database.saveMosque(entity) }
                        refreshMosques()
                        showAddDialog = false
                        statusMessage = if (method == "GPS") {
                            uiText(
                                isBangla,
                                "Mosque saved. Grant location access and enable GPS on its card.",
                                "মসজিদ সংরক্ষিত হয়েছে। Location access দিয়ে কার্ড থেকে GPS চালু করুন।"
                            )
                        } else {
                            uiText(
                                isBangla,
                                "Mosque saved. " + method + " activation will be added in a later milestone.",
                                "মসজিদ সংরক্ষিত হয়েছে। " + method + " activation পরবর্তী ধাপে যুক্ত হবে।"
                            )
                        }
                    }
                }
            }
        )
    }

    if (showBackgroundPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showBackgroundPermissionDialog = false },
            title = { Text(uiText(isBangla, "Allow location all the time", "সবসময় Location অনুমতি দিন")) },
            text = {
                Text(
                    uiText(
                        isBangla,
                        "Android requires background location for mosque detection when Masjid Mode is not open. In App permissions, choose Location → Allow all the time. Precise location should remain enabled.",
                        "Masjid Mode বন্ধ থাকলেও মসজিদ শনাক্ত করতে background location প্রয়োজন। App permissions → Location → Allow all the time নির্বাচন করুন এবং Precise location চালু রাখুন।"
                    )
                )
            },
            confirmButton = {
                Button(onClick = {
                    showBackgroundPermissionDialog = false
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + context.packageName)
                    )
                    backgroundSettingsLauncher.launch(intent)
                }) {
                    Text(uiText(isBangla, "Open app settings", "App Settings খুলুন"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackgroundPermissionDialog = false }) {
                    Text(uiText(isBangla, "Not now", "এখন নয়"))
                }
            }
        )
    }
}

@Composable
private fun MethodCard(
    method: String,
    description: String,
    status: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(method, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            StatusPill(status)
        }
    }
}

@Composable
private fun AddMosqueDialog(
    isBangla: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("GPS") }
    var latitude by remember { mutableStateOf("") }
    var longitude by remember { mutableStateOf("") }
    var radius by remember { mutableStateOf("150") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(uiText(isBangla, "Add a mosque", "মসজিদ যোগ করুন")) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                Text(uiText(isBangla, "Preferred detection", "শনাক্তকরণ পদ্ধতি"), fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    listOf("GPS", "QR", "NFC").forEach { option ->
                        FilterChip(selected = method == option, onClick = { method = option }, label = { Text(option) })
                    }
                }
                if (method == "GPS") {
                    Text(
                        uiText(
                            isBangla,
                            "Enter the mosque coordinates. GPS access can be enabled after saving.",
                            "মসজিদের স্থানাঙ্ক লিখুন। সংরক্ষণের পর GPS permission দিয়ে detection চালু করতে পারবেন।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = latitude,
                            onValueChange = { latitude = it },
                            modifier = Modifier.weight(1f),
                            label = { Text(uiText(isBangla, "Latitude", "অক্ষাংশ")) },
                            placeholder = { Text("24.59") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = longitude,
                            onValueChange = { longitude = it },
                            modifier = Modifier.weight(1f),
                            label = { Text(uiText(isBangla, "Longitude", "দ্রাঘিমাংশ")) },
                            placeholder = { Text("88.27") },
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = radius,
                        onValueChange = { radius = it.filter(Char::isDigit) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(uiText(isBangla, "Geofence radius (metres)", "GPS সীমানা (মিটার)")) },
                        singleLine = true
                    )
                } else {
                    Text(
                        uiText(
                            isBangla,
                            "The mosque entry can be saved now. " + method + " activation will be connected in a later milestone.",
                            "মসজিদ এখন সংরক্ষণ করা যাবে। " + method + " activation পরবর্তী ধাপে যুক্ত হবে।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(name.trim(), address.trim(), method, latitude.trim(), longitude.trim(), radius.trim())
                }
            ) {
                Text(uiText(isBangla, "Save mosque", "মসজিদ সংরক্ষণ"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(uiText(isBangla, "Cancel", "বাতিল"))
            }
        }
    )
}

private fun Mosque.toUiModel(): MosqueUi = MosqueUi(
    id = id,
    name = name,
    address = address.orEmpty(),
    detectionMethod = preferredDetectionMethod,
    latitude = latitude,
    longitude = longitude,
    radiusMeters = radiusMeters,
    gpsEnabled = gpsEnabled,
    isInside = isInside
)
