package com.abusaeedbd.masjidmode.service.sound

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.os.Build
import com.abusaeedbd.masjidmode.domain.model.SoundProfile

data class RingerApplyResult(
    val success: Boolean,
    val requestedMode: Int,
    val actualMode: Int?,
    val errorCode: String? = null
)

class AndroidRingerController(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun currentMode(): Int = audioManager.ringerMode

    fun modeFor(profile: SoundProfile): Int = when (profile) {
        SoundProfile.SILENT -> AudioManager.RINGER_MODE_SILENT
        SoundProfile.VIBRATE -> AudioManager.RINGER_MODE_VIBRATE
    }

    fun applyMode(requestedMode: Int): RingerApplyResult {
        if (audioManager.isVolumeFixed) {
            return RingerApplyResult(false, requestedMode, currentMode(), "FIXED_VOLUME_POLICY")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && requestedMode == AudioManager.RINGER_MODE_SILENT) {
            val notificationManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (!notificationManager.isNotificationPolicyAccessGranted) {
                return RingerApplyResult(false, requestedMode, currentMode(), "NOTIFICATION_POLICY_ACCESS_REQUIRED")
            }
        }
        return try {
            audioManager.ringerMode = requestedMode
            val actual = audioManager.ringerMode
            if (actual == requestedMode) RingerApplyResult(true, requestedMode, actual)
            else RingerApplyResult(false, requestedMode, actual, "RINGER_MODE_NOT_APPLIED")
        } catch (_: SecurityException) {
            RingerApplyResult(false, requestedMode, currentMode(), "SECURITY_EXCEPTION")
        } catch (_: RuntimeException) {
            RingerApplyResult(false, requestedMode, currentMode(), "AUDIO_SERVICE_ERROR")
        }
    }
}
