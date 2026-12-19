package com.abusaeedbd.masjidmode.automation

import com.abusaeedbd.masjidmode.data.preferences.SettingsDataStore
import com.abusaeedbd.masjidmode.data.repository.PrayerScheduleRepository
import com.abusaeedbd.masjidmode.domain.prayer.AsrMethod
import com.abusaeedbd.masjidmode.domain.prayer.PrayerCalculationMethod
import com.abusaeedbd.masjidmode.domain.prayer.PrayerTimeCalculator
import com.abusaeedbd.masjidmode.domain.prayer.HighLatitudeRuleOption
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class PrayerAutomationPlanner(
    private val settings: SettingsDataStore,
    private val schedules: PrayerScheduleRepository,
    private val calculator: PrayerTimeCalculator,
    private val alarms: PrayerTriggerAlarmScheduler
) {
    suspend fun rebuildNextDays(daysAhead: Int = 2): Int {
        require(daysAhead in 0..7)
        val prefs = settings.settings.first()
        val zone = ZoneId.of(prefs.timezoneId)
        val today = LocalDate.now(zone)

        alarms.cancelRange(today, daysAhead + 2)
        if (!prefs.prayerAutomationEnabled || !prefs.autoRestoreEnabled) return 0
        val latitude = prefs.latitude ?: return 0
        val longitude = prefs.longitude ?: return 0
        if (!alarms.canScheduleExactAlarms()) return 0

        schedules.ensureDefaultSchedules()
        var scheduledCount = 0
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
            schedules.saveCalculatedTimes(date, calculated)
            val dayRows = schedules.effectiveSchedules(date)
            dayRows.forEach { row ->
                if (!row.isEnabled) return@forEach
                val timeText = when (row.triggerBasis) {
                    "WAQT_START" -> row.waqtTime
                    "JAMAAT_TIME" -> row.jamaatTime
                    else -> null
                } ?: return@forEach

                val baseTime = LocalTime.parse(timeText, DateTimeFormatter.ofPattern("HH:mm"))
                val triggerTime = LocalDateTime.of(date, baseTime).minusMinutes(row.offsetMinutes.toLong())
                val triggerAt = triggerTime.atZone(zone).toInstant().toEpochMilli()
                if (triggerAt <= System.currentTimeMillis() + 1_000L) return@forEach

                val success = alarms.schedule(
                    date = date,
                    prayerName = row.prayerName,
                    triggerAtEpochMillis = triggerAt,
                    durationMinutes = row.silentDurationMinutes,
                    soundProfile = row.soundProfile,
                    triggerBasis = row.triggerBasis
                )
                if (success) scheduledCount++
            }
        }
        return scheduledCount
    }
}
