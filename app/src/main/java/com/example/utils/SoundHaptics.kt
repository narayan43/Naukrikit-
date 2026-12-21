package com.example.utils

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object SoundHaptics {

    fun playCorrect(context: Context, enabled: Boolean) {
        if (!enabled) return
        vibrate(context, 35L)
        playTone(ToneGenerator.TONE_PROP_ACK, 90)
    }

    fun playWrong(context: Context, enabled: Boolean) {
        if (!enabled) return
        vibrate(context, 90L)
        playTone(ToneGenerator.TONE_PROP_NACK, 140)
    }

    fun playTick(context: Context, enabled: Boolean) {
        if (!enabled) return
        vibrate(context, 15L)
    }

    private fun vibrate(context: Context, ms: Long) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(ms)
                }
            }
        } catch (_: Throwable) {
            // Gracefully ignore if device has no vibrator
        }
    }

    private fun playTone(tone: Int, durationMs: Int) {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 45)
            tg.startTone(tone, durationMs)
        } catch (_: Throwable) {
            // Ignore in headless/silent environments
        }
    }
}
