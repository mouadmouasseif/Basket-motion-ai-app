package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val language: String = "en",
    val notificationsEnabled: Boolean = true,
    val publicProfile: Boolean = true,
    val onboardingCompleted: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val position: String = "PG",
    val skillLevel: String = "Intermediate",
    val dominantHand: String = "Right",
    val heightCm: Long = 180L,
    val weightKg: Long = 75L,
    val trainingGoal: String = "Sharpen shooting consistency & ball handling",
    val overallRating: Long = 72L,
    val shootingRating: Long = 72L,
    val dribblingRating: Long = 72L,
    val totalSessions: Long = 0L,
    val totalReps: Long = 0L,
    val totalMinutes: Long = 0L,
    val streakDays: Long = 0L,
    val discoverable: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TrainingSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val moduleType: String = "SHOOTING",
    val moveName: String = "Jump Shot",
    val durationSeconds: Long = 0L,
    val repetitions: Long = 0L,
    val overallScore: Long = 0L,
    val balanceScore: Long = 0L,
    val kneeScore: Long = 0L,
    val elbowScore: Long = 0L,
    val releaseScore: Long = 0L,
    val followThroughScore: Long = 0L,
    val feedbackSummary: String = "",
    val strengths: List<String> = emptyList(),
    val improvements: List<String> = emptyList(),
    val modelVersion: String = "mlkit-pose-18.0",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExerciseHistory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val programId: String = "",
    val programTitle: String = "",
    val category: String = "",
    val difficulty: String = "",
    val drillTitle: String = "",
    val durationMinutes: Long = 10L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiAnalysis(
    @DocumentId val id: String = "",
    val userId: String = "",
    val analysisType: String = "COACH_TIP",
    val title: String = "",
    val summary: String = "",
    val recommendations: List<String> = emptyList(),
    val focusAreas: List<String> = emptyList(),
    val modelUsed: String = "gemini-4-hydrogen",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val fromName: String = "",
    val toName: String = "",
    val fromPosition: String = "PG",
    val status: String = "pending",
    val participantUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Team(
    @DocumentId val id: String = "",
    val name: String = "",
    val tag: String = "",
    val ownerId: String = "",
    val joinCode: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: List<String> = emptyList(),
    val wins: Long = 0L,
    val losses: Long = 0L,
    val discoverable: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Challenge(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val title: String = "",
    val mode: String = "1v1",
    val category: String = "SHOOTING",
    val format: String = "SINGLE",
    val currentRound: Long = 1L,
    val roundHistory: List<String> = emptyList(),
    val bracketMatches: List<String> = emptyList(),
    val targetReps: Long = 20L,
    val status: String = "open",
    val participantUids: List<String> = emptyList(),
    val participantScores: Map<String, Long> = emptyMap(),
    val winnerId: String? = null,
    val openLobby: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderId: String = "",
    val type: String = "COACH_ALERT",
    val title: String = "",
    val message: String = "",
    val read: Boolean = false,
    val referenceId: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)
