package com.abusaeedbd.masjidmode.data

import android.content.Context
import com.abusaeedbd.masjidmode.automation.AutomationAlarmScheduler
import com.abusaeedbd.masjidmode.automation.MosqueDetection
import com.abusaeedbd.masjidmode.automation.MosqueGeofenceManager
import com.abusaeedbd.masjidmode.automation.OverduePrayers
import com.abusaeedbd.masjidmode.automation.PrayerAutomationPlanner
import com.abusaeedbd.masjidmode.automation.PrayerReminderAlarms
import com.abusaeedbd.masjidmode.automation.PrayerTriggerAlarmScheduler
import com.abusaeedbd.masjidmode.automation.SessionNotices
import com.abusaeedbd.masjidmode.automation.SilentSessionCoordinator
import com.abusaeedbd.masjidmode.automation.SoundStateManager
import com.abusaeedbd.masjidmode.automation.AndroidRingerControl
import com.abusaeedbd.masjidmode.automation.SessionNotifier
import kotlinx.coroutines.flow.first
import com.abusaeedbd.masjidmode.data.backup.BackupManager
import com.abusaeedbd.masjidmode.data.local.MasjidDatabase
import com.abusaeedbd.masjidmode.data.preferences.SettingsDataStore
import com.abusaeedbd.masjidmode.data.repository.MosqueRepository
import com.abusaeedbd.masjidmode.data.repository.PrayerScheduleRepository
import com.abusaeedbd.masjidmode.data.repository.SessionRepository
import com.abusaeedbd.masjidmode.domain.prayer.PrayerTimeCalculator
import com.abusaeedbd.masjidmode.domain.ramadan.RamadanPlan
import com.abusaeedbd.masjidmode.domain.share.SharedTimes
import com.abusaeedbd.masjidmode.location.DeviceLocationProvider
import com.abusaeedbd.masjidmode.update.AppUpdater
import com.abusaeedbd.masjidmode.widget.PrayerWidget
import java.time.LocalDate

class AppContainer(context: Context) {
    private val database = MasjidDatabase.getInstance(context)
    val settings = SettingsDataStore(context)
    val prayerSchedules = PrayerScheduleRepository(database.prayerScheduleDao())
    val mosques = MosqueRepository(database.mosqueDao())
    val sessions = SessionRepository(database.automationSessionDao(), database.automationEventDao())
    val soundStateManager = SoundStateManager(AndroidRingerControl(context), sessions) {
        settings.settings.first().autoRestoreEnabled
    }
    val sessionNotifier = SessionNotifier(context, sessions, settings)
    val widget = PrayerWidget(context, settings, prayerSchedules, sessions)
    private val notices = object : SessionNotices by sessionNotifier {
        override suspend fun sessionsChanged() {
            sessionNotifier.sessionsChanged()
            runCatching { widget.refresh() }
        }
    }
    val alarmScheduler = AutomationAlarmScheduler(context)
    val silentSessions = SilentSessionCoordinator(soundStateManager, alarmScheduler, sessions, notices)
    val prayerTimeCalculator = PrayerTimeCalculator()
    val locationProvider = DeviceLocationProvider(context)
    val mosqueGeofences = MosqueGeofenceManager(context)
    val prayerTriggerAlarms = PrayerTriggerAlarmScheduler(context)
    val prayerAutomationPlanner = PrayerAutomationPlanner(
        settings, prayerSchedules, prayerTimeCalculator, prayerTriggerAlarms,
        OverduePrayers(sessions, silentSessions, notices),
        PrayerReminderAlarms(context, prayerTriggerAlarms::canScheduleExactAlarms),
        onRebuilt = { widget.refresh() }
    )
    val mosqueDetection = MosqueDetection(
        locationProvider, mosqueGeofences, mosques, sessions, settings, prayerSchedules, silentSessions, notices
    )
    val updater = AppUpdater(context, settings)
    val backups = BackupManager(settings, prayerSchedules, mosques, mosqueGeofences, prayerAutomationPlanner)

    /** Puts received Jamaat times to use, for Ramadan only when they were sent for it. */
    suspend fun useSharedTimes(shared: SharedTimes) {
        if (shared.isRamadan) {
            settings.updateRamadanJamaat(shared.times)
            prayerSchedules.setJamaatTimes(shared.times.filterKeys { it !in RamadanPlan.PRAYERS })
        } else {
            // The user's own Ramadan times would otherwise hide the new ones.
            val today = LocalDate.now()
            if (today in settings.settings.first().ramadanPlan(today).month) settings.updateRamadanJamaat(shared.times.mapValues { null })
            prayerSchedules.setJamaatTimes(shared.times)
        }
        prayerAutomationPlanner.rebuildNextDays()
    }
}
