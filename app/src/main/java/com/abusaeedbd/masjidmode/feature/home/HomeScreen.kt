package com.abusaeedbd.masjidmode.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abusaeedbd.masjidmode.ui.components.FeatureCard
import com.abusaeedbd.masjidmode.ui.components.PageHeader
import com.abusaeedbd.masjidmode.ui.components.PreviewNotice
import com.abusaeedbd.masjidmode.ui.components.SectionHeading
import com.abusaeedbd.masjidmode.ui.components.StatusPill
import com.abusaeedbd.masjidmode.ui.uiText
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    contentPadding: PaddingValues,
    isBangla: Boolean,
    mosqueCount: Int,
    onOpenPrayer: () -> Unit,
    onOpenMosques: () -> Unit,
    onOpenSession: () -> Unit,
    onOpenHealth: () -> Unit
) {
    val today by produceState(initialValue = LocalDate.now()) {
        while (true) {
            value = LocalDate.now()
            delay(60_000L)
        }
    }
    val gregorianDate = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH).format(today)
    val gregorianWeekday = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)
        .format(today).uppercase(Locale.ENGLISH)
    val hijriDate = DateTimeFormatter.ofPattern("d MMMM yyyy 'AH'", Locale.ENGLISH)
        .format(HijrahDate.from(today))
    val hijriWeekday = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)
        .format(HijrahDate.from(today)).uppercase(Locale.ENGLISH)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        PageHeader(
            title = uiText(isBangla, "Assalamu Alaikum", "আসসালামু আলাইকুম"),
            subtitle = uiText(
                isBangla,
                "Make room for a quieter, more focused prayer.",
                "নামাজের সময়টুকু হোক আরও শান্ত ও নির্বিঘ্ন।"
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DateGlassCard(
                label = uiText(isBangla, "GREGORIAN", "ইংরেজি তারিখ"),
                date = gregorianDate,
                weekday = gregorianWeekday,
                modifier = Modifier.weight(1f)
            )
            DateGlassCard(
                label = uiText(isBangla, "HIJRI", "আরবি তারিখ"),
                date = hijriDate,
                weekday = hijriWeekday,
                modifier = Modifier.weight(1f),
                rightToLeft = true
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.72f)),
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        uiText(isBangla, "A moment of peace", "একটু প্রশান্তির মুহূর্ত"),
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.76f),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f)
                    )
                    StatusPill(
                        uiText(isBangla, "GET STARTED", "শুরু করুন"),
                        positive = true
                    )
                }
                Text(
                    uiText(isBangla, "Your next prayer, undisturbed.", "আপনার পরবর্তী নামাজ হোক নির্বিঘ্ন।"),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    uiText(
                        isBangla,
                        "Set up your prayer schedule to see Waqt and Jamaat times here.",
                        "এখানে ওয়াক্ত ও জামাতের সময় দেখতে আপনার নামাজের সময়সূচি সেট করুন।"
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = onOpenPrayer,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(uiText(isBangla, "Set up prayer times", "নামাজের সময় সেট করুন"))
                    Icon(
                        imageVector = Icons.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeading(uiText(isBangla, "Your automation", "আপনার অটোমেশন"))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FeatureCard(
                    title = uiText(isBangla, "Prayer mode", "নামাজ মোড"),
                    description = uiText(isBangla, "Configure five daily prayers", "পাঁচ ওয়াক্তের সময় নির্ধারণ"),
                    status = uiText(isBangla, "Not set up", "সেটআপ হয়নি"),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccessTime,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                FeatureCard(
                    title = uiText(isBangla, "Mosque mode", "মসজিদ মোড"),
                    description = uiText(isBangla, "GPS, QR and NFC", "GPS, QR ও NFC"),
                    status = if (mosqueCount > 0) uiText(isBangla, "Added", "যোগ হয়েছে") else uiText(isBangla, "Not set up", "সেটআপ হয়নি"),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeading(uiText(isBangla, "Quick access", "দ্রুত প্রবেশ"))
            QuickAccessRow(
                title = uiText(isBangla, "Manage your mosques", "আপনার মসজিদ পরিচালনা"),
                subtitle = uiText(isBangla, "Add a mosque or choose a detection method", "মসজিদ যোগ করুন বা শনাক্তকরণ পদ্ধতি বাছুন"),
                icon = Icons.Filled.LocationOn,
                onClick = onOpenMosques
            )
            QuickAccessRow(
                title = uiText(isBangla, "Current sound session", "বর্তমান সাউন্ড সেশন"),
                subtitle = uiText(isBangla, "View session status and restoration details", "সেশনের অবস্থা ও সাউন্ড ফেরানোর তথ্য দেখুন"),
                icon = Icons.Filled.Security,
                onClick = onOpenSession
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(uiText(isBangla, "Automation health", "অটোমেশন যাচাই"), fontWeight = FontWeight.SemiBold)
                    Text(
                        uiText(isBangla, "Review setup requirements and device access.", "সেটআপ ও ডিভাইসের অনুমতি যাচাই করুন।"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                androidx.compose.material3.TextButton(onClick = onOpenHealth) {
                    Text(uiText(isBangla, "Review", "দেখুন"))
                }
            }
        }

        PreviewNotice(
            uiText(
                isBangla,
                "Preview build: prayer scheduling and sound automation are not active yet. This app will not change your phone's sound settings.",
                "প্রিভিউ সংস্করণ: নামাজের সময়সূচি ও সাউন্ড অটোমেশন এখনো চালু হয়নি। এই অ্যাপ আপনার ফোনের সাউন্ড সেটিংস পরিবর্তন করবে না।"
            )
        )
    }
}

@Composable
private fun DateGlassCard(
    label: String,
    date: String,
    weekday: String,
    modifier: Modifier = Modifier,
    rightToLeft: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.78f)),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
            Text(
                text = date,
                style = MaterialTheme.typography.titleSmall,
                fontSize = if (rightToLeft) 14.sp else 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f)
            ) {
                Text(
                    text = weekday,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun QuickAccessRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(11.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
