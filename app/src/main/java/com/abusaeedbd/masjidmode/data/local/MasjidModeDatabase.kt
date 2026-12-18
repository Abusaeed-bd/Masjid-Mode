package com.abusaeedbd.masjidmode.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.abusaeedbd.masjidmode.domain.model.Mosque
import com.abusaeedbd.masjidmode.domain.model.PrayerName
import com.abusaeedbd.masjidmode.domain.model.PrayerSchedule
import com.abusaeedbd.masjidmode.domain.model.ScheduleSource
import com.abusaeedbd.masjidmode.domain.model.SessionSource
import com.abusaeedbd.masjidmode.domain.model.SoundLease
import com.abusaeedbd.masjidmode.domain.model.SoundProfile
import com.abusaeedbd.masjidmode.domain.model.SoundStateSnapshot
import com.abusaeedbd.masjidmode.domain.model.TriggerBasis
import java.time.Instant
import java.time.LocalDate

/** Versioned local store. Synchronous methods must be called off the UI thread. */
class MasjidModeDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE prayer_schedules (
                id TEXT PRIMARY KEY NOT NULL,
                prayer_name TEXT NOT NULL,
                schedule_date TEXT NOT NULL,
                timezone_id TEXT NOT NULL,
                waqt_start_millis INTEGER,
                jamaat_time_millis INTEGER,
                source TEXT NOT NULL,
                is_enabled INTEGER NOT NULL,
                trigger_basis TEXT NOT NULL,
                trigger_offset_minutes INTEGER NOT NULL,
                duration_minutes INTEGER NOT NULL,
                sound_profile TEXT NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX idx_prayer_schedules_date ON prayer_schedules(schedule_date)")
        db.execSQL("""
            CREATE TABLE automation_sessions (
                session_id TEXT PRIMARY KEY NOT NULL,
                source TEXT NOT NULL,
                source_id TEXT,
                sound_profile TEXT NOT NULL,
                started_at_millis INTEGER NOT NULL,
                expires_at_millis INTEGER NOT NULL,
                status TEXT NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX idx_sessions_status_expiry ON automation_sessions(status, expires_at_millis)")
        db.execSQL("""
            CREATE TABLE sound_state (
                singleton_id INTEGER PRIMARY KEY NOT NULL CHECK(singleton_id = 1),
                original_ringer_mode INTEGER NOT NULL,
                last_applied_ringer_mode INTEGER,
                user_override INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE automation_events (
                event_id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                session_id TEXT,
                event_type TEXT NOT NULL,
                event_time_millis INTEGER NOT NULL,
                result TEXT NOT NULL,
                error_code TEXT
            )
        """.trimIndent())
        createMosquesTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createMosquesTable(db)
        } else if (oldVersion < 3) {
            db.execSQL(
                "ALTER TABLE mosques ADD COLUMN preferred_detection_method TEXT NOT NULL DEFAULT 'GPS'"
            )
        }
        // Destructive migration is intentionally not used.
    }

    private fun createMosquesTable(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS mosques (
                id TEXT PRIMARY KEY NOT NULL,
                name TEXT NOT NULL,
                address TEXT,
                latitude REAL,
                longitude REAL,
                radius_meters REAL NOT NULL DEFAULT 150,
                gps_enabled INTEGER NOT NULL DEFAULT 0,
                qr_payload TEXT,
                nfc_tag_id TEXT,
                preferred_detection_method TEXT NOT NULL DEFAULT 'GPS',
                is_enabled INTEGER NOT NULL DEFAULT 1,
                created_at_millis INTEGER NOT NULL,
                is_inside INTEGER NOT NULL DEFAULT 0,
                active_session_id TEXT,
                exit_pending_since_millis INTEGER
            )
        """.trimIndent())
    }

    fun savePrayerSchedule(schedule: PrayerSchedule) {
        val values = ContentValues().apply {
            put("id", schedule.id)
            put("prayer_name", schedule.prayerName.name)
            put("schedule_date", schedule.date.toString())
            put("timezone_id", schedule.timezoneId)
            put("waqt_start_millis", schedule.waqtStart?.toEpochMilli())
            put("jamaat_time_millis", schedule.jamaatTime?.toEpochMilli())
            put("source", schedule.source.name)
            put("is_enabled", if (schedule.isEnabled) 1 else 0)
            put("trigger_basis", schedule.triggerBasis.name)
            put("trigger_offset_minutes", schedule.triggerOffsetMinutes)
            put("duration_minutes", schedule.silentDurationMinutes)
            put("sound_profile", schedule.soundProfile.name)
        }
        writableDatabase.insertWithOnConflict("prayer_schedules", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getPrayerSchedules(date: LocalDate): List<PrayerSchedule> =
        readableDatabase.query(
            "prayer_schedules", null, "schedule_date = ?",
            arrayOf(date.toString()), null, null, "prayer_name ASC"
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val waqtIndex = cursor.getColumnIndexOrThrow("waqt_start_millis")
                    val jamaatIndex = cursor.getColumnIndexOrThrow("jamaat_time_millis")
                    add(
                        PrayerSchedule(
                            id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                            prayerName = PrayerName.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("prayer_name"))),
                            date = LocalDate.parse(cursor.getString(cursor.getColumnIndexOrThrow("schedule_date"))),
                            timezoneId = cursor.getString(cursor.getColumnIndexOrThrow("timezone_id")),
                            waqtStart = if (cursor.isNull(waqtIndex)) null else Instant.ofEpochMilli(cursor.getLong(waqtIndex)),
                            jamaatTime = if (cursor.isNull(jamaatIndex)) null else Instant.ofEpochMilli(cursor.getLong(jamaatIndex)),
                            source = ScheduleSource.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("source"))),
                            isEnabled = cursor.getInt(cursor.getColumnIndexOrThrow("is_enabled")) == 1,
                            triggerBasis = TriggerBasis.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("trigger_basis"))),
                            triggerOffsetMinutes = cursor.getInt(cursor.getColumnIndexOrThrow("trigger_offset_minutes")),
                            silentDurationMinutes = cursor.getInt(cursor.getColumnIndexOrThrow("duration_minutes")),
                            soundProfile = SoundProfile.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("sound_profile")))
                        )
                    )
                }
            }
        }

    fun deletePrayerSchedule(scheduleId: String) {
        writableDatabase.delete("prayer_schedules", "id = ?", arrayOf(scheduleId))
    }

    @Synchronized
    fun createSoundLease(lease: SoundLease, currentRingerMode: Int): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val activeCount = db.rawQuery(
                "SELECT COUNT(*) FROM automation_sessions WHERE status = ?",
                arrayOf(STATUS_ACTIVE)
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
            if (activeCount == 0) {
                val snapshot = ContentValues().apply {
                    put("singleton_id", 1)
                    put("original_ringer_mode", currentRingerMode)
                    putNull("last_applied_ringer_mode")
                    put("user_override", 0)
                }
                db.insertWithOnConflict("sound_state", null, snapshot, SQLiteDatabase.CONFLICT_REPLACE)
            }
            val values = ContentValues().apply {
                put("session_id", lease.sessionId)
                put("source", lease.source.name)
                put("source_id", lease.sourceId)
                put("sound_profile", lease.profile.name)
                put("started_at_millis", lease.startedAtMillis)
                put("expires_at_millis", lease.expiresAtMillis)
                put("status", STATUS_ACTIVE)
            }
            val inserted = db.insertWithOnConflict(
                "automation_sessions", null, values, SQLiteDatabase.CONFLICT_IGNORE
            )
            if (inserted == -1L) return false
            addEvent(db, lease.sessionId, "SESSION_CREATED", lease.startedAtMillis, "PENDING", null)
            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    fun getActiveSoundLeases(): List<SoundLease> =
        readableDatabase.query(
            "automation_sessions", null, "status = ?", arrayOf(STATUS_ACTIVE),
            null, null, "started_at_millis ASC"
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        SoundLease(
                            sessionId = cursor.getString(cursor.getColumnIndexOrThrow("session_id")),
                            source = SessionSource.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("source"))),
                            sourceId = cursor.getString(cursor.getColumnIndexOrThrow("source_id")),
                            profile = SoundProfile.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("sound_profile"))),
                            startedAtMillis = cursor.getLong(cursor.getColumnIndexOrThrow("started_at_millis")),
                            expiresAtMillis = cursor.getLong(cursor.getColumnIndexOrThrow("expires_at_millis"))
                        )
                    )
                }
            }
        }

    fun getSoundStateSnapshot(): SoundStateSnapshot? =
        readableDatabase.query("sound_state", null, "singleton_id = 1", null, null, null, null).use { cursor ->
            if (!cursor.moveToFirst()) null else {
                val lastIndex = cursor.getColumnIndexOrThrow("last_applied_ringer_mode")
                SoundStateSnapshot(
                    originalRingerMode = cursor.getInt(cursor.getColumnIndexOrThrow("original_ringer_mode")),
                    lastAppliedRingerMode = if (cursor.isNull(lastIndex)) null else cursor.getInt(lastIndex),
                    userOverride = cursor.getInt(cursor.getColumnIndexOrThrow("user_override")) == 1
                )
            }
        }

    fun setLastAppliedRingerMode(mode: Int) {
        writableDatabase.update(
            "sound_state", ContentValues().apply { put("last_applied_ringer_mode", mode) },
            "singleton_id = 1", null
        )
    }

    fun markUserOverride(sessionId: String? = null, nowMillis: Long = System.currentTimeMillis()) {
        writableDatabase.update(
            "sound_state", ContentValues().apply { put("user_override", 1) },
            "singleton_id = 1", null
        )
        recordEvent(sessionId, "USER_OVERRIDE_DETECTED", nowMillis, "RESTORE_WILL_BE_SKIPPED", null)
    }

    fun prepareExplicitResume(currentMode: Int) {
        writableDatabase.update(
            "sound_state",
            ContentValues().apply {
                put("original_ringer_mode", currentMode)
                putNull("last_applied_ringer_mode")
                put("user_override", 0)
            },
            "singleton_id = 1",
            null
        )
    }

    fun completeSoundLease(sessionId: String, status: String = STATUS_COMPLETED) {
        val updated = writableDatabase.update(
            "automation_sessions", ContentValues().apply { put("status", status) },
            "session_id = ? AND status = ?", arrayOf(sessionId, STATUS_ACTIVE)
        )
        if (updated > 0) recordEvent(sessionId, "SESSION_RELEASED", System.currentTimeMillis(), status, null)
    }

    fun expireSoundLeases(nowMillis: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.rawQuery(
                "SELECT session_id FROM automation_sessions WHERE status = ? AND expires_at_millis <= ?",
                arrayOf(STATUS_ACTIVE, nowMillis.toString())
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    addEvent(db, cursor.getString(0), "SESSION_EXPIRED", nowMillis, "RELEASED", null)
                }
            }
            db.update(
                "automation_sessions", ContentValues().apply { put("status", STATUS_COMPLETED) },
                "status = ? AND expires_at_millis <= ?", arrayOf(STATUS_ACTIVE, nowMillis.toString())
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun recordEvent(sessionId: String?, eventType: String, nowMillis: Long, result: String, errorCode: String?) {
        addEvent(writableDatabase, sessionId, eventType, nowMillis, result, errorCode)
    }

    fun clearSoundState() {
        writableDatabase.delete("sound_state", "singleton_id = 1", null)
    }

    fun saveMosque(mosque: Mosque) {
        val values = ContentValues().apply {
            put("id", mosque.id)
            put("name", mosque.name)
            put("address", mosque.address)
            if (mosque.latitude == null) putNull("latitude") else put("latitude", mosque.latitude)
            if (mosque.longitude == null) putNull("longitude") else put("longitude", mosque.longitude)
            put("radius_meters", mosque.radiusMeters)
            put("gps_enabled", if (mosque.gpsEnabled) 1 else 0)
            put("qr_payload", mosque.qrPayload)
            put("nfc_tag_id", mosque.nfcTagId)
            put("preferred_detection_method", mosque.preferredDetectionMethod)
            put("is_enabled", if (mosque.isEnabled) 1 else 0)
            put("created_at_millis", mosque.createdAtMillis)
            put("is_inside", if (mosque.isInside) 1 else 0)
            put("active_session_id", mosque.activeSessionId)
            if (mosque.exitPendingSinceMillis == null) putNull("exit_pending_since_millis")
            else put("exit_pending_since_millis", mosque.exitPendingSinceMillis)
        }
        writableDatabase.insertWithOnConflict("mosques", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getMosques(): List<Mosque> =
        readableDatabase.query("mosques", null, null, null, null, null, "name COLLATE NOCASE ASC").use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.toMosque())
            }
        }

    fun getMosque(mosqueId: String): Mosque? =
        readableDatabase.query("mosques", null, "id = ?", arrayOf(mosqueId), null, null, null).use { cursor ->
            if (cursor.moveToFirst()) cursor.toMosque() else null
        }

    fun deleteMosque(mosqueId: String) {
        writableDatabase.delete("mosques", "id = ?", arrayOf(mosqueId))
    }

    fun markMosqueEntered(
        mosqueId: String,
        activeSessionId: String?,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val values = ContentValues().apply {
            put("is_inside", 1)
            if (activeSessionId != null) put("active_session_id", activeSessionId)
            putNull("exit_pending_since_millis")
        }
        writableDatabase.update("mosques", values, "id = ?", arrayOf(mosqueId))
        recordEvent(
            activeSessionId,
            "MOSQUE_GEOFENCE_ENTER",
            nowMillis,
            "INSIDE",
            null
        )
    }

    fun markMosqueExitPending(mosqueId: String, nowMillis: Long = System.currentTimeMillis()) {
        writableDatabase.update(
            "mosques",
            ContentValues().apply {
                put("is_inside", 1)
                put("exit_pending_since_millis", nowMillis)
            },
            "id = ?",
            arrayOf(mosqueId)
        )
        recordEvent("mosque-gps:" + mosqueId, "MOSQUE_GEOFENCE_EXIT_PENDING", nowMillis, "GRACE_PERIOD", null)
    }

    fun completeMosqueExitIfDue(
        mosqueId: String,
        nowMillis: Long = System.currentTimeMillis(),
        graceMillis: Long
    ): String? {
        val state = readableDatabase.query(
            "mosques",
            arrayOf("exit_pending_since_millis", "active_session_id"),
            "id = ?",
            arrayOf(mosqueId),
            null,
            null,
            null
        ).use { cursor ->
            if (!cursor.moveToFirst() || cursor.isNull(0)) null
            else cursor.getLong(0) to if (cursor.isNull(1)) null else cursor.getString(1)
        } ?: return null

        val (pendingSince, activeSessionId) = state
        if (nowMillis - pendingSince < graceMillis) return null
        val updated = writableDatabase.update(
            "mosques",
            ContentValues().apply {
                put("is_inside", 0)
                putNull("active_session_id")
                putNull("exit_pending_since_millis")
            },
            "id = ? AND exit_pending_since_millis = ?",
            arrayOf(mosqueId, pendingSince.toString())
        )
        if (updated > 0) {
            recordEvent(
                activeSessionId,
                "MOSQUE_GEOFENCE_EXIT_CONFIRMED",
                nowMillis,
                "OUTSIDE",
                null
            )
            return activeSessionId
        }
        return null
    }

    private fun android.database.Cursor.toMosque(): Mosque {
        val latitudeIndex = getColumnIndexOrThrow("latitude")
        val longitudeIndex = getColumnIndexOrThrow("longitude")
        val qrIndex = getColumnIndexOrThrow("qr_payload")
        val nfcIndex = getColumnIndexOrThrow("nfc_tag_id")
        val exitIndex = getColumnIndexOrThrow("exit_pending_since_millis")
        val activeSessionIndex = getColumnIndexOrThrow("active_session_id")
        return Mosque(
            id = getString(getColumnIndexOrThrow("id")),
            name = getString(getColumnIndexOrThrow("name")),
            address = getString(getColumnIndexOrThrow("address")),
            latitude = if (isNull(latitudeIndex)) null else getDouble(latitudeIndex),
            longitude = if (isNull(longitudeIndex)) null else getDouble(longitudeIndex),
            radiusMeters = getDouble(getColumnIndexOrThrow("radius_meters")),
            gpsEnabled = getInt(getColumnIndexOrThrow("gps_enabled")) == 1,
            qrPayload = if (isNull(qrIndex)) null else getString(qrIndex),
            nfcTagId = if (isNull(nfcIndex)) null else getString(nfcIndex),
            preferredDetectionMethod = getString(getColumnIndexOrThrow("preferred_detection_method")),
            isEnabled = getInt(getColumnIndexOrThrow("is_enabled")) == 1,
            createdAtMillis = getLong(getColumnIndexOrThrow("created_at_millis")),
            isInside = getInt(getColumnIndexOrThrow("is_inside")) == 1,
            activeSessionId = if (isNull(activeSessionIndex)) null else getString(activeSessionIndex),
            exitPendingSinceMillis = if (isNull(exitIndex)) null else getLong(exitIndex)
        )
    }

    private fun addEvent(
        db: SQLiteDatabase,
        sessionId: String?,
        eventType: String,
        nowMillis: Long,
        result: String,
        errorCode: String?
    ) {
        val values = ContentValues().apply {
            put("session_id", sessionId)
            put("event_type", eventType)
            put("event_time_millis", nowMillis)
            put("result", result)
            put("error_code", errorCode)
        }
        db.insert("automation_events", null, values)
    }

    companion object {
        private const val DATABASE_NAME = "masjid_mode.db"
        private const val DATABASE_VERSION = 3
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_COMPLETED = "COMPLETED"
        const val STATUS_FAILED = "FAILED"
    }
}
