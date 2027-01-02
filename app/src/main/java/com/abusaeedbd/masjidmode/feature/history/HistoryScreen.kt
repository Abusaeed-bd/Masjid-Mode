package com.abusaeedbd.masjidmode.feature.history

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
import com.abusaeedbd.masjidmode.automation.OverduePrayers
import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity
import com.abusaeedbd.masjidmode.data.local.entity.AutomationSessionEntity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

private class HistoryRow(val at: Long, val title: String, val detail: String, val ok: Boolean)

/** [events] adds failures that never became a session, so a missed prayer is not hidden. */
@Composable
fun HistoryScreen(
    bottom: Dp,
    isBangla: Boolean,
    today: LocalDate,
    sessions: List<AutomationSessionEntity>,
    events: List<AutomationEventEntity>
) {
    val c = LocalAppColors.current
    val kept = sessions.filter { it.status != "FAILED" }
    val counts = (6L downTo 0L).map { today.minusDays(it) }.map { day -> day to kept.count { dateOf(it.startedAtEpochMillis) == day } }
    val changes = events.filter { it.result == "SKIPPED_USER_OVERRIDE" && it.sessionId != null }.associate { it.sessionId!! to it.details }
    val rows = (sessions.map { it.toRow(isBangla, sessions, changes[it.id]) } +
        events.filter { it.result == "FAILED" && it.sessionId == null }.map {
            if (it.eventType == OverduePrayers.MISSED) {
                HistoryRow(
                    it.eventTimestampEpochMillis,
                    prayerLabel(it.details.orEmpty(), isBangla),
                    uiText(isBangla, "Missed: the phone was off or stopped the app", "মিস হয়েছে: ফোন বন্ধ ছিল বা অ্যাপ থামিয়ে দিয়েছিল"),
                    false
                )
            } else {
                HistoryRow(
                    it.eventTimestampEpochMillis,
                    uiText(isBangla, "Did not go quiet", "নীরব করা যায়নি"),
                    it.details ?: it.eventType,
                    false
                )
            }
        }).sortedByDescending { it.at }.take(60)

    PageColumn(bottom) {
        PageTitle(uiText(isBangla, "History", "ইতিহাস"))
        HeroPanel {
            Column(Modifier.padding(20.dp)) {
                val total = counts.sumOf { it.second }
                TitleText(uiText(isBangla, "Quiet $total times this week", "এই সপ্তাহে ${total.localDigits(true)} বার নীরব"), size = 22.sp, color = c.onHero)
                Text(uiText(isBangla, "Times per day", "প্রতিদিন কতবার"), color = c.heroMuted, fontSize = 15.sp)
                Spacer(Modifier.height(14.dp))
                val max = counts.maxOf { it.second }.coerceAtLeast(5)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    counts.forEach { (day, count) ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Column(Modifier.fillMaxWidth().height(94.dp), Arrangement.Bottom, Alignment.CenterHorizontally) {
                                if (count > 0) Text(count.localDigits(isBangla), color = c.onHero, fontSize = 14.sp)
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height((70f * count / max).coerceAtLeast(4f).dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (day == today) c.heroGold else Color(0xFF6E937F))
                                )
                            }
                            Text(
                                if (day == today) uiText(isBangla, "Today", "আজ") else weekdayShort(day, isBangla),
                                color = c.heroMuted,
                                fontSize = 12.sp,
                                letterSpacing = 0.sp,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
        if (rows.isEmpty()) {
            AppCard {
                TitleText(uiText(isBangla, "Nothing here yet", "এখনো কিছু নেই"))
                Hint(uiText(isBangla, "Each time your phone goes quiet, it shows here.", "ফোন যতবার নীরব হবে, এখানে দেখা যাবে।"))
            }
        }
        rows.groupBy { dateOf(it.at) }.forEach { (day, items) ->
            TitleText(
                when (day) {
                    today -> uiText(isBangla, "Today", "আজ")
                    today.minusDays(1) -> uiText(isBangla, "Yesterday", "গতকাল")
                    else -> gregorianDate(day, isBangla)
                }
            )
            AppCard(padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                items.forEachIndexed { index, row ->
                    if (index > 0) HorizontalDivider(color = c.line)
                    Row(
                        Modifier.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        RoundIcon(
                            if (row.ok) R.drawable.ic_check else R.drawable.ic_bell,
                            if (row.ok) c.greenSoft else c.goldSoft,
                            if (row.ok) c.title else c.goldText
                        )
                        Column(Modifier.weight(1f)) {
                            Text(row.title, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                            Hint(row.detail)
                        }
                    }
                }
            }
        }
    }
}

private fun AutomationSessionEntity.toRow(isBangla: Boolean, all: List<AutomationSessionEntity>, change: String?): HistoryRow {
    val stayedQuiet = all.any {
        it !== this && it.status in setOf("ACTIVE", "COMPLETED") && !it.userOverride &&
            it.startedAtEpochMillis <= expiresAtEpochMillis && it.expiresAtEpochMillis > expiresAtEpochMillis
    }
    val start = shortClock(timeOf(startedAtEpochMillis), isBangla)
    val end = shortClock(timeOf(expiresAtEpochMillis), isBangla)
    val detail = when {
        status == "FAILED" -> uiText(isBangla, "$start · could not go quiet", "$start · নীরব করা যায়নি")
        status == "ACTIVE" -> uiText(isBangla, "$start to $end · running now", "$start থেকে $end · এখন চলছে")
        userOverride -> uiText(isBangla, "From $start", "$start থেকে") + " · " + changeText(change, isBangla)
        status == "CANCELLED" -> uiText(isBangla, "From $start · you ended it early", "$start থেকে · আপনি আগেই শেষ করেছেন")
        stayedQuiet -> uiText(isBangla, "$start to $end · another session kept it quiet", "$start থেকে $end · এরপরও অন্য সেশনে নীরব ছিল")
        else -> uiText(isBangla, "$start to $end · sound restored", "$start থেকে $end · সাউন্ড ফিরেছে")
    }
    return HistoryRow(startedAtEpochMillis, sessionLabel(this, isBangla), detail, status != "FAILED" && status != "CANCELLED" && !userOverride)
}

/** What the sound had become when the session ended. Older entries do not know. */
private fun changeText(change: String?, isBangla: Boolean): String = when (change) {
    "NORMAL" -> uiText(isBangla, "sound was turned on before the end", "শেষের আগেই সাউন্ড চালু করা হয়েছিল")
    "VIBRATE" -> uiText(isBangla, "changed to vibrate before the end", "শেষের আগেই ভাইব্রেট করা হয়েছিল")
    "DO_NOT_DISTURB" -> uiText(isBangla, "Do Not Disturb was on, sound left as it was", "Do Not Disturb চালু ছিল, তাই সাউন্ড বদলানো হয়নি")
    else -> uiText(isBangla, "sound was changed before the end", "শেষের আগেই সাউন্ড বদলানো হয়েছিল")
}

private fun dateOf(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
private fun timeOf(millis: Long): LocalTime = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalTime()
