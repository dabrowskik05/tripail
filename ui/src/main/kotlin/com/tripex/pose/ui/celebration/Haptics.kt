package com.tripex.pose.ui.celebration

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * One short tick for a discovered city or country (E8) — never for anything else.
 *
 * A tick, not a buzz: it is meant to be felt through a pocket, not to demand attention. Nothing
 * happens on a device without a vibrator, or when the switch in settings is off.
 */
internal object Haptics {

    /** Mirrors the "Vibration" setting. */
    var enabled: Boolean = true

    private const val FALLBACK_TICK_MS = 30L

    fun tick(context: Context) {
        if (!enabled) return
        val vibrator = vibratorOf(context) ?: return
        if (!vibrator.hasVibrator()) return
        runCatching {
            val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
            } else {
                VibrationEffect.createOneShot(FALLBACK_TICK_MS, VibrationEffect.DEFAULT_AMPLITUDE)
            }
            vibrator.vibrate(effect)
        }
    }

    private fun vibratorOf(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }
}
