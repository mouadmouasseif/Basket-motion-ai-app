package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.database.BasketMotionDao
import com.example.core.database.BasketMotionDatabase
import com.example.core.database.LocalExerciseProgressEntity
import com.example.core.database.LocalTrainingSessionEntity
import com.example.core.database.OFFLINE_LOCAL_USER_ID
import com.example.core.database.toExerciseHistory
import com.example.core.database.toTrainingSession
import com.example.core.security.OperationType
import com.example.core.security.handleFirestoreError
import com.example.domain.model.AiAnalysis
import com.example.domain.model.ExerciseHistory
import com.example.domain.model.TrainingSession
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.tasks.await
import java.util.UUID
import kotlin.math.roundToInt

class TrainingRepository private constructor(
    dbProvider: () -> FirebaseFirestore,
    daoProvider: () -> BasketMotionDao,
    authProvider: () -> FirebaseAuth
) {
    private val db: FirebaseFirestore by lazy(dbProvider)
    private val dao: BasketMotionDao by lazy(daoProvider)
    private val auth: FirebaseAuth by lazy(authProvider)

    constructor(
        db: FirebaseFirestore,
        dao: BasketMotionDao,
        auth: FirebaseAuth = Firebase.auth
    ) : this(
        dbProvider = { db },
        daoProvider = { dao },
        authProvider = { auth }
    )

    constructor(context: Context) : this(
        dbProvider = {
            FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
        },
        daoProvider = { BasketMotionDatabase.getInstance(context).basketMotionDao() },
        authProvider = { Firebase.auth }
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeSessions(userId: String): Flow<List<TrainingSession>> {
        if (userId.isBlank()) return flow { emit(emptyList()) }
        val path = "users/$userId/training_sessions"
        return db.collection("users").document(userId)
            .collection("training_sessions")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(TrainingSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .onEach { sessions ->
                // Keep offline Room cache synchronized
                val entities = sessions.map { s ->
                    LocalTrainingSessionEntity(
                        id = s.id,
                        userId = userId,
                        moduleType = s.moduleType,
                        moveName = s.moveName,
                        durationSeconds = s.durationSeconds.toInt(),
                        repetitions = s.repetitions.toInt(),
                        overallScore = s.overallScore.toInt(),
                        balanceScore = s.balanceScore.toInt(),
                        kneeScore = s.kneeScore.toInt(),
                        elbowScore = s.elbowScore.toInt(),
                        releaseScore = s.releaseScore.toInt(),
                        followThroughScore = s.followThroughScore.toInt(),
                        feedbackSummary = s.feedbackSummary,
                        createdAtMillis = s.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                        syncedToCloud = true
                    )
                }
                if (entities.isNotEmpty()) {
                    dao.upsertSessions(entities)
                }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeOfflineCachedSessions(userId: String): Flow<List<LocalTrainingSessionEntity>> =
        dao.observeSessions(userId)

    fun observeOfflineSessionsAsDomain(userId: String): Flow<List<TrainingSession>> =
        dao.observeSessions(userId).map { list -> list.map { it.toTrainingSession() } }

    fun observeOfflineExerciseHistoryAsDomain(userId: String): Flow<List<ExerciseHistory>> =
        dao.observeExerciseProgress(userId).map { list -> list.map { it.toExerciseHistory() } }

    fun observePendingSyncCount(userId: String): Flow<Int> =
        dao.observePendingSyncCount(userId)

    fun observeExerciseHistory(userId: String): Flow<List<ExerciseHistory>> {
        if (userId.isBlank()) return flow { emit(emptyList()) }
        val path = "users/$userId/exercise_history"
        return db.collection("users").document(userId)
            .collection("exercise_history")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ExerciseHistory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeAiAnalyses(userId: String): Flow<List<AiAnalysis>> {
        if (userId.isBlank()) return flow { emit(emptyList()) }
        val path = "users/$userId/ai_analysis"
        return db.collection("users").document(userId)
            .collection("ai_analysis")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AiAnalysis::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    suspend fun recordTrainingSession(
        session: TrainingSession,
        offlineOnly: Boolean = false
    ): Result<String> {
        var path = "users"
        val sessionId = "sess_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val localUid = auth.currentUser?.uid ?: session.userId.ifBlank { OFFLINE_LOCAL_USER_ID }
        return try {
            // Save locally first for offline-first resilience
            dao.upsertSession(
                LocalTrainingSessionEntity(
                    id = sessionId,
                    userId = localUid,
                    moduleType = session.moduleType,
                    moveName = session.moveName.trim().take(80).ifBlank { "Drill" },
                    durationSeconds = session.durationSeconds.toInt().coerceIn(0, 86400),
                    repetitions = session.repetitions.toInt().coerceIn(0, 50000),
                    overallScore = session.overallScore.toInt().coerceIn(0, 100),
                    balanceScore = session.balanceScore.toInt().coerceIn(0, 100),
                    kneeScore = session.kneeScore.toInt().coerceIn(0, 100),
                    elbowScore = session.elbowScore.toInt().coerceIn(0, 100),
                    releaseScore = session.releaseScore.toInt().coerceIn(0, 100),
                    followThroughScore = session.followThroughScore.toInt().coerceIn(0, 100),
                    feedbackSummary = session.feedbackSummary.take(1000),
                    createdAtMillis = System.currentTimeMillis(),
                    syncedToCloud = false
                )
            )

            if (offlineOnly || auth.currentUser == null || localUid == OFFLINE_LOCAL_USER_ID) {
                return Result.success(sessionId)
            }

            val uid = requireUserId()
            path = "users/$uid/training_sessions/$sessionId"

            val payload = mapOf(
                "userId" to uid,
                "moduleType" to session.moduleType,
                "moveName" to session.moveName.trim().take(80).ifBlank { "Drill" },
                "durationSeconds" to session.durationSeconds.toInt().coerceIn(0, 86400),
                "repetitions" to session.repetitions.toInt().coerceIn(0, 50000),
                "overallScore" to session.overallScore.toInt().coerceIn(0, 100),
                "balanceScore" to session.balanceScore.toInt().coerceIn(0, 100),
                "kneeScore" to session.kneeScore.toInt().coerceIn(0, 100),
                "elbowScore" to session.elbowScore.toInt().coerceIn(0, 100),
                "releaseScore" to session.releaseScore.toInt().coerceIn(0, 100),
                "followThroughScore" to session.followThroughScore.toInt().coerceIn(0, 100),
                "feedbackSummary" to session.feedbackSummary.take(1000),
                "strengths" to session.strengths.take(10).map { it.take(160) },
                "improvements" to session.improvements.take(10).map { it.take(160) },
                "modelVersion" to session.modelVersion.take(40),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.collection("users").document(uid)
                .collection("training_sessions").document(sessionId)
                .set(payload)
                .await()

            dao.markSessionSynced(sessionId)

            // Update aggregate ratings on player_profiles/{uid} if profile exists
            val profileRef = db.collection("player_profiles").document(uid)
            val profileSnap = profileRef.get().await()
            if (profileSnap.exists()) {
                val curSessions = (profileSnap.getLong("totalSessions") ?: 0L).toInt()
                val curReps = (profileSnap.getLong("totalReps") ?: 0L).toInt()
                val curMin = (profileSnap.getLong("totalMinutes") ?: 0L).toInt()
                val curShoot = (profileSnap.getLong("shootingRating") ?: 72L).toInt()
                val curDrib = (profileSnap.getLong("dribblingRating") ?: 72L).toInt()
                val score = session.overallScore.toInt().coerceIn(40, 100)
                val newShoot = if (session.moduleType == "SHOOTING") ((curShoot * 0.7f) + (score * 0.3f)).roundToInt() else curShoot
                val newDrib = if (session.moduleType == "DRIBBLING" || session.moduleType == "ADVANCED_MOVE") ((curDrib * 0.7f) + (score * 0.3f)).roundToInt() else curDrib
                val newOverall = ((newShoot + newDrib) / 2f).roundToInt().coerceIn(50, 99)

                profileRef.update(
                    mapOf(
                        "totalSessions" to curSessions + 1,
                        "totalReps" to curReps + session.repetitions.toInt(),
                        "totalMinutes" to curMin + ((session.durationSeconds / 60L).toInt().coerceAtLeast(1)),
                        "shootingRating" to newShoot,
                        "dribblingRating" to newDrib,
                        "overallRating" to newOverall,
                        "streakDays" to ((profileSnap.getLong("streakDays") ?: 0L).toInt().coerceAtLeast(1)),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(sessionId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                // Keep locally saved with syncedToCloud = false so user never loses workout
                Result.success(sessionId)
            } else {
                handleFirestoreError(e, OperationType.CREATE, path)
                Result.failure(e)
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncPendingSessions(userId: String): Result<Int> {
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Sign in with Google to sync offline sessions."))
            if (uid != userId || userId == OFFLINE_LOCAL_USER_ID) {
                return Result.success(0)
            }
            val pending = dao.getPendingSyncSessions(uid)
            var syncedCount = 0
            for (entity in pending) {
                val payload = mapOf(
                    "userId" to uid,
                    "moduleType" to entity.moduleType,
                    "moveName" to entity.moveName.trim().take(80).ifBlank { "Drill" },
                    "durationSeconds" to entity.durationSeconds.coerceIn(0, 86400),
                    "repetitions" to entity.repetitions.coerceIn(0, 50000),
                    "overallScore" to entity.overallScore.coerceIn(0, 100),
                    "balanceScore" to entity.balanceScore.coerceIn(0, 100),
                    "kneeScore" to entity.kneeScore.coerceIn(0, 100),
                    "elbowScore" to entity.elbowScore.coerceIn(0, 100),
                    "releaseScore" to entity.releaseScore.coerceIn(0, 100),
                    "followThroughScore" to entity.followThroughScore.coerceIn(0, 100),
                    "feedbackSummary" to entity.feedbackSummary.take(1000),
                    "strengths" to emptyList<String>(),
                    "improvements" to emptyList<String>(),
                    "modelVersion" to "mlkit-pose-18.0",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("users").document(uid)
                    .collection("training_sessions").document(entity.id)
                    .set(payload)
                    .await()
                dao.markSessionSynced(entity.id)
                syncedCount++
            }
            Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$userId/training_sessions")
            Result.failure(e)
        }
    }

    suspend fun logCompletedDrill(
        programId: String,
        programTitle: String,
        category: String,
        difficulty: String,
        drillTitle: String,
        durationMinutes: Int,
        offlineOnly: Boolean = false,
        fallbackUserId: String = OFFLINE_LOCAL_USER_ID
    ): Result<Unit> {
        var path = "users"
        val localUid = auth.currentUser?.uid ?: fallbackUserId
        return try {
            dao.upsertExerciseProgress(
                LocalExerciseProgressEntity(
                    drillKey = "${localUid}_${programId}_${drillTitle}",
                    userId = localUid,
                    programId = programId,
                    drillTitle = drillTitle,
                    completedCount = 1,
                    lastCompletedMillis = System.currentTimeMillis()
                )
            )
            if (offlineOnly || auth.currentUser == null || localUid == OFFLINE_LOCAL_USER_ID) {
                return Result.success(Unit)
            }
            val uid = requireUserId()
            val historyId = "hist_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            path = "users/$uid/exercise_history/$historyId"
            val payload = mapOf(
                "userId" to uid,
                "programId" to programId.take(64),
                "programTitle" to programTitle.take(100),
                "category" to category.take(40),
                "difficulty" to difficulty.take(30),
                "drillTitle" to drillTitle.take(100),
                "durationMinutes" to durationMinutes.coerceIn(1, 300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("exercise_history").document(historyId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                Result.success(Unit)
            } else {
                handleFirestoreError(e, OperationType.CREATE, path)
                Result.failure(e)
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAiAnalysis(
        analysisType: String,
        title: String,
        summary: String,
        recommendations: List<String>,
        focusAreas: List<String>,
        modelUsed: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val analysisId = "ai_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            path = "users/$uid/ai_analysis/$analysisId"
            val payload = mapOf(
                "userId" to uid,
                "analysisType" to analysisType,
                "title" to title.take(120),
                "summary" to summary.take(4000),
                "recommendations" to recommendations.take(12).map { it.take(300) },
                "focusAreas" to focusAreas.take(8).map { it.take(80) },
                "modelUsed" to modelUsed.take(60),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("ai_analysis").document(analysisId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
