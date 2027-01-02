package com.abusaeedbd.masjidmode.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity

class PrayerTriggerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != PrayerTriggerAlarmScheduler.ACTION_PRAYER_TRIGGER) return
        val date = intent.getStringExtra(PrayerTriggerAlarmScheduler.EXTRA_DATE) ?: return
        val prayerName = intent.getStringExtra(PrayerTriggerAlarmScheduler.EXTRA_PRAYER_NAME) ?: return
        val duration = intent.getIntExtra(PrayerTriggerAlarmScheduler.EXTRA_DURATION_MINUTES, 30)
        val profile = intent.getStringExtra(PrayerTriggerAlarmScheduler.EXTRA_SOUND_PROFILE) ?: "SILENT"

        runAsync(context) { container ->
            try {
                container.silentSessions.beginPrayer("$date:$prayerName", prayerName, profile, duration)
            } catch (error: Exception) {
                // Reported here, so the overdue check must not report it again.
                container.settings.forgetPlanned("$date:$prayerName")
                container.sessions.recordEvent(
                    AutomationEventEntity(
                        eventType = "PRAYER_ACTIVATION_FAILED",
                        sourceType = "PRAYER",
                        result = "FAILED",
                        details = "$prayerName · ${error.message ?: "Activation failed"}"
                    )
                )
                container.sessionNotifier.problem(error)
            } finally {
                runCatching { container.prayerAutomationPlanner.rebuildNextDays() }
                runCatching { container.mosqueDetection.check(quietIfInside = false) }
            }
        }
    }
}
