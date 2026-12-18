package com.abusaeedbd.masjidmode.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.abusaeedbd.masjidmode.MasjidModeApplication
import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PrayerTriggerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != PrayerTriggerAlarmScheduler.ACTION_PRAYER_TRIGGER) return
        val date = intent.getStringExtra(PrayerTriggerAlarmScheduler.EXTRA_DATE) ?: return
        val prayerName = intent.getStringExtra(PrayerTriggerAlarmScheduler.EXTRA_PRAYER_NAME) ?: return
        val duration = intent.getIntExtra(PrayerTriggerAlarmScheduler.EXTRA_DURATION_MINUTES, 30)
        val profile = intent.getStringExtra(PrayerTriggerAlarmScheduler.EXTRA_SOUND_PROFILE) ?: "SILENT"
        val basis = intent.getStringExtra(PrayerTriggerAlarmScheduler.EXTRA_TRIGGER_BASIS) ?: "WAQT_START"
        val app = context.applicationContext as? MasjidModeApplication ?: return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                app.container.silentSessions.begin(
                    sourceType = "PRAYER",
                    sourceId = "$date:$prayerName",
                    sourceLabel = prayerName,
                    soundProfile = profile,
                    durationMinutes = duration
                )
            } catch (error: Exception) {
                app.container.sessions.recordEvent(
                    AutomationEventEntity(
                        eventType = "PRAYER_ACTIVATION_FAILED",
                        sourceType = "PRAYER",
                        result = "FAILED",
                        details = "$prayerName · $basis · ${error.message ?: "Activation failed"}"
                    )
                )
            } finally {
                runCatching { app.container.prayerAutomationPlanner.rebuildNextDays() }
                pendingResult.finish()
            }
        }
    }
}
