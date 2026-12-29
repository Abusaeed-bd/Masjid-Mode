package com.abusaeedbd.masjidmode.feature.ramadan

import android.app.TimePickerDialog
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.abusaeedbd.masjidmode.R
import com.abusaeedbd.masjidmode.domain.calendar.RamadanMonth
import com.abusaeedbd.masjidmode.domain.ramadan.FastDay
import com.abusaeedbd.masjidmode.domain.ramadan.RamadanPlan
import com.abusaeedbd.masjidmode.feature.setup.BackHeader
import com.abusaeedbd.masjidmode.ui.*
import com.abusaeedbd.masjidmode.ui.components.*
import com.abusaeedbd.masjidmode.ui.theme.*
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

class RamadanActions(
    val setTarawih: (enabled: Boolean, minutes: Int) -> Unit,
    /** A null time goes back to the normal one. */
    val setJamaat: (prayer: String, time: LocalTime?) -> Unit,
    val setKhatam: (juz: Int) -> Unit,
    val moveFirstFast: (days: Int) -> Unit,
    val setLength: (days: Int) -> Unit,
    val setAlarm: (LocalTime) -> Unit,
    val onBack: () -> Unit
)

/** How long before the end of Sehri the suggested alarm rings. */
private const val SEHRI_ALARM_MINUTES = 45L

@Composable
fun RamadanScreen(
    bottom: Dp,
    isBangla: Boolean,
    now: LocalDateTime,
    plan: RamadanPlan,
    /** Every fast with its times, or empty while the location is unknown. */
    fasts: List<FastDay>,
    /** The everyday prayers, shown where Ramadan has no time of its own. */
    prayers: List<PrayerScheduleUi>,
    khatamJuz: Int,
    canMoveEarlier: Boolean,
    canMoveLater: Boolean,
    actions: RamadanActions
) {
    val today = now.toLocalDate()
    val number = plan.month.fastNumber(today)
    PageColumn(bottom) {
        BackHeader(uiText(isBangla, "Ramadan ${plan.month.hijriYear}", "রমজান ${plan.month.hijriYear.localDigits(true)}"), isBangla, actions.onBack)
        RamadanHero(isBangla, now, plan.month, fasts)

        // On the 29th the moon decides, so the question comes first.
        val moonIsDue = number != null && number >= 29
        if (moonIsDue) MoonCard(isBangla, plan.month, canMoveEarlier, canMoveLater, actions)

        val nextSehri = fasts.map { it.date.atTime(it.sehriEnds) }.firstOrNull { it > now }
        if (nextSehri != null && nextSehri < now.plusHours(24)) {
            val ring = nextSehri.minusMinutes(SEHRI_ALARM_MINUTES).toLocalTime()
            PrimaryButton(
                uiText(isBangla, "Set a Sehri alarm for ${clock(ring, false)}", "${clock(ring, true)}-এ সেহরির অ্যালার্ম দিন"),
                { actions.setAlarm(ring) },
                icon = R.drawable.ic_bell
            )
        }

        TarawihCard(isBangla, plan, prayers, actions)
        JamaatCard(isBangla, plan, prayers, actions)
        KhatamCard(isBangla, number, khatamJuz, actions.setKhatam)
        if (!moonIsDue) MoonCard(isBangla, plan.month, canMoveEarlier, canMoveLater, actions)
        if (fasts.isNotEmpty()) TimesCard(isBangla, fasts, number, plan.month.lengthConfirmed)
    }
}

@Composable
private fun RamadanHero(isBangla: Boolean, now: LocalDateTime, month: RamadanMonth, fasts: List<FastDay>) {
    val c = LocalAppColors.current
    val today = now.toLocalDate()
    val number = month.fastNumber(today)
    HeroPanel(skyline = true) {
        Column(Modifier.padding(22.dp).heightIn(min = 190.dp)) {
            val moments = fasts.flatMap {
                listOf(it.date.atTime(it.sehriEnds) to true, it.date.atTime(it.iftar) to false)
            }
            val next = moments.firstOrNull { it.first > now }
            when {
                today == month.eid -> {
                    TitleText(uiText(isBangla, "Eid Mubarak", "ঈদ মোবারক"), size = 38.sp, color = Color(0xFFF3D699))
                    Text(uiText(isBangla, "May Allah accept from us and you.", "আল্লাহ আমাদের ও আপনাদের আমল কবুল করুন।"), color = c.heroMuted)
                }
                number == null -> {
                    val days = (month.first.toEpochDay() - today.toEpochDay()).toInt()
                    Text(uiText(isBangla, "Ramadan begins in", "রমজান আসতে বাকি"), color = c.heroMuted, fontSize = 15.sp)
                    TitleText(uiText(isBangla, if (days == 1) "1 day" else "$days days", "${days.localDigits(true)} দিন"), size = 42.sp, color = Color(0xFFF3D699))
                    Text(
                        uiText(isBangla, "First fast: ${gregorianDate(month.first, false)}", "প্রথম রোজা ${gregorianDate(month.first, true)}"),
                        color = c.onHero
                    )
                    fasts.firstOrNull()?.let { SehriAndIftar(isBangla, it) }
                }
                next == null -> {
                    TitleText(uiText(isBangla, "Fast $number", "রোজা ${number.localDigits(true)}"), size = 32.sp, color = c.onHero)
                    if (fasts.isEmpty()) {
                        Text(uiText(isBangla, "Add your location in setup to see the times.", "সেটআপে লোকেশন দিলে সেহরি ও ইফতারের সময় দেখাবে।"), color = c.heroMuted)
                    }
                }
                else -> {
                    val minutes = ((Duration.between(now, next.first).seconds + 59) / 60).toInt()
                    Text(uiText(isBangla, "Fast $number", "রোজা ${number.localDigits(true)}"), color = c.heroMuted, fontSize = 15.sp)
                    TitleText(
                        if (next.second) uiText(isBangla, "Sehri ends in", "সেহরি শেষ হতে বাকি") else uiText(isBangla, "Iftar in", "ইফতারের বাকি"),
                        size = 24.sp,
                        color = c.onHero
                    )
                    TitleText(durationText(minutes, isBangla), size = 40.sp, color = Color(0xFFF3D699))
                    fasts.firstOrNull { it.date == next.first.toLocalDate() }?.let { SehriAndIftar(isBangla, it) }
                }
            }
        }
    }
}

@Composable
private fun SehriAndIftar(isBangla: Boolean, day: FastDay) {
    val c = LocalAppColors.current
    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(
            uiText(isBangla, "Sehri ends", "সেহরি শেষ") to day.sehriEnds,
            uiText(isBangla, "Iftar", "ইফতার") to day.iftar
        ).forEach { (label, time) ->
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(c.onHero).padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Text(label, color = c.hero, fontSize = 13.sp)
                TitleText(clock(time, isBangla), size = 19.sp, color = c.hero)
            }
        }
    }
}

@Composable
private fun TarawihCard(isBangla: Boolean, plan: RamadanPlan, prayers: List<PrayerScheduleUi>, actions: RamadanActions) {
    val c = LocalAppColors.current
    val isha = prayers.firstOrNull { it.key == "ISHA" }
    val ramadanIsha = plan.jamaat["ISHA"]?.let(LocalTime::parse)
    val from = (if (ramadanIsha != null) isha?.copy(usesJamaat = true, jamaat = ramadanIsha) else isha)?.quietFrom
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                TitleText(uiText(isBangla, "Tarawih mode", "তারাবি মোড"))
                Hint(uiText(isBangla, "Quiet from Isha to the end of Tarawih", "এশা থেকে তারাবি শেষ পর্যন্ত নীরব"))
            }
            AppSwitch(plan.tarawihEnabled, { actions.setTarawih(it, plan.tarawihMinutes) })
        }
        if (plan.tarawihEnabled) {
            Spacer(Modifier.height(12.dp))
            PillChoice(
                listOf(90, 120, 150).map { it to minutesText(it, isBangla) },
                plan.tarawihMinutes
            ) { actions.setTarawih(true, it) }
            Spacer(Modifier.height(10.dp))
            if (from == null) {
                Hint(
                    uiText(isBangla, "Turn Isha on and give its Jamaat time first.", "আগে এশা চালু করে জামাতের সময় দিন।"),
                    color = c.goldText
                )
            } else {
                val until = from.plusMinutes(maxOf(plan.tarawihMinutes, isha?.durationMinutes ?: 0).toLong())
                Hint(
                    uiText(
                        isBangla,
                        "On Ramadan nights, quiet from ${clock(from, false)} to ${clock(until, false)}.",
                        "রমজানে ${clock(from, true)} থেকে ${clock(until, true)} পর্যন্ত ফোন নীরব থাকবে।"
                    )
                )
            }
        }
    }
}

@Composable
private fun JamaatCard(isBangla: Boolean, plan: RamadanPlan, prayers: List<PrayerScheduleUi>, actions: RamadanActions) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    AppCard {
        TitleText(uiText(isBangla, "Jamaat times in Ramadan", "রমজানের জামাতের সময়"))
        Hint(uiText(isBangla, "Your normal times return by themselves after Ramadan.", "রমজান শেষে আগের সময় নিজে থেকেই ফিরবে।"))
        Spacer(Modifier.height(6.dp))
        RamadanPlan.PRAYERS.forEachIndexed { index, key ->
            if (index > 0) HorizontalDivider(color = c.line)
            val own = plan.jamaat[key]?.let(LocalTime::parse)
            val normal = prayers.firstOrNull { it.key == key }?.shownTime
            Row(
                Modifier.fillMaxWidth().heightIn(min = 54.dp).clickable {
                    val start = own ?: normal ?: LocalTime.NOON
                    TimePickerDialog(
                        context,
                        { _, hour, minute -> actions.setJamaat(key, correctHalfOfDay(key, LocalTime.of(hour, minute))) },
                        start.hour,
                        start.minute,
                        false
                    ).show()
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(prayerLabel(key, isBangla), Modifier.weight(1f), fontSize = 17.sp)
                if (own != null) {
                    TextButton(onClick = { actions.setJamaat(key, null) }) {
                        Text(uiText(isBangla, "Clear", "মুছুন"), color = c.goldText, fontSize = 14.sp)
                    }
                    TitleText(clock(own, isBangla), size = 18.sp, color = c.title)
                } else {
                    Hint(uiText(isBangla, "As usual", "আগের মতো"))
                    Spacer(Modifier.width(8.dp))
                    AppIcon(R.drawable.ic_chevron_right, c.muted, 17.dp)
                }
            }
        }
    }
}

@Composable
private fun KhatamCard(isBangla: Boolean, fastNumber: Int?, juz: Int, onChange: (Int) -> Unit) {
    val c = LocalAppColors.current
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppIcon(R.drawable.ic_quran, c.icon, 26.dp)
            TitleText(uiText(isBangla, "Quran khatam", "কুরআন খতম"))
        }
        Hint(
            when {
                juz == 30 -> uiText(isBangla, "Khatam complete, alhamdulillah.", "খতম সম্পন্ন, আলহামদুলিল্লাহ।")
                fastNumber != null && juz < fastNumber -> uiText(isBangla, "One juz a day: today's goal is $fastNumber.", "রোজ এক পারা হিসেবে আজকের লক্ষ্য ${fastNumber.localDigits(true)} পারা।")
                fastNumber != null -> uiText(isBangla, "You are on track.", "আপনি ঠিক পথে আছেন।")
                else -> uiText(isBangla, "One juz a day completes it in Ramadan.", "রোজ এক পারা পড়লে রমজানেই খতম হবে।")
            }
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton(R.drawable.ic_minus, uiText(isBangla, "One juz less", "এক পারা কম"), juz > 0) { onChange(juz - 1) }
            TitleText(
                uiText(isBangla, "$juz of 30 juz", "${juz.localDigits(true)} / ৩০ পারা"),
                Modifier.weight(1f),
                size = 24.sp,
                color = c.title,
                align = TextAlign.Center
            )
            StepButton(R.drawable.ic_plus, uiText(isBangla, "One juz more", "এক পারা বেশি"), juz < 30) { onChange(juz + 1) }
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(c.goldSoft)) {
            Box(Modifier.fillMaxWidth(juz / 30f).fillMaxHeight().clip(CircleShape).background(c.accent))
        }
    }
}

@Composable
private fun MoonCard(isBangla: Boolean, month: RamadanMonth, canMoveEarlier: Boolean, canMoveLater: Boolean, actions: RamadanActions) {
    val c = LocalAppColors.current
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppIcon(R.drawable.ic_dark_mode, c.icon)
            TitleText(uiText(isBangla, "Moon sighting", "চাঁদ দেখা"))
        }
        Hint(uiText(isBangla, "Correct these after the announcement.", "ঘোষণা শুনে দরকার হলে বদলে নিন।"))
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton(R.drawable.ic_minus, uiText(isBangla, "One day earlier", "এক দিন আগে"), canMoveEarlier) { actions.moveFirstFast(-1) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Hint(uiText(isBangla, "First fast", "প্রথম রোজা"))
                Text(gregorianDate(month.first, isBangla), fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            }
            StepButton(R.drawable.ic_plus, uiText(isBangla, "One day later", "এক দিন পরে"), canMoveLater) { actions.moveFirstFast(1) }
        }
        Spacer(Modifier.height(14.dp))
        PillChoice(
            listOf<Pair<Int?, String>>(
                29 to uiText(isBangla, "29 fasts", "২৯ রোজা"),
                30 to uiText(isBangla, "30 fasts", "৩০ রোজা")
            ),
            month.length.takeIf { month.lengthConfirmed }
        ) { it?.let(actions.setLength) }
        Spacer(Modifier.height(8.dp))
        Hint(
            if (month.lengthConfirmed) uiText(isBangla, "Eid: ${gregorianDate(month.eid, false)}", "ঈদ ${gregorianDate(month.eid, true)}")
            else uiText(isBangla, "Choose on the evening of the 29th fast.", "২৯ রোজার সন্ধ্যায় চাঁদের খবর শুনে বাছুন।")
        )
    }
}

@Composable
private fun TimesCard(isBangla: Boolean, fasts: List<FastDay>, today: Int?, lengthConfirmed: Boolean) {
    val c = LocalAppColors.current
    AppCard(padding = PaddingValues(vertical = 16.dp)) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            TitleText(uiText(isBangla, "Sehri and Iftar times", "সেহরি ও ইফতারের সময়সূচি"))
            Hint(
                uiText(
                    isBangla,
                    "Calculated for your location. Follow your mosque's timetable if it differs.",
                    "আপনার লোকেশন ধরে হিসাব করা। মসজিদের সূচির সঙ্গে না মিললে মসজিদেরটা মানুন।"
                )
            )
        }
        Spacer(Modifier.height(10.dp))
        @Composable
        fun TableRow(cells: List<String>, heading: Boolean, highlight: Boolean) {
            Row(
                Modifier.fillMaxWidth().background(if (highlight) c.goldSoft else Color.Transparent).padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                cells.forEachIndexed { index, cell ->
                    Text(
                        cell,
                        Modifier.weight(if (index == 1) 1.7f else 1f),
                        fontSize = if (heading) 14.sp else 16.sp,
                        color = when {
                            highlight -> c.goldText
                            heading -> c.muted
                            else -> c.ink
                        },
                        fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
                        textAlign = if (index < 2) TextAlign.Start else TextAlign.End
                    )
                }
            }
        }
        TableRow(
            if (isBangla) listOf("রোজা", "তারিখ", "সেহরি", "ইফতার") else listOf("Fast", "Date", "Sehri", "Iftar"),
            heading = true,
            highlight = false
        )
        fasts.forEach { day ->
            HorizontalDivider(color = c.line)
            val unsure = day.number == 30 && !lengthConfirmed
            TableRow(
                listOf(
                    day.number.localDigits(isBangla) + if (unsure) "*" else "",
                    shortDate(day.date, isBangla),
                    shortClock(day.sehriEnds, isBangla),
                    shortClock(day.iftar, isBangla)
                ),
                heading = false,
                highlight = day.number == today
            )
        }
        if (!lengthConfirmed) {
            Hint(
                uiText(isBangla, "* Only if the moon is not seen on the 29th.", "* ২৯ তারিখে চাঁদ দেখা না গেলে।"),
                Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp)
            )
        }
    }
}
