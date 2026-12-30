package com.example.core.ai

import kotlin.math.abs
import kotlin.math.roundToInt

data class AdvancedMoveTelemetry(
    val activeMoveId: String = "crossover",
    val activeMoveName: String = "Crossover",
    val repsCompleted: Int = 0,
    val lastExecutionScore: Int = 0,
    val averageScore: Int = 0,
    val stanceRatio: Float = 1.0f,
    val torsoTiltDeg: Float = 0f,
    val criteriaMet: List<String> = emptyList(),
    val liveCue: String = "Perform the target move inside the camera frame"
)

class AdvancedMovesAnalyzer(
    private var targetMoveId: String = "crossover",
    private var preferRightHand: Boolean = true
) {
    private var reps = 0
    private val scores = mutableListOf<Int>()
    private var lastTriggerMs = 0L

    private var prevShoulderDeltaX: Float? = null
    private var prevHipCenterX: Float? = null
    private var prevHipCenterY: Float? = null
    private var spinCompressed = false
    private var euroStepDirection = 0

    private val shootingDelegate = ShootingAnalyzer(preferRightHand)
    private val dribblingDelegate = DribblingAnalyzer(preferRightHand)

    fun setPreferRightHand(rightHand: Boolean) {
        preferRightHand = rightHand
        shootingDelegate.setPreferRightHand(rightHand)
        dribblingDelegate.setPreferRightHand(rightHand)
    }

    fun setTargetMove(moveId: String) {
        targetMoveId = moveId
        reset()
    }

    fun reset() {
        reps = 0
        scores.clear()
        lastTriggerMs = 0L
        prevShoulderDeltaX = null
        prevHipCenterX = null
        prevHipCenterY = null
        spinCompressed = false
        euroStepDirection = 0
        shootingDelegate.reset()
        dribblingDelegate.reset()
    }

    fun processFrame(frame: PoseFrame): AdvancedMoveTelemetry {
        val displayName = when (targetMoveId) {
            "crossover" -> "Crossover"
            "between_the_legs" -> "Between-the-Legs"
            "behind_the_back" -> "Behind-the-Back"
            "spin_move" -> "Spin Move"
            "euro_step" -> "Euro Step"
            "step_back" -> "Step-Back"
            "fadeaway" -> "Fadeaway"
            "layup" -> "Layup"
            else -> "Jump Shot"
        }

        if (!frame.hasCoreBody) {
            return AdvancedMoveTelemetry(
                activeMoveName = displayName,
                repsCompleted = reps,
                averageScore = avgScore(),
                liveCue = "Keep full body visible for $displayName tracking"
            )
        }

        val lShoulder = frame.joint(BodyJoint.LEFT_SHOULDER)!!
        val rShoulder = frame.joint(BodyJoint.RIGHT_SHOULDER)!!
        val lHip = frame.joint(BodyJoint.LEFT_HIP)!!
        val rHip = frame.joint(BodyJoint.RIGHT_HIP)!!
        val hipMid = PoseGeometry.midpoint(lHip, rHip)
        val shoulderMid = PoseGeometry.midpoint(lShoulder, rShoulder)
        val shoulderSpan = abs(rShoulder.x - lShoulder.x)
        val shoulderWidth = PoseGeometry.distance(lShoulder, rShoulder).coerceAtLeast(0.05f)
        val lAnkle = frame.joint(BodyJoint.LEFT_ANKLE)
        val rAnkle = frame.joint(BodyJoint.RIGHT_ANKLE)
        val lKnee = frame.joint(BodyJoint.LEFT_KNEE)
        val rKnee = frame.joint(BodyJoint.RIGHT_KNEE)
        val lWrist = frame.joint(BodyJoint.LEFT_WRIST)
        val rWrist = frame.joint(BodyJoint.RIGHT_WRIST)
        val nose = frame.joint(BodyJoint.NOSE)

        val stanceRatio = if (lAnkle != null && rAnkle != null) {
            PoseGeometry.distance(lAnkle, rAnkle) / shoulderWidth
        } else 1.0f

        val met = mutableListOf<String>()
        var cue = "Execute $displayName with crisp athletic balance"

        when (targetMoveId) {
            "crossover", "between_the_legs", "behind_the_back" -> {
                val drib = dribblingDelegate.processFrame(frame)
                val expectedStyle = when (targetMoveId) {
                    "between_the_legs" -> DribbleStyle.BETWEEN_LEGS
                    "behind_the_back" -> DribbleStyle.BEHIND_BACK
                    else -> DribbleStyle.CROSSOVER
                }
                if (drib.detectedStyle == expectedStyle && drib.crossoverReps > reps) {
                    reps = drib.crossoverReps
                    val score = drib.controlScore.coerceAtLeast(75)
                    scores.add(score)
                    met.add("${expectedStyle.label} mechanics verified")
                    cue = "$displayName #$reps logged ($score/100)"
                } else {
                    if (stanceRatio > 1.3f && targetMoveId == "between_the_legs") {
                        met.add("Wide split stance achieved")
                    }
                    cue = drib.liveCue
                }
            }

            "spin_move" -> {
                val signedShoulderDelta = rShoulder.x - lShoulder.x
                if (shoulderSpan < 0.06f) {
                    spinCompressed = true
                    met.add("90° pivot shoulder seal detected")
                    cue = "Pivot sealed — finish rotation!"
                }
                if (spinCompressed && prevShoulderDeltaX != null &&
                    ((prevShoulderDeltaX!! > 0.05f && signedShoulderDelta < -0.05f) ||
                        (prevShoulderDeltaX!! < -0.05f && signedShoulderDelta > 0.05f)) &&
                    frame.timestampMs - lastTriggerMs > 800L
                ) {
                    spinCompressed = false
                    lastTriggerMs = frame.timestampMs
                    reps++
                    val score = (84 + (stanceRatio * 8f).roundToInt()).coerceIn(70, 98)
                    scores.add(score)
                    met.add("Full shoulder reversal completed")
                    cue = "Spin Move #$reps completed ($score/100)"
                }
                if (abs(signedShoulderDelta) > 0.06f) prevShoulderDeltaX = signedShoulderDelta
            }

            "euro_step" -> {
                val dx = if (prevHipCenterX != null) hipMid.x - prevHipCenterX!! else 0f
                val stepDir = when {
                    dx > 0.035f -> 1
                    dx < -0.035f -> -1
                    else -> 0
                }
                if (stepDir != 0 && euroStepDirection != 0 && stepDir != euroStepDirection &&
                    stanceRatio > 1.25f && frame.timestampMs - lastTriggerMs > 750L
                ) {
                    lastTriggerMs = frame.timestampMs
                    reps++
                    val wristsUp = (rWrist != null && rWrist.y < shoulderMid.y) || (lWrist != null && lWrist.y < shoulderMid.y)
                    val score = if (wristsUp) 92 else 82
                    scores.add(score)
                    met.add("Two-step lateral deceleration + gather")
                    cue = "Euro Step #$reps scored ($score/100)"
                    euroStepDirection = 0
                } else if (stepDir != 0) {
                    euroStepDirection = stepDir
                    cue = "Lateral step 1 tracked — counter opposite!"
                }
                prevHipCenterX = hipMid.x
            }

            "step_back" -> {
                val shot = shootingDelegate.processFrame(frame)
                val hipExpanded = stanceRatio >= 1.2f
                if (hipExpanded) met.add("Wide deceleration base")
                if (shot.shotsDetected > reps) {
                    reps = shot.shotsDetected
                    val bonus = if (hipExpanded) 5 else 0
                    val score = (shot.lastShotScore + bonus).coerceIn(0, 100)
                    scores.add(score)
                    cue = "Step-Back #$reps scored ($score/100)"
                } else {
                    cue = shot.liveCue
                }
            }

            "fadeaway" -> {
                val shot = shootingDelegate.processFrame(frame)
                val lean = PoseGeometry.torsoTiltDegrees(shoulderMid, hipMid)
                if (lean in 7f..24f) met.add("Controlled ${lean.roundToInt()}° fade lean")
                if (shot.shotsDetected > reps) {
                    reps = shot.shotsDetected
                    val bonus = if (lean in 7f..24f) 6 else -4
                    val score = (shot.lastShotScore + bonus).coerceIn(0, 100)
                    scores.add(score)
                    cue = "Fadeaway #$reps scored ($score/100)"
                } else {
                    cue = shot.liveCue
                }
            }

            "layup" -> {
                val kneeDrive = if (lKnee != null && rKnee != null) abs(lKnee.y - rKnee.y) > 0.08f else false
                val highReach = (rWrist != null && nose != null && rWrist.y < nose.y - 0.05f) ||
                    (lWrist != null && nose != null && lWrist.y < nose.y - 0.05f)
                if (kneeDrive) met.add("Asymmetric knee drive")
                if (highReach) met.add("High single-arm finish reach")
                if (kneeDrive && highReach && frame.timestampMs - lastTriggerMs > 850L) {
                    lastTriggerMs = frame.timestampMs
                    reps++
                    val score = 90
                    scores.add(score)
                    cue = "Layup #$reps verified ($score/100)"
                }
            }

            else -> {
                val shot = shootingDelegate.processFrame(frame)
                if (shot.shotsDetected > reps) {
                    reps = shot.shotsDetected
                    scores.add(shot.lastShotScore)
                }
                cue = shot.liveCue
            }
        }

        prevHipCenterY = hipMid.y
        val currentTilt = PoseGeometry.torsoTiltDegrees(shoulderMid, hipMid)
        return AdvancedMoveTelemetry(
            activeMoveId = targetMoveId,
            activeMoveName = displayName,
            repsCompleted = reps,
            lastExecutionScore = scores.lastOrNull() ?: 0,
            averageScore = avgScore(),
            stanceRatio = stanceRatio,
            torsoTiltDeg = currentTilt,
            criteriaMet = met,
            liveCue = cue
        )
    }

    private fun avgScore(): Int = if (scores.isEmpty()) 0 else scores.average().roundToInt()
}
