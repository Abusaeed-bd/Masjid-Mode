package com.abusaeedbd.masjidmode.di

import android.content.Context
import com.abusaeedbd.masjidmode.data.local.MasjidModeDatabase
import com.abusaeedbd.masjidmode.data.repository.LocalPrayerScheduleRepository
import com.abusaeedbd.masjidmode.domain.repository.PrayerScheduleRepository
import com.abusaeedbd.masjidmode.service.prayer.AdhanPrayerCalculator
import com.abusaeedbd.masjidmode.service.sound.SoundSessionManager

/** Lightweight app-scoped dependency holder for the first implementation milestone. */
class AppDependencies(context: Context) {
    private val applicationContext = context.applicationContext
    val database = MasjidModeDatabase(applicationContext)
    val prayerScheduleRepository: PrayerScheduleRepository = LocalPrayerScheduleRepository(database)
    val prayerTimeCalculator = AdhanPrayerCalculator()
    val soundSessionManager = SoundSessionManager(applicationContext)
}
