package com.example

import com.example.core.ai.BodyJoint
import com.example.core.ai.RecordedPoseFrame
import com.example.core.ai.RecordedSessionReplay
import com.example.core.ai.SerializableJoint
import com.example.core.ai.ShootingPhase
import com.example.domain.model.TrainingSession
import com.example.feature.statistics.HeatmapJointZone
import com.example.feature.statistics.StressSeverity
import com.example.feature.statistics.computeBiomechanicsHeatmapData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BiomechanicsHeatmapTest {

    @Test
    fun emptyInputs_returnsEmptyStressZonesAndNoMeasuredReplays() {
        val result = computeBiomechanicsHeatmapData(emptyList(), emptyList())
        assertEquals(0, result.totalSessionsAnalyzed)
        assertTrue(result.jointStressPoints.isEmpty())
        assertNull(result.highestStressZone)
        assertTrue(result.shootingArcs.isEmpty())
        assertFalse(result.hasMeasuredReplays)
        assertTrue(result.idealBenchmarkArc.size >= 10)
    }

    @Test
    fun highElbowDeficit_surfacesShootingElbowAsHighestHighStressZone() {
        val sessions = listOf(
            TrainingSession(
                id = "s1",
                moduleType = "SHOOTING",
                moveName = "Jump Shot",
                overallScore = 72L,
                balanceScore = 88L,
                kneeScore = 84L,
                elbowScore = 52L,
                releaseScore = 82L,
                followThroughScore = 80L
            ),
            TrainingSession(
                id = "s2",
                moduleType = "SHOOTING",
                moveName = "3-Point",
                overallScore = 74L,
                balanceScore = 90L,
                kneeScore = 86L,
                elbowScore = 56L,
                releaseScore = 84L,
                followThroughScore = 82L
            )
        )

        val heatmap = computeBiomechanicsHeatmapData(sessions)
        assertEquals(5, heatmap.jointStressPoints.size)
        val highest = heatmap.highestStressZone
        assertNotNull(highest)
        assertEquals(HeatmapJointZone.SHOOTING_ELBOW, highest!!.zone)
        assertEquals(StressSeverity.HIGH, highest.severity)
        assertTrue(highest.stressScore >= 40)

        val shoulders = heatmap.jointStressPoints.first { it.zone == HeatmapJointZone.SHOULDERS_CORE }
        assertEquals(StressSeverity.OPTIMAL, shoulders.severity)
        assertFalse(heatmap.hasMeasuredReplays)
        assertEquals(2, heatmap.shootingArcs.size)
        assertFalse(heatmap.shootingArcs.first().isMeasuredReplay)
    }

    @Test
    fun recordedShootingReplay_extractsMeasuredWristReleaseTrajectory() {
        val session = TrainingSession(
            id = "replay_s1",
            moduleType = "SHOOTING",
            moveName = "Catch & Shoot",
            overallScore = 89L,
            balanceScore = 90L,
            kneeScore = 85L,
            elbowScore = 88L,
            releaseScore = 92L,
            followThroughScore = 87L
        )
        val frames = listOf(
            frameAt(0L, wristY = 0.56f, phase = ShootingPhase.PREPARATION, elbowDeg = 92f),
            frameAt(120L, wristY = 0.44f, phase = ShootingPhase.LOADING, elbowDeg = 94f),
            frameAt(240L, wristY = 0.28f, phase = ShootingPhase.RELEASE, elbowDeg = 162f),
            frameAt(360L, wristY = 0.16f, phase = ShootingPhase.FOLLOW_THROUGH, elbowDeg = 166f)
        )
        val replay = RecordedSessionReplay(
            sessionId = "replay_s1",
            moduleType = "SHOOTING",
            moveName = "Catch & Shoot",
            preferRightHand = true,
            frames = frames
        )

        val heatmap = computeBiomechanicsHeatmapData(listOf(session), listOf(replay))
        assertTrue(heatmap.hasMeasuredReplays)
        assertEquals(1, heatmap.shootingArcs.size)
        val arc = heatmap.shootingArcs.first()
        assertTrue(arc.isMeasuredReplay)
        assertTrue(arc.points.last().normY > arc.points.first().normY)
        assertTrue(arc.releaseAngleDeg in 28f..68f)
    }

    private fun frameAt(
        ts: Long,
        wristY: Float,
        phase: ShootingPhase,
        elbowDeg: Float
    ): RecordedPoseFrame {
        return RecordedPoseFrame(
            timestampMs = ts,
            joints = mapOf(
                BodyJoint.RIGHT_SHOULDER.name to SerializableJoint(0.5f, 0.35f),
                BodyJoint.RIGHT_HIP.name to SerializableJoint(0.5f, 0.62f),
                BodyJoint.RIGHT_WRIST.name to SerializableJoint(0.6f, wristY)
            ),
            elbowAngleDeg = elbowDeg,
            phase = phase.name
        )
    }
}
