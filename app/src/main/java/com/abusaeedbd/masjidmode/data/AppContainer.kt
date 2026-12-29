package com.abusaeedbd.masjidmode.data

import android.content.Context
import com.abusaeedbd.masjidmode.automation.AutomationAlarmScheduler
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
import com.abusaeedbd.masjidmode.location.DeviceLocationProvider
import com.abusaeedbd.masjidmode.update.AppUpdater
import com.abusaeedbd.masjidmode.widget.PrayerWidget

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
    val updater = AppUpdater(context, settings)
    val backups = BackupManager(settings, prayerSchedules, mosques, mosqueGeofences, prayerAutomationPlanner)
}
