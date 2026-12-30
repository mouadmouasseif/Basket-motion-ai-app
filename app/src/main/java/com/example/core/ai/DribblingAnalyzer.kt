package com.example.core.ai

import kotlin.math.abs
import kotlin.math.roundToInt

enum class DribbleStyle(val label: String) {
    READY("Awaiting Dribble"),
    RIGHT_HAND("Right-Hand Dribble"),
    LEFT_HAND("Left-Hand Dribble"),
    ALTERNATING("Alternating Rhythm"),
    LOW_DRIBBLE("Low Power Dribble"),
    HIGH_DRIBBLE("High Speed Dribble"),
    CROSSOVER("Crossover"),
    BETWEEN_LEGS("Between-the-Legs"),
    BEHIND_BACK("Behind-the-Back")
}

data class DribblingTelemetry(
    val detectedStyle: DribbleStyle = DribbleStyle.READY,
    val totalReps: Int = 0,
    val rightHandReps: Int = 0,
    val leftHandReps: Int = 0,
    val weakHandReps: Int = 0,
    val dominantHandReps: Int = 0,
    val preferRightHand: Boolean = true,
    val crossoverReps: Int = 0,
    val dribblesPerMinute: Int = 0,
    val dribbleHeightRatio: Float = 0f,
    val stanceRatio: Float = 1.0f,
    val controlScore: Int = 0,
    val liveCue: String = "Keep hips athletic and dribble inside frame"
)

class DribblingAnalyzer(
    private var preferRightHand: Boolean = true
) {
    private var totalReps = 0
    private var rightReps = 0
    private var leftReps = 0
    private var crossoverReps = 0

    private var prevRightY: Float? = null
    private var prevLeftY: Float? = null
    private var rightGoingDown = false
    private var leftGoingDown = false
    private var lastActiveHand: String? = null
    private var lastDribbleTimestampMs = 0L
    private val intervalBufferMs = mutableListOf<Long>()
    private var currentStyle = DribbleStyle.READY
    private var lastCrossTimestampMs = 0L

    fun setPreferRightHand(rightHand: Boolean) {
        preferRightHand = rightHand
    }

    fun reset() {
        totalReps = 0
        rightReps = 0
        leftReps = 0
        crossoverReps = 0
        prevRightY = null
        prevLeftY = null
        rightGoingDown = false
        leftGoingDown = false
        lastActiveHand = null
        lastDribbleTimestampMs = 0L
        intervalBufferMs.clear()
        currentStyle = DribbleStyle.READY
        lastCrossTimestampMs = 0L
    }

    fun processFrame(frame: PoseFrame): DribblingTelemetry {
        if (!frame.hasCoreBody) {
            return DribblingTelemetry(
                preferRightHand = preferRightHand,
                liveCue = "Step back so wrists, hips, and knees are visible"
            )
        }

        val lShoulder = frame.joint(BodyJoint.LEFT_SHOULDER)!!
        val rShoulder = frame.joint(BodyJoint.RIGHT_SHOULDER)!!
        val lHip = frame.joint(BodyJoint.LEFT_HIP)!!
        val rHip = frame.joint(BodyJoint.RIGHT_HIP)!!
        val lKnee = frame.joint(BodyJoint.LEFT_KNEE)
        val rKnee = frame.joint(BodyJoint.RIGHT_KNEE)
        val lWrist = frame.joint(BodyJoint.LEFT_WRIST)
        val rWrist = frame.joint(BodyJoint.RIGHT_WRIST)
        val lAnkle = frame.joint(BodyJoint.LEFT_ANKLE)
        val rAnkle = frame.joint(BodyJoint.RIGHT_ANKLE)

        val hipMid = PoseGeometry.midpoint(lHip, rHip)
        val shoulderWidth = PoseGeometry.distance(lShoulder, rShoulder).coerceAtLeast(0.05f)
        val kneeY = if (lKnee != null && rKnee != null) (lKnee.y + rKnee.y) / 2f else hipMid.y + 0.18f
        val stanceWidth = if (lAnkle != null && rAnkle != null) PoseGeometry.distance(lAnkle, rAnkle) else shoulderWidth
        val stanceRatio = (stanceWidth / shoulderWidth).coerceIn(0.4f, 3.0f)

        var cue = "Stay low in athletic stance"
        var detectedHeightRatio = 0.5f

        // Detect right wrist downward-then-upward bounce cycle
        if (rWrist != null && prevRightY != null) {
            val dy = rWrist.y - prevRightY!!
            if (dy > 0.015f) {
                rightGoingDown = true
            } else if (rightGoingDown && dy < -0.015f && rWrist.y > shoulderMidY(lShoulder, rShoulder)) {
                rightGoingDown = false
                val isLow = rWrist.y >= kneeY - 0.04f
                val isHigh = rWrist.y <= hipMid.y - 0.03f
                detectedHeightRatio = ((rWrist.y - hipMid.y) / (kneeY - hipMid.y).coerceAtLeast(0.05f)).coerceIn(0f, 1.5f)
                recordRep("RIGHT", frame.timestampMs, isLow, isHigh, rWrist.x < hipMid.x - 0.03f, stanceRatio)
                cue = "Right-hand snap detected (${dribblesPerMin()} BPM)"
            }
        }
        prevRightY = rWrist?.y

        // Detect left wrist downward-then-upward bounce cycle
        if (lWrist != null && prevLeftY != null) {
            val dy = lWrist.y - prevLeftY!!
            if (dy > 0.015f) {
                leftGoingDown = true
            } else if (leftGoingDown && dy < -0.015f && lWrist.y > shoulderMidY(lShoulder, rShoulder)) {
                leftGoingDown = false
                val isLow = lWrist.y >= kneeY - 0.04f
                val isHigh = lWrist.y <= hipMid.y - 0.03f
                detectedHeightRatio = ((lWrist.y - hipMid.y) / (kneeY - hipMid.y).coerceAtLeast(0.05f)).coerceIn(0f, 1.5f)
                recordRep("LEFT", frame.timestampMs, isLow, isHigh, lWrist.x > hipMid.x + 0.03f, stanceRatio)
                cue = "Left-hand snap detected (${dribblesPerMin()} BPM)"
            }
        }
        prevLeftY = lWrist?.y

        // Detect cross-body wrap / between-the-legs / behind-the-back signature
        if (lWrist != null && rWrist != null) {
            val crossedMidline = (rWrist.x < hipMid.x - shoulderWidth * 0.15f) || (lWrist.x > hipMid.x + shoulderWidth * 0.15f)
            if (crossedMidline && frame.timestampMs - lastCrossTimestampMs > 450L) {
                lastCrossTimestampMs = frame.timestampMs
                crossoverReps++
                totalReps++
                currentStyle = when {
                    stanceRatio > 1.35f -> DribbleStyle.BETWEEN_LEGS
                    abs(rWrist.z - hipMid.z) > 0.08f || abs(lWrist.z - hipMid.z) > 0.08f -> DribbleStyle.BEHIND_BACK
                    else -> DribbleStyle.CROSSOVER
                }
                cue = "${currentStyle.label} executed cleanly!"
            }
        }

        val bpm = dribblesPerMin()
        val score = if (totalReps == 0) 0 else {
            val cadenceScore = (bpm.toFloat() / 130f * 60f).coerceIn(25f, 65f)
            val balanceBonus = if (leftReps > 0 && rightReps > 0) 25f else 12f
            val crossBonus = (crossoverReps * 3f).coerceAtMost(15f)
            (cadenceScore + balanceBonus + crossBonus).roundToInt().coerceIn(40, 100)
        }
        val weakReps = if (preferRightHand) leftReps else rightReps
        val domReps = if (preferRightHand) rightReps else leftReps

        return DribblingTelemetry(
            detectedStyle = currentStyle,
            totalReps = totalReps,
            rightHandReps = rightReps,
            leftHandReps = leftReps,
            weakHandReps = weakReps,
            dominantHandReps = domReps,
            preferRightHand = preferRightHand,
            crossoverReps = crossoverReps,
            dribblesPerMinute = bpm,
            dribbleHeightRatio = detectedHeightRatio,
            stanceRatio = stanceRatio,
            controlScore = score,
            liveCue = cue
        )
    }

    private fun shoulderMidY(l: NormalizedJoint, r: NormalizedJoint): Float = (l.y + r.y) / 2f

    private fun recordRep(
        hand: String,
        timestampMs: Long,
        isLow: Boolean,
        isHigh: Boolean,
        crossedMidline: Boolean,
        stanceRatio: Float
    ) {
        totalReps++
        if (hand == "RIGHT") rightReps++ else leftReps++

        if (lastDribbleTimestampMs > 0L) {
            val delta = timestampMs - lastDribbleTimestampMs
            if (delta in 140L..2000L) {
                intervalBufferMs.add(delta)
                if (intervalBufferMs.size > 12) intervalBufferMs.removeAt(0)
            }
        }
        lastDribbleTimestampMs = timestampMs

        currentStyle = when {
            crossedMidline && stanceRatio > 1.35f -> DribbleStyle.BETWEEN_LEGS
            crossedMidline -> DribbleStyle.CROSSOVER
            lastActiveHand != null && lastActiveHand != hand -> DribbleStyle.ALTERNATING
            isLow -> DribbleStyle.LOW_DRIBBLE
            isHigh -> DribbleStyle.HIGH_DRIBBLE
            hand == "RIGHT" -> DribbleStyle.RIGHT_HAND
            else -> DribbleStyle.LEFT_HAND
        }
        lastActiveHand = hand
    }

    private fun dribblesPerMin(): Int {
        if (intervalBufferMs.isEmpty()) return 0
        val avgMs = intervalBufferMs.average().coerceAtLeast(150.0)
        return (60_000.0 / avgMs).roundToInt().coerceIn(20, 240)
    }
}
