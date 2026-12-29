package com.example.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "local_training_sessions")
data class LocalTrainingSessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val moduleType: String,
    val moveName: String,
    val durationSeconds: Int,
    val repetitions: Int,
    val overallScore: Int,
    val balanceScore: Int,
    val kneeScore: Int,
    val elbowScore: Int,
    val releaseScore: Int,
    val followThroughScore: Int,
    val feedbackSummary: String,
    val createdAtMillis: Long,
    val syncedToCloud: Boolean = false
)

@Entity(tableName = "local_exercise_progress")
data class LocalExerciseProgressEntity(
    @PrimaryKey val drillKey: String,
    val userId: String,
    val programId: String,
    val drillTitle: String,
    val completedCount: Int,
    val lastCompletedMillis: Long
)
