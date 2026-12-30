package com.example.core.ai

import kotlin.math.abs
import kotlin.math.roundToInt

enum class ShootingPhase {
    IDLE,
    PREPARATION,
    LOADING,
    RELEASE,
    FOLLOW_THROUGH
}

data class ShootingTelemetry(
    val phase: ShootingPhase = ShootingPhase.IDLE,
    val shotsDetected: Int = 0,
    val lastShotScore: Int = 0,
    val averageScore: Int = 0,
    val balanceScore: Int = 0,
    val kneeScore: Int = 0,
    val elbowScore: Int = 0,
    val releaseScore: Int = 0,
    val followThroughScore: Int = 0,
    val kneeAngleDeg: Float = 0f,
    val elbowAngleDeg: Float = 0f,
    val torsoTiltDeg: Float = 0f,
    val liveCue: String = "Step into frame with full body visible",
    val strengths: List<String> = emptyList(),
    val improvements: List<String> = emptyList()
)

class ShootingAnalyzer(
    private var preferRightHand: Boolean = true
) {
    private var phase = ShootingPhase.IDLE
    private var shotsCount = 0
    private val shotScores = mutableListOf<Int>()
    private val balanceHistory = mutableListOf<Int>()
    private val kneeHistory = mutableListOf<Int>()
    private val elbowHistory = mutableListOf<Int>()
    private val releaseHistory = mutableListOf<Int>()
    private val followThroughHistory = mutableListOf<Int>()

    private var minKneeAngleInCycle = 180f
    private var bestLoadElbowAngle = 0f
    private var peakElbowExtension = 0f
    private var releaseStartMs = 0L
    private var followThroughFrames = 0

    fun setPreferRightHand(rightHand: Boolean) {
        if (preferRightHand != rightHand) {
            preferRightHand = rightHand
            phase = ShootingPhase.IDLE
        }
    }

    fun isRightHanded(): Boolean = preferRightHand

    fun reset() {
        phase = ShootingPhase.IDLE
        shotsCount = 0
        shotScores.clear()
        balanceHistory.clear()
        kneeHistory.clear()
        elbowHistory.clear()
        releaseHistory.clear()
        followThroughHistory.clear()
        minKneeAngleInCycle = 180f
        bestLoadElbowAngle = 0f
        peakElbowExtension = 0f
        releaseStartMs = 0L
        followThroughFrames = 0
    }

    fun processFrame(frame: PoseFrame): ShootingTelemetry {
        if (!frame.hasCoreBody) {
            return buildTelemetry("Position shoulders, hips, and legs in camera view")
        }

        val lShoulder = frame.joint(BodyJoint.LEFT_SHOULDER)!!
        val rShoulder = frame.joint(BodyJoint.RIGHT_SHOULDER)!!
        val lHip = frame.joint(BodyJoint.LEFT_HIP)!!
        val rHip = frame.joint(BodyJoint.RIGHT_HIP)!!
        val shoulderMid = PoseGeometry.midpoint(lShoulder, rShoulder)
        val hipMid = PoseGeometry.midpoint(lHip, rHip)

        val shoulder = if (preferRightHand) rShoulder else lShoulder
        val elbow = frame.joint(if (preferRightHand) BodyJoint.RIGHT_ELBOW else BodyJoint.LEFT_ELBOW)
        val wrist = frame.joint(if (preferRightHand) BodyJoint.RIGHT_WRIST else BodyJoint.LEFT_WRIST)
        val hip = if (preferRightHand) rHip else lHip
        val knee = frame.joint(if (preferRightHand) BodyJoint.RIGHT_KNEE else BodyJoint.LEFT_KNEE)
        val ankle = frame.joint(if (preferRightHand) BodyJoint.RIGHT_ANKLE else BodyJoint.LEFT_ANKLE)
        val lAnkle = frame.joint(BodyJoint.LEFT_ANKLE)
        val rAnkle = frame.joint(BodyJoint.RIGHT_ANKLE)
        val nose = frame.joint(BodyJoint.NOSE)

        if (elbow == null || wrist == null) {
            return buildTelemetry("Keep your shooting arm visible to evaluate release")
        }

        val elbowAngle = PoseGeometry.angleDegrees(shoulder, elbow, wrist)
        val kneeAngle = if (knee != null && ankle != null) {
            PoseGeometry.angleDegrees(hip, knee, ankle)
        } else 165f
        val torsoTilt = PoseGeometry.torsoTiltDegrees(shoulderMid, hipMid)

        val shoulderWidth = PoseGeometry.distance(lShoulder, rShoulder).coerceAtLeast(0.05f)
        val stanceWidth = if (lAnkle != null && rAnkle != null) {
            PoseGeometry.distance(lAnkle, rAnkle)
        } else shoulderWidth
        val stanceRatio = stanceWidth / shoulderWidth

        // Evaluate instantaneous balance (feet base + upright torso)
        val tiltPenalty = (torsoTilt * 2.5f).coerceIn(0f, 45f)
        val stancePenalty = (abs(stanceRatio - 1.15f) * 35f).coerceIn(0f, 35f)
        val instBalance = (100f - tiltPenalty - stancePenalty).roundToInt().coerceIn(25, 100)

        val wristAboveShoulder = wrist.y < shoulder.y - 0.04f
        val wristAboveHead = nose != null && wrist.y < nose.y - 0.03f
        val isKneeLoaded = kneeAngle in 95f..152f

        var cue = "Balanced triple-threat stance ready"

        when (phase) {
            ShootingPhase.IDLE -> {
                if (wrist.y < hip.y && elbowAngle < 145f) {
                    phase = ShootingPhase.PREPARATION
                    minKneeAngleInCycle = kneeAngle
                    bestLoadElbowAngle = elbowAngle
                    peakElbowExtension = elbowAngle
                    followThroughFrames = 0
                    cue = "Shot pocket detected — load knees symmetrically"
                }
            }

            ShootingPhase.PREPARATION -> {
                minKneeAngleInCycle = minOf(minKneeAngleInCycle, kneeAngle)
                if (elbowAngle in 70f..125f) {
                    bestLoadElbowAngle = elbowAngle
                }
                if (isKneeLoaded || (wristAboveShoulder && elbowAngle < 135f)) {
                    phase = ShootingPhase.LOADING
                    cue = "Good load (${kneeAngle.roundToInt()}° knee) — rise vertically"
                } else if (wrist.y > hip.y + 0.05f) {
                    phase = ShootingPhase.IDLE
                }
            }

            ShootingPhase.LOADING -> {
                minKneeAngleInCycle = minOf(minKneeAngleInCycle, kneeAngle)
                if (elbowAngle in 70f..125f) bestLoadElbowAngle = elbowAngle
                if (wristAboveHead && elbowAngle >= 145f) {
                    phase = ShootingPhase.RELEASE
                    releaseStartMs = frame.timestampMs
                    peakElbowExtension = elbowAngle
                    followThroughFrames = 1
                    cue = "High release! Hold follow-through"
                } else if (wrist.y > hip.y + 0.08f) {
                    phase = ShootingPhase.IDLE
                }
            }

            ShootingPhase.RELEASE -> {
                peakElbowExtension = maxOf(peakElbowExtension, elbowAngle)
                if (wristAboveHead && elbowAngle >= 145f) {
                    followThroughFrames++
                    if (followThroughFrames >= 2 || frame.timestampMs - releaseStartMs >= 160L) {
                        phase = ShootingPhase.FOLLOW_THROUGH
                    }
                    cue = "Holding follow-through…"
                } else {
                    finalizeShot(instBalance)
                    phase = ShootingPhase.IDLE
                    cue = "Shot #${shotsCount} scored (${shotScores.lastOrNull() ?: 0}/100)"
                }
            }

            ShootingPhase.FOLLOW_THROUGH -> {
                peakElbowExtension = maxOf(peakElbowExtension, elbowAngle)
                if (wristAboveShoulder && elbowAngle >= 135f) {
                    followThroughFrames++
                    cue = "Clean follow-through locked"
                } else {
                    finalizeShot(instBalance)
                    phase = ShootingPhase.IDLE
                    cue = "Shot #${shotsCount} scored (${shotScores.lastOrNull() ?: 0}/100)"
                }
            }
        }

        return buildTelemetry(
            cue = cue,
            kneeAngle = kneeAngle,
            elbowAngle = elbowAngle,
            torsoTilt = torsoTilt
        )
    }

    private fun finalizeShot(instBalance: Int) {
        shotsCount++

        // Knee score: ideal loading around 115-135 degrees
        val kneeDiff = abs(minKneeAngleInCycle - 124f)
        val kneeScore = (100f - kneeDiff * 1.3f).roundToInt().coerceIn(35, 100)

        // Elbow score: ideal pocket around 88-102 degrees
        val refElbow = if (bestLoadElbowAngle > 0f) bestLoadElbowAngle else 95f
        val elbowDiff = abs(refElbow - 94f)
        val elbowScore = (100f - elbowDiff * 1.4f).roundToInt().coerceIn(40, 100)

        // Release extension: ideal >= 160 degrees
        val releaseScore = when {
            peakElbowExtension >= 164f -> 96
            peakElbowExtension >= 152f -> 86
            peakElbowExtension >= 140f -> 74
            else -> 58
        }

        // Follow-through hold duration
        val followScore = when {
            followThroughFrames >= 5 -> 95
            followThroughFrames >= 3 -> 85
            followThroughFrames >= 2 -> 75
            else -> 60
        }

        val total = ((instBalance * 0.2f) + (kneeScore * 0.2f) + (elbowScore * 0.2f) +
            (releaseScore * 0.25f) + (followScore * 0.15f)).roundToInt().coerceIn(0, 100)

        balanceHistory.add(instBalance)
        kneeHistory.add(kneeScore)
        elbowHistory.add(elbowScore)
        releaseHistory.add(releaseScore)
        followThroughHistory.add(followScore)
        shotScores.add(total)
    }

    private fun buildTelemetry(
        cue: String,
        kneeAngle: Float = 0f,
        elbowAngle: Float = 0f,
        torsoTilt: Float = 0f
    ): ShootingTelemetry {
        val avg = if (shotScores.isEmpty()) 0 else shotScores.average().roundToInt()
        val bal = if (balanceHistory.isEmpty()) 0 else balanceHistory.average().roundToInt()
        val knee = if (kneeHistory.isEmpty()) 0 else kneeHistory.average().roundToInt()
        val elb = if (elbowHistory.isEmpty()) 0 else elbowHistory.average().roundToInt()
        val rel = if (releaseHistory.isEmpty()) 0 else releaseHistory.average().roundToInt()
        val fol = if (followThroughHistory.isEmpty()) 0 else followThroughHistory.average().roundToInt()

        val strengths = mutableListOf<String>()
        val improvements = mutableListOf<String>()
        if (shotsCount > 0) {
            if (bal >= 82) strengths.add("Stable base & vertical torso alignment") else improvements.add("Square feet shoulder-width and minimize lateral lean")
            if (knee >= 82) strengths.add("Consistent lower-body knee load") else improvements.add("Bend knees closer to 120°–130° before rising")
            if (elb >= 82) strengths.add("Compact 90° shooting elbow alignment") else improvements.add("Tuck shooting elbow closer to 90° in shot pocket")
            if (rel >= 85) strengths.add("High full-arm release extension") else improvements.add("Extend elbow fully above eye level at release")
            if (fol >= 80) strengths.add("Disciplined follow-through hold") else improvements.add("Hold wrist gooseneck follow-through 0.5s longer")
        }

        return ShootingTelemetry(
            phase = phase,
            shotsDetected = shotsCount,
            lastShotScore = shotScores.lastOrNull() ?: 0,
            averageScore = avg,
            balanceScore = bal,
            kneeScore = knee,
            elbowScore = elb,
            releaseScore = rel,
            followThroughScore = fol,
            kneeAngleDeg = kneeAngle,
            elbowAngleDeg = elbowAngle,
            torsoTiltDeg = torsoTilt,
            liveCue = cue,
            strengths = strengths,
            improvements = improvements
        )
    }
}
