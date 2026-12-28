package com.abusaeedbd.masjidmode.feature.calendar

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.abusaeedbd.masjidmode.R
import com.abusaeedbd.masjidmode.domain.calendar.MoonCalendar
import com.abusaeedbd.masjidmode.domain.calendar.banglaDayOf
import com.abusaeedbd.masjidmode.feature.setup.BackHeader
import com.abusaeedbd.masjidmode.ui.*
import com.abusaeedbd.masjidmode.ui.components.*
import com.abusaeedbd.masjidmode.ui.theme.*
import java.time.LocalDate
import java.time.YearMonth

/** One month in three calendars. Each keeps its own numerals: 28 English, ١٨ Hijri, ১৩ Bangla. */
@Composable
fun CalendarScreen(bottom: Dp, isBangla: Boolean, today: LocalDate, moon: MoonCalendar, onBack: () -> Unit) {
    val c = LocalAppColors.current
    var selectedDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    var monthsAway by rememberSaveable { mutableIntStateOf(0) }
    val selected = LocalDate.ofEpochDay(selectedDay)
    val month = YearMonth.from(today).plusMonths(monthsAway.toLong())

    PageColumn(bottom) {
        BackHeader(uiText(isBangla, "Calendar", "ক্যালেন্ডার"), isBangla, onBack)
        HeroPanel {
            Column(Modifier.padding(22.dp)) {
                Text(weekday(selected, isBangla), color = c.heroMuted, fontSize = 15.sp)
                TitleText(fullDate(selected, isBangla), size = 28.sp, color = c.onHero)
                Spacer(Modifier.height(8.dp))
                Text(hijriDate(selected, moon, isBangla) + uiText(isBangla, " AH", " হিজরি"), color = Color(0xFFF3D699), fontSize = 18.sp)
                Text(banglaDate(selected, isBangla) + uiText(isBangla, " Bangla", " বঙ্গাব্দ"), color = c.onHero, fontSize = 18.sp)
                calendarEvents(selected, moon, isBangla).forEach {
                    Text(it, color = c.heroGold, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        AppCard(padding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { monthsAway-- }) {
                    AppIcon(R.drawable.ic_arrow_back, c.title, description = uiText(isBangla, "Previous month", "আগের মাস"))
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    TitleText(monthTitle(month, isBangla), size = 21.sp, color = c.title)
                    Hint(hijriMonths(month, moon, isBangla), color = c.goldText, align = TextAlign.Center)
                    Hint(banglaMonths(month, isBangla), align = TextAlign.Center)
                }
                IconButton(onClick = { monthsAway++ }) {
                    Box(Modifier.rotate(180f)) {
                        AppIcon(R.drawable.ic_arrow_back, c.title, description = uiText(isBangla, "Next month", "পরের মাস"))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            // Weeks start on Sunday.
            val blanks = month.atDay(1).dayOfWeek.value % 7
            Row {
                repeat(7) { index ->
                    Text(
                        weekdayShort(SUNDAY.plusDays(index.toLong()), isBangla),
                        Modifier.weight(1f),
                        fontSize = 13.sp,
                        color = if (index == 5) c.goldText else c.muted,
                        fontWeight = if (index == 5) FontWeight.SemiBold else FontWeight.Normal,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            val cells = List<LocalDate?>(blanks) { null } + (1..month.lengthOfMonth()).map(month::atDay)
            cells.chunked(7).forEach { week ->
                Row {
                    week.forEach { date ->
                        if (date == null) Spacer(Modifier.weight(1f))
                        else DayCell(date, moon, isBangla, date == today, date == selected, Modifier.weight(1f)) { selectedDay = date.toEpochDay() }
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        if (monthsAway != 0) {
            SecondaryButton(uiText(isBangla, "Back to today", "আজকের তারিখে যান"), {
                monthsAway = 0
                selectedDay = today.toEpochDay()
            })
        }

        val events = (1..month.lengthOfMonth()).map(month::atDay).flatMap { date -> calendarEvents(date, moon, isBangla).map { date to it } }
        if (events.isNotEmpty()) {
            AppCard {
                TitleText(uiText(isBangla, "This month", "এই মাসে"))
                events.forEach { (date, name) ->
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                        Text(name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Text(shortDate(date, isBangla), color = c.goldText)
                    }
                }
            }
        }
        Hint(
            uiText(
                isBangla,
                "Hijri dates depend on the moon. If they are a day off, change Hijri date in Settings.",
                "হিজরি তারিখ চাঁদ দেখার ওপর নির্ভর করে। এক দিন কম-বেশি হলে সেটিংসের \"হিজরি তারিখ\" থেকে ঠিক করুন।"
            ),
            Modifier.fillMaxWidth(),
            align = TextAlign.Center
        )
    }
}

private val SUNDAY = LocalDate.of(2026, 12, 27)

@Composable
private fun DayCell(
    date: LocalDate,
    moon: MoonCalendar,
    isBangla: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val c = LocalAppColors.current
    val hasEvent = calendarEvents(date, moon, isBangla).isNotEmpty()
    val strong = if (isToday) c.onAccent else c.ink
    Column(
        modifier
            .padding(2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isToday) c.accent else if (hasEvent) c.goldSoft else Color.Transparent)
            .then(if (isSelected && !isToday) Modifier.border(1.5.dp, c.gold, RoundedCornerShape(12.dp)) else Modifier)
            .selectable(selected = isSelected, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = listOf(fullDate(date, isBangla), hijriDate(date, moon, isBangla), banglaDate(date, isBangla)).joinToString()
            }
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TitleText(date.dayOfMonth.toString(), size = 19.sp, color = if (isToday) strong else if (date.dayOfWeek.value == 5) c.goldText else strong)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Text(moon.dayOf(date).day.arabicDigits(), fontSize = 13.sp, lineHeight = 17.sp, softWrap = false, color = if (isToday) strong else c.goldText)
            Text(banglaDayOf(date).day.localDigits(true), fontSize = 13.sp, lineHeight = 17.sp, softWrap = false, color = if (isToday) strong else c.muted)
        }
    }
}
