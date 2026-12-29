package com.abusaeedbd.masjidmode.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import androidx.core.content.IntentCompat
import com.abusaeedbd.masjidmode.MasjidModeApplication
import com.abusaeedbd.masjidmode.data.preferences.SettingsDataStore
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Finds, downloads and installs newer builds from GitHub Releases. Android itself refuses a file that is not
 * signed with this app's key. Google Play does not allow this, so a Play build must leave it out.
 */
class AppUpdater(context: Context, private val settings: SettingsDataStore) {
    private val appContext = context.applicationContext
    private val packages = appContext.packageManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var work: Job? = null
    private val mutableState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = mutableState

    private val installed: PackageInfo =
        packages.getPackageInfo(appContext.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
    val installedName: String = installed.versionName.orEmpty()

    fun canInstall(): Boolean = packages.canRequestPackageInstalls()

    /** Quiet check when the app opens, at most once a day. */
    fun checkDaily() = start {
        if (state.value != UpdateState.Idle || System.currentTimeMillis() - settings.lastUpdateCheck() < DAY) return@start
        runCatching { fetch() }.onSuccess { update ->
            settings.saveUpdateCheck(System.currentTimeMillis())
            if (update != null) mutableState.value = UpdateState.Available(update)
        }
    }

    fun check() = start {
        mutableState.value = UpdateState.Checking
        mutableState.value = runCatching { fetch() }.fold(
            { if (it == null) UpdateState.UpToDate else UpdateState.Available(it) },
            { failure(it, null) }
        )
    }

    fun install(update: AppUpdate) = start {
        val file = File(appContext.cacheDir, "update.apk")
        try {
            mutableState.value = UpdateState.Downloading(update, 0)
            val hash = runCatching { download(update, file) }
                .getOrElse { error ->
                    mutableState.value = failure(error, update)
                    return@start
                }
            if (update.sha256 != null && !update.sha256.equals(hash, ignoreCase = true)) return@start fail(UpdateProblem.BAD_FILE, update)
            val found = packages.getPackageArchiveInfo(file.path, PackageManager.GET_SIGNING_CERTIFICATES)
            if (found == null || found.packageName != appContext.packageName || found.longVersionCode != update.versionCode) {
                return@start fail(UpdateProblem.BAD_FILE, update)
            }
            // Some Android versions cannot read the key of a file; the installer checks it in any case.
            val key = found.keys()
            if (key != null && key != installed.keys()) return@start fail(UpdateProblem.OTHER_KEY, update)
            mutableState.value = UpdateState.Installing(update)
            runCatching { hand(file) }.onFailure { fail(UpdateProblem.NOT_INSTALLED, update) }
        } finally {
            file.delete()
        }
    }

    internal fun installEnded(status: Int) {
        val update = (state.value as? UpdateState.Installing)?.update ?: return
        when (status) {
            PackageInstaller.STATUS_SUCCESS -> mutableState.value = UpdateState.UpToDate
            PackageInstaller.STATUS_FAILURE_ABORTED -> mutableState.value = UpdateState.Available(update)
            PackageInstaller.STATUS_FAILURE_CONFLICT, PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> fail(UpdateProblem.OTHER_KEY, update)
            else -> fail(UpdateProblem.NOT_INSTALLED, update)
        }
    }

    private fun start(block: suspend () -> Unit) {
        if (work?.isActive != true) work = scope.launch { block() }
    }

    private fun fail(problem: UpdateProblem, update: AppUpdate) {
        mutableState.value = UpdateState.Failed(problem, update)
    }

    private fun failure(error: Throwable, update: AppUpdate?) = when (error) {
        is HttpProblem -> UpdateState.Failed(UpdateProblem.BUSY, update, "HTTP ${error.code}")
        is IOException -> UpdateState.Failed(UpdateProblem.NETWORK, update, error.javaClass.simpleName)
        else -> UpdateState.Failed(UpdateProblem.BUSY, update, error.javaClass.simpleName)
    }

    private class HttpProblem(val code: Int) : IOException()

    private fun PackageInfo.keys(): Set<String>? =
        signingInfo?.apkContentsSigners?.map { it.toCharsString() }?.toSet()?.takeIf { it.isNotEmpty() }

    private fun fetch(): AppUpdate? =
        runCatching { AppUpdate.latest(read(AppUpdate.LATEST), installed.longVersionCode) }
            .getOrElse { first ->
                // The API is only a second way; when both fail, the first reason is the useful one.
                runCatching { AppUpdate.newest(read(AppUpdate.RELEASES), installed.longVersionCode) }.getOrElse { throw first }
            }

    private fun read(address: String): String =
        open(address) { connection -> connection.inputStream.use { it.readBytes().decodeToString() } }

    /** Returns the SHA-256 of what arrived. */
    private fun download(update: AppUpdate, file: File): String = open(update.url) { connection ->
        val digest = MessageDigest.getInstance("SHA-256")
        var done = 0L
        connection.inputStream.use { input ->
            file.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    output.write(buffer, 0, count)
                    digest.update(buffer, 0, count)
                    done += count
                    check(done <= MAX_BYTES)
                    mutableState.value = UpdateState.Downloading(update, (done * 100 / update.size.coerceAtLeast(1)).toInt().coerceIn(0, 100))
                }
            }
        }
        check(done == update.size)
        digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun <T> open(address: String, use: (HttpURLConnection) -> T): T {
        val connection = URL(address).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            if (connection.responseCode != 200) throw HttpProblem(connection.responseCode)
            return use(connection)
        } finally {
            connection.disconnect()
        }
    }

    private fun hand(file: File) {
        val installer = packages.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(appContext.packageName)
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            session.openWrite("app", 0, file.length()).use { output ->
                file.inputStream().use { it.copyTo(output) }
                session.fsync(output)
            }
            val result = PendingIntent.getBroadcast(
                appContext, id, Intent(appContext, UpdateInstallReceiver::class.java),
                // The installer fills in the result.
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            session.commit(result.intentSender)
        }
    }

    private companion object {
        const val DAY = 24 * 60 * 60_000L
        const val MAX_BYTES = 100L * 1024 * 1024
    }
}

class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
                ?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        } else {
            (context.applicationContext as? MasjidModeApplication)?.container?.updater?.installEnded(status)
        }
    }
}
