package com.abusaeedbd.masjidmode.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.abusaeedbd.masjidmode.automation.PlannedPrayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import com.abusaeedbd.masjidmode.data.repository.PrayerScheduleRepository
import com.abusaeedbd.masjidmode.domain.calendar.MoonCalendar
import com.abusaeedbd.masjidmode.domain.ramadan.RamadanPlan
import java.time.LocalDate
import java.time.LocalTime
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
    val welcomeSeen: Boolean = false,
    val ramadanLengthYear: Int? = null,
    val ramadanLength: Int? = null,
    val tarawihEnabled: Boolean = false,
    val tarawihMinutes: Int = 120,
    val ramadanJamaat: Map<String, String> = emptyMap(),
    val khatamYear: Int? = null,
    val khatamJuz: Int = 0,
    val remindersEnabled: Boolean = true,
    /** Prayers without a notice to get ready. */
    val remindersOff: Set<String> = emptySet()
) {
    val moon: MoonCalendar get() = MoonCalendar(hijriAdjustmentDays, ramadanLengthYear, ramadanLength)

    fun ramadanPlan(date: LocalDate) =
        RamadanPlan(moon.ramadanNear(date), tarawihEnabled, tarawihMinutes, ramadanJamaat)
}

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
        val ramadanLengthYear = intPreferencesKey("ramadan_length_year")
        val ramadanLength = intPreferencesKey("ramadan_length")
        val tarawihEnabled = booleanPreferencesKey("tarawih_enabled")
        val tarawihMinutes = intPreferencesKey("tarawih_minutes")
        val khatamYear = intPreferencesKey("khatam_year")
        val khatamJuz = intPreferencesKey("khatam_juz")
        val remindersEnabled = booleanPreferencesKey("reminders_enabled")
        val remindersOff = stringPreferencesKey("reminders_off")
        val plannedPrayers = stringSetPreferencesKey("planned_prayers")
        val lastUpdateCheck = longPreferencesKey("last_update_check")
        fun ramadanJamaat(prayer: String) = stringPreferencesKey("ramadan_jamaat_$prayer")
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
            hijriAdjustmentDays = values[Keys.hijriAdjustment]
                ?: MoonCalendar.defaultAdjustment(values[Keys.timezone] ?: ZoneId.systemDefault().id),
            defaultSoundProfile = values[Keys.defaultSoundProfile] ?: "SILENT",
            autoRestoreEnabled = values[Keys.autoRestoreEnabled] ?: true,
            prayerAutomationEnabled = values[Keys.prayerAutomationEnabled] ?: false,
            welcomeSeen = values[Keys.welcomeSeen] ?: false,
            ramadanLengthYear = values[Keys.ramadanLengthYear],
            ramadanLength = values[Keys.ramadanLength],
            tarawihEnabled = values[Keys.tarawihEnabled] ?: false,
            tarawihMinutes = values[Keys.tarawihMinutes] ?: 120,
            ramadanJamaat = RamadanPlan.PRAYERS
                .mapNotNull { prayer -> values[Keys.ramadanJamaat(prayer)]?.let { prayer to it } }.toMap(),
            khatamYear = values[Keys.khatamYear],
            khatamJuz = values[Keys.khatamJuz] ?: 0,
            remindersEnabled = values[Keys.remindersEnabled] ?: true,
            remindersOff = values[Keys.remindersOff].orEmpty().split(",").filter { it.isNotEmpty() }.toSet()
        )
    }

    suspend fun lastUpdateCheck(): Long = context.masjidSettings.data.first()[Keys.lastUpdateCheck] ?: 0L

    suspend fun saveUpdateCheck(at: Long) {
        context.masjidSettings.edit { it[Keys.lastUpdateCheck] = at }
    }

    suspend fun plannedPrayers(): List<PlannedPrayer> =
        context.masjidSettings.data.first()[Keys.plannedPrayers].orEmpty().mapNotNull(PlannedPrayer::decode)

    suspend fun savePlannedPrayers(prayers: List<PlannedPrayer>) {
        context.masjidSettings.edit { it[Keys.plannedPrayers] = prayers.map(PlannedPrayer::encode).toSet() }
    }

    suspend fun forgetPlanned(sourceId: String) =
        savePlannedPrayers(plannedPrayers().filterNot { it.sourceId == sourceId })

    /** One setting that a backup may hold; [read] returns null for a value that is not valid. */
    private class Restorable<T : Any>(val key: Preferences.Key<T>, val read: (Any) -> T?) {
        fun restore(preferences: MutablePreferences, value: Any?) {
            val valid = value?.let(read)
            if (valid == null) preferences.remove(key) else preferences[key] = valid
        }
    }

    private fun flag(key: Preferences.Key<Boolean>) = Restorable(key) { it as? Boolean }
    private fun whole(key: Preferences.Key<Int>, range: IntRange) =
        Restorable(key) { value -> (value as? Number)?.toInt()?.takeIf { it in range } }
    private fun decimal(key: Preferences.Key<Double>, limit: Double) =
        Restorable(key) { value -> (value as? Number)?.toDouble()?.takeIf { it in -limit..limit } }
    private fun choice(key: Preferences.Key<String>, valid: (String) -> Boolean) =
        Restorable(key) { value -> (value as? String)?.takeIf { runCatching { valid(it) }.getOrDefault(false) } }

    private val restorable: List<Restorable<*>> = listOf(
        choice(Keys.language) { it in setOf("en", "bn") },
        flag(Keys.darkTheme),
        decimal(Keys.latitude, 90.0),
        decimal(Keys.longitude, 180.0),
        choice(Keys.timezone) { ZoneId.of(it).id.isNotEmpty() },
        choice(Keys.calculationMethod) { it in METHODS },
        choice(Keys.asrMethod) { it in ASR_METHODS },
        choice(Keys.highLatitudeRule) { it in LATITUDE_RULES },
        whole(Keys.hijriAdjustment, -2..2),
        choice(Keys.defaultSoundProfile) { it in setOf("SILENT", "VIBRATE") },
        flag(Keys.autoRestoreEnabled),
        flag(Keys.prayerAutomationEnabled),
        whole(Keys.ramadanLengthYear, 1400..1600),
        whole(Keys.ramadanLength, 29..30),
        flag(Keys.tarawihEnabled),
        whole(Keys.tarawihMinutes, 30..240),
        whole(Keys.khatamYear, 1400..1600),
        whole(Keys.khatamJuz, 0..30),
        flag(Keys.remindersEnabled),
        choice(Keys.remindersOff) { names -> names.split(",").all { it.isEmpty() || it in PrayerScheduleRepository.PRAYERS } }
    ) + RamadanPlan.PRAYERS.map { prayer -> choice(Keys.ramadanJamaat(prayer)) { LocalTime.parse(it).toString() == it } }

    suspend fun exportValues(): Map<String, Any> {
        val names = restorable.map { it.key.name }.toSet()
        return context.masjidSettings.data.first().asMap().mapKeys { it.key.name }.filterKeys { it in names }
    }

    suspend fun restoreValues(values: Map<String, Any>) {
        context.masjidSettings.edit { preferences -> restorable.forEach { it.restore(preferences, values[it.key.name]) } }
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
        require(method in METHODS)
        require(asrMethod in ASR_METHODS)
        context.masjidSettings.edit {
            it[Keys.calculationMethod] = method
            it[Keys.asrMethod] = asrMethod
        }
    }

    suspend fun updateHighLatitudeRule(value: String) {
        require(value in LATITUDE_RULES)
        context.masjidSettings.edit { it[Keys.highLatitudeRule] = value }
    }

    suspend fun updateHijriAdjustment(days: Int) {
        require(days in -2..2)
        context.masjidSettings.edit { it[Keys.hijriAdjustment] = days }
    }

    suspend fun updateRamadanLength(hijriYear: Int, days: Int) {
        require(days in 29..30)
        context.masjidSettings.edit {
            it[Keys.ramadanLengthYear] = hijriYear
            it[Keys.ramadanLength] = days
        }
    }

    suspend fun updateTarawih(enabled: Boolean, minutes: Int) {
        require(minutes in 30..240)
        context.masjidSettings.edit {
            it[Keys.tarawihEnabled] = enabled
            it[Keys.tarawihMinutes] = minutes
        }
    }

    /** A null [time] goes back to the prayer's normal time. */
    suspend fun updateRamadanJamaat(prayer: String, time: LocalTime?) {
        require(prayer in RamadanPlan.PRAYERS)
        context.masjidSettings.edit {
            if (time == null) it.remove(Keys.ramadanJamaat(prayer)) else it[Keys.ramadanJamaat(prayer)] = time.toString()
        }
    }

    /** Null values go back to the normal time. */
    suspend fun updateRamadanJamaat(times: Map<String, LocalTime?>) =
        times.filterKeys { it in RamadanPlan.PRAYERS }.forEach { (prayer, time) -> updateRamadanJamaat(prayer, time) }

    suspend fun updateKhatam(hijriYear: Int, juz: Int) {
        require(juz in 0..30)
        context.masjidSettings.edit {
            it[Keys.khatamYear] = hijriYear
            it[Keys.khatamJuz] = juz
        }
    }

    suspend fun updateReminders(enabled: Boolean, off: Set<String>) {
        require(off.all { it in PrayerScheduleRepository.PRAYERS })
        context.masjidSettings.edit {
            it[Keys.remindersEnabled] = enabled
            it[Keys.remindersOff] = off.sorted().joinToString(",")
        }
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

    private companion object {
        val METHODS = setOf("KARACHI", "MUSLIM_WORLD_LEAGUE", "EGYPTIAN", "UMM_AL_QURA", "MOON_SIGHTING_COMMITTEE", "NORTH_AMERICA")
        val ASR_METHODS = setOf("HANAFI", "STANDARD")
        val LATITUDE_RULES = setOf("MIDDLE_OF_THE_NIGHT", "SEVENTH_OF_THE_NIGHT", "TWILIGHT_ANGLE")
    }
}
