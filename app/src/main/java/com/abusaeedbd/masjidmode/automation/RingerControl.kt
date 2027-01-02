package com.abusaeedbd.masjidmode.automation

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager

/** Small seam around the device ringer so session logic can be unit tested without Android. */
interface RingerControl {
    var mode: Int
    val canChangeSilent: Boolean
    /** Do Not Disturb belongs to the user; changing the sound would turn it off. */
    val doNotDisturb: Boolean

    companion object {
        // Same values as AudioManager. Quieter modes have lower numbers.
        const val SILENT = 0
        const val VIBRATE = 1
        const val NORMAL = 2
    }
}

class AndroidRingerControl(context: Context) : RingerControl {
    private val audioManager = context.applicationContext.getSystemService(AudioManager::class.java)
    private val notificationManager = context.applicationContext.getSystemService(NotificationManager::class.java)

    override var mode: Int
        get() = audioManager.ringerMode
        set(value) {
            audioManager.ringerMode = value
        }

    override val canChangeSilent: Boolean
        get() = notificationManager.isNotificationPolicyAccessGranted

    override val doNotDisturb: Boolean
        get() = notificationManager.currentInterruptionFilter !in
            setOf(NotificationManager.INTERRUPTION_FILTER_ALL, NotificationManager.INTERRUPTION_FILTER_UNKNOWN)
}
