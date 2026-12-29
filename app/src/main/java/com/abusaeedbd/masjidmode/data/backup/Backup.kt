package com.abusaeedbd.masjidmode.data.backup

import com.abusaeedbd.masjidmode.data.local.entity.MosqueEntity
import com.abusaeedbd.masjidmode.data.local.entity.PrayerScheduleEntity
import com.abusaeedbd.masjidmode.data.repository.PrayerScheduleRepository
import java.time.LocalDate
import java.time.LocalTime
import org.json.JSONArray
import org.json.JSONObject

/** Everything the user has set up. History is left out: it belongs to the phone it happened on. */
data class Backup(
    val date: LocalDate,
    val settings: Map<String, Any>,
    val prayers: List<PrayerScheduleEntity>,
    val mosques: List<MosqueEntity>
) {
    fun toJson(): String = JSONObject()
        .put("app", APP)
        .put("version", VERSION)
        .put("date", date.toString())
        .put("settings", JSONObject(settings))
        .put("prayers", JSONArray(prayers.map {
            JSONObject()
                .put("prayer", it.prayerName)
                .put("waqt", it.waqtTime.takeIf { _ -> it.sourceType == "MANUAL" })
                .put("jamaat", it.jamaatTime)
                .put("basis", it.triggerBasis)
                .put("offset", it.offsetMinutes)
                .put("minutes", it.silentDurationMinutes)
                .put("sound", it.soundProfile)
                .put("enabled", it.isEnabled)
        }))
        .put("mosques", JSONArray(mosques.map {
            JSONObject()
                .put("name", it.name)
                .put("address", it.address)
                .put("latitude", it.latitude)
                .put("longitude", it.longitude)
                .put("radius", it.geofenceRadiusMeters.toDouble())
                .put("detection", it.detectionMethod)
                .put("qr", it.qrCodeId)
                .put("nfc", it.nfcTagId)
                .put("enabled", it.isEnabled)
        }))
        .toString(2)

    companion object {
        private const val APP = "masjid-mode"
        private const val VERSION = 1

        /** Checks the whole file before anything on the phone is replaced. Throws when it is not a usable backup. */
        fun parse(text: String): Backup {
            val root = JSONObject(text)
            require(root.getString("app") == APP) { "Not a Masjid Mode backup." }
            require(root.getInt("version") in 1..VERSION) { "Made by a newer version of the app." }
            val settings = root.getJSONObject("settings")
            return Backup(
                LocalDate.parse(root.getString("date")),
                settings.keys().asSequence().associateWith { settings.get(it) },
                root.getJSONArray("prayers").objects().map(::prayer).also { rows ->
                    require(rows.map { it.prayerName }.toSet().size == rows.size)
                },
                root.getJSONArray("mosques").objects().map(::mosque)
            )
        }

        private fun prayer(json: JSONObject): PrayerScheduleEntity {
            val waqt = json.text("waqt")?.let { LocalTime.parse(it).toString() }
            return PrayerScheduleEntity(
                prayerName = json.getString("prayer").also { require(it in PrayerScheduleRepository.PRAYERS) },
                waqtTime = waqt,
                jamaatTime = json.text("jamaat")?.let { LocalTime.parse(it).toString() },
                sourceType = if (waqt != null) "MANUAL" else "AUTOMATIC",
                triggerBasis = json.getString("basis").also { require(it in setOf("WAQT_START", "JAMAAT_TIME")) },
                offsetMinutes = json.getInt("offset").also { require(it in -120..120) },
                silentDurationMinutes = json.getInt("minutes").also { require(it in 1..720) },
                soundProfile = json.getString("sound").also { require(it in setOf("SILENT", "VIBRATE")) },
                isEnabled = json.getBoolean("enabled")
            )
        }

        private fun mosque(json: JSONObject) = MosqueEntity(
            name = json.getString("name").also { require(it.isNotBlank()) },
            address = json.text("address"),
            latitude = json.number("latitude")?.also { require(it in -90.0..90.0) },
            longitude = json.number("longitude")?.also { require(it in -180.0..180.0) },
            geofenceRadiusMeters = json.getDouble("radius").toFloat().also { require(it in 50f..1000f) },
            detectionMethod = json.getString("detection"),
            qrCodeId = json.text("qr"),
            nfcTagId = json.text("nfc"),
            isEnabled = json.getBoolean("enabled")
        )

        private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
        private fun JSONObject.text(name: String): String? = if (isNull(name)) null else getString(name)
        private fun JSONObject.number(name: String): Double? = if (isNull(name)) null else getDouble(name)
    }
}
