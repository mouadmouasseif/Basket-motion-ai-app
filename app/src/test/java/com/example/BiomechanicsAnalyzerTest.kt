package com.example

import com.example.core.ai.AdvancedMovesAnalyzer
import com.example.core.ai.BodyJoint
import com.example.core.ai.DribbleStyle
import com.example.core.ai.DribblingAnalyzer
import com.example.core.ai.NormalizedJoint
import com.example.core.ai.PoseFrame
import com.example.core.ai.PoseGeometry
import com.example.core.ai.ShootingAnalyzer
import com.example.core.ai.ShootingPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BiomechanicsAnalyzerTest {

    private fun baseFrame(
        ts: Long,
        rShoulder: Pair<Float, Float> = 0.60f to 0.30f,
        lShoulder: Pair<Float, Float> = 0.40f to 0.30f,
        rElbow: Pair<Float, Float> = 0.65f to 0.40f,
        rWrist: Pair<Float, Float> = 0.62f to 0.35f,
        lElbow: Pair<Float, Float> = 0.35f to 0.40f,
        lWrist: Pair<Float, Float> = 0.38f to 0.46f,
        rHip: Pair<Float, Float> = 0.56f to 0.55f,
        lHip: Pair<Float, Float> = 0.44f to 0.55f,
        rKnee: Pair<Float, Float> = 0.58f to 0.72f,
        lKnee: Pair<Float, Float> = 0.42f to 0.72f,
        rAnkle: Pair<Float, Float> = 0.58f to 0.90f,
        lAnkle: Pair<Float, Float> = 0.42f to 0.90f,
        nose: Pair<Float, Float> = 0.50f to 0.18f,
        rWristZ: Float = 0f
    ): PoseFrame {
        return PoseFrame(
            timestampMs = ts,
            joints = mapOf(
                BodyJoint.NOSE to NormalizedJoint(nose.first, nose.second),
                BodyJoint.LEFT_SHOULDER to NormalizedJoint(lShoulder.first, lShoulder.second),
                BodyJoint.RIGHT_SHOULDER to NormalizedJoint(rShoulder.first, rShoulder.second),
                BodyJoint.LEFT_ELBOW to NormalizedJoint(lElbow.first, lElbow.second),
                BodyJoint.RIGHT_ELBOW to NormalizedJoint(rElbow.first, rElbow.second),
                BodyJoint.LEFT_WRIST to NormalizedJoint(lWrist.first, lWrist.second),
                BodyJoint.RIGHT_WRIST to NormalizedJoint(rWrist.first, rWrist.second, z = rWristZ),
                BodyJoint.LEFT_HIP to NormalizedJoint(lHip.first, lHip.second),
                BodyJoint.RIGHT_HIP to NormalizedJoint(rHip.first, rHip.second),
                BodyJoint.LEFT_KNEE to NormalizedJoint(lKnee.first, lKnee.second),
                BodyJoint.RIGHT_KNEE to NormalizedJoint(rKnee.first, rKnee.second),
                BodyJoint.LEFT_ANKLE to NormalizedJoint(lAnkle.first, lAnkle.second),
                BodyJoint.RIGHT_ANKLE to NormalizedJoint(rAnkle.first, rAnkle.second)
            )
        )
    }

    @Test
    fun `pose geometry computes right angle accurately`() {
        val a = NormalizedJoint(0f, 1f)
        val b = NormalizedJoint(0f, 0f)
        val c = NormalizedJoint(1f, 0f)
        val angle = PoseGeometry.angleDegrees(a, b, c)
        assertEquals(90f, angle, 0.5f)
    }

    @Test
    fun `shooting analyzer completes 5-phase shot and scores metrics`() {
        val analyzer = ShootingAnalyzer(preferRightHand = true)

        // 1. Preparation (wrist in shot pocket, bent elbow)
        val prep = analyzer.processFrame(
            baseFrame(
                ts = 100L,
                rElbow = 0.60f to 0.42f,
                rWrist = 0.56f to 0.33f
            )
        )
        assertEquals(ShootingPhase.PREPARATION, prep.phase)

        // 2. Loading (knees flexed ~120 deg)
        val load = analyzer.processFrame(
            baseFrame(
                ts = 250L,
                rElbow = 0.60f to 0.36f,
                rWrist = 0.57f to 0.25f,
                rKnee = 0.65f to 0.70f,
                rAnkle = 0.56f to 0.90f
            )
        )
        assertEquals(ShootingPhase.LOADING, load.phase)

        // 3. Release (wrist above nose, elbow extended > 150 deg)
        val release1 = analyzer.processFrame(
            baseFrame(
                ts = 400L,
                rElbow = 0.60f to 0.19f,
                rWrist = 0.60f to 0.08f
            )
        )
        assertEquals(ShootingPhase.RELEASE, release1.phase)

        // 4. Hold follow-through for 3 frames
        analyzer.processFrame(baseFrame(ts = 480L, rElbow = 0.60f to 0.19f, rWrist = 0.60f to 0.07f))
        val follow = analyzer.processFrame(baseFrame(ts = 580L, rElbow = 0.60f to 0.19f, rWrist = 0.60f to 0.08f))
        assertEquals(ShootingPhase.FOLLOW_THROUGH, follow.phase)

        // 5. Lower arm to finalize shot
        val finished = analyzer.processFrame(
            baseFrame(
                ts = 750L,
                rElbow = 0.62f to 0.42f,
                rWrist = 0.62f to 0.54f
            )
        )
        assertEquals(1, finished.shotsDetected)
        assertTrue(finished.averageScore in 60..100)
        assertTrue(finished.releaseScore >= 85)
    }

    @Test
    fun `dribbling analyzer counts bounces and crossovers`() {
        val analyzer = DribblingAnalyzer()

        // High -> Low -> High right-hand bounce
        analyzer.processFrame(baseFrame(ts = 100L, rWrist = 0.65f to 0.48f))
        analyzer.processFrame(baseFrame(ts = 250L, rWrist = 0.65f to 0.68f))
        val afterRight = analyzer.processFrame(baseFrame(ts = 400L, rWrist = 0.65f to 0.50f))
        assertTrue(afterRight.rightHandReps >= 1)

        // Left-hand bounce
        analyzer.processFrame(baseFrame(ts = 550L, lWrist = 0.35f to 0.48f))
        analyzer.processFrame(baseFrame(ts = 700L, lWrist = 0.35f to 0.68f))
        val afterLeft = analyzer.processFrame(baseFrame(ts = 850L, lWrist = 0.35f to 0.50f))
        assertTrue(afterLeft.leftHandReps >= 1)
        assertTrue(afterLeft.dribblesPerMinute > 0)

        // Crossover across midline
        val cross = analyzer.processFrame(
            baseFrame(
                ts = 1050L,
                rWrist = 0.42f to 0.56f,
                lWrist = 0.35f to 0.50f
            )
        )
        assertTrue(cross.crossoverReps >= 1)
        assertEquals(DribbleStyle.CROSSOVER, cross.detectedStyle)
    }

    @Test
    fun `advanced moves analyzer detects spin move euro step and layup`() {
        val spin = AdvancedMovesAnalyzer("spin_move")
        spin.processFrame(baseFrame(ts = 100L, lShoulder = 0.40f to 0.30f, rShoulder = 0.60f to 0.30f))
        spin.processFrame(baseFrame(ts = 300L, lShoulder = 0.49f to 0.30f, rShoulder = 0.51f to 0.30f))
        val spinResult = spin.processFrame(baseFrame(ts = 1000L, lShoulder = 0.60f to 0.30f, rShoulder = 0.40f to 0.30f))
        assertEquals(1, spinResult.repsCompleted)

        val euro = AdvancedMovesAnalyzer("euro_step")
        euro.processFrame(baseFrame(ts = 100L, lHip = 0.44f to 0.55f, rHip = 0.56f to 0.55f))
        euro.processFrame(baseFrame(ts = 300L, lHip = 0.52f to 0.55f, rHip = 0.64f to 0.55f))
        val euroResult = euro.processFrame(
            baseFrame(
                ts = 1150L,
                lHip = 0.40f to 0.55f,
                rHip = 0.52f to 0.55f,
                lAnkle = 0.32f to 0.90f,
                rAnkle = 0.68f to 0.90f,
                rWrist = 0.56f to 0.22f
            )
        )
        assertEquals(1, euroResult.repsCompleted)

        val layup = AdvancedMovesAnalyzer("layup")
        val layupResult = layup.processFrame(
            baseFrame(
                ts = 1000L,
                rKnee = 0.58f to 0.58f,
                lKnee = 0.42f to 0.75f,
                rWrist = 0.58f to 0.09f
            )
        )
        assertEquals(1, layupResult.repsCompleted)
    }
}
