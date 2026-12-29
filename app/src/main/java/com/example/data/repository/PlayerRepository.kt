package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.security.OperationType
import com.example.core.security.handleFirestoreError
import com.example.domain.model.PlayerProfile
import com.example.domain.model.UserAccount
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PlayerRepository private constructor(
    dbProvider: () -> FirebaseFirestore,
    authProvider: () -> FirebaseAuth
) {
    private val db: FirebaseFirestore by lazy(dbProvider)
    private val auth: FirebaseAuth by lazy(authProvider)

    constructor(
        db: FirebaseFirestore,
        auth: FirebaseAuth = Firebase.auth
    ) : this(
        dbProvider = { db },
        authProvider = { auth }
    )

    constructor(context: Context) : this(
        dbProvider = {
            FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
        },
        authProvider = { Firebase.auth }
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeUserAccount(userId: String): Flow<UserAccount?> {
        if (userId.isBlank()) return flow { emit(null) }
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.GET, path)
                }
                throw error
            }
    }

    fun observePlayerProfile(userId: String): Flow<PlayerProfile?> {
        if (userId.isBlank()) return flow { emit(null) }
        val path = "player_profiles/$userId"
        return db.collection("player_profiles").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.GET, path)
                }
                throw error
            }
    }

    fun observeDiscoverablePlayers(): Flow<List<PlayerProfile>> =
        db.collection("player_profiles")
            .whereEqualTo("discoverable", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.overallRating }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "player_profiles")
                }
                throw error
            }

    suspend fun ensureUserAccount(languageCode: String = "en"): Result<Unit> {
        val currentUser = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = currentUser.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to (currentUser.displayName?.take(60)?.ifBlank { "Baller" } ?: "Baller"),
                    "email" to (currentUser.email ?: ""),
                    "photoUrl" to currentUser.photoUrl?.toString(),
                    "language" to languageCode,
                    "notificationsEnabled" to true,
                    "publicProfile" to true,
                    "onboardingCompleted" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun savePlayerProfile(
        displayName: String,
        position: String,
        skillLevel: String,
        dominantHand: String,
        heightCm: Int,
        weightKg: Int,
        trainingGoal: String,
        discoverable: Boolean
    ): Result<Unit> {
        var path = "player_profiles"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60)
            require(cleanName.length >= 2) { "Display name must be at least 2 characters." }
            val cleanHeight = heightCm.coerceIn(120, 250)
            val cleanWeight = weightKg.coerceIn(35, 200)
            val cleanGoal = trainingGoal.trim().take(200).ifBlank { "Improve shooting and handles" }

            path = "player_profiles/$uid"
            val docRef = db.collection("player_profiles").document(uid)
            val existingSnap = docRef.get().await()
            if (!existingSnap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "position" to position,
                    "skillLevel" to skillLevel,
                    "dominantHand" to dominantHand,
                    "heightCm" to cleanHeight,
                    "weightKg" to cleanWeight,
                    "trainingGoal" to cleanGoal,
                    "overallRating" to 72,
                    "shootingRating" to 72,
                    "dribblingRating" to 72,
                    "totalSessions" to 0,
                    "totalReps" to 0,
                    "totalMinutes" to 0,
                    "streakDays" to 0,
                    "discoverable" to discoverable,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "position" to position,
                        "skillLevel" to skillLevel,
                        "dominantHand" to dominantHand,
                        "heightCm" to cleanHeight,
                        "weightKg" to cleanWeight,
                        "trainingGoal" to cleanGoal,
                        "discoverable" to discoverable,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Keep UserAccount displayName/publicProfile in sync if present
            val userRef = db.collection("users").document(uid)
            if (userRef.get().await().exists()) {
                userRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "publicProfile" to discoverable,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        language: String? = null,
        notificationsEnabled: Boolean? = null,
        publicProfile: Boolean? = null
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (language != null) updates["language"] = language
            if (notificationsEnabled != null) updates["notificationsEnabled"] = notificationsEnabled
            if (publicProfile != null) updates["publicProfile"] = publicProfile

            val userRef = db.collection("users").document(uid)
            if (userRef.get().await().exists()) {
                userRef.update(updates).await()
            }
            if (publicProfile != null) {
                val profileRef = db.collection("player_profiles").document(uid)
                if (profileRef.get().await().exists()) {
                    profileRef.update(
                        mapOf(
                            "discoverable" to publicProfile,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccountDataAndAuth(): Result<Unit> {
        var path = "users"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Not signed in")
            val uid = user.uid
            path = "users/$uid"

            // Delete user-owned subcollections cleanly
            for (sub in listOf("training_sessions", "exercise_history", "ai_analysis", "notifications")) {
                val docs = db.collection("users").document(uid).collection(sub).get().await()
                for (doc in docs.documents) {
                    doc.reference.delete().await()
                }
            }
            db.collection("player_profiles").document(uid).delete().await()
            db.collection("users").document(uid).delete().await()
            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
