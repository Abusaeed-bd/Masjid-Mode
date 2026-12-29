package com.abusaeedbd.masjidmode.automation

import com.abusaeedbd.masjidmode.data.preferences.SettingsDataStore
import com.abusaeedbd.masjidmode.data.repository.PrayerScheduleRepository
import com.abusaeedbd.masjidmode.domain.prayer.AsrMethod
import com.abusaeedbd.masjidmode.domain.prayer.PrayerCalculationMethod
import com.abusaeedbd.masjidmode.domain.prayer.PrayerTimeCalculator
import com.abusaeedbd.masjidmode.domain.prayer.HighLatitudeRuleOption
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.ZoneId

class PrayerAutomationPlanner(
    private val settings: SettingsDataStore,
    private val schedules: PrayerScheduleRepository,
    private val calculator: PrayerTimeCalculator,
    private val alarms: PrayerTriggerAlarmScheduler,
    private val overdue: OverduePrayers,
    private val reminders: PrayerReminderAlarms,
    private val onRebuilt: suspend () -> Unit = {}
) {
    private val mutex = Mutex()

    /** Recalculates prayer times and, when automation is on, replaces the pending alarms. Returns the alarm count. */
    suspend fun rebuildNextDays(daysAhead: Int = 2): Int {
        val count = rebuild(daysAhead)
        runCatching { onRebuilt() }
        return count
    }

    private suspend fun rebuild(daysAhead: Int): Int = mutex.withLock {
        require(daysAhead in 0..7)
        val prefs = settings.settings.first()
        val zone = ZoneId.of(prefs.timezoneId)
        val today = LocalDate.now(zone)

        if (prefs.prayerAutomationEnabled) {
            overdue.handle(settings.plannedPrayers().filter { it.triggerAt <= System.currentTimeMillis() })
        }
        settings.savePlannedPrayers(emptyList())
        alarms.cancelRange(today, daysAhead + 2)
        reminders.cancelRange(today, daysAhead + 2)
        schedules.ensureDefaultSchedules(prefs.defaultSoundProfile)
        schedules.deleteRowsBefore(today.minusDays(1))
        val latitude = prefs.latitude ?: return@withLock 0
        val longitude = prefs.longitude ?: return@withLock 0
        val automationOn = prefs.prayerAutomationEnabled && prefs.autoRestoreEnabled && alarms.canScheduleExactAlarms()
        val planned = mutableListOf<PlannedPrayer>()
        for (offset in 0..daysAhead) {
            val date = today.plusDays(offset.toLong())
            val calculated = calculator.calculate(
                latitude = latitude,
                longitude = longitude,
                date = date,
                timezoneId = prefs.timezoneId,
                method = PrayerCalculationMethod.valueOf(prefs.calculationMethod),
                asrMethod = AsrMethod.valueOf(prefs.asrMethod),
                highLatitudeRule = HighLatitudeRuleOption.valueOf(prefs.highLatitudeRule)
            )
            schedules.saveCalculatedTimes(calculated)
            val dayRows = schedules.effectiveSchedules(date, prefs.ramadanPlan(date))
            if (prefs.remindersEnabled) {
                dayRows.filterNot { it.prayerName in prefs.remindersOff }
                    .mapNotNull { PrayerReminder.of(it, date, zone, automationOn) }
                    .filter { it.remindAt > System.currentTimeMillis() }
                    .forEach(reminders::schedule)
            }
            if (!automationOn) continue
            dayRows.forEach { row ->
                if (!row.isEnabled) return@forEach
                val triggerAt = PrayerTriggerTimeResolver.resolve(
                    date = date,
                    waqtTime = row.waqtTime,
                    jamaatTime = row.jamaatTime,
                    triggerBasis = row.triggerBasis,
                    offsetMinutes = row.offsetMinutes,
                    zoneId = zone
                ) ?: return@forEach
                if (triggerAt <= System.currentTimeMillis() + 1_000L) return@forEach

                val success = alarms.schedule(
                    date = date,
                    prayerName = row.prayerName,
                    triggerAtEpochMillis = triggerAt,
                    durationMinutes = row.silentDurationMinutes,
                    soundProfile = row.soundProfile,
                    triggerBasis = row.triggerBasis
                )
                if (success) {
                    planned += PlannedPrayer(date.toString(), row.prayerName, triggerAt, row.silentDurationMinutes, row.soundProfile)
                }
            }
        }
        settings.savePlannedPrayers(planned)
        planned.size
    }
}
