package com.abusaeedbd.masjidmode.feature.prayer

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

@Composable
fun PrayerScreen(
    bottom: Dp,
    isBangla: Boolean,
    prayers: List<PrayerScheduleUi>,
    nextKey: String?,
    hasLocation: Boolean,
    /** True while Ramadan replaces some of these times. */
    ramadanTimesInUse: Boolean,
    onOpenRamadan: () -> Unit,
    onOpenShare: () -> Unit,
    onEdit: (String) -> Unit,
    onEnabledChange: (PrayerScheduleUi, Boolean) -> Unit
) {
    val c = LocalAppColors.current
    Box(Modifier.fillMaxSize().background(c.background)) {
        Box(Modifier.fillMaxWidth().height(260.dp).clipToBounds().background(c.band)) {
            Ornament(c.heroGold, 0.26f, 240.dp, Modifier.align(Alignment.TopEnd), 90.dp, (-60).dp)
            Skyline(c.hero, Modifier.fillMaxWidth().statusBarsPadding().padding(top = 36.dp), alpha = 0.7f)
        }
        val scroll = rememberScrollState()
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Column(Modifier.statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 44.dp)) {
                TitleText(uiText(isBangla, "Jamaat times", "জামাতের সময়"), size = 30.sp, color = c.onHero)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(R.drawable.ic_pin, c.heroMuted, 18.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (hasLocation) uiText(isBangla, "Waqt times for your location", "আপনার লোকেশন অনুযায়ী ওয়াক্ত")
                        else uiText(isBangla, "Location is not set", "লোকেশন দেওয়া হয়নি"),
                        color = c.heroMuted,
                        fontSize = 15.sp
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(c.background)
                    .padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = bottom + 24.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                if (ramadanTimesInUse) {
                    AppCard(color = c.goldSoft, border = BorderStroke(1.dp, c.gold), onClick = onOpenRamadan) {
                        Text(uiText(isBangla, "Ramadan times are in use", "এখন রমজানের সময় চলছে"), fontWeight = FontWeight.SemiBold)
                        Hint(uiText(isBangla, "These normal times return after Ramadan. Tap to see.", "নিচের সময়গুলো রমজান শেষে ফিরবে। দেখতে চাপুন।"), color = c.goldText)
                    }
                }
                prayers.forEach { prayer ->
                    PrayerRow(prayer, isBangla, prayer.key == nextKey, { onEdit(prayer.key) }) { onEnabledChange(prayer, it) }
                }
                Hint(
                    uiText(isBangla, "Tap a prayer to change its time or how long it stays quiet", "জামাতের সময় বা কতক্ষণ নীরব থাকবে, বদলাতে নামাজের ওপর চাপুন"),
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    align = TextAlign.Center
                )
                SecondaryButton(uiText(isBangla, "Share or receive times", "সময় শেয়ার বা গ্রহণ"), onOpenShare, icon = R.drawable.ic_share)
            }
        }
        StatusStrip(scroll)
    }
}

@Composable
private fun PrayerRow(
    prayer: PrayerScheduleUi,
    isBangla: Boolean,
    isNext: Boolean,
    onEdit: () -> Unit,
    onEnabledChange: (Boolean) -> Unit
) {
    val c = LocalAppColors.current
    AppCard(
        padding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
        color = if (isNext) c.goldSoft else c.card,
        border = BorderStroke(1.dp, if (isNext) c.gold else c.line),
        onClick = onEdit
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                TitleText(prayerLabel(prayer.key, isBangla))
                val waqt = prayer.waqt?.let { shortClock(it, isBangla) }
                Hint(
                    when {
                        prayer.key == "JUMUAH" -> uiText(isBangla, "Fridays only", "শুধু শুক্রবার")
                        waqt == null -> uiText(isBangla, "Waqt not known", "ওয়াক্ত জানা নেই")
                        else -> uiText(isBangla, "Waqt $waqt", "ওয়াক্ত $waqt")
                    } + " · " + uiText(isBangla, "quiet ", "নীরব ") + minutesText(prayer.durationMinutes, isBangla),
                    color = if (isNext) c.goldText else c.muted
                )
            }
            TitleText(
                when {
                    !prayer.usesJamaat -> uiText(isBangla, "At Waqt", "ওয়াক্ত অনুযায়ী")
                    prayer.jamaat == null -> uiText(isBangla, "Set time", "সময় দিন")
                    else -> clock(prayer.jamaat, isBangla)
                },
                size = 18.sp,
                color = if (prayer.needsJamaatTime) c.goldText else c.title
            )
            AppSwitch(prayer.isEnabled, onEnabledChange)
        }
    }
}
