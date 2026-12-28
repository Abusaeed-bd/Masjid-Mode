package com.abusaeedbd.masjidmode.feature.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.abusaeedbd.masjidmode.data.local.entity.AutomationSessionEntity
import com.abusaeedbd.masjidmode.domain.calendar.MoonCalendar
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

@Composable
fun HomeScreen(
    bottom: Dp,
    isBangla: Boolean,
    now: LocalDateTime,
    prayers: List<PrayerScheduleUi>,
    /** Keys of today's prayers during which the phone really went quiet. */
    quietToday: Set<String>,
    moon: MoonCalendar,
    ramadanText: String,
    automationOn: Boolean,
    setupStepsLeft: Int,
    session: AutomationSessionEntity?,
    onOpenSetup: () -> Unit,
    onOpenPrayer: () -> Unit,
    onOpenQuiet: () -> Unit,
    onOpenRamadan: () -> Unit,
    onOpenCalendar: () -> Unit,
    onQuietFor: (Int) -> Unit,
    timerOpenAtFirst: Boolean = false
) {
    var timerOpen by rememberSaveable { mutableStateOf(timerOpenAtFirst) }
    val c = LocalAppColors.current
    val next = nextPrayer(prayers, now.toLocalTime())
    PageColumn(bottom) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                PageTitle(uiText(isBangla, "Assalamu Alaikum", "আসসালামু আলাইকুম"))
                Text(
                    gregorianDate(now.toLocalDate(), isBangla) + " · " + hijriDate(now.toLocalDate(), moon, isBangla),
                    fontSize = 15.sp,
                    color = c.muted
                )
            }
            Spacer(Modifier.width(12.dp))
            AppLogo(46.dp)
        }

        if (setupStepsLeft > 0) SetupCard(isBangla, setupStepsLeft, onOpenSetup)

        if (session != null) QuietHero(isBangla, session, onOpenQuiet) else NextHero(isBangla, next, automationOn, onOpenPrayer)

        AppCard(padding = PaddingValues(8.dp), onClick = onOpenPrayer) {
            Row {
                prayers.forEach { prayer ->
                    val isNext = prayer.key == next?.key
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isNext) c.goldSoft else Color.Transparent)
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            prayerLabel(prayer.key, isBangla),
                            fontSize = 13.sp,
                            maxLines = 1,
                            fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isNext) c.goldText else c.muted
                        )
                        TitleText(prayer.shownTime?.let { shortClock(it, isBangla) } ?: "–", size = 18.sp)
                        AppIcon(
                            when {
                                prayer.key in quietToday -> R.drawable.ic_check
                                isNext && prayer.quietFrom != null -> R.drawable.ic_mute
                                prayer.quietFrom?.isAfter(now.toLocalTime()) == true -> R.drawable.ic_mute
                                else -> R.drawable.ic_minus
                            },
                            if (isNext) c.goldText else c.title,
                            18.dp
                        )
                    }
                }
            }
        }

        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LinkCard(R.drawable.ic_dark_mode, uiText(isBangla, "Ramadan", "রমজান"), ramadanText, Modifier.weight(1f).fillMaxHeight(), onOpenRamadan)
            LinkCard(
                R.drawable.ic_calendar,
                uiText(isBangla, "Calendar", "ক্যালেন্ডার"),
                banglaDate(now.toLocalDate(), isBangla),
                Modifier.weight(1f).fillMaxHeight(),
                onOpenCalendar
            )
        }

        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppIcon(R.drawable.ic_mute, c.goldText)
                TitleText(uiText(isBangla, "Go quiet now", "এখনই নীরব করুন"))
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(15, 30, 60).forEach { minutes ->
                    Surface(
                        onClick = { onQuietFor(minutes) },
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        color = c.background,
                        contentColor = c.title,
                        border = BorderStroke(1.dp, c.border)
                    ) {
                        Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                            Text(minutesText(minutes, isBangla), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (timerOpen) {
                Spacer(Modifier.height(8.dp))
                QuietTimer(bottom, isBangla, now, onQuietFor)
            } else {
                SecondaryButton(uiText(isBangla, "Set your own time", "নিজে সময় ঠিক করুন"), { timerOpen = true }, icon = R.drawable.ic_clock)
            }
        }

        if (setupStepsLeft == 0) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIcon(R.drawable.ic_check, c.title, 18.dp)
                Spacer(Modifier.width(8.dp))
                Text(uiText(isBangla, "Automation is on, all good", "অটোমেশন চালু, সব ঠিক আছে"), fontSize = 15.sp, color = c.title)
            }
        }
    }
}

@Composable
private fun LinkCard(icon: Int, title: String, detail: String, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalAppColors.current
    AppCard(modifier, PaddingValues(14.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppIcon(icon, c.goldText, 22.dp)
            TitleText(title, size = 18.sp)
        }
        Spacer(Modifier.height(4.dp))
        Hint(detail)
    }
}

@Composable
private fun SetupCard(isBangla: Boolean, left: Int, onClick: () -> Unit) {
    val c = LocalAppColors.current
    AppCard(color = c.goldSoft, border = BorderStroke(1.dp, c.gold), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(uiText(isBangla, "The app is not ready yet", "অ্যাপ এখনো চালু হয়নি"), fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Hint(
                    uiText(isBangla, "Setup steps left: $left. Tap to finish.", "সেটআপের ${left.localDigits(true)}টি ধাপ বাকি। শেষ করতে চাপুন।"),
                    color = c.goldText
                )
            }
            AppIcon(R.drawable.ic_chevron_right, c.goldText, 20.dp)
        }
    }
}

@Composable
private fun NextHero(isBangla: Boolean, next: PrayerScheduleUi?, automationOn: Boolean, onOpenPrayer: () -> Unit) {
    val c = LocalAppColors.current
    HeroPanel(Modifier.clickable(onClick = onOpenPrayer), skyline = true) {
        Column(Modifier.padding(22.dp).heightIn(min = 200.dp)) {
            val time = next?.shownTime
            if (next == null || time == null) {
                TitleText(uiText(isBangla, "Prayer times are not set", "নামাজের সময় এখনো নেই"), size = 26.sp, color = c.onHero)
                Text(
                    uiText(isBangla, "Add your location in setup to see them here.", "সেটআপে লোকেশন দিলে এখানে সময় দেখাবে।"),
                    color = c.heroMuted
                )
                return@Column
            }
            Text(
                if (next.usesJamaat && next.jamaat != null) uiText(isBangla, "Next Jamaat", "পরের জামাত")
                else uiText(isBangla, "Next prayer", "পরের নামাজ"),
                color = c.heroMuted,
                fontSize = 15.sp
            )
            TitleText(prayerLabel(next.key, isBangla), size = 32.sp, color = c.onHero)
            TitleText(clock(time, isBangla), size = 42.sp, color = Color(0xFFF3D699))
            Spacer(Modifier.height(18.dp))
            val quietFrom = next.quietFrom
            HeroChip(
                when {
                    !next.isEnabled -> uiText(isBangla, "Off for this prayer", "এই ওয়াক্তে নীরব হবে না")
                    quietFrom == null -> uiText(isBangla, "Add the Jamaat time", "জামাতের সময় দিন")
                    !automationOn -> uiText(isBangla, "Automation is off", "অটোমেশন বন্ধ আছে")
                    else -> uiText(isBangla, "Quiet from ${shortClock(quietFrom, false)}", "${shortClock(quietFrom, true)}-এ ফোন নীরব হবে")
                }
            )
        }
    }
}

@Composable
private fun QuietHero(isBangla: Boolean, session: AutomationSessionEntity, onOpen: () -> Unit) {
    val c = LocalAppColors.current
    val end = Instant.ofEpochMilli(session.expiresAtEpochMillis).atZone(ZoneId.systemDefault()).toLocalTime()
    HeroPanel(Modifier.clickable(onClick = onOpen), skyline = true) {
        Column(Modifier.padding(22.dp).heightIn(min = 200.dp)) {
            Text(sessionLabel(session, isBangla), color = c.heroMuted, fontSize = 15.sp)
            TitleText(uiText(isBangla, "Your phone is quiet", "ফোন এখন নীরব"), size = 32.sp, color = c.onHero)
            Text(
                uiText(isBangla, "Sound returns at ${clock(end, false)}", "${clock(end, true)}-এ সাউন্ড ফিরবে"),
                color = c.heroMuted
            )
            Spacer(Modifier.height(44.dp))
            HeroChip(uiText(isBangla, "See time left", "কত বাকি দেখুন"))
        }
    }
}

@Composable
private fun HeroChip(text: String) {
    val c = LocalAppColors.current
    Row(
        modifier = Modifier.clip(CircleShape).background(c.onHero).padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(R.drawable.ic_mute, c.hero, 19.dp)
        Spacer(Modifier.width(8.dp))
        Text(text, color = c.hero, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}
