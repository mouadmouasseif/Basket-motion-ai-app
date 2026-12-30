package com.example.core.ai

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.atan2

@Serializable
data class SerializableJoint(
    val x: Float,
    val y: Float,
    val z: Float = 0f,
    val confidence: Float = 1f
)

@Serializable
data class RecordedPoseFrame(
    val timestampMs: Long,
    val joints: Map<String, SerializableJoint>,
    val elbowAngleDeg: Float = 0f,
    val wristSnapDeg: Float = 0f,
    val kneeAngleDeg: Float = 0f,
    val hasIndexLandmark: Boolean = false,
    val phase: String = ShootingPhase.IDLE.name,
    val wristSnapDetected: Boolean = false,
    val stanceRatio: Float = 1.0f,
    val dribbleHeightRatio: Float = 0.5f
) {
    fun toPoseFrame(): PoseFrame {
        val converted = buildMap<BodyJoint, NormalizedJoint> {
            for ((key, value) in joints) {
                val joint = runCatching { BodyJoint.valueOf(key) }.getOrNull() ?: continue
                put(
                    joint,
                    NormalizedJoint(
                        x = value.x,
                        y = value.y,
                        z = value.z,
                        confidence = value.confidence
                    )
                )
            }
        }
        return PoseFrame(timestampMs = timestampMs, joints = converted)
    }
}

@Serializable
data class RecordedSessionReplay(
    val sessionId: String,
    val moduleType: String = "SHOOTING",
    val moveName: String = "Jump Shot",
    val recordedAtMs: Long = 0L,
    val preferRightHand: Boolean = true,
    val totalDurationMs: Long = 0L,
    val frames: List<RecordedPoseFrame> = emptyList()
)

enum class AngleFeedbackZone {
    OPTIMAL,
    ACCEPTABLE,
    NEEDS_ADJUSTMENT
}

data class KeyPhaseMarkers(
    val pocketIndex: Int? = null,
    val releaseIndex: Int? = null,
    val followThroughIndex: Int? = null,
    val peakWristSnapIndex: Int? = null,
    val wideStanceIndex: Int? = null,
    val lowestDribbleIndex: Int? = null
)

/**
 * Computes wrist snap flexion angle:
 * - When an index finger landmark is available, computes the true 3-point angle
 *   (elbow -> wrist -> index). ~180° is flat/straight; ~115°–148° indicates a crisp gooseneck snap.
 * - Otherwise computes forearm tilt relative to vertical downward so frames without finger
 *   tracking still expose a meaningful release-extension readout.
 */
fun computeWristSnapAngle(
    elbow: NormalizedJoint,
    wrist: NormalizedJoint,
    indexFinger: NormalizedJoint?
): Pair<Float, Boolean> {
    if (indexFinger != null) {
        return PoseGeometry.angleDegrees(elbow, wrist, indexFinger) to true
    }
    val dx = wrist.x - elbow.x
    val dy = elbow.y - wrist.y // positive when wrist is above elbow
    val tiltFromUp = Math.toDegrees(atan2(abs(dx).toDouble(), dy.coerceAtLeast(0.001f).toDouble())).toFloat()
    return (180f - tiltFromUp.coerceIn(0f, 180f)) to false
}

fun classifyElbowAngle(angleDeg: Float, phase: String): AngleFeedbackZone {
    if (angleDeg <= 0f) return AngleFeedbackZone.NEEDS_ADJUSTMENT
    return when (phase) {
        ShootingPhase.PREPARATION.name, ShootingPhase.LOADING.name -> when {
            angleDeg in 84f..106f -> AngleFeedbackZone.OPTIMAL
            angleDeg in 72f..120f -> AngleFeedbackZone.ACCEPTABLE
            else -> AngleFeedbackZone.NEEDS_ADJUSTMENT
        }
        ShootingPhase.RELEASE.name, ShootingPhase.FOLLOW_THROUGH.name -> when {
            angleDeg >= 158f -> AngleFeedbackZone.OPTIMAL
            angleDeg >= 145f -> AngleFeedbackZone.ACCEPTABLE
            else -> AngleFeedbackZone.NEEDS_ADJUSTMENT
        }
        else -> when {
            angleDeg in 85f..165f -> AngleFeedbackZone.ACCEPTABLE
            else -> AngleFeedbackZone.NEEDS_ADJUSTMENT
        }
    }
}

fun classifyWristSnap(
    wristSnapDeg: Float,
    phase: String,
    hasIndexLandmark: Boolean
): AngleFeedbackZone {
    if (wristSnapDeg <= 0f) return AngleFeedbackZone.NEEDS_ADJUSTMENT
    return if (hasIndexLandmark) {
        when (phase) {
            ShootingPhase.RELEASE.name, ShootingPhase.FOLLOW_THROUGH.name -> when {
                wristSnapDeg in 105f..148f -> AngleFeedbackZone.OPTIMAL
                wristSnapDeg in 90f..162f -> AngleFeedbackZone.ACCEPTABLE
                else -> AngleFeedbackZone.NEEDS_ADJUSTMENT
            }
            else -> when {
                wristSnapDeg >= 145f -> AngleFeedbackZone.ACCEPTABLE
                else -> AngleFeedbackZone.NEEDS_ADJUSTMENT
            }
        }
    } else {
        // Forearm verticality fallback
        when (phase) {
            ShootingPhase.RELEASE.name, ShootingPhase.FOLLOW_THROUGH.name -> when {
                wristSnapDeg >= 155f -> AngleFeedbackZone.OPTIMAL
                wristSnapDeg >= 140f -> AngleFeedbackZone.ACCEPTABLE
                else -> AngleFeedbackZone.NEEDS_ADJUSTMENT
            }
            else -> AngleFeedbackZone.ACCEPTABLE
        }
    }
}

fun classifyStanceRatio(stanceRatio: Float): AngleFeedbackZone = when {
    stanceRatio >= 1.15f -> AngleFeedbackZone.OPTIMAL
    stanceRatio >= 0.92f -> AngleFeedbackZone.ACCEPTABLE
    else -> AngleFeedbackZone.NEEDS_ADJUSTMENT
}

fun classifyKneeFlexion(kneeAngleDeg: Float): AngleFeedbackZone = when {
    kneeAngleDeg <= 0f -> AngleFeedbackZone.NEEDS_ADJUSTMENT
    kneeAngleDeg in 108f..142f -> AngleFeedbackZone.OPTIMAL
    kneeAngleDeg in 90f..158f -> AngleFeedbackZone.ACCEPTABLE
    else -> AngleFeedbackZone.NEEDS_ADJUSTMENT
}

fun buildRecordedPoseFrame(
    frame: PoseFrame,
    startTimeMs: Long,
    preferRightHand: Boolean,
    phase: ShootingPhase,
    stanceRatioOverride: Float? = null,
    dribbleHeightOverride: Float? = null
): RecordedPoseFrame {
    val shoulder = frame.joint(if (preferRightHand) BodyJoint.RIGHT_SHOULDER else BodyJoint.LEFT_SHOULDER, 0.3f)
    val elbow = frame.joint(if (preferRightHand) BodyJoint.RIGHT_ELBOW else BodyJoint.LEFT_ELBOW, 0.3f)
    val wrist = frame.joint(if (preferRightHand) BodyJoint.RIGHT_WRIST else BodyJoint.LEFT_WRIST, 0.3f)
    val index = frame.joint(if (preferRightHand) BodyJoint.RIGHT_INDEX else BodyJoint.LEFT_INDEX, 0.3f)
    val hip = frame.joint(if (preferRightHand) BodyJoint.RIGHT_HIP else BodyJoint.LEFT_HIP, 0.3f)
    val knee = frame.joint(if (preferRightHand) BodyJoint.RIGHT_KNEE else BodyJoint.LEFT_KNEE, 0.3f)
    val ankle = frame.joint(if (preferRightHand) BodyJoint.RIGHT_ANKLE else BodyJoint.LEFT_ANKLE, 0.3f)

    val lShoulder = frame.joint(BodyJoint.LEFT_SHOULDER, 0.25f)
    val rShoulder = frame.joint(BodyJoint.RIGHT_SHOULDER, 0.25f)
    val lAnkle = frame.joint(BodyJoint.LEFT_ANKLE, 0.25f)
    val rAnkle = frame.joint(BodyJoint.RIGHT_ANKLE, 0.25f)
    val lHip = frame.joint(BodyJoint.LEFT_HIP, 0.25f)
    val rHip = frame.joint(BodyJoint.RIGHT_HIP, 0.25f)
    val lKnee = frame.joint(BodyJoint.LEFT_KNEE, 0.25f)
    val rKnee = frame.joint(BodyJoint.RIGHT_KNEE, 0.25f)

    val computedStanceRatio = stanceRatioOverride ?: if (lShoulder != null && rShoulder != null && lAnkle != null && rAnkle != null) {
        val sw = PoseGeometry.distance(lShoulder, rShoulder).coerceAtLeast(0.05f)
        (PoseGeometry.distance(lAnkle, rAnkle) / sw).coerceIn(0.4f, 3.0f)
    } else 1.0f

    val computedDribbleHeight = dribbleHeightOverride ?: if (wrist != null && lHip != null && rHip != null) {
        val hipMidY = (lHip.y + rHip.y) / 2f
        val kneeY = if (lKnee != null && rKnee != null) (lKnee.y + rKnee.y) / 2f else hipMidY + 0.18f
        ((wrist.y - hipMidY) / (kneeY - hipMidY).coerceAtLeast(0.05f)).coerceIn(0f, 1.5f)
    } else 0.5f

    val elbowAngle = if (shoulder != null && elbow != null && wrist != null) {
        PoseGeometry.angleDegrees(shoulder, elbow, wrist)
    } else 0f

    val kneeAngle = if (hip != null && knee != null && ankle != null) {
        PoseGeometry.angleDegrees(hip, knee, ankle)
    } else 0f

    val (wristSnap, hasIndex) = if (elbow != null && wrist != null) {
        computeWristSnapAngle(elbow, wrist, index)
    } else 0f to false

    val snapDetected = (phase == ShootingPhase.RELEASE || phase == ShootingPhase.FOLLOW_THROUGH) &&
        classifyWristSnap(wristSnap, phase.name, hasIndex) == AngleFeedbackZone.OPTIMAL

    val serializedJoints = frame.joints.mapKeys { it.key.name }.mapValues { (_, j) ->
        SerializableJoint(x = j.x, y = j.y, z = j.z, confidence = j.confidence)
    }

    return RecordedPoseFrame(
        timestampMs = (frame.timestampMs - startTimeMs).coerceAtLeast(0L),
        joints = serializedJoints,
        elbowAngleDeg = elbowAngle,
        wristSnapDeg = wristSnap,
        kneeAngleDeg = kneeAngle,
        hasIndexLandmark = hasIndex,
        phase = phase.name,
        wristSnapDetected = snapDetected,
        stanceRatio = computedStanceRatio,
        dribbleHeightRatio = computedDribbleHeight
    )
}

/**
 * Finds key shooting & dribbling/move biomechanics phase markers so users can jump straight to
 * their shot pocket, peak release extension, sharpest wrist snap, wide deceleration base, or low dribble.
 */
fun findKeyPhaseMarkers(frames: List<RecordedPoseFrame>): KeyPhaseMarkers {
    if (frames.isEmpty()) return KeyPhaseMarkers()

    val pocketIndex = frames.withIndex()
        .filter { it.value.phase == ShootingPhase.LOADING.name || it.value.phase == ShootingPhase.PREPARATION.name }
        .minByOrNull { abs(it.value.elbowAngleDeg - 92f) }
        ?.index

    val releaseIndex = frames.withIndex()
        .filter { it.value.phase == ShootingPhase.RELEASE.name }
        .maxByOrNull { it.value.elbowAngleDeg }
        ?.index
        ?: frames.withIndex().maxByOrNull { it.value.elbowAngleDeg }?.index

    val followThroughIndex = frames.withIndex()
        .firstOrNull { it.value.phase == ShootingPhase.FOLLOW_THROUGH.name }
        ?.index

    val peakWristSnapIndex = frames.withIndex()
        .filter { it.value.wristSnapDeg > 0f }
        .let { candidates ->
            val withIndex = candidates.filter { it.value.hasIndexLandmark }
            if (withIndex.isNotEmpty()) {
                withIndex.minByOrNull { it.value.wristSnapDeg }?.index
            } else {
                candidates.maxByOrNull { it.value.wristSnapDeg }?.index
            }
        }

    val wideStanceIndex = frames.withIndex()
        .maxByOrNull { it.value.stanceRatio }
        ?.takeIf { it.value.stanceRatio > 1.05f }
        ?.index

    val lowestDribbleIndex = frames.withIndex()
        .maxByOrNull { it.value.dribbleHeightRatio }
        ?.index

    return KeyPhaseMarkers(
        pocketIndex = pocketIndex,
        releaseIndex = releaseIndex,
        followThroughIndex = followThroughIndex,
        peakWristSnapIndex = peakWristSnapIndex,
        wideStanceIndex = wideStanceIndex,
        lowestDribbleIndex = lowestDribbleIndex
    )
}

fun downsampleReplayFrames(
    frames: List<RecordedPoseFrame>,
    maxFrames: Int = 600
): List<RecordedPoseFrame> {
    if (frames.size <= maxFrames || maxFrames < 2) return frames
    val step = (frames.size - 1).toDouble() / (maxFrames - 1).toDouble()
    return (0 until maxFrames).map { i ->
        val idx = (i * step).toInt().coerceIn(0, frames.lastIndex)
        frames[idx]
    }
}
