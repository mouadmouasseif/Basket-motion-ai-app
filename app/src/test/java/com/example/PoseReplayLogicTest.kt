package com.example

import com.example.core.ai.AngleFeedbackZone
import com.example.core.ai.BodyJoint
import com.example.core.ai.NormalizedJoint
import com.example.core.ai.PoseFrame
import com.example.core.ai.RecordedPoseFrame
import com.example.core.ai.ShootingPhase
import com.example.core.ai.buildRecordedPoseFrame
import com.example.core.ai.classifyElbowAngle
import com.example.core.ai.classifyWristSnap
import com.example.core.ai.computeWristSnapAngle
import com.example.core.ai.downsampleReplayFrames
import com.example.core.ai.findKeyPhaseMarkers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PoseReplayLogicTest {

    @Test
    fun computeWristSnapAngle_usesThreePointAngleWhenIndexVisible() {
        val elbow = NormalizedJoint(0.5f, 0.6f)
        val wrist = NormalizedJoint(0.5f, 0.4f)
        val indexBentForward = NormalizedJoint(0.62f, 0.34f)
        val (deg, hasIndex) = computeWristSnapAngle(elbow, wrist, indexBentForward)
        assertTrue(hasIndex)
        assertTrue("Expected gooseneck angle between 100 and 140, got $deg", deg in 100f..140f)
    }

    @Test
    fun computeWristSnapAngle_fallsBackToForearmVerticalityWithoutIndex() {
        val elbow = NormalizedJoint(0.5f, 0.6f)
        val wrist = NormalizedJoint(0.5f, 0.35f)
        val (deg, hasIndex) = computeWristSnapAngle(elbow, wrist, null)
        assertTrue(!hasIndex)
        assertEquals(180f, deg, 1.5f)
    }

    @Test
    fun classifyElbowAngle_evaluatesPocketAndReleasePhases() {
        assertEquals(AngleFeedbackZone.OPTIMAL, classifyElbowAngle(92f, ShootingPhase.LOADING.name))
        assertEquals(AngleFeedbackZone.NEEDS_ADJUSTMENT, classifyElbowAngle(145f, ShootingPhase.LOADING.name))
        assertEquals(AngleFeedbackZone.OPTIMAL, classifyElbowAngle(166f, ShootingPhase.RELEASE.name))
        assertEquals(AngleFeedbackZone.ACCEPTABLE, classifyElbowAngle(150f, ShootingPhase.RELEASE.name))
        assertEquals(AngleFeedbackZone.NEEDS_ADJUSTMENT, classifyElbowAngle(118f, ShootingPhase.RELEASE.name))
    }

    @Test
    fun classifyWristSnap_rewardsGooseneckFlexionAtRelease() {
        assertEquals(AngleFeedbackZone.OPTIMAL, classifyWristSnap(125f, ShootingPhase.RELEASE.name, hasIndexLandmark = true))
        assertEquals(AngleFeedbackZone.NEEDS_ADJUSTMENT, classifyWristSnap(175f, ShootingPhase.RELEASE.name, hasIndexLandmark = true))
        assertEquals(AngleFeedbackZone.OPTIMAL, classifyWristSnap(168f, ShootingPhase.FOLLOW_THROUGH.name, hasIndexLandmark = false))
    }

    @Test
    fun findKeyPhaseMarkers_identifiesPocketReleaseFollowAndPeakSnap() {
        val frames = listOf(
            RecordedPoseFrame(timestampMs = 0L, joints = emptyMap(), elbowAngleDeg = 135f, wristSnapDeg = 175f, hasIndexLandmark = true, phase = ShootingPhase.IDLE.name),
            RecordedPoseFrame(timestampMs = 120L, joints = emptyMap(), elbowAngleDeg = 93f, wristSnapDeg = 170f, hasIndexLandmark = true, phase = ShootingPhase.LOADING.name),
            RecordedPoseFrame(timestampMs = 240L, joints = emptyMap(), elbowAngleDeg = 168f, wristSnapDeg = 138f, hasIndexLandmark = true, phase = ShootingPhase.RELEASE.name),
            RecordedPoseFrame(timestampMs = 360L, joints = emptyMap(), elbowAngleDeg = 164f, wristSnapDeg = 118f, hasIndexLandmark = true, phase = ShootingPhase.FOLLOW_THROUGH.name)
        )
        val markers = findKeyPhaseMarkers(frames)
        assertEquals(1, markers.pocketIndex)
        assertEquals(2, markers.releaseIndex)
        assertEquals(3, markers.followThroughIndex)
        assertEquals(3, markers.peakWristSnapIndex)
    }

    @Test
    fun buildRecordedPoseFrame_computesRelativeTimestampAndAngles() {
        val frame = PoseFrame(
            timestampMs = 10_250L,
            joints = mapOf(
                BodyJoint.RIGHT_SHOULDER to NormalizedJoint(0.5f, 0.5f),
                BodyJoint.RIGHT_ELBOW to NormalizedJoint(0.5f, 0.35f),
                BodyJoint.RIGHT_WRIST to NormalizedJoint(0.65f, 0.35f),
                BodyJoint.RIGHT_INDEX to NormalizedJoint(0.72f, 0.42f)
            )
        )
        val recorded = buildRecordedPoseFrame(frame, startTimeMs = 10_000L, preferRightHand = true, phase = ShootingPhase.LOADING)
        assertEquals(250L, recorded.timestampMs)
        assertEquals(90f, recorded.elbowAngleDeg, 2f)
        assertTrue(recorded.hasIndexLandmark)
        assertNotNull(recorded.toPoseFrame().joint(BodyJoint.RIGHT_INDEX))
    }

    @Test
    fun downsampleReplayFrames_preservesFirstAndLastFramesAndCapsSize() {
        val input = (0 until 1000).map { i ->
            RecordedPoseFrame(timestampMs = i * 16L, joints = emptyMap(), elbowAngleDeg = 90f)
        }
        val sampled = downsampleReplayFrames(input, maxFrames = 600)
        assertEquals(600, sampled.size)
        assertEquals(0L, sampled.first().timestampMs)
        assertEquals(input.last().timestampMs, sampled.last().timestampMs)
    }
}
