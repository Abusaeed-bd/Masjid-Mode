package com.abusaeedbd.masjidmode.automation

import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity
import com.abusaeedbd.masjidmode.data.repository.SessionRepository

/** An alarm the app has set. Kept until its time has passed, to notice when Android never delivered it. */
data class PlannedPrayer(
    val date: String,
    val prayerName: String,
    val triggerAt: Long,
    val durationMinutes: Int,
    val soundProfile: String
) {
    val sourceId: String get() = "$date:$prayerName"

    fun encode(): String = listOf(date, prayerName, triggerAt, durationMinutes, soundProfile).joinToString("|")

    companion object {
        fun decode(text: String): PlannedPrayer? = runCatching {
            val (date, prayer, trigger, minutes, profile) = text.split("|")
            PlannedPrayer(date, prayer, trigger.toLong(), minutes.toInt(), profile)
        }.getOrNull()
    }
}

/** Makes up for alarms that never arrived: goes quiet late when there is still time, otherwise tells the user. */
class OverduePrayers(
    private val sessions: SessionRepository,
    private val silentSessions: SilentSessionCoordinator,
    private val notices: SessionNotices,
    private val now: () -> Long = System::currentTimeMillis
) {
    suspend fun handle(due: List<PlannedPrayer>) {
        val unhandled = due.filter { prayer ->
            val latest = sessions.latestForSource(prayer.sourceId)
            latest == null || latest.startedAtEpochMillis < prayer.triggerAt - 60_000L
        }
        val (stillOn, missed) = unhandled.partition { it.triggerAt + it.durationMinutes * 60_000L > now() }
        missed.forEach {
            sessions.recordEvent(
                AutomationEventEntity(
                    eventType = MISSED,
                    sourceType = "PRAYER",
                    eventTimestampEpochMillis = it.triggerAt,
                    result = "FAILED",
                    details = it.prayerName
                )
            )
        }
        missed.maxByOrNull { it.triggerAt }?.let { notices.missed(it.prayerName) }
        stillOn.forEach { prayer ->
            val left = prayer.triggerAt + prayer.durationMinutes * 60_000L - now()
            val minutes = ((left + 59_999) / 60_000).toInt()
            runCatching { silentSessions.beginPrayer(prayer.sourceId, prayer.prayerName, prayer.soundProfile, minutes) }
                .onFailure { notices.problem(it) }
        }
    }

    companion object {
        const val MISSED = "PRAYER_MISSED"
    }
}
