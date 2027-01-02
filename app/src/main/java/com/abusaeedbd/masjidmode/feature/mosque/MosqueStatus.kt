package com.abusaeedbd.masjidmode.feature.mosque

import com.abusaeedbd.masjidmode.automation.MosqueDetection
import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity
import com.abusaeedbd.masjidmode.data.local.entity.MosqueEntity
import com.abusaeedbd.masjidmode.data.local.entity.sessionSourceId
import com.abusaeedbd.masjidmode.ui.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Why no mosque can be noticed at all right now. */
enum class DetectionProblem { PERMISSION, LOCATION_OFF }

private fun whenText(millis: Long, today: LocalDate, isBangla: Boolean): String {
    val time = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val day = when (time.toLocalDate()) {
        today -> uiText(isBangla, "Today", "আজ")
        today.minusDays(1) -> uiText(isBangla, "Yesterday", "গতকাল")
        else -> shortDate(time.toLocalDate(), isBangla)
    }
    return day + " " + shortClock(time.toLocalTime(), isBangla)
}

fun distanceText(metres: Int, isBangla: Boolean): String =
    if (metres < 1000) "${metres.localDigits(isBangla)} ${uiText(isBangla, "m", "মিটার")}"
    else "%.1f".format(java.util.Locale.ENGLISH, metres / 1000f).localDigits(isBangla) + " " + uiText(isBangla, "km", "কিমি")

/** What GPS last saw of this mosque. */
fun latestSighting(mosque: MosqueEntity, events: List<AutomationEventEntity>, today: LocalDate, isBangla: Boolean): String {
    val last = events.filter { it.sourceType == mosque.sessionSourceId }.maxByOrNull { it.eventTimestampEpochMillis }
        ?: return uiText(isBangla, "GPS has not checked yet", "GPS এখনো দেখেনি")
    val at = whenText(last.eventTimestampEpochMillis, today, isBangla)
    return at + " · " + when (last.result) {
        MosqueDetection.INSIDE -> uiText(isBangla, "GPS found you here", "GPS আপনাকে এখানে পেয়েছে")
        MosqueDetection.NOT_PRAYER_TIME -> uiText(isBangla, "here, but not at prayer time", "এখানে ছিলেন, তবে নামাজের সময় নয়")
        MosqueDetection.OUTSIDE -> distanceText(last.details?.toIntOrNull() ?: 0, isBangla) + uiText(isBangla, " away", " দূরে ছিলেন")
        MosqueDetection.NO_LOCATION -> uiText(isBangla, "phone gave no location", "ফোন লোকেশন দেয়নি")
        else -> uiText(isBangla, "could not go quiet", "নীরব করা যায়নি")
    }
}

/** Null when it has never happened, as far as the saved events go back. */
fun lastFound(mosque: MosqueEntity, events: List<AutomationEventEntity>, today: LocalDate, isBangla: Boolean): String? =
    events.filter { it.sourceType == mosque.sessionSourceId && it.result in setOf(MosqueDetection.INSIDE, MosqueDetection.NOT_PRAYER_TIME) }
        .maxOfOrNull { it.eventTimestampEpochMillis }?.let { whenText(it, today, isBangla) }
