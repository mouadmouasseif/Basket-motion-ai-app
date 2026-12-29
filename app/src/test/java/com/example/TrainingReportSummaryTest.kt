package com.example

import com.example.core.database.ActivePlanDay
import com.example.core.database.ActiveWeeklyPlan
import com.example.core.export.buildTrainingReportData
import com.example.core.export.sanitizePdfFileName
import com.example.domain.model.PlayerProfile
import com.example.domain.model.TrainingSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingReportSummaryTest {

    @Test
    fun buildTrainingReportData_aggregatesTotalsAndFiveBiomechanicsScores() {
        val profile = PlayerProfile(
            displayName = "Mouad",
            position = "PG",
            skillLevel = "Advanced",
            dominantHand = "Right"
        )
        val sessions = listOf(
            TrainingSession(
                id = "s1",
                moduleType = "SHOOTING",
                moveName = "Jump Shot",
                durationSeconds = 300L,
                repetitions = 40L,
                overallScore = 80L,
                balanceScore = 82L,
                kneeScore = 76L,
                elbowScore = 84L,
                releaseScore = 88L,
                followThroughScore = 90L
            ),
            TrainingSession(
                id = "s2",
                moduleType = "SHOOTING",
                moveName = "Corner 3",
                durationSeconds = 420L,
                repetitions = 60L,
                overallScore = 90L,
                balanceScore = 92L,
                kneeScore = 84L,
                elbowScore = 88L,
                releaseScore = 90L,
                followThroughScore = 94L
            )
        )
        val plan = ActiveWeeklyPlan(
            id = "p1",
            title = "Sharpshooter Week",
            seasonPhase = "Off-Season",
            trainMode = "Solo",
            days = listOf(
                ActivePlanDay("Mon", "Form Shots", 60, "High", listOf("Form 4x15"), completed = true)
            )
        )

        val report = buildTrainingReportData(
            profile = profile,
            sessions = sessions,
            activePlan = plan,
            filterLabel = "Shooting",
            generatedAtMillis = 1700000000000L
        )

        assertEquals("Mouad", report.athleteName)
        assertEquals("Shooting", report.filterLabel)
        assertEquals(12, report.totalMinutes)
        assertEquals(100L, report.totalReps)
        assertEquals(90, report.bestScore)
        assertEquals(85, report.averageScore)
        assertEquals(87, report.biomechanics.balance)
        assertEquals(80, report.biomechanics.knees)
        assertEquals(86, report.biomechanics.elbow)
        assertEquals(89, report.biomechanics.release)
        assertEquals(92, report.biomechanics.followThrough)
        assertEquals("Sharpshooter Week", report.activePlan?.title)
    }

    @Test
    fun sanitizePdfFileName_producesSafeLowercasePdfExtension() {
        val name = sanitizePdfFileName("Curry / Off-Season Plan!!", dateMillis = 1700000000000L)
        assertTrue(name.startsWith("basketmotion_curry_off_season_plan_"))
        assertTrue(name.endsWith(".pdf"))
    }
}
