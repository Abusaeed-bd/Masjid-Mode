package com.abusaeedbd.masjidmode.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.ZoneId

private val Context.masjidSettings by preferencesDataStore(name = "masjid_mode_settings")

data class UserSettings(
    val language: String = "bn",
    val isDarkTheme: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val timezoneId: String = ZoneId.systemDefault().id,
    val calculationMethod: String = "KARACHI",
    val asrMethod: String = "HANAFI",
    val highLatitudeRule: String = "MIDDLE_OF_THE_NIGHT",
    val hijriAdjustmentDays: Int = 0,
    val defaultSoundProfile: String = "SILENT",
    val autoRestoreEnabled: Boolean = true,
    val prayerAutomationEnabled: Boolean = false,
    val welcomeSeen: Boolean = false
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val language = stringPreferencesKey("language")
        val darkTheme = booleanPreferencesKey("dark_theme")
        val latitude = doublePreferencesKey("latitude")
        val longitude = doublePreferencesKey("longitude")
        val timezone = stringPreferencesKey("timezone")
        val calculationMethod = stringPreferencesKey("calculation_method")
        val asrMethod = stringPreferencesKey("asr_method")
        val highLatitudeRule = stringPreferencesKey("high_latitude_rule")
        val hijriAdjustment = intPreferencesKey("hijri_adjustment_days")
        val defaultSoundProfile = stringPreferencesKey("default_sound_profile")
        val autoRestoreEnabled = booleanPreferencesKey("auto_restore_enabled")
        val prayerAutomationEnabled = booleanPreferencesKey("prayer_automation_enabled")
        val welcomeSeen = booleanPreferencesKey("welcome_seen")
    }

    val settings: Flow<UserSettings> = context.masjidSettings.data.map { values ->
        UserSettings(
            language = values[Keys.language] ?: "bn",
            isDarkTheme = values[Keys.darkTheme] ?: false,
            latitude = values[Keys.latitude],
            longitude = values[Keys.longitude],
            timezoneId = values[Keys.timezone] ?: ZoneId.systemDefault().id,
            calculationMethod = values[Keys.calculationMethod] ?: "KARACHI",
            asrMethod = values[Keys.asrMethod] ?: "HANAFI",
            highLatitudeRule = values[Keys.highLatitudeRule] ?: "MIDDLE_OF_THE_NIGHT",
            hijriAdjustmentDays = values[Keys.hijriAdjustment] ?: 0,
            defaultSoundProfile = values[Keys.defaultSoundProfile] ?: "SILENT",
            autoRestoreEnabled = values[Keys.autoRestoreEnabled] ?: true,
            prayerAutomationEnabled = values[Keys.prayerAutomationEnabled] ?: false,
            welcomeSeen = values[Keys.welcomeSeen] ?: false
        )
    }

    suspend fun updateLanguage(value: String) {
        require(value in setOf("en", "bn"))
        context.masjidSettings.edit { it[Keys.language] = value }
    }

    suspend fun markWelcomeSeen() {
        context.masjidSettings.edit { it[Keys.welcomeSeen] = true }
    }

    suspend fun updateDarkTheme(value: Boolean) {
        context.masjidSettings.edit { it[Keys.darkTheme] = value }
    }

    suspend fun updateLocation(latitude: Double, longitude: Double, timezoneId: String) {
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0)
        ZoneId.of(timezoneId)
        context.masjidSettings.edit {
            it[Keys.latitude] = latitude
            it[Keys.longitude] = longitude
            it[Keys.timezone] = timezoneId
        }
    }

    suspend fun updateCalculation(method: String, asrMethod: String) {
        require(method in setOf("KARACHI", "MUSLIM_WORLD_LEAGUE", "EGYPTIAN", "UMM_AL_QURA", "MOON_SIGHTING_COMMITTEE", "NORTH_AMERICA"))
        require(asrMethod in setOf("HANAFI", "STANDARD"))
        context.masjidSettings.edit {
            it[Keys.calculationMethod] = method
            it[Keys.asrMethod] = asrMethod
        }
    }

    suspend fun updateHighLatitudeRule(value: String) {
        require(value in setOf("MIDDLE_OF_THE_NIGHT", "SEVENTH_OF_THE_NIGHT", "TWILIGHT_ANGLE"))
        context.masjidSettings.edit { it[Keys.highLatitudeRule] = value }
    }

    suspend fun updateHijriAdjustment(days: Int) {
        require(days in -2..2)
        context.masjidSettings.edit { it[Keys.hijriAdjustment] = days }
    }

    suspend fun updateSoundSettings(profile: String, autoRestore: Boolean) {
        require(profile in setOf("SILENT", "VIBRATE"))
        context.masjidSettings.edit {
            it[Keys.defaultSoundProfile] = profile
            it[Keys.autoRestoreEnabled] = autoRestore
            if (!autoRestore) it[Keys.prayerAutomationEnabled] = false
        }
    }

    suspend fun updatePrayerAutomationEnabled(enabled: Boolean) {
        context.masjidSettings.edit { it[Keys.prayerAutomationEnabled] = enabled }
    }
}
