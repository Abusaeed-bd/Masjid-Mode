package com.abusaeedbd.masjidmode.service.prayer

import android.content.Context
import com.abusaeedbd.masjidmode.data.local.MasjidModeDatabase
import com.abusaeedbd.masjidmode.data.preferences.PrayerSettingsStore
import com.abusaeedbd.masjidmode.domain.model.PrayerName
import com.abusaeedbd.masjidmode.domain.model.PrayerSchedule
import com.abusaeedbd.masjidmode.domain.model.ScheduleSource
import com.abusaeedbd.masjidmode.domain.model.SessionSource
import com.abusaeedbd.masjidmode.domain.model.SoundProfile
import com.abusaeedbd.masjidmode.domain.model.TriggerBasis
import com.abusaeedbd.masjidmode.domain.usecase.PrayerTriggerResolver
import com.abusaeedbd.masjidmode.service.sound.SoundSessionManager
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class PrayerRebuildStatus { SCHEDULED, LOCATION_NOT_CONFIGURED }

data class PrayerRebuildResult(
    val status: PrayerRebuildStatus,
    val exactAlarms: Int = 0,
    val inexactAlarms: Int = 0,
    val missingTrigger: Int = 0,
    val pastTriggers: Int = 0
)

/**
 * Creates today's and tomorrow's Waqt schedules, preserves manual Jamaat overrides,
 * and refreshes unique prayer activation alarms. Invoke off the main thread.
 */
class PrayerAutomationManager(context: Context) {
    private val appContext = context.applicationContext
    private val database = MasjidModeDatabase(appContext)
    private val settingsStore = PrayerSettingsStore(appContext)
    private val calculator = AdhanPrayerCalculator()
    private val alarmScheduler = PrayerAlarmScheduler(appContext)

    fun rebuildNextTwoDays(now: Instant = Instant.now()): PrayerRebuildResult {
        val settings = settingsStore.load() ?: return PrayerRebuildResult(PrayerRebuildStatus.LOCATION_NOT_CONFIGURED)
        val zone = ZoneId.of(settings.timezoneId)
        val today = now.atZone(zone).toLocalDate()
        var exact = 0
        var inexact = 0
        var missing = 0
        var past = 0

        for (dayOffset in 0..1) {
            val date = today.plusDays(dayOffset.toLong())
            val calculated = calculator.calculate(date, settings)
            val existing = database.getPrayerSchedules(date).associateBy { it.prayerName }

            PrayerName.values().forEach { prayer ->
                val current = existing[prayer]
                val generated = PrayerSchedule(
                    id = scheduleId(prayer, date),
                    prayerName = prayer,
                    date = date,
                    timezoneId = settings.timezoneId,
                    waqtStart = calculated.times[prayer],
                    jamaatTime = null,
                    source = ScheduleSource.AUTOMATIC,
                    triggerBasis = TriggerBasis.WAQT_START,
                    silentDurationMinutes = defaultDuration(prayer),
                    soundProfile = SoundProfile.SILENT
                )
                val schedule = when {
                    current == null -> generated
                    current.source == ScheduleSource.AUTOMATIC -> current.copy(
                        timezoneId = settings.timezoneId,
                        waqtStart = calculated.times[prayer]
                    )
                    else -> current.copy(timezoneId = settings.timezoneId)
                }
                database.savePrayerSchedule(schedule)
                when (alarmScheduler.schedule(schedule, now)) {
                    PrayerAlarmResult.SCHEDULED_EXACT -> exact++
                    PrayerAlarmResult.SCHEDULED_INEXACT -> inexact++
                    PrayerAlarmResult.MISSING_TRIGGER -> missing++
                    PrayerAlarmResult.PAST_TRIGGER -> past++
                    PrayerAlarmResult.DISABLED -> Unit
                }
            }
        }
        return PrayerRebuildResult(PrayerRebuildStatus.SCHEDULED, exact, inexact, missing, past)
    }

    fun saveScheduleAndReschedule(schedule: PrayerSchedule): PrayerRebuildResult {
        database.savePrayerSchedule(schedule)
        alarmScheduler.schedule(schedule)
        return rebuildNextTwoDays()
    }

    fun loadSchedules(date: LocalDate): List<PrayerSchedule> = database.getPrayerSchedules(date)

    fun settingsStore(): PrayerSettingsStore = settingsStore

    fun activatePrayer(scheduleId: String, date: LocalDate, now: Instant = Instant.now()) {
        val schedule = database.getPrayerSchedules(date).firstOrNull { it.id == scheduleId } ?: return
        if (!schedule.isEnabled) return
        val trigger = runCatching { PrayerTriggerResolver.resolve(schedule) }.getOrNull() ?: return
        if (now.isBefore(trigger.minusSeconds(60))) return

        val sessionId = "prayer:" + schedule.id + ":" + trigger.toEpochMilli()
        val result = SoundSessionManager(appContext).startSession(
            sessionId = sessionId,
            source = SessionSource.PRAYER,
            sourceId = schedule.id,
            profile = schedule.soundProfile,
            durationMinutes = schedule.silentDurationMinutes,
            nowMillis = now.toEpochMilli()
        )
        database.recordEvent(sessionId, "PRAYER_TRIGGER_RECEIVED", now.toEpochMilli(), result.outcome.name, result.errorCode)
    }

    private fun scheduleId(prayer: PrayerName, date: LocalDate): String =
        "prayer-" + prayer.name.lowercase() + "-" + date.toString()

    private fun defaultDuration(prayer: PrayerName): Int = when (prayer) {
        PrayerName.FAJR -> 30
        PrayerName.DHUHR -> 45
        PrayerName.ASR -> 30
        PrayerName.MAGHRIB -> 25
        PrayerName.ISHA -> 45
    }
}
