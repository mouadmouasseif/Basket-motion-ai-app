package com.example.core.database

import com.example.domain.model.ExerciseHistory
import com.example.domain.model.PlayerProfile
import com.example.domain.model.TrainingSession
import com.google.firebase.Timestamp
import org.json.JSONObject
import java.util.Date

const val OFFLINE_LOCAL_USER_ID = "offline_local"

fun encodeCachedProfile(profile: PlayerProfile): String {
    return JSONObject().apply {
        put("id", profile.id)
        put("userId", profile.userId)
        put("displayName", profile.displayName)
        put("position", profile.position)
        put("skillLevel", profile.skillLevel)
        put("dominantHand", profile.dominantHand)
        put("heightCm", profile.heightCm)
        put("weightKg", profile.weightKg)
        put("trainingGoal", profile.trainingGoal)
        put("overallRating", profile.overallRating)
        put("shootingRating", profile.shootingRating)
        put("dribblingRating", profile.dribblingRating)
        put("totalSessions", profile.totalSessions)
        put("totalReps", profile.totalReps)
        put("totalMinutes", profile.totalMinutes)
        put("streakDays", profile.streakDays)
        put("discoverable", profile.discoverable)
    }.toString()
}

fun decodeCachedProfile(jsonStr: String?): PlayerProfile? {
    if (jsonStr.isNullOrBlank()) return null
    return runCatching {
        val obj = JSONObject(jsonStr)
        PlayerProfile(
            id = obj.optString("id"),
            userId = obj.optString("userId"),
            displayName = obj.optString("displayName").ifBlank { "Offline Athlete" },
            position = obj.optString("position").ifBlank { "PG" },
            skillLevel = obj.optString("skillLevel").ifBlank { "Intermediate" },
            dominantHand = obj.optString("dominantHand").ifBlank { "Right" },
            heightCm = obj.optLong("heightCm", 180L),
            weightKg = obj.optLong("weightKg", 75L),
            trainingGoal = obj.optString("trainingGoal").ifBlank { "Sharpen shooting consistency & ball handling" },
            overallRating = obj.optLong("overallRating", 72L),
            shootingRating = obj.optLong("shootingRating", 72L),
            dribblingRating = obj.optLong("dribblingRating", 72L),
            totalSessions = obj.optLong("totalSessions", 0L),
            totalReps = obj.optLong("totalReps", 0L),
            totalMinutes = obj.optLong("totalMinutes", 0L),
            streakDays = obj.optLong("streakDays", 0L),
            discoverable = obj.optBoolean("discoverable", false)
        )
    }.getOrNull()
}

fun defaultOfflineGuestProfile(): PlayerProfile = PlayerProfile(
    id = OFFLINE_LOCAL_USER_ID,
    userId = OFFLINE_LOCAL_USER_ID,
    displayName = "Court Athlete",
    position = "PG",
    skillLevel = "Intermediate",
    dominantHand = "Right",
    heightCm = 180L,
    weightKg = 75L,
    trainingGoal = "Sharpen shooting consistency & ball handling",
    overallRating = 72L,
    shootingRating = 72L,
    dribblingRating = 72L,
    discoverable = false
)

fun LocalTrainingSessionEntity.toTrainingSession(): TrainingSession = TrainingSession(
    id = id,
    userId = userId,
    moduleType = moduleType,
    moveName = moveName,
    durationSeconds = durationSeconds.toLong(),
    repetitions = repetitions.toLong(),
    overallScore = overallScore.toLong(),
    balanceScore = balanceScore.toLong(),
    kneeScore = kneeScore.toLong(),
    elbowScore = elbowScore.toLong(),
    releaseScore = releaseScore.toLong(),
    followThroughScore = followThroughScore.toLong(),
    feedbackSummary = feedbackSummary,
    modelVersion = if (syncedToCloud) "mlkit-pose-18.0" else "offline-pending",
    createdAt = Timestamp(Date(createdAtMillis)),
    updatedAt = Timestamp(Date(createdAtMillis))
)

fun LocalExerciseProgressEntity.toExerciseHistory(): ExerciseHistory = ExerciseHistory(
    id = drillKey,
    userId = userId,
    programId = programId,
    programTitle = programId,
    category = "",
    difficulty = "",
    drillTitle = drillTitle,
    durationMinutes = 10L,
    createdAt = Timestamp(Date(lastCompletedMillis)),
    updatedAt = Timestamp(Date(lastCompletedMillis))
)
