package com.abusaeedbd.masjidmode.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.abusaeedbd.masjidmode.data.local.dao.AutomationEventDao
import com.abusaeedbd.masjidmode.data.local.dao.AutomationSessionDao
import com.abusaeedbd.masjidmode.data.local.dao.MosqueDao
import com.abusaeedbd.masjidmode.data.local.dao.PrayerScheduleDao
import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity
import com.abusaeedbd.masjidmode.data.local.entity.AutomationSessionEntity
import com.abusaeedbd.masjidmode.data.local.entity.MosqueEntity
import com.abusaeedbd.masjidmode.data.local.entity.PrayerScheduleEntity

@Database(
    entities = [PrayerScheduleEntity::class, MosqueEntity::class, AutomationSessionEntity::class, AutomationEventEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MasjidDatabase : RoomDatabase() {
    abstract fun prayerScheduleDao(): PrayerScheduleDao
    abstract fun mosqueDao(): MosqueDao
    abstract fun automationSessionDao(): AutomationSessionDao
    abstract fun automationEventDao(): AutomationEventDao

    companion object {
        @Volatile private var instance: MasjidDatabase? = null

        fun getInstance(context: Context): MasjidDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MasjidDatabase::class.java,
                    "masjid_mode.db"
                ).build().also { instance = it }
            }
    }
}
