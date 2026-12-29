package com.abusaeedbd.masjidmode.data.backup

import com.abusaeedbd.masjidmode.automation.MosqueGeofenceManager
import com.abusaeedbd.masjidmode.automation.PrayerAutomationPlanner
import com.abusaeedbd.masjidmode.data.preferences.SettingsDataStore
import com.abusaeedbd.masjidmode.data.repository.MosqueRepository
import com.abusaeedbd.masjidmode.data.repository.PrayerScheduleRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.first

class BackupManager(
    private val settings: SettingsDataStore,
    private val prayers: PrayerScheduleRepository,
    private val mosques: MosqueRepository,
    private val geofences: MosqueGeofenceManager,
    private val planner: PrayerAutomationPlanner
) {
    suspend fun create(): Backup =
        Backup(LocalDate.now(), settings.exportValues(), prayers.templates(), mosques.mosques.first())

    /** Replaces the current settings, prayer times and mosques. */
    suspend fun restore(backup: Backup) {
        prayers.ensureDefaultSchedules()
        backup.prayers.forEach { prayers.saveRecurring(it) }
        mosques.mosques.first().forEach { mosque ->
            runCatching { geofences.remove(mosque.id) }
            mosques.remove(mosque.id)
        }
        backup.mosques.forEach { mosques.add(it) }
        settings.restoreValues(backup.settings)
        planner.rebuildNextDays()
        runCatching { geofences.registerSaved(mosques.enabledMosques()) }
    }
}
