package com.example.core.ai

import com.example.domain.model.TrainingSession

enum class VisionMode(val title: String) {
    SHOOTING("Shooting"),
    DRIBBLING("Dribbling"),
    ADVANCED_MOVE("Advanced Move")
}

data class VisionLiveState(
    val mode: VisionMode = VisionMode.SHOOTING,
    val focusMove: String = "Jump Shot",
    val preferRightHand: Boolean = true,
    val personDetected: Boolean = false,
    val poseConfidence: Float = 0f,
    val currentFrame: PoseFrame? = null,
    val shooting: ShootingTelemetry = ShootingTelemetry(),
    val dribbling: DribblingTelemetry = DribblingTelemetry(),
    val advancedMove: AdvancedMoveTelemetry = AdvancedMoveTelemetry(),
    val elapsedSeconds: Int = 0,
    val fpsEstimate: Int = 0
)

class MovementAnalysisEngine(
    private var preferRightHand: Boolean = true
) {
    val shootingAnalyzer = ShootingAnalyzer(preferRightHand)
    val dribblingAnalyzer = DribblingAnalyzer(preferRightHand)
    val advancedMovesAnalyzer = AdvancedMovesAnalyzer("crossover", preferRightHand)

    private var mode = VisionMode.SHOOTING
    private var focusMove = "Jump Shot"
    private var startTimeMs = 0L
    private var frameCount = 0

    fun setPreferRightHand(rightHand: Boolean) {
        preferRightHand = rightHand
        shootingAnalyzer.setPreferRightHand(rightHand)
        dribblingAnalyzer.setPreferRightHand(rightHand)
        advancedMovesAnalyzer.setPreferRightHand(rightHand)
    }

    fun isRightHanded(): Boolean = preferRightHand

    fun configure(newMode: VisionMode, moveName: String) {
        mode = newMode
        focusMove = moveName
        reset()
        val moveId = moveName.lowercase().replace(" ", "_").replace("-", "_")
        advancedMovesAnalyzer.setTargetMove(moveId)
    }

    fun reset() {
        startTimeMs = 0L
        frameCount = 0
        shootingAnalyzer.reset()
        dribblingAnalyzer.reset()
        advancedMovesAnalyzer.reset()
    }

    fun onPoseFrame(frame: PoseFrame): VisionLiveState {
        if (startTimeMs == 0L) startTimeMs = frame.timestampMs
        frameCount++
        val elapsedSec = ((frame.timestampMs - startTimeMs) / 1000L).toInt().coerceAtLeast(0)
        val fps = if (elapsedSec > 0) (frameCount / elapsedSec).coerceIn(1, 60) else frameCount

        val shootingState = if (mode == VisionMode.SHOOTING) shootingAnalyzer.processFrame(frame) else ShootingTelemetry()
        val dribblingState = if (mode == VisionMode.DRIBBLING) dribblingAnalyzer.processFrame(frame) else DribblingTelemetry(preferRightHand = preferRightHand)
        val moveState = if (mode == VisionMode.ADVANCED_MOVE) advancedMovesAnalyzer.processFrame(frame) else AdvancedMoveTelemetry(activeMoveName = focusMove)

        return VisionLiveState(
            mode = mode,
            focusMove = focusMove,
            preferRightHand = preferRightHand,
            personDetected = frame.hasCoreBody,
            poseConfidence = frame.averageConfidence,
            currentFrame = frame,
            shooting = shootingState,
            dribbling = dribblingState,
            advancedMove = moveState,
            elapsedSeconds = elapsedSec,
            fpsEstimate = fps
        )
    }

    fun buildSessionRecord(userId: String, state: VisionLiveState): TrainingSession {
        val weakHandLabel = if (state.preferRightHand) "left" else "right"
        return when (state.mode) {
            VisionMode.SHOOTING -> TrainingSession(
                userId = userId,
                moduleType = "SHOOTING",
                moveName = state.focusMove,
                durationSeconds = state.elapsedSeconds.toLong().coerceAtLeast(1L),
                repetitions = state.shooting.shotsDetected.toLong(),
                overallScore = state.shooting.averageScore.toLong(),
                balanceScore = state.shooting.balanceScore.toLong(),
                kneeScore = state.shooting.kneeScore.toLong(),
                elbowScore = state.shooting.elbowScore.toLong(),
                releaseScore = state.shooting.releaseScore.toLong(),
                followThroughScore = state.shooting.followThroughScore.toLong(),
                feedbackSummary = state.shooting.liveCue,
                strengths = state.shooting.strengths.take(10),
                improvements = state.shooting.improvements.take(10),
                modelVersion = "mlkit-pose-18.0"
            )

            VisionMode.DRIBBLING -> TrainingSession(
                userId = userId,
                moduleType = "DRIBBLING",
                moveName = state.dribbling.detectedStyle.label,
                durationSeconds = state.elapsedSeconds.toLong().coerceAtLeast(1L),
                repetitions = state.dribbling.totalReps.toLong(),
                overallScore = state.dribbling.controlScore.toLong(),
                balanceScore = state.dribbling.controlScore.toLong(),
                feedbackSummary = "${state.dribbling.liveCue} | Pace: ${state.dribbling.dribblesPerMinute} BPM",
                strengths = listOfNotNull(
                    if (state.dribbling.leftHandReps > 0 && state.dribbling.rightHandReps > 0) "Balanced two-hand dribble distribution" else null,
                    if (state.dribbling.crossoverReps > 0) "${state.dribbling.crossoverReps} crossovers tracked" else null
                ),
                improvements = listOfNotNull(
                    if (state.dribbling.weakHandReps == 0) "Include weak-$weakHandLabel dribble reps" else null,
                    if (state.dribbling.dribblesPerMinute < 90) "Push dribble pound tempo above 90 BPM" else null
                ),
                modelVersion = "mlkit-pose-18.0"
            )

            VisionMode.ADVANCED_MOVE -> TrainingSession(
                userId = userId,
                moduleType = "ADVANCED_MOVE",
                moveName = state.advancedMove.activeMoveName,
                durationSeconds = state.elapsedSeconds.toLong().coerceAtLeast(1L),
                repetitions = state.advancedMove.repsCompleted.toLong(),
                overallScore = state.advancedMove.averageScore.toLong(),
                feedbackSummary = state.advancedMove.liveCue,
                strengths = state.advancedMove.criteriaMet.take(10),
                improvements = emptyList(),
                modelVersion = "mlkit-pose-18.0"
            )
        }
    }
}
