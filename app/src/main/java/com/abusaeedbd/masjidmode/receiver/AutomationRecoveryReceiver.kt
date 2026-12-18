package com.abusaeedbd.masjidmode.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.abusaeedbd.masjidmode.service.prayer.PrayerAutomationManager
import com.abusaeedbd.masjidmode.service.sound.SoundSessionManager
import java.util.concurrent.Executors

class AutomationRecoveryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.TIME_SET",
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val pending = goAsync()
                EXECUTOR.execute {
                    try {
                        val soundManager = SoundSessionManager(context)
                        soundManager.reconcile()
                        soundManager.rescheduleActiveExpiryAlarms()
                        PrayerAutomationManager(context).rebuildNextTwoDays()
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    companion object {
        private val EXECUTOR = Executors.newSingleThreadExecutor()
    }
}
