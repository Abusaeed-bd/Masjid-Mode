package com.abusaeedbd.masjidmode.domain.share

import java.net.URLDecoder
import java.net.URLEncoder
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** One mosque's Jamaat times, carried inside a link. Nothing is stored online. */
data class SharedTimes(
    val mosque: String,
    val date: LocalDate,
    /** True when these are the times for Ramadan only. */
    val isRamadan: Boolean,
    /** Prayer key to Jamaat time. A prayer that follows its Waqt is left out. */
    val times: Map<String, LocalTime>
) {
    /** The times come after #, which browsers never send to the website. */
    fun toLink(): String {
        val values = listOf("v" to "1", "n" to cleanName(mosque), "d" to date.toString()) +
            (if (isRamadan) listOf("r" to "1") else emptyList()) +
            KEYS.mapNotNull { (key, prayer) -> times[prayer]?.let { key to it.format(TIME) } }
        return PAGE + "#" + values.joinToString("&") { (key, value) -> key + "=" + URLEncoder.encode(value, "UTF-8") }
    }

    companion object {
        const val PAGE = "https://abusaeed-bd.github.io/Masjid-Mode/t/"
        const val MAX_NAME = 40
        private val TIME = DateTimeFormatter.ofPattern("HHmm")
        private val KEYS = listOf(
            "fajr" to "FAJR", "dhuhr" to "DHUHR", "jumuah" to "JUMUAH", "asr" to "ASR", "maghrib" to "MAGHRIB", "isha" to "ISHA"
        )
        private val LINK = Regex("(?:" + Regex.escape(PAGE) + "#|masjidmode://times/?\\?)(\\S+)")

        /** Hours in which each prayer's Jamaat can fall. Isha may be past midnight. */
        private fun isPossible(prayer: String, time: LocalTime) = when (prayer) {
            "FAJR" -> time.hour in 1..9
            "DHUHR", "JUMUAH" -> time.hour in 11..16
            "ASR" -> time.hour in 13..20
            "MAGHRIB" -> time.hour in 15..23
            else -> time.hour >= 17 || time.hour <= 2
        }

        private fun cleanName(name: String) =
            name.filterNot { it.isISOControl() }.replace(Regex("\\s+"), " ").trim().take(MAX_NAME).trim()

        /** Finds the link in [text], which may be a whole message. Null when there is none, or when any part of it is wrong. */
        fun parse(text: String): SharedTimes? = runCatching {
            val values = LINK.find(text)!!.groupValues[1].split("&")
                .associate { it.substringBefore("=") to URLDecoder.decode(it.substringAfter("=", ""), "UTF-8") }
            require(values["v"] == "1")
            val times = KEYS.mapNotNull { (key, prayer) ->
                values[key]?.let { prayer to LocalTime.parse(it, TIME) }
            }.toMap()
            require(times.isNotEmpty() && times.all { (prayer, time) -> isPossible(prayer, time) })
            SharedTimes(cleanName(values["n"].orEmpty()), LocalDate.parse(values.getValue("d")), values["r"] == "1", times)
        }.getOrNull()
    }
}
