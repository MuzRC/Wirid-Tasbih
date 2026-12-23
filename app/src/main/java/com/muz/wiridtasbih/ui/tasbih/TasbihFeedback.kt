package com.muz.wiridtasbih.ui.tasbih

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Pengurus maklum balas getaran (haptic) dan bunyi klik ringan untuk Tasbih Digital.
 * Menyokong API 24 hingga API 35 tanpa menyebabkan crash jika perkakasan tiada getaran/audio.
 */
class TasbihFeedback(context: Context) {

    private val appContext = context.applicationContext

    private val vibrator: Vibrator? by lazy {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    private val audioManager: AudioManager? by lazy {
        runCatching {
            appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        }.getOrNull()
    }

    fun triggerTap(
        hapticEnabled: Boolean,
        soundEnabled: Boolean,
        reachedTarget: Boolean
    ) {
        if (hapticEnabled) {
            performHaptic(reachedTarget)
        }
        if (soundEnabled) {
            performClickSound(reachedTarget)
        }
    }

    private fun performHaptic(reachedTarget: Boolean) {
        val vib = vibrator ?: return
        runCatching {
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (reachedTarget) {
                    val timings = longArrayOf(0L, 45L, 70L, 65L)
                    val amplitudes = intArrayOf(0, 180, 0, 240)
                    vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    vib.vibrate(VibrationEffect.createOneShot(18L, 110))
                }
            } else {
                @Suppress("DEPRECATION")
                if (reachedTarget) {
                    vib.vibrate(longArrayOf(0L, 45L, 70L, 65L), -1)
                } else {
                    vib.vibrate(18L)
                }
            }
        }
    }

    private fun performClickSound(reachedTarget: Boolean) {
        val am = audioManager ?: return
        runCatching {
            val fx = if (reachedTarget) {
                AudioManager.FX_KEYPRESS_RETURN
            } else {
                AudioManager.FX_KEY_CLICK
            }
            am.playSoundEffect(fx, 0.45f)
        }
    }
}
