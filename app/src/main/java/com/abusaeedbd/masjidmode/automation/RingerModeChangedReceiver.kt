package com.abusaeedbd.masjidmode.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import com.abusaeedbd.masjidmode.MasjidModeApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class RingerModeChangedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AudioManager.RINGER_MODE_CHANGED_ACTION) return
        val currentMode = intent.getIntExtra(
            AudioManager.EXTRA_RINGER_MODE,
            AudioManager.RINGER_MODE_NORMAL
        )
        val app = context.applicationContext as? MasjidModeApplication ?: return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                app.container.soundStateManager.noteExternalRingerModeChange(currentMode)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
