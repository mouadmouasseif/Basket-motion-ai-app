package com.example.core.ai

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

enum class BodyJoint {
    NOSE,
    LEFT_EYE,
    RIGHT_EYE,
    LEFT_SHOULDER,
    RIGHT_SHOULDER,
    LEFT_ELBOW,
    RIGHT_ELBOW,
    LEFT_WRIST,
    RIGHT_WRIST,
    LEFT_INDEX,
    RIGHT_INDEX,
    LEFT_HIP,
    RIGHT_HIP,
    LEFT_KNEE,
    RIGHT_KNEE,
    LEFT_ANKLE,
    RIGHT_ANKLE
}

data class NormalizedJoint(
    val x: Float,
    val y: Float,
    val z: Float = 0f,
    val confidence: Float = 1f
)

data class PoseFrame(
    val timestampMs: Long,
    val joints: Map<BodyJoint, NormalizedJoint>
) {
    fun joint(id: BodyJoint, minConfidence: Float = 0.4f): NormalizedJoint? {
        val j = joints[id] ?: return null
        return if (j.confidence >= minConfidence) j else null
    }

    val averageConfidence: Float
        get() = if (joints.isEmpty()) 0f else joints.values.map { it.confidence }.average().toFloat()

    val hasCoreBody: Boolean
        get() = joint(BodyJoint.LEFT_SHOULDER) != null &&
            joint(BodyJoint.RIGHT_SHOULDER) != null &&
            joint(BodyJoint.LEFT_HIP) != null &&
            joint(BodyJoint.RIGHT_HIP) != null
}

object PoseGeometry {
    fun angleDegrees(a: NormalizedJoint, b: NormalizedJoint, c: NormalizedJoint): Float {
        val abX = a.x - b.x
        val abY = a.y - b.y
        val cbX = c.x - b.x
        val cbY = c.y - b.y
        val angle1 = atan2(cbY.toDouble(), cbX.toDouble())
        val angle2 = atan2(abY.toDouble(), abX.toDouble())
        var deg = Math.toDegrees(abs(angle1 - angle2)).toFloat()
        if (deg > 180f) deg = 360f - deg
        return deg
    }

    fun distance(a: NormalizedJoint, b: NormalizedJoint): Float {
        return hypot(a.x - b.x, a.y - b.y)
    }

    fun midpoint(a: NormalizedJoint, b: NormalizedJoint): NormalizedJoint {
        return NormalizedJoint(
            x = (a.x + b.x) / 2f,
            y = (a.y + b.y) / 2f,
            z = (a.z + b.z) / 2f,
            confidence = minOf(a.confidence, b.confidence)
        )
    }

    /** Returns lateral torso tilt in degrees relative to vertical (0 = upright). */
    fun torsoTiltDegrees(shoulderMid: NormalizedJoint, hipMid: NormalizedJoint): Float {
        val dx = shoulderMid.x - hipMid.x
        val dy = hipMid.y - shoulderMid.y // y grows downward
        if (dy <= 0.001f) return 90f
        return Math.toDegrees(atan2(abs(dx).toDouble(), dy.toDouble())).toFloat()
    }

    val skeletonConnections: List<Pair<BodyJoint, BodyJoint>> = listOf(
        BodyJoint.LEFT_SHOULDER to BodyJoint.RIGHT_SHOULDER,
        BodyJoint.LEFT_SHOULDER to BodyJoint.LEFT_ELBOW,
        BodyJoint.LEFT_ELBOW to BodyJoint.LEFT_WRIST,
        BodyJoint.RIGHT_SHOULDER to BodyJoint.RIGHT_ELBOW,
        BodyJoint.RIGHT_ELBOW to BodyJoint.RIGHT_WRIST,
        BodyJoint.LEFT_WRIST to BodyJoint.LEFT_INDEX,
        BodyJoint.RIGHT_WRIST to BodyJoint.RIGHT_INDEX,
        BodyJoint.LEFT_SHOULDER to BodyJoint.LEFT_HIP,
        BodyJoint.RIGHT_SHOULDER to BodyJoint.RIGHT_HIP,
        BodyJoint.LEFT_HIP to BodyJoint.RIGHT_HIP,
        BodyJoint.LEFT_HIP to BodyJoint.LEFT_KNEE,
        BodyJoint.LEFT_KNEE to BodyJoint.LEFT_ANKLE,
        BodyJoint.RIGHT_HIP to BodyJoint.RIGHT_KNEE,
        BodyJoint.RIGHT_KNEE to BodyJoint.RIGHT_ANKLE,
        BodyJoint.NOSE to BodyJoint.LEFT_SHOULDER,
        BodyJoint.NOSE to BodyJoint.RIGHT_SHOULDER
    )
}
