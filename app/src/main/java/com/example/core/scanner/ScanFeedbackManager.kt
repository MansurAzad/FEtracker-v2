package com.example.core.scanner

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class ScanFeedbackManager(context: Context) {
    private val appContext = context.applicationContext

    private val vibrator: Vibrator? by lazy {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    private var toneGenerator: ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
    }.getOrNull()

    fun emitFeedback(
        signal: ScanSignalStatus,
        soundEnabled: Boolean,
        vibrationEnabled: Boolean
    ) {
        if (vibrationEnabled) {
            vibrateForSignal(signal)
        }
        if (soundEnabled) {
            playToneForSignal(signal)
        }
    }

    private fun vibrateForSignal(signal: ScanSignalStatus) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            val pattern = when (signal) {
                ScanSignalStatus.VALID -> longArrayOf(0, 45, 40, 75)
                ScanSignalStatus.WARNING -> longArrayOf(0, 95, 70, 95)
                ScanSignalStatus.INVALID -> longArrayOf(0, 120, 60, 120, 60, 160)
            }
            val amplitudes = when (signal) {
                ScanSignalStatus.VALID -> intArrayOf(0, 200, 0, 255)
                ScanSignalStatus.WARNING -> intArrayOf(0, 220, 0, 220)
                ScanSignalStatus.INVALID -> intArrayOf(0, 255, 0, 255, 0, 255)
            }
            if (vib.hasAmplitudeControl()) {
                vib.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, -1))
            } else {
                vib.vibrate(VibrationEffect.createWaveform(pattern, -1))
            }
        }
    }

    private fun playToneForSignal(signal: ScanSignalStatus) {
        runCatching {
            val tg = toneGenerator ?: ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90).also {
                toneGenerator = it
            }
            when (signal) {
                ScanSignalStatus.VALID -> tg.startTone(ToneGenerator.TONE_PROP_ACK, 150)
                ScanSignalStatus.WARNING -> tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 240)
                ScanSignalStatus.INVALID -> tg.startTone(ToneGenerator.TONE_SUP_ERROR, 320)
            }
        }
    }

    fun release() {
        runCatching {
            toneGenerator?.release()
            toneGenerator = null
        }
    }
}
