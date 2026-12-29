package com.abusaeedbd.masjidmode.update

import org.json.JSONArray
import org.json.JSONObject

/** A newer build published on the project's GitHub Releases page. */
data class AppUpdate(
    val versionCode: Long,
    val versionName: String,
    val notes: String,
    val url: String,
    val size: Long,
    /** SHA-256 given by GitHub, or null for a release without one. */
    val sha256: String?
) {
    companion object {
        /** A plain file with the newest release. Unlike the API below, it has no hourly limit per shared address. */
        const val LATEST = "https://github.com/Abusaeed-bd/Masjid-Mode/releases/latest/download/update.json"
        const val RELEASES = "https://api.github.com/repos/Abusaeed-bd/Masjid-Mode/releases?per_page=10"
        private const val DOWNLOADS = "https://github.com/Abusaeed-bd/Masjid-Mode/releases/download/"
        private val FILE_NAME = Regex("""masjid-mode-(\d+)\.apk""")

        /** Reads [LATEST]. Null when the app is up to date. */
        fun latest(json: String, installedCode: Long): AppUpdate? {
            val file = JSONObject(json)
            val update = AppUpdate(
                file.getLong("versionCode"),
                file.getString("versionName"),
                file.getString("notes").trim(),
                file.getString("url"),
                file.getLong("size"),
                file.getString("sha256")
            )
            require(update.url.startsWith(DOWNLOADS) && update.sha256?.length == 64)
            return update.takeIf { it.versionCode > installedCode }
        }

        /** The newest build above [installedCode], or null when the app is up to date. */
        fun newest(json: String, installedCode: Long): AppUpdate? {
            val releases = JSONArray(json)
            return (0 until releases.length()).map(releases::getJSONObject)
                .filterNot { it.optBoolean("draft") }
                .flatMap { release ->
                    val assets = release.getJSONArray("assets")
                    (0 until assets.length()).map(assets::getJSONObject).mapNotNull { asset ->
                        val code = FILE_NAME.matchEntire(asset.getString("name"))?.groupValues?.get(1)?.toLongOrNull()
                        val url = asset.getString("browser_download_url")
                        if (code == null || !url.startsWith(DOWNLOADS)) return@mapNotNull null
                        AppUpdate(
                            code,
                            release.getString("name").removePrefix("Masjid Mode").trim(),
                            if (release.isNull("body")) "" else release.getString("body").trim(),
                            url,
                            asset.getLong("size"),
                            asset.optString("digest").removePrefix("sha256:").takeIf { it.length == 64 }
                        )
                    }
                }
                .filter { it.versionCode > installedCode }
                .maxByOrNull { it.versionCode }
        }
    }
}

/** [BUSY]: GitHub answered, but not with what was asked for. */
enum class UpdateProblem { NETWORK, BUSY, BAD_FILE, OTHER_KEY, NOT_INSTALLED }

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val update: AppUpdate) : UpdateState
    data class Downloading(val update: AppUpdate, val percent: Int) : UpdateState
    /** Android is asking the user to confirm. */
    data class Installing(val update: AppUpdate) : UpdateState
    data class Failed(val problem: UpdateProblem, val update: AppUpdate?, /** For a bug report. */ val detail: String? = null) : UpdateState
}
