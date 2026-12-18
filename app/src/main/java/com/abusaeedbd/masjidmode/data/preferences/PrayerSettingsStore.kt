package com.abusaeedbd.masjidmode.data.preferences

import android.content.Context
import com.abusaeedbd.masjidmode.domain.model.AsrMethod
import com.abusaeedbd.masjidmode.domain.model.CalculationMethodId
import com.abusaeedbd.masjidmode.domain.model.HighLatitudeRuleId
import com.abusaeedbd.masjidmode.domain.model.PrayerCalculationSettings
import java.time.ZoneId

/** Stores prayer calculation preferences locally; coordinates are never uploaded. */
class PrayerSettingsStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun load(): PrayerCalculationSettings? {
        val latitude = preferences.getString(KEY_LATITUDE, null)?.toDoubleOrNull() ?: return null
        val longitude = preferences.getString(KEY_LONGITUDE, null)?.toDoubleOrNull() ?: return null
        val timezone = preferences.getString(KEY_TIMEZONE, ZoneId.systemDefault().id)
            ?: ZoneId.systemDefault().id

        return runCatching {
            PrayerCalculationSettings(
                latitude = latitude,
                longitude = longitude,
                timezoneId = timezone,
                calculationMethod = preferences.getString(KEY_METHOD, CalculationMethodId.KARACHI.name)
                    ?.let(CalculationMethodId::valueOf) ?: CalculationMethodId.KARACHI,
                asrMethod = preferences.getString(KEY_ASR, AsrMethod.HANAFI.name)
                    ?.let(AsrMethod::valueOf) ?: AsrMethod.HANAFI,
                highLatitudeRule = preferences.getString(KEY_HIGH_LATITUDE, null)
                    ?.let(HighLatitudeRuleId::valueOf)
            )
        }.getOrNull()
    }

    fun save(settings: PrayerCalculationSettings) {
        preferences.edit()
            .putString(KEY_LATITUDE, settings.latitude.toString())
            .putString(KEY_LONGITUDE, settings.longitude.toString())
            .putString(KEY_TIMEZONE, settings.timezoneId)
            .putString(KEY_METHOD, settings.calculationMethod.name)
            .putString(KEY_ASR, settings.asrMethod.name)
            .apply {
                if (settings.highLatitudeRule == null) remove(KEY_HIGH_LATITUDE)
                else putString(KEY_HIGH_LATITUDE, settings.highLatitudeRule.name)
            }
            .apply()
    }

    companion object {
        private const val PREFERENCES_NAME = "prayer_calculation_settings"
        private const val KEY_LATITUDE = "latitude"
        private const val KEY_LONGITUDE = "longitude"
        private const val KEY_TIMEZONE = "timezone"
        private const val KEY_METHOD = "calculation_method"
        private const val KEY_ASR = "asr_method"
        private const val KEY_HIGH_LATITUDE = "high_latitude_rule"
    }
}
