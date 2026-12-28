package com.abusaeedbd.masjidmode.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.util.Log
import com.abusaeedbd.masjidmode.MasjidModeApplication
import com.abusaeedbd.masjidmode.data.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Runs receiver work off the main thread and always finishes the broadcast. */
internal fun BroadcastReceiver.runAsync(context: Context, block: suspend (AppContainer) -> Unit) {
    val app = context.applicationContext as? MasjidModeApplication ?: return
    val pending = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        try {
            block(app.container)
        } catch (error: Exception) {
            Log.w("MasjidMode", "Background work failed", error)
        } finally {
            pending.finish()
        }
    }
}
