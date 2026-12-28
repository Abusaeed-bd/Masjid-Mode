package com.abusaeedbd.masjidmode.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.abusaeedbd.masjidmode.ui.PrayerScheduleUi
import com.abusaeedbd.masjidmode.ui.parseDisplayTime
import com.abusaeedbd.masjidmode.ui.prayerLabel
import com.abusaeedbd.masjidmode.ui.uiText
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    contentPadding: PaddingValues,
    isBangla: Boolean,
    mosqueCount: Int,
    prayerSchedules: List<PrayerScheduleUi>,
    hijriAdjustmentDays: Int,
    onOpenPrayer: () -> Unit,
    onOpenMosques: () -> Unit,
    setupStepsLeft: Int,
    onOpenSession: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSetup: () -> Unit
) {
    val today by produceState(initialValue = LocalDate.now()) {
        while (true) {
            value = LocalDate.now()
            delay(60_000L)
        }
    }
    val clock by produceState(initialValue = LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(1_000L)
        }
    }

    val gregorianDate = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH).format(today)
    val weekday = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH).format(today).uppercase(Locale.ENGLISH)
    val hijriDate = DateTimeFormatter.ofPattern("d MMM yyyy 'AH'", Locale.ENGLISH)
        .format(HijrahDate.from(today.plusDays(hijriAdjustmentDays.toLong())))

    // After Isha the next prayer is tomorrow's first one.
    val timedPrayers = prayerSchedules.mapNotNull { prayer -> parseDisplayTime(prayer.waqtStart)?.let { prayer to it } }
        .sortedBy { it.second }
    val nextPrayer = timedPrayers.firstOrNull { it.second.isAfter(clock.toLocalTime()) } ?: timedPrayers.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .background(
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.background)
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 190.dp)
                .clip(RoundedCornerShape(26.dp))
        ) {
            MosqueHeaderBackdrop(Modifier.matchParentSize())
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrandMark()
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            "Masjid Mode",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(0xFF124B35),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            uiText(isBangla, "Phone silent, prayer undisturbed.", "ফোন নীরব, নামাজ নির্বিঘ্ন"),
                            modifier = Modifier.fillMaxWidth(0.7f),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF244F3C)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xBFFFFFFF),
                        border = BorderStroke(1.dp, Color(0x66FFFFFF))
                    ) {
                        Icon(
                            Icons.Filled.Security,
                            contentDescription = uiText(isBangla, "Automation status", "অটোমেশন অবস্থা"),
                            tint = Color(0xFF087A52),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    uiText(isBangla, "Assalamu Alaikum", "আসসালামু আলাইকুম"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF124B35)
                )
                Text(
                    uiText(isBangla, "Make room for a quieter, more focused prayer.", "নামাজের সময় আপনার ফোন রাখুন নীরব ও নির্বিঘ্ন।"),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth(0.6f),
                    color = Color(0xFF385F4B)
                )
            }
        }

        if (setupStepsLeft > 0) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenSetup,
                color = Color(0xFFFFF3D6),
                contentColor = Color(0xFF5C4310),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, Color(0xFFE8CF94))
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(uiText(isBangla, "The app is not ready yet", "অ্যাপ এখনো চালু হয়নি"), fontWeight = FontWeight.Bold)
                        Text(
                            uiText(isBangla, "Setup steps left: $setupStepsLeft. Tap to finish.", "সেটআপের $setupStepsLeft টি ধাপ বাকি। শেষ করতে চাপুন।"),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Icon(Icons.Filled.ArrowForward, contentDescription = null)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateGlassCard(
                modifier = Modifier.weight(1f),
                label = "GREGORIAN",
                date = gregorianDate,
                weekday = weekday,
                icon = Icons.Filled.CalendarMonth
            )
            DateGlassCard(
                modifier = Modifier.weight(1f),
                label = "HIJRI",
                date = hijriDate,
                weekday = weekday,
                icon = Icons.Filled.AccessTime
            )
        }

        NextPrayerCard(
            isBangla = isBangla,
            prayer = nextPrayer?.first,
            time = nextPrayer?.second,
            jamaat = nextPrayer?.first?.jamaatTime,
            now = clock,
            onOpenPrayer = onOpenPrayer
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickActionCard(Modifier.weight(1f), uiText(isBangla, "Prayer", "নামাজ"), Icons.Filled.CalendarMonth, onOpenPrayer)
            QuickActionCard(Modifier.weight(1f), uiText(isBangla, "Mosque", "মসজিদ"), Icons.Filled.LocationOn, onOpenMosques)
            QuickActionCard(Modifier.weight(1f), uiText(isBangla, "Silent", "সাইলেন্ট"), Icons.Filled.VolumeOff, onOpenSession)
            QuickActionCard(Modifier.weight(1f), uiText(isBangla, "History", "ইতিহাস"), Icons.Filled.History, onOpenHistory)
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier.padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Text(uiText(isBangla, "Automation overview", "অটোমেশন অবস্থা"), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                StatusLine(
                    uiText(isBangla, "Prayer schedules", "নামাজের সময়সূচি"),
                    if (prayerSchedules.any { it.waqtStart.isNotBlank() }) uiText(isBangla, "Times ready", "সময় পাওয়া গেছে") else uiText(isBangla, "Setup needed", "সেটআপ প্রয়োজন")
                )
                StatusLine(uiText(isBangla, "Registered mosques", "সংরক্ষিত মসজিদ"), mosqueCount.toString())
                TextButton(onClick = onOpenSetup) { Text(uiText(isBangla, "Setup and checks", "সেটআপ ও যাচাই")) }
            }
        }

        Text(
            uiText(
                isBangla,
                "Prayer times are calculated using your saved location and selected method. Mosque detection and background automation still depend on Android permissions and device behaviour.",
                "নামাজের সময় আপনার সংরক্ষিত লোকেশন ও নির্বাচিত পদ্ধতি অনুযায়ী গণনা করা হয়। মসজিদ শনাক্তকরণ ও ব্যাকগ্রাউন্ড অটোমেশন Android অনুমতি ও ডিভাইসের আচরণের ওপর নির্ভরশীল।"
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun BrandMark() {
    Surface(
        modifier = Modifier.size(58.dp),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF087A52),
        border = BorderStroke(1.dp, Color(0xFF9DE0B9)),
        shadowElevation = 6.dp
    ) {
        Canvas(Modifier.fillMaxSize().padding(9.dp)) {
            val w = size.width
            val h = size.height
            drawRoundRect(
                color = Color(0xFFE8FFF0),
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.25f, h * 0.08f),
                size = androidx.compose.ui.geometry.Size(w * 0.5f, h * 0.84f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.08f),
                style = Stroke(width = w * 0.055f)
            )
            drawRoundRect(
                color = Color(0xFFE8FFF0),
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.41f, h * 0.14f),
                size = androidx.compose.ui.geometry.Size(w * 0.18f, h * 0.025f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.02f)
            )
            val bell = Path().apply {
                moveTo(w * 0.36f, h * 0.57f)
                quadraticTo(w * 0.38f, h * 0.51f, w * 0.4f, h * 0.43f)
                quadraticTo(w * 0.5f, h * 0.3f, w * 0.6f, h * 0.43f)
                quadraticTo(w * 0.62f, h * 0.51f, w * 0.64f, h * 0.57f)
                lineTo(w * 0.68f, h * 0.61f)
                lineTo(w * 0.32f, h * 0.61f)
                close()
            }
            drawPath(bell, Color(0xFFE8FFF0))
            drawLine(
                Color(0xFFD78F6B),
                start = androidx.compose.ui.geometry.Offset(w * 0.31f, h * 0.34f),
                end = androidx.compose.ui.geometry.Offset(w * 0.69f, h * 0.68f),
                strokeWidth = w * 0.07f
            )
        }
    }
}

@Composable
private fun DateGlassCard(
    modifier: Modifier,
    label: String,
    date: String,
    weekday: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 13.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            Text(
                date,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2
            )
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Text(
                    weekday,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun NextPrayerCard(
    isBangla: Boolean,
    prayer: PrayerScheduleUi?,
    time: LocalTime?,
    jamaat: String?,
    now: LocalDateTime,
    onOpenPrayer: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 5.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    uiText(isBangla, "NEXT PRAYER", "পরবর্তী নামাজ"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                if (prayer != null && time != null) {
                    Text(prayerLabel(prayer.key, isBangla), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(time.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    val target = now.with(time)
                    val remaining = Duration.between(now, if (target.isAfter(now)) target else target.plusDays(1))
                    val hours = remaining.toHours()
                    val minutes = remaining.toMinutes() % 60
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface) {
                        Text(
                            uiText(isBangla, "${hours}h ${minutes}m remaining", "${hours} ঘণ্টা ${minutes} মিনিট বাকি"),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (!jamaat.isNullOrBlank()) {
                        Text(uiText(isBangla, "Jamaat: $jamaat", "জামাত: $jamaat"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    Text(uiText(isBangla, "Set up prayer times", "নামাজের সময় সেট করুন"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(uiText(isBangla, "Add your location to calculate today's prayer schedule.", "আজকের নামাজের সময় গণনা করতে লোকেশন যুক্ত করুন।"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onOpenPrayer) {
                    Text(uiText(isBangla, "Prayer schedule", "নামাজের সময়সূচি"), color = MaterialTheme.colorScheme.primary)
                    Icon(Icons.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            MosqueHeroArt(Modifier.weight(0.8f).aspectRatio(0.78f))
        }
    }
}

@Composable
private fun QuickActionCard(
    modifier: Modifier,
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier,
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(19.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 13.dp, horizontal = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(25.dp))
            Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun StatusLine(title: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Text(value, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MosqueHeaderBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(Brush.linearGradient(listOf(Color(0xFFBFE9D6), Color(0xFFF1FBF3), Color(0xFFCDECD9)), start = androidx.compose.ui.geometry.Offset(0f, 0f), end = androidx.compose.ui.geometry.Offset(w, h)))
        val hill = Path().apply {
            moveTo(0f, h * 0.82f)
            quadraticTo(w * 0.25f, h * 0.64f, w * 0.48f, h * 0.81f)
            quadraticTo(w * 0.77f, h * 0.63f, w, h * 0.78f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(hill, Color(0x668AC6A4))
        val towerColor = Color(0xB9478566)
        listOf(0.67f, 0.83f, 0.93f).forEachIndexed { index, xFactor ->
            val towerX = w * xFactor
            val towerHeight = h * (if (index == 1) 0.55f else 0.37f)
            drawRoundRect(towerColor, topLeft = androidx.compose.ui.geometry.Offset(towerX - w * 0.018f, h * 0.46f), size = androidx.compose.ui.geometry.Size(w * 0.036f, towerHeight), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.015f))
            drawRoundRect(Color(0xCCEDF9EF), topLeft = androidx.compose.ui.geometry.Offset(towerX - w * 0.035f, h * 0.46f), size = androidx.compose.ui.geometry.Size(w * 0.07f, h * 0.025f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.02f))
            drawCircle(Color(0xFF3D8A67), radius = w * 0.027f, center = androidx.compose.ui.geometry.Offset(towerX, h * 0.43f))
        }
        drawRoundRect(Color(0xBFE8F6E9), topLeft = androidx.compose.ui.geometry.Offset(w * 0.61f, h * 0.62f), size = androidx.compose.ui.geometry.Size(w * 0.34f, h * 0.25f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.035f))
        val dome = Path().apply {
            moveTo(w * 0.66f, h * 0.62f)
            cubicTo(w * 0.67f, h * 0.42f, w * 0.88f, h * 0.42f, w * 0.9f, h * 0.62f)
            close()
        }
        drawPath(dome, Color(0xFF4A9873))
        drawCircle(Color(0xFFF2F9E9), radius = w * 0.012f, center = androidx.compose.ui.geometry.Offset(w * 0.78f, h * 0.4f))
        drawCircle(Color(0xFFFFF6D9), radius = w * 0.035f, center = androidx.compose.ui.geometry.Offset(w * 0.87f, h * 0.17f))
        drawCircle(Color(0xFFD4F0DE), radius = w * 0.031f, center = androidx.compose.ui.geometry.Offset(w * 0.884f, h * 0.155f))
        repeat(8) { index ->
            val x = w * (0.02f + index * 0.035f)
            val y = h * (0.04f + (index % 3) * 0.045f)
            drawOval(Color(0x3371A982), topLeft = androidx.compose.ui.geometry.Offset(x, y), size = androidx.compose.ui.geometry.Size(w * 0.05f, h * 0.09f))
        }
    }
}

@Composable
private fun MosqueHeroArt(modifier: Modifier = Modifier) {
    Canvas(modifier.clip(RoundedCornerShape(topStart = 70.dp, topEnd = 70.dp, bottomStart = 12.dp, bottomEnd = 12.dp))) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFFFFEAC5), Color(0xFFB7DCC5), Color(0xFF408A65))))
        drawCircle(Color(0x88FFE5A8), w * 0.22f, androidx.compose.ui.geometry.Offset(w * 0.75f, h * 0.3f))
        val wall = Path().apply {
            moveTo(w * 0.1f, h * 0.83f)
            lineTo(w * 0.1f, h * 0.58f)
            quadraticTo(w * 0.5f, h * 0.45f, w * 0.9f, h * 0.58f)
            lineTo(w * 0.9f, h * 0.83f)
            close()
        }
        drawPath(wall, Color(0xFFECF4D8))
        drawArc(Color(0xFF218259), 180f, 180f, true, topLeft = androidx.compose.ui.geometry.Offset(w * 0.29f, h * 0.25f), size = androidx.compose.ui.geometry.Size(w * 0.42f, h * 0.42f))
        drawRoundRect(Color(0xFF2F805D), androidx.compose.ui.geometry.Offset(w * 0.15f, h * 0.7f), androidx.compose.ui.geometry.Size(w * 0.7f, h * 0.18f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.025f))
        listOf(0.26f, 0.74f).forEach { x ->
            drawRoundRect(Color(0xFF3D8A66), androidx.compose.ui.geometry.Offset(w * x - w * 0.035f, h * 0.38f), androidx.compose.ui.geometry.Size(w * 0.07f, h * 0.43f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.02f))
            drawCircle(Color(0xFFF4F3D9), w * 0.035f, androidx.compose.ui.geometry.Offset(w * x, h * 0.36f))
        }
        listOf(0.35f, 0.5f, 0.65f).forEach { x ->
            drawRoundRect(Color(0xFF0F6847), androidx.compose.ui.geometry.Offset(w * x - w * 0.04f, h * 0.73f), androidx.compose.ui.geometry.Size(w * 0.08f, h * 0.15f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.03f))
        }
        drawCircle(Color(0xFFFFF6D7), w * 0.025f, androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.19f))
    }
}
