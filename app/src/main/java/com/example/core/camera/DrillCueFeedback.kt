package com.example.core.camera

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

enum class RepCueEvent {
    NONE,
    STANDARD_REP,
    MILESTONE_REP
}

/**
 * Determines which tactile/audio cue should fire when rep count updates.
 * Every 10th rep triggers a distinct milestone cue so athletes can track sets eyes-free.
 */
fun classifyRepCueEvent(previousReps: Int, currentReps: Int): RepCueEvent {
    if (currentReps <= previousReps || currentReps <= 0) return RepCueEvent.NONE
    return if (currentReps % 10 == 0 || (previousReps / 10) < (currentReps / 10)) {
        RepCueEvent.MILESTONE_REP
    } else {
        RepCueEvent.STANDARD_REP
    }
}

class DrillCueFeedbackController(context: Context) {
    private val appContext = context.applicationContext

    private val vibrator: Vibrator? by lazy {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    private var toneGenerator: ToneGenerator? = null
    private var lastCueTimestampMs: Long = 0L

    private fun ensureToneGenerator(): ToneGenerator? {
        if (toneGenerator == null) {
            toneGenerator = runCatching {
                ToneGenerator(AudioManager.STREAM_MUSIC, 88)
            }.getOrNull()
        }
        return toneGenerator
    }

    fun triggerRepCue(
        event: RepCueEvent,
        hapticsEnabled: Boolean,
        audioEnabled: Boolean
    ) {
        if (event == RepCueEvent.NONE) return
        val now = SystemClock.elapsedRealtime()
        // Prevent rapid stacked tones/buzzes during high-BPM dribble bursts
        val minCooldownMs = if (event == RepCueEvent.MILESTONE_REP) 60L else 120L
        if (now - lastCueTimestampMs < minCooldownMs) return
        lastCueTimestampMs = now

        when (event) {
            RepCueEvent.STANDARD_REP -> {
                if (hapticsEnabled) vibrateSingle(durationMs = 45L, amplitude = VibrationEffect.DEFAULT_AMPLITUDE)
                if (audioEnabled) playTone(ToneGenerator.TONE_PROP_BEEP, durationMs = 90)
            }
            RepCueEvent.MILESTONE_REP -> {
                if (hapticsEnabled) vibrateWaveform(longArrayOf(0L, 60L, 70L, 95L))
                if (audioEnabled) playTone(ToneGenerator.TONE_PROP_BEEP2, durationMs = 190)
            }
            RepCueEvent.NONE -> Unit
        }
    }

    fun triggerSessionSaved(hapticsEnabled: Boolean, audioEnabled: Boolean) {
        if (hapticsEnabled) vibrateSingle(durationMs = 95L, amplitude = VibrationEffect.DEFAULT_AMPLITUDE)
        if (audioEnabled) playTone(ToneGenerator.TONE_PROP_ACK, durationMs = 200)
    }

    fun triggerClockTick(hapticsEnabled: Boolean, audioEnabled: Boolean) {
        if (hapticsEnabled) vibrateSingle(durationMs = 30L, amplitude = VibrationEffect.DEFAULT_AMPLITUDE)
        if (audioEnabled) playTone(ToneGenerator.TONE_PROP_BEEP, durationMs = 70)
    }

    fun triggerClockBuzzer(hapticsEnabled: Boolean, audioEnabled: Boolean) {
        if (hapticsEnabled) vibrateWaveform(longArrayOf(0L, 120L, 80L, 180L))
        if (audioEnabled) playTone(ToneGenerator.TONE_PROP_BEEP2, durationMs = 420)
    }

    fun triggerRestTimerComplete(hapticsEnabled: Boolean, audioEnabled: Boolean) {
        if (hapticsEnabled) vibrateWaveform(longArrayOf(0L, 80L, 60L, 120L))
        if (audioEnabled) playTone(ToneGenerator.TONE_PROP_ACK, durationMs = 260)
    }

    fun triggerReset(hapticsEnabled: Boolean) {
        lastCueTimestampMs = 0L
        if (hapticsEnabled) vibrateSingle(durationMs = 25L, amplitude = VibrationEffect.DEFAULT_AMPLITUDE)
    }

    private fun vibrateSingle(durationMs: Long, amplitude: Int) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        }
    }

    private fun vibrateWaveform(timings: LongArray) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(timings, -1))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(timings, -1)
            }
        }
    }

    private fun playTone(toneType: Int, durationMs: Int) {
        runCatching {
            ensureToneGenerator()?.startTone(toneType, durationMs)
        }
    }

    fun release() {
        runCatching {
            toneGenerator?.release()
        }
        toneGenerator = null
    }
}
