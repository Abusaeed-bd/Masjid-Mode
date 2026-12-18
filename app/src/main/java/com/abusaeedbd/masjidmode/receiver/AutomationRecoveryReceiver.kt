package com.abusaeedbd.masjidmode.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.abusaeedbd.masjidmode.service.sound.SoundSessionManager

class AutomationRecoveryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.TIME_SET",
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val manager = SoundSessionManager(context)
                manager.reconcile()
                manager.rescheduleActiveExpiryAlarms()
            }
        }
    }
}
