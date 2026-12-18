package com.abusaeedbd.masjidmode.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.abusaeedbd.masjidmode.service.prayer.PrayerAlarmScheduler
import com.abusaeedbd.masjidmode.service.prayer.PrayerAutomationManager
import java.time.LocalDate
import java.util.concurrent.Executors

class PrayerActivationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != PrayerAlarmScheduler.ACTION_ACTIVATE_PRAYER) return
        val scheduleId = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_SCHEDULE_ID) ?: return
        val date = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_SCHEDULE_DATE)
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return

        val pending = goAsync()
        EXECUTOR.execute {
            try {
                PrayerAutomationManager(context).activatePrayer(scheduleId, date)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private val EXECUTOR = Executors.newSingleThreadExecutor()
    }
}
