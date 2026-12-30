package com.example.core.ai

import kotlin.math.cos
import kotlin.math.sin

enum class GhostLegendPreset(
    val id: String,
    val pocketElbowDeg: Float,
    val releaseElbowDeg: Float,
    val targetKneeDeg: Float,
    val targetWristSnapDeg: Float
) {
    PRO_IDEAL(
        id = "pro_ideal",
        pocketElbowDeg = 92f,
        releaseElbowDeg = 165f,
        targetKneeDeg = 124f,
        targetWristSnapDeg = 125f
    ),
    QUICK_RELEASE(
        id = "quick_release",
        pocketElbowDeg = 96f,
        releaseElbowDeg = 166f,
        targetKneeDeg = 128f,
        targetWristSnapDeg = 120f
    ),
    HIGH_APEX(
        id = "high_apex",
        pocketElbowDeg = 88f,
        releaseElbowDeg = 168f,
        targetKneeDeg = 118f,
        targetWristSnapDeg = 130f
    )
}

data class GhostComparisonMetrics(
    val ghostElbowDeg: Float,
    val ghostWristDeg: Float,
    val ghostKneeDeg: Float,
    val elbowDeltaDeg: Float?,
    val wristDeltaDeg: Float?,
    val kneeDeltaDeg: Float?
)

/**
 * Synthesizes an NBA-ideal biomechanical ghost skeleton anchored directly onto the athlete's
 * body dimensions (shoulder, hip, segment lengths) and calibrated to Left/Right hand.
 */
fun synthesizeLegendGhostPose(
    userFrame: PoseFrame,
    phase: String,
    preferRightHand: Boolean,
    preset: GhostLegendPreset = GhostLegendPreset.PRO_IDEAL
): Pair<PoseFrame, GhostComparisonMetrics> {
    val lShoulder = userFrame.joint(BodyJoint.LEFT_SHOULDER, 0.2f)
    val rShoulder = userFrame.joint(BodyJoint.RIGHT_SHOULDER, 0.2f)
    val lHip = userFrame.joint(BodyJoint.LEFT_HIP, 0.2f)
    val rHip = userFrame.joint(BodyJoint.RIGHT_HIP, 0.2f)

    if (lShoulder == null || rShoulder == null || lHip == null || rHip == null) {
        return PoseFrame(userFrame.timestampMs, emptyMap()) to GhostComparisonMetrics(
            ghostElbowDeg = preset.pocketElbowDeg,
            ghostWristDeg = preset.targetWristSnapDeg,
            ghostKneeDeg = preset.targetKneeDeg,
            elbowDeltaDeg = null,
            wristDeltaDeg = null,
            kneeDeltaDeg = null
        )
    }

    val torsoLen = PoseGeometry.distance(
        PoseGeometry.midpoint(lShoulder, rShoulder),
        PoseGeometry.midpoint(lHip, rHip)
    ).coerceIn(0.16f, 0.42f)

    val upperArmLen = (torsoLen * 0.56f).coerceIn(0.09f, 0.22f)
    val forearmLen = (torsoLen * 0.52f).coerceIn(0.08f, 0.20f)
    val handLen = (forearmLen * 0.36f).coerceIn(0.03f, 0.08f)
    val thighLen = (torsoLen * 0.78f).coerceIn(0.12f, 0.32f)
    val shinLen = (torsoLen * 0.76f).coerceIn(0.12f, 0.32f)

    val shoulderId = if (preferRightHand) BodyJoint.RIGHT_SHOULDER else BodyJoint.LEFT_SHOULDER
    val elbowId = if (preferRightHand) BodyJoint.RIGHT_ELBOW else BodyJoint.LEFT_ELBOW
    val wristId = if (preferRightHand) BodyJoint.RIGHT_WRIST else BodyJoint.LEFT_WRIST
    val indexId = if (preferRightHand) BodyJoint.RIGHT_INDEX else BodyJoint.LEFT_INDEX
    val hipId = if (preferRightHand) BodyJoint.RIGHT_HIP else BodyJoint.LEFT_HIP
    val kneeId = if (preferRightHand) BodyJoint.RIGHT_KNEE else BodyJoint.LEFT_KNEE
    val ankleId = if (preferRightHand) BodyJoint.RIGHT_ANKLE else BodyJoint.LEFT_ANKLE

    val anchorShoulder = if (preferRightHand) rShoulder else lShoulder
    val anchorHip = if (preferRightHand) rHip else lHip
    val facingSign = if (preferRightHand) 1f else -1f

    val isReleasePhase = phase == ShootingPhase.RELEASE.name || phase == ShootingPhase.FOLLOW_THROUGH.name
    val isLoadPhase = phase == ShootingPhase.LOADING.name || phase == ShootingPhase.PREPARATION.name

    // Compute shoulder -> elbow angle (0° straight right, -90° straight up)
    val upperArmElevRad = when {
        isReleasePhase -> Math.toRadians(-66.0).toFloat()
        isLoadPhase -> Math.toRadians(-16.0).toFloat()
        else -> Math.toRadians(12.0).toFloat()
    }
    val targetElbowDeg = if (isReleasePhase) preset.releaseElbowDeg else preset.pocketElbowDeg
    // Vector from elbow to wrist rotates inside relative to elbow->shoulder vector
    val shoulderToElbowX = cos(upperArmElevRad) * upperArmLen * facingSign
    val shoulderToElbowY = sin(upperArmElevRad) * upperArmLen
    val ghostElbow = NormalizedJoint(
        x = (anchorShoulder.x + shoulderToElbowX).coerceIn(0.05f, 0.95f),
        y = (anchorShoulder.y + shoulderToElbowY).coerceIn(0.05f, 0.95f),
        confidence = 1f
    )

    val forearmElevRad = when {
        isReleasePhase -> Math.toRadians(-82.0).toFloat()
        isLoadPhase -> Math.toRadians(-88.0).toFloat()
        else -> Math.toRadians(-78.0).toFloat()
    }
    val ghostWrist = NormalizedJoint(
        x = (ghostElbow.x + cos(forearmElevRad) * forearmLen * facingSign * 0.45f).coerceIn(0.05f, 0.95f),
        y = (ghostElbow.y + sin(forearmElevRad) * forearmLen).coerceIn(0.04f, 0.95f),
        confidence = 1f
    )

    val indexRad = if (isReleasePhase) Math.toRadians(-25.0).toFloat() else Math.toRadians(-72.0).toFloat()
    val ghostIndex = NormalizedJoint(
        x = (ghostWrist.x + cos(indexRad) * handLen * facingSign).coerceIn(0.04f, 0.96f),
        y = (ghostWrist.y + sin(indexRad) * handLen).coerceIn(0.03f, 0.96f),
        confidence = 1f
    )

    val thighBendRad = when {
        isLoadPhase -> Math.toRadians(62.0).toFloat()
        isReleasePhase -> Math.toRadians(86.0).toFloat()
        else -> Math.toRadians(74.0).toFloat()
    }
    val ghostKnee = NormalizedJoint(
        x = (anchorHip.x + cos(thighBendRad) * thighLen * facingSign * 0.45f).coerceIn(0.05f, 0.95f),
        y = (anchorHip.y + sin(thighBendRad) * thighLen).coerceIn(0.1f, 0.95f),
        confidence = 1f
    )
    val shinRad = when {
        isLoadPhase -> Math.toRadians(102.0).toFloat()
        else -> Math.toRadians(92.0).toFloat()
    }
    val ghostAnkle = NormalizedJoint(
        x = (ghostKnee.x + cos(shinRad) * shinLen * facingSign * 0.2f).coerceIn(0.05f, 0.95f),
        y = (ghostKnee.y + sin(shinRad) * shinLen).coerceIn(0.15f, 0.97f),
        confidence = 1f
    )

    val ghostJoints = buildMap {
        put(BodyJoint.LEFT_SHOULDER, lShoulder)
        put(BodyJoint.RIGHT_SHOULDER, rShoulder)
        put(BodyJoint.LEFT_HIP, lHip)
        put(BodyJoint.RIGHT_HIP, rHip)
        put(shoulderId, anchorShoulder)
        put(elbowId, ghostElbow)
        put(wristId, ghostWrist)
        put(indexId, ghostIndex)
        put(hipId, anchorHip)
        put(kneeId, ghostKnee)
        put(ankleId, ghostAnkle)
    }

    val measuredElbow = PoseGeometry.angleDegrees(anchorShoulder, ghostElbow, ghostWrist)
    val measuredKnee = PoseGeometry.angleDegrees(anchorHip, ghostKnee, ghostAnkle)
    val measuredWrist = if (isReleasePhase) preset.targetWristSnapDeg else 168f

    return PoseFrame(userFrame.timestampMs, ghostJoints) to GhostComparisonMetrics(
        ghostElbowDeg = measuredElbow,
        ghostWristDeg = measuredWrist,
        ghostKneeDeg = measuredKnee,
        elbowDeltaDeg = null,
        wristDeltaDeg = null,
        kneeDeltaDeg = null
    )
}

/**
 * Aligns any saved replay frame by normalized playback progress (0f..1f) and translates its
 * skeleton hip center onto the active user's hip center so silhouettes overlay cleanly.
 */
fun findAlignedGhostFrame(
    userFrame: PoseFrame?,
    ghostReplay: RecordedSessionReplay,
    normalizedProgress: Float
): Pair<PoseFrame, RecordedPoseFrame>? {
    if (ghostReplay.frames.isEmpty()) return null
    val idx = (normalizedProgress.coerceIn(0f, 1f) * (ghostReplay.frames.lastIndex))
        .toInt()
        .coerceIn(0, ghostReplay.frames.lastIndex)
    val ghostRec = ghostReplay.frames[idx]
    val rawPose = ghostRec.toPoseFrame()

    val uLHip = userFrame?.joint(BodyJoint.LEFT_HIP, 0.2f)
    val uRHip = userFrame?.joint(BodyJoint.RIGHT_HIP, 0.2f)
    val gLHip = rawPose.joint(BodyJoint.LEFT_HIP, 0.2f)
    val gRHip = rawPose.joint(BodyJoint.RIGHT_HIP, 0.2f)

    if (uLHip == null || uRHip == null || gLHip == null || gRHip == null) {
        return rawPose to ghostRec
    }

    val userHipMid = PoseGeometry.midpoint(uLHip, uRHip)
    val ghostHipMid = PoseGeometry.midpoint(gLHip, gRHip)
    val dx = userHipMid.x - ghostHipMid.x
    val dy = userHipMid.y - ghostHipMid.y

    val shiftedJoints = rawPose.joints.mapValues { (_, j) ->
        j.copy(
            x = (j.x + dx).coerceIn(0.01f, 0.99f),
            y = (j.y + dy).coerceIn(0.01f, 0.99f)
        )
    }
    return PoseFrame(rawPose.timestampMs, shiftedJoints) to ghostRec
}

fun computeGhostComparisonMetrics(
    userElbowDeg: Float,
    userWristDeg: Float,
    userKneeDeg: Float,
    ghostElbowDeg: Float,
    ghostWristDeg: Float,
    ghostKneeDeg: Float
): GhostComparisonMetrics {
    return GhostComparisonMetrics(
        ghostElbowDeg = ghostElbowDeg,
        ghostWristDeg = ghostWristDeg,
        ghostKneeDeg = ghostKneeDeg,
        elbowDeltaDeg = if (userElbowDeg > 0f && ghostElbowDeg > 0f) userElbowDeg - ghostElbowDeg else null,
        wristDeltaDeg = if (userWristDeg > 0f && ghostWristDeg > 0f) userWristDeg - ghostWristDeg else null,
        kneeDeltaDeg = if (userKneeDeg > 0f && ghostKneeDeg > 0f) userKneeDeg - ghostKneeDeg else null
    )
}
