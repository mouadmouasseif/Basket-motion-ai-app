package com.example

import com.example.core.ai.BodyJoint
import com.example.core.ai.GhostLegendPreset
import com.example.core.ai.NormalizedJoint
import com.example.core.ai.PoseFrame
import com.example.core.ai.RecordedPoseFrame
import com.example.core.ai.RecordedSessionReplay
import com.example.core.ai.SerializableJoint
import com.example.core.ai.ShootingPhase
import com.example.core.ai.computeGhostComparisonMetrics
import com.example.core.ai.findAlignedGhostFrame
import com.example.core.ai.synthesizeLegendGhostPose
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GhostFormComparisonTest {

    private fun sampleUserPose(): PoseFrame = PoseFrame(
        timestampMs = 400L,
        joints = mapOf(
            BodyJoint.LEFT_SHOULDER to NormalizedJoint(0.40f, 0.30f),
            BodyJoint.RIGHT_SHOULDER to NormalizedJoint(0.60f, 0.30f),
            BodyJoint.LEFT_HIP to NormalizedJoint(0.44f, 0.54f),
            BodyJoint.RIGHT_HIP to NormalizedJoint(0.56f, 0.54f),
            BodyJoint.RIGHT_ELBOW to NormalizedJoint(0.63f, 0.38f),
            BodyJoint.RIGHT_WRIST to NormalizedJoint(0.61f, 0.25f)
        )
    )

    @Test
    fun synthesizeLegendGhostPose_adaptsToLeftAndRightShooters() {
        val userPose = sampleUserPose()

        val (rightGhost, rightMetrics) = synthesizeLegendGhostPose(
            userFrame = userPose,
            phase = ShootingPhase.LOADING.name,
            preferRightHand = true,
            preset = GhostLegendPreset.PRO_IDEAL
        )
        assertNotNull(rightGhost.joint(BodyJoint.RIGHT_ELBOW))
        assertNotNull(rightGhost.joint(BodyJoint.RIGHT_KNEE))
        assertTrue(rightMetrics.ghostElbowDeg > 0f)
        assertTrue(rightMetrics.ghostKneeDeg > 90f)

        val (leftGhost, leftMetrics) = synthesizeLegendGhostPose(
            userFrame = userPose,
            phase = ShootingPhase.RELEASE.name,
            preferRightHand = false,
            preset = GhostLegendPreset.HIGH_APEX
        )
        assertNotNull(leftGhost.joint(BodyJoint.LEFT_ELBOW))
        assertNotNull(leftGhost.joint(BodyJoint.LEFT_INDEX))
        assertEquals(GhostLegendPreset.HIGH_APEX.targetWristSnapDeg, leftMetrics.ghostWristDeg, 0.1f)
    }

    @Test
    fun findAlignedGhostFrame_translatesHipCenterOntoUserFrame() {
        val userPose = sampleUserPose() // hip midpoint at (0.50, 0.54)
        val ghostReplay = RecordedSessionReplay(
            sessionId = "past_1",
            moduleType = "SHOOTING",
            moveName = "Jump Shot",
            preferRightHand = true,
            recordedAtMs = 1L,
            frames = listOf(
                RecordedPoseFrame(
                    timestampMs = 0L,
                    joints = mapOf(
                        BodyJoint.LEFT_HIP.name to SerializableJoint(0.24f, 0.70f),
                        BodyJoint.RIGHT_HIP.name to SerializableJoint(0.36f, 0.70f),
                        BodyJoint.RIGHT_SHOULDER.name to SerializableJoint(0.38f, 0.46f)
                    ),
                    elbowAngleDeg = 94f,
                    wristSnapDeg = 165f
                ),
                RecordedPoseFrame(
                    timestampMs = 200L,
                    joints = mapOf(
                        BodyJoint.LEFT_HIP.name to SerializableJoint(0.24f, 0.70f),
                        BodyJoint.RIGHT_HIP.name to SerializableJoint(0.36f, 0.70f),
                        BodyJoint.RIGHT_SHOULDER.name to SerializableJoint(0.38f, 0.46f)
                    ),
                    elbowAngleDeg = 164f,
                    wristSnapDeg = 122f
                )
            )
        )

        val aligned = findAlignedGhostFrame(userPose, ghostReplay, normalizedProgress = 1.0f)
        assertNotNull(aligned)
        val (shiftedPose, matchedFrame) = aligned!!
        assertEquals(164f, matchedFrame.elbowAngleDeg, 0.1f)
        val gLHip = shiftedPose.joint(BodyJoint.LEFT_HIP)!!
        val gRHip = shiftedPose.joint(BodyJoint.RIGHT_HIP)!!
        val midX = (gLHip.x + gRHip.x) / 2f
        val midY = (gLHip.y + gRHip.y) / 2f
        assertEquals(0.50f, midX, 0.02f)
        assertEquals(0.54f, midY, 0.02f)
    }

    @Test
    fun computeGhostComparisonMetrics_computesSignedDeltas() {
        val metrics = computeGhostComparisonMetrics(
            userElbowDeg = 152f,
            userWristDeg = 132f,
            userKneeDeg = 140f,
            ghostElbowDeg = 165f,
            ghostWristDeg = 125f,
            ghostKneeDeg = 124f
        )
        assertEquals(-13f, metrics.elbowDeltaDeg!!, 0.1f)
        assertEquals(7f, metrics.wristDeltaDeg!!, 0.1f)
        assertEquals(16f, metrics.kneeDeltaDeg!!, 0.1f)
    }
}
