package com.abusaeedbd.masjidmode.feature.home

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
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
    qiblaText: String,
    automationOn: Boolean,
    setupStepsLeft: Int,
    session: AutomationSessionEntity?,
    onOpenSetup: () -> Unit,
    onOpenPrayer: () -> Unit,
    onOpenQuiet: () -> Unit,
    onOpenRamadan: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenQibla: () -> Unit,
    onQuietFor: (Int) -> Unit,
    timerOpenAtFirst: Boolean = false,
    updateReady: Boolean = false,
    onOpenUpdate: () -> Unit = {}
) {
    val c = LocalAppColors.current
    val next = nextPrayer(prayers, now.toLocalTime())
    Box(Modifier.fillMaxSize().background(c.background)) {
        val scroll = rememberScrollState()
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth().clip(BandShape).background(c.band)) {
                Box(Modifier.matchParentSize()) {
                    Ornament(c.heroGold, 0.16f, 300.dp, Modifier.align(Alignment.TopEnd), 110.dp, (-90).dp)
                    Skyline(c.hero, Modifier.fillMaxWidth().align(Alignment.BottomCenter), alpha = 0.55f)
                }
                Column(
                    Modifier.statusBarsPadding().padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 26.dp + CARD_OVERLAP),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Greeting(isBangla, now, moon)
                    if (setupStepsLeft > 0) SetupCard(isBangla, setupStepsLeft, onOpenSetup)
                    if (session != null) QuietHero(isBangla, now, session, onOpenQuiet) else NextHero(isBangla, now, prayers, next, automationOn, onOpenPrayer)
                }
            }
            Column(
                Modifier.offset(y = -CARD_OVERLAP).padding(start = 18.dp, end = 18.dp, bottom = bottom),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (updateReady) UpdateNotice(isBangla, onOpenUpdate)
                HomeCards(bottom, isBangla, now, prayers, next, quietToday, ramadanText, qiblaText, setupStepsLeft, onOpenPrayer, onOpenRamadan, onOpenCalendar, onOpenQibla, onQuietFor, timerOpenAtFirst)
            }
        }
        StatusStrip(scroll)
    }
}

/** How far the prayer times reach up into the green band. */
private val CARD_OVERLAP = 40.dp

@Composable
private fun Greeting(isBangla: Boolean, now: LocalDateTime, moon: MoonCalendar) {
    val c = LocalAppColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            PageTitle(uiText(isBangla, "Assalamu Alaikum", "আসসালামু আলাইকুম"))
            Text(
                gregorianDate(now.toLocalDate(), isBangla) + " · " + hijriDate(now.toLocalDate(), moon, isBangla),
                fontSize = 15.sp,
                color = c.navigationOff
            )
        }
        Spacer(Modifier.width(12.dp))
        AppLogo(46.dp)
    }
}

@Composable
private fun ColumnScope.HomeCards(
    bottom: Dp,
    isBangla: Boolean,
    now: LocalDateTime,
    prayers: List<PrayerScheduleUi>,
    next: PrayerScheduleUi?,
    quietToday: Set<String>,
    ramadanText: String,
    qiblaText: String,
    setupStepsLeft: Int,
    onOpenPrayer: () -> Unit,
    onOpenRamadan: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenQibla: () -> Unit,
    onQuietFor: (Int) -> Unit,
    timerOpenAtFirst: Boolean
) {
    val c = LocalAppColors.current
    var timerOpen by rememberSaveable { mutableStateOf(timerOpenAtFirst) }
    AppCard(padding = PaddingValues(8.dp), onClick = onOpenPrayer) {
        Row {
            prayers.forEach { prayer ->
                val isNext = prayer.key == next?.key
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(19.dp))
                        .background(if (isNext) c.chosen else Color.Transparent)
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        prayerLabel(prayer.key, isBangla),
                        fontSize = 13.sp,
                        maxLines = 1,
                        fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isNext) c.onChosen else c.muted
                    )
                    TitleText(prayer.shownTime?.let { shortClock(it, isBangla) } ?: "–", size = 18.sp, color = if (isNext) c.onChosenStrong else c.ink)
                    AppIcon(
                        when {
                            prayer.key in quietToday -> R.drawable.ic_check
                            isNext && prayer.quietFrom != null -> R.drawable.ic_mute
                            prayer.quietFrom?.isAfter(now.toLocalTime()) == true -> R.drawable.ic_mute
                            else -> R.drawable.ic_minus
                        },
                        if (isNext) c.onChosen else c.icon,
                        18.dp
                    )
                }
            }
        }
    }

    Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LinkCard(R.drawable.ic_lantern, uiText(isBangla, "Ramadan", "রমজান"), ramadanText, Modifier.weight(1f).fillMaxHeight(), onOpenRamadan)
        LinkCard(
            R.drawable.ic_calendar,
            uiText(isBangla, "Calendar", "ক্যালেন্ডার"),
            banglaDate(now.toLocalDate(), isBangla),
            Modifier.weight(1f).fillMaxHeight(),
            onOpenCalendar
        )
        LinkCard(R.drawable.ic_kaaba, uiText(isBangla, "Qibla", "কিবলা"), qiblaText, Modifier.weight(1f).fillMaxHeight(), onOpenQibla)
    }

    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppIcon(R.drawable.ic_mute, c.icon)
            TitleText(uiText(isBangla, "Go quiet now", "এখনই নীরব করুন"))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(15, 30, 60).forEach { minutes ->
                Surface(
                    onClick = { onQuietFor(minutes) },
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    color = c.greenSoft,
                    contentColor = c.title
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

@Composable
private fun UpdateNotice(isBangla: Boolean, onClick: () -> Unit) {
    val c = LocalAppColors.current
    AppCard(padding = PaddingValues(12.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(R.drawable.ic_save, 40.dp)
            Column(Modifier.weight(1f)) {
                Text(uiText(isBangla, "Update available", "নতুন আপডেট এসেছে"), fontWeight = FontWeight.SemiBold)
                Hint(uiText(isBangla, "Tap to see what is new", "কী নতুন আছে দেখতে চাপুন"))
            }
            AppIcon(R.drawable.ic_chevron_right, c.muted, 18.dp)
        }
    }
}

@Composable
private fun LinkCard(icon: Int, title: String, detail: String, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalAppColors.current
    AppCard(modifier, PaddingValues(horizontal = 10.dp, vertical = 13.dp), onClick = onClick) {
        IconTile(icon, 42.dp)
        TitleText(title, Modifier.padding(top = 9.dp), size = 16.sp)
        Text(detail, fontSize = 13.sp, lineHeight = 18.sp, color = c.muted)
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
            AppIcon(R.drawable.ic_chevron_right, c.icon, 20.dp)
        }
    }
}

@Composable
private fun NextHero(
    isBangla: Boolean,
    now: LocalDateTime,
    prayers: List<PrayerScheduleUi>,
    next: PrayerScheduleUi?,
    automationOn: Boolean,
    onOpenPrayer: () -> Unit
) {
    val c = LocalAppColors.current
    val time = next?.shownTime
    if (next == null || time == null) {
        Column(Modifier.fillMaxWidth().clickable(onClick = onOpenPrayer).padding(vertical = 20.dp)) {
            TitleText(uiText(isBangla, "Prayer times are not set", "নামাজের সময় এখনো নেই"), size = 26.sp, color = c.onHero)
            Text(
                uiText(isBangla, "Add your location in setup to see them here.", "সেটআপে লোকেশন দিলে এখানে সময় দেখাবে।"),
                color = c.heroMuted
            )
        }
        return
    }
    val quietFrom = next.quietFrom
    val wait = nextPrayerWait(prayers, time, now.toLocalTime())
    HeroRow(
        label = if (next.usesJamaat && next.jamaat != null) uiText(isBangla, "Next Jamaat", "পরের জামাত")
        else uiText(isBangla, "Next prayer", "পরের নামাজ"),
        title = prayerLabel(next.key, isBangla),
        big = clock(time, isBangla),
        chip = when {
            !next.isEnabled -> uiText(isBangla, "Off for this prayer", "এই ওয়াক্তে নীরব হবে না")
            quietFrom == null -> uiText(isBangla, "Add the Jamaat time", "জামাতের সময় দিন")
            !automationOn -> uiText(isBangla, "Automation is off", "অটোমেশন বন্ধ আছে")
            else -> uiText(isBangla, "Quiet from ${shortClock(quietFrom, false)}", "${shortClock(quietFrom, true)}-এ ফোন নীরব হবে")
        },
        minutesLeft = wait.minutesLeft,
        fraction = wait.passed,
        isBangla = isBangla,
        onClick = onOpenPrayer
    )
}

@Composable
private fun QuietHero(isBangla: Boolean, now: LocalDateTime, session: AutomationSessionEntity, onOpen: () -> Unit) {
    val nowMillis = now.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val end = Instant.ofEpochMilli(session.expiresAtEpochMillis).atZone(ZoneId.systemDefault()).toLocalTime()
    val left = (session.expiresAtEpochMillis - nowMillis).coerceAtLeast(0)
    val total = (session.expiresAtEpochMillis - session.startedAtEpochMillis).coerceAtLeast(1)
    HeroRow(
        label = sessionLabel(session, isBangla),
        title = uiText(isBangla, "Your phone is quiet", "ফোন এখন নীরব"),
        big = null,
        chip = uiText(isBangla, "Sound returns at ${clock(end, false)}", "${clock(end, true)}-এ সাউন্ড ফিরবে"),
        minutesLeft = ((left + 59_999) / 60_000).toInt(),
        fraction = (left.toFloat() / total).coerceIn(0f, 1f),
        isBangla = isBangla,
        onClick = onOpen
    )
}

@Composable
private fun HeroRow(
    label: String,
    title: String,
    big: String?,
    chip: String,
    minutesLeft: Int,
    fraction: Float,
    isBangla: Boolean,
    onClick: () -> Unit
) {
    val c = LocalAppColors.current
    Column(Modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, color = c.heroMuted, fontSize = 15.sp)
                TitleText(title, size = 30.sp, color = c.onHero)
                if (big != null) TitleText(big, size = 38.sp, color = c.heroTime)
            }
            Spacer(Modifier.width(10.dp))
            CountdownRing(minutesLeft, fraction, isBangla)
        }
        Spacer(Modifier.height(16.dp))
        HeroChip(chip)
    }
}

/** Time left in the middle, and how much of the wait has passed around it. */
@Composable
private fun CountdownRing(minutesLeft: Int, fraction: Float, isBangla: Boolean) {
    val c = LocalAppColors.current
    Box(Modifier.size(116.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(5.dp)) {
            val stroke = Stroke(8.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(c.navigationOn, style = stroke)
            if (fraction > 0f) drawArc(c.heroGold, -90f, 360f * fraction, useCenter = false, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val hours = minutesLeft / 60
            val minutes = minutesLeft % 60
            if (hours > 0) TitleText(uiText(isBangla, "$hours h", "${hours.localDigits(true)} ঘণ্টা"), size = 18.sp, color = c.onHero)
            if (minutes > 0 || hours == 0) {
                TitleText(uiText(isBangla, "$minutes min", "${minutes.localDigits(true)} মি."), size = if (hours > 0) 18.sp else 24.sp, color = c.onHero)
            }
            Text(uiText(isBangla, "left", "বাকি"), color = c.heroMuted, fontSize = 13.sp, lineHeight = 17.sp)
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
