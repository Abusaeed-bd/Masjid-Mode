package com.abusaeedbd.masjidmode.feature.mosque

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.abusaeedbd.masjidmode.R
import com.abusaeedbd.masjidmode.ui.*
import com.abusaeedbd.masjidmode.ui.components.*
import com.abusaeedbd.masjidmode.ui.theme.*
import androidx.compose.ui.res.painterResource
import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity
import com.abusaeedbd.masjidmode.data.local.entity.MosqueEntity
import com.abusaeedbd.masjidmode.data.local.entity.isGeofenced
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

class MosqueActions(
    /** Calls back with a position, or with nulls and a message to show. */
    val readLocation: ((latitude: Double?, longitude: Double?, message: String) -> Unit) -> Unit,
    val add: (MosqueEntity) -> Unit,
    val remove: (MosqueEntity) -> Unit,
    val setEnabled: (MosqueEntity, Boolean) -> Unit,
    val registerNfc: (MosqueEntity) -> Unit,
    val scanQr: () -> Unit,
    /** Replaces the saved position with the current one. */
    val relocate: (MosqueEntity) -> Unit,
    val fixDetection: () -> Unit
)

@Composable
fun MosquesScreen(
    bottom: Dp,
    isBangla: Boolean,
    mosques: List<MosqueEntity>,
    waitingForNfc: Long?,
    nfcAvailable: Boolean,
    actions: MosqueActions,
    today: LocalDate,
    events: List<AutomationEventEntity>,
    problem: DetectionProblem?
) {
    val c = LocalAppColors.current
    var adding by remember { mutableStateOf(false) }
    var openId by remember { mutableStateOf<Long?>(null) }

    PageColumn(bottom) {
        PageTitle(uiText(isBangla, "My mosques", "আমার মসজিদ"))
        // The woven artwork is drawn for this gold panel, so it stays the same in dark mode.
        HeroPanel(color = Color(0xFFF1DDB5), ornament = Color(0xFFB98A3E)) {
            Column(Modifier.padding(20.dp)) {
                Row {
                    Column(Modifier.weight(1f)) {
                        TitleText(uiText(isBangla, "Quiet as you enter", "মসজিদে ঢুকলেই নীরব"), size = 22.sp, color = c.heroDeep)
                        Text(
                            uiText(isBangla, "After one minute inside, at prayer time", "নামাজের সময় ১ মিনিট ভেতরে থাকলে চালু হয়"),
                            fontSize = 15.sp,
                            color = Color(0xFF4F4120)
                        )
                    }
                    Image(painterResource(R.drawable.art_woven_mosque), contentDescription = null, modifier = Modifier.width(100.dp).height(112.dp))
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    uiText(isBangla, "I am at the mosque now", "আমি এখন মসজিদে আছি"),
                    { adding = true },
                    icon = R.drawable.ic_pin,
                    container = c.hero,
                    content = c.onHero
                )
            }
        }

        if (problem != null && mosques.any { it.isGeofenced }) {
            AppCard(color = c.goldSoft, border = BorderStroke(1.dp, c.gold)) {
                Text(uiText(isBangla, "GPS cannot notice a mosque now", "GPS এখন মসজিদ চিনতে পারবে না"), fontWeight = FontWeight.SemiBold)
                Hint(
                    if (problem == DetectionProblem.PERMISSION) uiText(isBangla, "Location is not set to Allow all the time.", "লোকেশনের অনুমতি \"Allow all the time\" করা নেই।")
                    else uiText(isBangla, "The phone's Location is off.", "ফোনের Location বন্ধ আছে।"),
                    color = c.goldText
                )
                Spacer(Modifier.height(12.dp))
                PrimaryButton(uiText(isBangla, "Fix it", "ঠিক করুন"), actions.fixDetection, icon = R.drawable.ic_pin)
            }
        }
        TitleText(uiText(isBangla, "Saved mosques", "সংরক্ষিত মসজিদ"))
        if (mosques.isEmpty()) {
            AppCard {
                Text(uiText(isBangla, "No mosque saved yet", "এখনো কোনো মসজিদ যোগ হয়নি"), fontWeight = FontWeight.SemiBold)
                Hint(uiText(isBangla, "Tap the button above when you are at your mosque.", "আপনার মসজিদে গিয়ে ওপরের বাটনটি চাপুন।"))
            }
        }
        mosques.forEach { mosque ->
            MosqueCard(
                mosque, isBangla,
                isOpen = openId == mosque.id,
                waitingForNfc = waitingForNfc == mosque.id,
                nfcAvailable = nfcAvailable,
                sighting = if (mosque.isGeofenced && problem == null) latestSighting(mosque, events, today, isBangla) else null,
                lastFound = lastFound(mosque, events, today, isBangla),
                onToggleOpen = { openId = if (openId == mosque.id) null else mosque.id },
                actions = actions
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.height(IntrinsicSize.Max)) {
            AppCard(Modifier.weight(1f).fillMaxHeight(), PaddingValues(14.dp), onClick = actions.scanQr) {
                AppIcon(R.drawable.ic_qr, c.icon, 26.dp)
                Text(uiText(isBangla, "Scan QR", "QR স্ক্যান"), Modifier.padding(top = 6.dp), fontWeight = FontWeight.SemiBold)
                Hint(uiText(isBangla, "Code at the door", "দরজার কোড দিয়ে"))
            }
            AppCard(Modifier.weight(1f).fillMaxHeight(), PaddingValues(14.dp)) {
                AppIcon(R.drawable.ic_nfc, c.icon, 26.dp)
                Text(uiText(isBangla, "NFC tag", "NFC ট্যাগ"), Modifier.padding(top = 6.dp), fontWeight = FontWeight.SemiBold)
                Hint(
                    if (nfcAvailable) uiText(isBangla, "Touch it with the app open", "অ্যাপ খোলা রেখে ছোঁয়ান")
                    else uiText(isBangla, "Not on this phone", "এই ফোনে নেই")
                )
            }
        }
    }

    if (adding) AddMosqueDialog(isBangla, actions) { adding = false }
}

@Composable
private fun MosqueCard(
    mosque: MosqueEntity,
    isBangla: Boolean,
    isOpen: Boolean,
    waitingForNfc: Boolean,
    nfcAvailable: Boolean,
    sighting: String?,
    lastFound: String?,
    onToggleOpen: () -> Unit,
    actions: MosqueActions
) {
    val c = LocalAppColors.current
    var confirmMove by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    AppCard(padding = PaddingValues(14.dp), onClick = onToggleOpen) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(c.greenSoft),
                contentAlignment = Alignment.Center
            ) { AppIcon(R.drawable.ic_mosque, c.title, 25.dp) }
            Column(Modifier.weight(1f)) {
                TitleText(mosque.name, size = 18.sp)
                Hint(
                    listOfNotNull(
                        "GPS · ${mosque.geofenceRadiusMeters.toInt().localDigits(isBangla)} ${uiText(isBangla, "m", "মিটার")}"
                            .takeIf { mosque.latitude != null },
                        "NFC".takeIf { mosque.nfcTagId != null }
                    ).ifEmpty { listOf("QR") }.joinToString(" · ")
                )
                if (sighting != null) Hint(sighting, color = c.goldText)
            }
            AppSwitch(mosque.isEnabled, { actions.setEnabled(mosque, it) })
        }
        if (isOpen) {
            Spacer(Modifier.height(14.dp))
            if (mosque.latitude != null) {
                Hint(
                    if (lastFound != null) uiText(isBangla, "GPS last found you here: $lastFound", "GPS শেষবার এখানে পেয়েছে: $lastFound")
                    else uiText(isBangla, "GPS has not found you here yet. If you have prayed here, save the location again from inside.", "GPS এখনো আপনাকে এখানে পায়নি। এখানে নামাজ পড়ে থাকলে ভেতরে দাঁড়িয়ে লোকেশন আবার নিন।")
                )
                Spacer(Modifier.height(10.dp))
                SecondaryButton(uiText(isBangla, "Save the location again", "লোকেশন আবার নিন"), { confirmMove = true }, icon = R.drawable.ic_pin)
                Spacer(Modifier.height(12.dp))
            }
            mosque.qrCodeId?.let { id ->
                val bitmap = remember(id) { createQrBitmap("MASJIDMODE:$id") }
                if (bitmap != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Image(bitmap.asImageBitmap(), uiText(isBangla, "Mosque QR code", "মসজিদের QR কোড"), Modifier.size(104.dp).clip(RoundedCornerShape(10.dp)))
                        Hint(
                            uiText(isBangla, "Scan this code to go quiet without GPS.", "GPS ছাড়াই নীরব করতে এই কোড স্ক্যান করুন।"),
                            Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
            if (nfcAvailable && mosque.nfcTagId == null) {
                SecondaryButton(
                    if (waitingForNfc) uiText(isBangla, "Hold the phone to the tag…", "ফোনটি ট্যাগের কাছে ধরুন…")
                    else uiText(isBangla, "Add an NFC tag", "NFC ট্যাগ যোগ করুন"),
                    { actions.registerNfc(mosque) },
                    icon = R.drawable.ic_nfc
                )
                Spacer(Modifier.height(4.dp))
            }
            TextButton(onClick = { confirmRemove = true }) {
                Text(uiText(isBangla, "Remove this mosque", "এই মসজিদ মুছুন"), color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (confirmMove) {
        AlertDialog(
            onDismissRequest = { confirmMove = false },
            title = { TitleText(uiText(isBangla, "Are you inside ${mosque.name} now?", "আপনি কি এখন ${mosque.name}-এ আছেন?"), size = 21.sp) },
            text = { Hint(uiText(isBangla, "The place where you are standing will be saved as the mosque.", "এখন যেখানে আছেন, সেটাই মসজিদের জায়গা হিসেবে সেভ হবে।")) },
            confirmButton = {
                TextButton(onClick = { confirmMove = false; actions.relocate(mosque) }) { Text(uiText(isBangla, "Yes, save it", "হ্যাঁ, সেভ করুন")) }
            },
            dismissButton = { TextButton(onClick = { confirmMove = false }) { Text(uiText(isBangla, "Cancel", "বাতিল")) } }
        )
    }
    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { TitleText(uiText(isBangla, "Remove ${mosque.name}?", "${mosque.name} মুছবেন?"), size = 21.sp) },
            confirmButton = {
                TextButton(onClick = { confirmRemove = false; actions.remove(mosque) }) {
                    Text(uiText(isBangla, "Remove", "মুছুন"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text(uiText(isBangla, "Cancel", "বাতিল")) } }
        )
    }
}

@Composable
private fun AddMosqueDialog(isBangla: Boolean, actions: MosqueActions, onDismiss: () -> Unit) {
    val c = LocalAppColors.current
    var name by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf("") }
    var longitude by remember { mutableStateOf("") }
    var typeCoordinates by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val find = {
        status = uiText(isBangla, "Finding your location…", "লোকেশন খোঁজা হচ্ছে…")
        actions.readLocation { lat, lon, message ->
            if (lat != null && lon != null) {
                latitude = String.format(Locale.ENGLISH, "%.6f", lat)
                longitude = String.format(Locale.ENGLISH, "%.6f", lon)
            }
            status = message
        }
    }
    LaunchedEffect(Unit) { find() }

    val lat = latitude.trim().toDoubleOrNull()?.takeIf { it in -90.0..90.0 }
    val lon = longitude.trim().toDoubleOrNull()?.takeIf { it in -180.0..180.0 }
    val located = lat != null && lon != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { TitleText(uiText(isBangla, "Add this mosque", "এই মসজিদ যোগ করুন"), size = 22.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    name, { name = it },
                    Modifier.fillMaxWidth(),
                    label = { Text(uiText(isBangla, "Mosque name", "মসজিদের নাম")) },
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppIcon(if (located) R.drawable.ic_check else R.drawable.ic_pin, if (located) c.title else c.icon, 20.dp)
                    Text(
                        if (located) uiText(isBangla, "Location found", "লোকেশন পাওয়া গেছে") else status,
                        Modifier.weight(1f)
                    )
                }
                if (!located || typeCoordinates) TextButton(onClick = find) { Text(uiText(isBangla, "Find my location again", "আবার লোকেশন খুঁজুন")) }
                if (typeCoordinates) {
                    OutlinedTextField(latitude, { latitude = it }, Modifier.fillMaxWidth(), label = { Text("Latitude") }, singleLine = true)
                    OutlinedTextField(longitude, { longitude = it }, Modifier.fillMaxWidth(), label = { Text("Longitude") }, singleLine = true)
                } else {
                    TextButton(onClick = { typeCoordinates = true }) {
                        Text(uiText(isBangla, "I am not there: enter map coordinates", "আমি সেখানে নেই: ম্যাপের স্থানাঙ্ক দেব"))
                    }
                }
                Hint(
                    uiText(
                        isBangla,
                        "For automatic detection, set location access to Allow all the time.",
                        "নিজে থেকে চিনতে হলে লোকেশন অনুমতি \"Allow all the time\" করতে হবে।"
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && located,
                onClick = {
                    actions.add(MosqueEntity(name = name.trim(), latitude = lat, longitude = lon, qrCodeId = UUID.randomUUID().toString()))
                    onDismiss()
                }
            ) { Text(uiText(isBangla, "Save", "সংরক্ষণ")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(uiText(isBangla, "Cancel", "বাতিল")) } }
    )
}
