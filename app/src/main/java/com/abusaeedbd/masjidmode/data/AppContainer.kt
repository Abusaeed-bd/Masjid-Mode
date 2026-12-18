package com.abusaeedbd.masjidmode.data

import android.content.Context
import com.abusaeedbd.masjidmode.data.local.MasjidDatabase
import com.abusaeedbd.masjidmode.data.preferences.SettingsDataStore
import com.abusaeedbd.masjidmode.data.repository.MosqueRepository
import com.abusaeedbd.masjidmode.data.repository.PrayerScheduleRepository
import com.abusaeedbd.masjidmode.data.repository.SessionRepository

class AppContainer(context: Context) {
    private val database = MasjidDatabase.getInstance(context)
    val settings = SettingsDataStore(context)
    val prayerSchedules = PrayerScheduleRepository(database.prayerScheduleDao())
    val mosques = MosqueRepository(database.mosqueDao())
    val sessions = SessionRepository(database.automationSessionDao(), database.automationEventDao())
}
