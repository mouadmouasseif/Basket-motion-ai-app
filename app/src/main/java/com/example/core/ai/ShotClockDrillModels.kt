package com.example.core.ai

import java.util.Locale

/**
 * Timed & streak-target Shot-Clock drill presets for the AI Camera workout mode.
 */
enum class ShotClockPreset(
    val id: String,
    val durationSeconds: Int?,
    val targetReps: Int?,
    val recommendedMode: VisionMode,
    val defaultMoveName: String
) {
    OPEN(
        id = "open",
        durationSeconds = null,
        targetReps = null,
        recommendedMode = VisionMode.SHOOTING,
        defaultMoveName = "Jump Shot"
    ),
    CORNER_60S(
        id = "corner_60s",
        durationSeconds = 60,
        targetReps = 12,
        recommendedMode = VisionMode.SHOOTING,
        defaultMoveName = "Corner 3s"
    ),
    FREE_THROW_10(
        id = "ft_10",
        durationSeconds = null,
        targetReps = 10,
        recommendedMode = VisionMode.SHOOTING,
        defaultMoveName = "Free Throw"
    ),
    DRIBBLE_SPRINT_45S(
        id = "dribble_45s",
        durationSeconds = 45,
        targetReps = 40,
        recommendedMode = VisionMode.DRIBBLING,
        defaultMoveName = "Ball Handling"
    ),
    MOVES_BLITZ_45S(
        id = "moves_45s",
        durationSeconds = 45,
        targetReps = 8,
        recommendedMode = VisionMode.ADVANCED_MOVE,
        defaultMoveName = "Crossover"
    );

    companion object {
        fun fromId(id: String?): ShotClockPreset =
            entries.firstOrNull { it.id == id } ?: OPEN
    }
}

data class ShotClockProgress(
    val preset: ShotClockPreset,
    val remainingSeconds: Int?,
    val completedReps: Int,
    val targetReps: Int?,
    val isFinished: Boolean,
    val progressFraction: Float
)

fun computeShotClockProgress(
    preset: ShotClockPreset,
    elapsedSeconds: Int,
    completedReps: Int
): ShotClockProgress {
    val safeElapsed = elapsedSeconds.coerceAtLeast(0)
    val safeReps = completedReps.coerceAtLeast(0)
    val remaining = preset.durationSeconds?.let { (it - safeElapsed).coerceAtLeast(0) }
    val timeDone = remaining != null && remaining == 0
    val repGoalDone = preset.durationSeconds == null && preset.targetReps != null && safeReps >= preset.targetReps
    val finished = timeDone || repGoalDone

    val fraction = when {
        preset.durationSeconds != null && preset.durationSeconds > 0 ->
            (safeElapsed.toFloat() / preset.durationSeconds.toFloat()).coerceIn(0f, 1f)
        preset.targetReps != null && preset.targetReps > 0 ->
            (safeReps.toFloat() / preset.targetReps.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }

    return ShotClockProgress(
        preset = preset,
        remainingSeconds = remaining,
        completedReps = safeReps,
        targetReps = preset.targetReps,
        isFinished = finished,
        progressFraction = fraction
    )
}

fun formatShotClockTime(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
