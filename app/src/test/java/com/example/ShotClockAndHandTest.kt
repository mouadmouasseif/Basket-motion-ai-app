package com.example

import com.example.core.ai.BodyJoint
import com.example.core.ai.MovementAnalysisEngine
import com.example.core.ai.NormalizedJoint
import com.example.core.ai.PoseFrame
import com.example.core.ai.ShotClockPreset
import com.example.core.ai.VisionMode
import com.example.core.ai.computeShotClockProgress
import com.example.core.ai.formatShotClockTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShotClockAndHandTest {

    @Test
    fun computeShotClockProgress_handlesTimedAndRepStreakPresets() {
        val timedMid = computeShotClockProgress(
            preset = ShotClockPreset.CORNER_60S,
            elapsedSeconds = 25,
            completedReps = 5
        )
        assertEquals(35, timedMid.remainingSeconds)
        assertFalse(timedMid.isFinished)
        assertEquals(25f / 60f, timedMid.progressFraction, 0.01f)

        val timedDone = computeShotClockProgress(
            preset = ShotClockPreset.CORNER_60S,
            elapsedSeconds = 60,
            completedReps = 11
        )
        assertEquals(0, timedDone.remainingSeconds)
        assertTrue(timedDone.isFinished)
        assertEquals(1f, timedDone.progressFraction, 0.001f)

        val streakProgress = computeShotClockProgress(
            preset = ShotClockPreset.FREE_THROW_10,
            elapsedSeconds = 18,
            completedReps = 7
        )
        assertNull(streakProgress.remainingSeconds)
        assertFalse(streakProgress.isFinished)
        assertEquals(0.7f, streakProgress.progressFraction, 0.01f)

        val streakDone = computeShotClockProgress(
            preset = ShotClockPreset.FREE_THROW_10,
            elapsedSeconds = 32,
            completedReps = 10
        )
        assertTrue(streakDone.isFinished)
        assertEquals(1f, streakDone.progressFraction, 0.001f)
    }

    @Test
    fun formatShotClockTime_formatsMinutesAndSecondsZeroPadded() {
        assertEquals("01:00", formatShotClockTime(60))
        assertEquals("00:45", formatShotClockTime(45))
        assertEquals("00:05", formatShotClockTime(5))
        assertEquals("00:00", formatShotClockTime(-4))
    }

    @Test
    fun movementEngine_tracksLeftVsRightArmAnglesWhenHandCalibrationSwitches() {
        val engine = MovementAnalysisEngine(preferRightHand = true)
        engine.configure(VisionMode.SHOOTING, "Jump Shot")

        // Left arm bent ~90°, Right arm almost straight ~170°
        val frame = PoseFrame(
            timestampMs = 500L,
            joints = mapOf(
                BodyJoint.NOSE to NormalizedJoint(0.50f, 0.18f),
                BodyJoint.LEFT_SHOULDER to NormalizedJoint(0.40f, 0.30f),
                BodyJoint.LEFT_ELBOW to NormalizedJoint(0.40f, 0.45f),
                BodyJoint.LEFT_WRIST to NormalizedJoint(0.55f, 0.45f),
                BodyJoint.RIGHT_SHOULDER to NormalizedJoint(0.60f, 0.30f),
                BodyJoint.RIGHT_ELBOW to NormalizedJoint(0.61f, 0.45f),
                BodyJoint.RIGHT_WRIST to NormalizedJoint(0.62f, 0.60f),
                BodyJoint.LEFT_HIP to NormalizedJoint(0.44f, 0.55f),
                BodyJoint.RIGHT_HIP to NormalizedJoint(0.56f, 0.55f),
                BodyJoint.LEFT_KNEE to NormalizedJoint(0.42f, 0.72f),
                BodyJoint.RIGHT_KNEE to NormalizedJoint(0.58f, 0.72f),
                BodyJoint.LEFT_ANKLE to NormalizedJoint(0.42f, 0.90f),
                BodyJoint.RIGHT_ANKLE to NormalizedJoint(0.58f, 0.90f)
            )
        )

        val rightCalibrated = engine.onPoseFrame(frame)
        assertTrue(rightCalibrated.preferRightHand)
        assertTrue(
            "Expected straight right elbow > 155°, got ${rightCalibrated.shooting.elbowAngleDeg}",
            rightCalibrated.shooting.elbowAngleDeg > 155f
        )

        engine.setPreferRightHand(false)
        val leftCalibrated = engine.onPoseFrame(frame.copy(timestampMs = 620L))
        assertFalse(leftCalibrated.preferRightHand)
        assertEquals(90f, leftCalibrated.shooting.elbowAngleDeg, 3f)
    }
}
