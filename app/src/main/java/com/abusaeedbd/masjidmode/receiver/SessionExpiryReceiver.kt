package com.abusaeedbd.masjidmode.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.abusaeedbd.masjidmode.service.sound.SessionExpiryAlarmScheduler
import com.abusaeedbd.masjidmode.service.sound.SoundSessionManager

class SessionExpiryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != SessionExpiryAlarmScheduler.ACTION_EXPIRE_SESSION) return
        val sessionId = intent.getStringExtra(SessionExpiryAlarmScheduler.EXTRA_SESSION_ID) ?: return
        SoundSessionManager(context).releaseSession(sessionId)
    }
}
