package com.example.core.export

import com.example.core.database.ActiveWeeklyPlan
import com.example.domain.model.PlayerProfile
import com.example.domain.model.TrainingSession
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BiomechanicsAverages(
    val balance: Int = 0,
    val knees: Int = 0,
    val elbow: Int = 0,
    val release: Int = 0,
    val followThrough: Int = 0
)

data class TrainingReportData(
    val athleteName: String,
    val position: String,
    val skillLevel: String,
    val dominantHand: String,
    val generatedDateLabel: String,
    val filterLabel: String,
    val activePlan: ActiveWeeklyPlan?,
    val sessions: List<TrainingSession>,
    val totalMinutes: Int,
    val totalReps: Long,
    val bestScore: Int,
    val averageScore: Int,
    val biomechanics: BiomechanicsAverages
)

fun buildTrainingReportData(
    profile: PlayerProfile?,
    sessions: List<TrainingSession>,
    activePlan: ActiveWeeklyPlan?,
    filterLabel: String = "All Modules",
    generatedAtMillis: Long = System.currentTimeMillis()
): TrainingReportData {
    val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    val totalMinutes = (sessions.sumOf { it.durationSeconds } / 60L).toInt()
    val totalReps = sessions.sumOf { it.repetitions }
    val bestScore = sessions.maxOfOrNull { it.overallScore.toInt() } ?: 0
    val averageScore = sessions
        .map { it.overallScore.toInt().coerceIn(0, 100) }
        .average()
        .takeIf { !it.isNaN() }
        ?.toInt() ?: 0

    val bio = if (sessions.isEmpty()) {
        BiomechanicsAverages()
    } else {
        BiomechanicsAverages(
            balance = sessions.map { it.balanceScore.coerceIn(0L, 100L) }.average().toInt(),
            knees = sessions.map { it.kneeScore.coerceIn(0L, 100L) }.average().toInt(),
            elbow = sessions.map { it.elbowScore.coerceIn(0L, 100L) }.average().toInt(),
            release = sessions.map { it.releaseScore.coerceIn(0L, 100L) }.average().toInt(),
            followThrough = sessions.map { it.followThroughScore.coerceIn(0L, 100L) }.average().toInt()
        )
    }

    return TrainingReportData(
        athleteName = profile?.displayName?.ifBlank { "Athlete" } ?: "Athlete",
        position = profile?.position?.ifBlank { "PG" } ?: "PG",
        skillLevel = profile?.skillLevel?.ifBlank { "Intermediate" } ?: "Intermediate",
        dominantHand = profile?.dominantHand?.ifBlank { "Right" } ?: "Right",
        generatedDateLabel = dateFmt.format(Date(generatedAtMillis)),
        filterLabel = filterLabel,
        activePlan = activePlan,
        sessions = sessions,
        totalMinutes = totalMinutes,
        totalReps = totalReps,
        bestScore = bestScore,
        averageScore = averageScore,
        biomechanics = bio
    )
}

fun sanitizePdfFileName(rawTitle: String, dateMillis: Long = System.currentTimeMillis()): String {
    val datePart = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(dateMillis))
    val cleaned = rawTitle
        .lowercase(Locale.US)
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .take(32)
        .ifBlank { "training_report" }
    return "basketmotion_${cleaned}_$datePart.pdf"
}
