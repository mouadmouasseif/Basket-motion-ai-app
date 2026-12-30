package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.security.OperationType
import com.example.core.security.handleFirestoreError
import com.example.core.social.ContestFormat
import com.example.core.social.applyBracketScore
import com.example.core.social.determineContestWinner
import com.example.core.social.encodeBracketMatch
import com.example.core.social.maxPlayersForMode
import com.example.core.social.resolveSeriesScoreSubmission
import com.example.core.social.syncBracketRoster
import com.example.domain.model.Challenge
import com.example.domain.model.FriendRequest
import com.example.domain.model.NotificationItem
import com.example.domain.model.Team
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class SocialRepository private constructor(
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

    fun observeFriendRequests(userId: String): Flow<List<FriendRequest>> {
        if (userId.isBlank()) return flow { emit(emptyList()) }
        return db.collection("friend_requests")
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { it.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "friend_requests")
                }
                throw error
            }
    }

    fun observeMyTeams(userId: String): Flow<List<Team>> {
        if (userId.isBlank()) return flow { emit(emptyList()) }
        return db.collection("teams")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { it.toObjects(Team::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "teams")
                }
                throw error
            }
    }

    fun observeDiscoverableTeams(): Flow<List<Team>> =
        db.collection("teams")
            .whereEqualTo("discoverable", true)
            .snapshots()
            .map { it.toObjects(Team::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "teams")
                }
                throw error
            }

    fun observeChallenges(userId: String): Flow<List<Challenge>> {
        if (userId.isBlank()) return flow { emit(emptyList()) }
        val openFlow = db.collection("challenges")
            .whereEqualTo("openLobby", true)
            .snapshots()
            .map { it.toObjects(Challenge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

        val myFlow = db.collection("challenges")
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { it.toObjects(Challenge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

        return combine(openFlow, myFlow) { openList, myList ->
            (myList + openList).distinctBy { it.id }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            if (auth.currentUser?.uid == userId) {
                handleFirestoreError(fsError ?: error, OperationType.LIST, "challenges")
            }
            throw error
        }
    }

    fun observeChallenge(challengeId: String): Flow<Challenge?> {
        if (challengeId.isBlank()) return flow { emit(null) }
        return db.collection("challenges").document(challengeId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(Challenge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.GET, "challenges/$challengeId")
                }
                throw error
            }
    }

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> {
        if (userId.isBlank()) return flow { emit(emptyList()) }
        return db.collection("users").document(userId)
            .collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "users/$userId/notifications")
                }
                throw error
            }
    }

    suspend fun sendFriendRequest(
        toUid: String,
        toName: String,
        fromName: String,
        fromPosition: String
    ): Result<Unit> {
        var path = "friend_requests"
        return try {
            val uid = requireUserId()
            require(toUid != uid) { "Cannot add yourself as a friend." }
            val reqId = "fr_${listOf(uid, toUid).sorted().joinToString("_").take(80)}"
            path = "friend_requests/$reqId"
            val payload = mapOf(
                "fromUid" to uid,
                "toUid" to toUid,
                "fromName" to fromName.take(60),
                "toName" to toName.take(60),
                "fromPosition" to fromPosition.take(10),
                "status" to "pending",
                "participantUids" to listOf(uid, toUid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("friend_requests").document(reqId).set(payload).await()
            sendNotification(
                toUserId = toUid,
                type = "FRIEND_REQUEST",
                title = "New Friend Request",
                message = "$fromName wants to connect and train together.",
                referenceId = reqId
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondFriendRequest(requestId: String, accept: Boolean): Result<Unit> {
        val path = "friend_requests/$requestId"
        return try {
            requireUserId()
            val newStatus = if (accept) "accepted" else "declined"
            db.collection("friend_requests").document(requestId)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createTeam(name: String, tag: String, ownerName: String): Result<String> {
        var path = "teams"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(50)
            val cleanTag = tag.trim().uppercase().take(6).ifBlank { "BM" }
            require(cleanName.length >= 2) { "Team name must be at least 2 characters." }
            val teamId = "team_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val joinCode = UUID.randomUUID().toString().replace("-", "").uppercase().take(6)
            path = "teams/$teamId"
            val payload = mapOf(
                "name" to cleanName,
                "tag" to cleanTag,
                "ownerId" to uid,
                "joinCode" to joinCode,
                "memberUids" to listOf(uid),
                "memberNames" to listOf(ownerName.take(60)),
                "wins" to 0,
                "losses" to 0,
                "discoverable" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("teams").document(teamId).set(payload).await()
            Result.success(joinCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinTeamByCode(rawCode: String, playerName: String): Result<String> {
        val code = rawCode.removePrefix("BASKETMOTION:TEAM:").trim().uppercase()
        var path = "teams"
        return try {
            val uid = requireUserId()
            require(code.length == 6) { "Enter a valid 6-character team code." }
            val query = db.collection("teams")
                .whereEqualTo("discoverable", true)
                .whereEqualTo("joinCode", code)
                .get()
                .await()
            val doc = query.documents.firstOrNull()
                ?: return Result.failure(IllegalArgumentException("No discoverable team found with code $code"))
            path = doc.reference.path
            val team = doc.toObject(Team::class.java)
                ?: return Result.failure(IllegalStateException("Invalid team record"))
            if (uid in team.memberUids) {
                return Result.success(team.name)
            }
            doc.reference.update(
                mapOf(
                    "memberUids" to (team.memberUids + uid).distinct().take(25),
                    "memberNames" to (team.memberNames + playerName.take(60)).take(25),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(team.name)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createShootingContest(
        title: String,
        targetReps: Int,
        creatorName: String,
        invitedFriendUid: String? = null,
        format: String = ContestFormat.SINGLE.wireValue
    ): Result<String> {
        var path = "challenges"
        return try {
            val uid = requireUserId()
            val challengeId = "ch_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            path = "challenges/$challengeId"
            val cleanTitle = title.trim().take(80).ifBlank { "1v1 Shooting Contest" }
            val safeReps = targetReps.coerceIn(1, 500)
            val validFormat = ContestFormat.fromWire(format).wireValue
            val initialBrackets = if (validFormat == ContestFormat.BRACKET_4.wireValue) {
                syncBracketRoster(emptyList(), listOf(uid)).map(::encodeBracketMatch)
            } else {
                emptyList()
            }
            // Keep openLobby=true so invited/lobby players can read & join under Firestore rules
            // until all required slots are filled.
            val payload = mapOf(
                "creatorId" to uid,
                "creatorName" to creatorName.take(60),
                "title" to cleanTitle,
                "mode" to "1v1",
                "category" to "SHOOTING",
                "format" to validFormat,
                "currentRound" to 1,
                "roundHistory" to emptyList<String>(),
                "bracketMatches" to initialBrackets,
                "targetReps" to safeReps,
                "status" to "open",
                "participantUids" to listOf(uid),
                "participantScores" to mapOf(uid to 0),
                "openLobby" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("challenges").document(challengeId).set(payload).await()
            if (!invitedFriendUid.isNullOrBlank() && invitedFriendUid != uid) {
                sendNotification(
                    toUserId = invitedFriendUid,
                    type = "CHALLENGE_INVITE",
                    title = when (validFormat) {
                        ContestFormat.BEST_OF_3.wireValue -> "Best-of-3 Shooting Series"
                        ContestFormat.BRACKET_4.wireValue -> "4-Player Shooting Bracket"
                        else -> "1v1 Shooting Contest"
                    },
                    message = "$creatorName invited you to '$cleanTitle' ($safeReps reps)!",
                    referenceId = challengeId
                )
            }
            Result.success(challengeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun inviteFriendToChallenge(
        challenge: Challenge,
        friendUid: String,
        senderName: String
    ): Result<Unit> {
        val path = "users/$friendUid/notifications"
        return try {
            val uid = requireUserId()
            require(friendUid.isNotBlank() && friendUid != uid) { "Invalid friend selected." }
            val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val payload = mapOf(
                "userId" to friendUid,
                "senderId" to uid,
                "type" to "CHALLENGE_INVITE",
                "title" to "${challenge.mode} ${challenge.category} Invite",
                "message" to "$senderName invited you to '${challenge.title}' (${challenge.targetReps} reps).",
                "read" to false,
                "referenceId" to challenge.id,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(friendUid)
                .collection("notifications").document(notifId)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createChallenge(
        title: String,
        mode: String,
        category: String,
        targetReps: Int,
        creatorName: String,
        format: String = ContestFormat.SINGLE.wireValue
    ): Result<String> {
        var path = "challenges"
        return try {
            val uid = requireUserId()
            val challengeId = "ch_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            path = "challenges/$challengeId"
            val validCategory = when (category) {
                "SHOOTING", "DRIBBLING", "MOVES" -> category
                "ADVANCED_MOVE" -> "MOVES"
                else -> "SHOOTING"
            }
            val validFormat = ContestFormat.fromWire(format).wireValue
            val effectiveMode = if (validFormat == ContestFormat.BRACKET_4.wireValue) "1v1" else mode
            val initialBrackets = if (validFormat == ContestFormat.BRACKET_4.wireValue) {
                syncBracketRoster(emptyList(), listOf(uid)).map(::encodeBracketMatch)
            } else {
                emptyList()
            }
            val payload = mapOf(
                "creatorId" to uid,
                "creatorName" to creatorName.take(60),
                "title" to title.trim().take(80).ifBlank { "$effectiveMode $validCategory Showdown" },
                "mode" to effectiveMode,
                "category" to validCategory,
                "format" to validFormat,
                "currentRound" to 1,
                "roundHistory" to emptyList<String>(),
                "bracketMatches" to initialBrackets,
                "targetReps" to targetReps.coerceIn(1, 500),
                "status" to "open",
                "participantUids" to listOf(uid),
                "participantScores" to mapOf(uid to 0),
                "openLobby" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("challenges").document(challengeId).set(payload).await()
            Result.success(challengeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinChallenge(challenge: Challenge): Result<Unit> {
        val path = "challenges/${challenge.id}"
        return try {
            val uid = requireUserId()
            if (uid in challenge.participantUids) return Result.success(Unit)
            val maxPlayers = maxPlayersForMode(challenge.mode, challenge.format)
            val newParticipants = (challenge.participantUids + uid).distinct()
            val isFull = newParticipants.size >= maxPlayers
            val updatedBrackets = if (challenge.format == ContestFormat.BRACKET_4.wireValue) {
                syncBracketRoster(challenge.bracketMatches, newParticipants).map(::encodeBracketMatch)
            } else {
                challenge.bracketMatches
            }
            db.collection("challenges").document(challenge.id)
                .update(
                    mapOf(
                        "participantUids" to newParticipants,
                        "status" to if (isFull) "active" else "open",
                        "openLobby" to !isFull,
                        "bracketMatches" to updatedBrackets,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLiveContestScore(challengeId: String, newScore: Int): Result<Unit> {
        val path = "challenges/$challengeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("challenges").document(challengeId)
            val snap = docRef.get().await()
            val challenge = snap.toObject(Challenge::class.java)
                ?: return Result.failure(IllegalStateException("Contest not found."))
            if (uid !in challenge.participantUids) {
                return Result.failure(IllegalStateException("Join this contest before updating your score."))
            }
            if (challenge.status != "open" && challenge.status != "active") {
                return Result.success(Unit)
            }
            val updatedScores = challenge.participantScores.toMutableMap()
            updatedScores[uid] = newScore.coerceIn(0, 100).toLong()
            docRef.update(
                mapOf(
                    "participantScores" to updatedScores,
                    "status" to challenge.status,
                    "openLobby" to challenge.openLobby,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun finalizeContest(challengeId: String, finalScore: Int? = null): Result<Unit> {
        val path = "challenges/$challengeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("challenges").document(challengeId)
            val snap = docRef.get().await()
            val challenge = snap.toObject(Challenge::class.java)
                ?: return Result.failure(IllegalStateException("Contest not found."))
            val updatedScores = challenge.participantScores.toMutableMap()
            if (finalScore != null && uid in challenge.participantUids) {
                updatedScores[uid] = finalScore.coerceIn(0, 100).toLong()
            }
            when (ContestFormat.fromWire(challenge.format)) {
                ContestFormat.BEST_OF_3 -> {
                    val resolution = resolveSeriesScoreSubmission(challenge, updatedScores)
                    val payload = mutableMapOf<String, Any>(
                        "participantScores" to resolution.nextScores,
                        "status" to resolution.status,
                        "openLobby" to resolution.openLobby,
                        "currentRound" to resolution.currentRound,
                        "roundHistory" to resolution.roundHistory,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (resolution.winnerId != null) payload["winnerId"] = resolution.winnerId
                    docRef.update(payload).await()
                }
                ContestFormat.BRACKET_4 -> {
                    val scoreToUse = updatedScores[uid] ?: finalScore?.toLong() ?: 0L
                    val synced = syncBracketRoster(challenge.bracketMatches, challenge.participantUids)
                    val result = if (scoreToUse > 0L) applyBracketScore(synced, uid, scoreToUse)
                    else {
                        val finalMatch = synced.firstOrNull { it.slot == "FINAL" }
                        com.example.core.social.BracketScoreResult(
                            matches = synced,
                            tournamentWinnerUid = finalMatch?.winnerUid?.ifBlank { null },
                            isCompleted = finalMatch?.isCompleted == true
                        )
                    }
                    val payload = mutableMapOf<String, Any>(
                        "participantScores" to updatedScores,
                        "bracketMatches" to result.matches.map(::encodeBracketMatch),
                        "status" to if (result.isCompleted) "completed" else challenge.status,
                        "openLobby" to if (result.isCompleted) false else challenge.openLobby,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (result.tournamentWinnerUid != null) payload["winnerId"] = result.tournamentWinnerUid
                    docRef.update(payload).await()
                }
                ContestFormat.SINGLE -> {
                    val winner = determineContestWinner(updatedScores, challenge.participantUids)
                    val payload = mutableMapOf<String, Any>(
                        "participantScores" to updatedScores,
                        "status" to "completed",
                        "openLobby" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (winner != null) payload["winnerId"] = winner
                    docRef.update(payload).await()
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

    suspend fun triggerOvertimeTiebreaker(challengeId: String): Result<Unit> {
        val path = "challenges/$challengeId"
        return try {
            requireUserId()
            val docRef = db.collection("challenges").document(challengeId)
            val snap = docRef.get().await()
            val challenge = snap.toObject(Challenge::class.java)
                ?: return Result.failure(IllegalStateException("Contest not found."))
            val zeroScores = challenge.participantUids.associateWith { 0L }
            val nextRound = (challenge.currentRound + 1L).coerceAtMost(5L)
            docRef.update(
                mapOf(
                    "participantScores" to zeroScores,
                    "status" to "active",
                    "openLobby" to false,
                    "currentRound" to nextRound,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitChallengeScore(challenge: Challenge, score: Int): Result<Unit> {
        val path = "challenges/${challenge.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("challenges").document(challenge.id)
            val latest = docRef.get().await().toObject(Challenge::class.java) ?: challenge
            val cleanScore = score.coerceIn(1, 100).toLong()
            val updatedScores = latest.participantScores.toMutableMap()
            updatedScores[uid] = cleanScore

            when (ContestFormat.fromWire(latest.format)) {
                ContestFormat.BEST_OF_3 -> {
                    val resolution = resolveSeriesScoreSubmission(latest, updatedScores)
                    val payload = mutableMapOf<String, Any>(
                        "participantScores" to resolution.nextScores,
                        "status" to resolution.status,
                        "openLobby" to resolution.openLobby,
                        "currentRound" to resolution.currentRound,
                        "roundHistory" to resolution.roundHistory,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (resolution.winnerId != null) payload["winnerId"] = resolution.winnerId
                    docRef.update(payload).await()
                }
                ContestFormat.BRACKET_4 -> {
                    val synced = syncBracketRoster(latest.bracketMatches, latest.participantUids)
                    val bracketRes = applyBracketScore(synced, uid, cleanScore)
                    val isFull = latest.participantUids.size >= maxPlayersForMode(latest.mode, latest.format)
                    val nextStatus = when {
                        bracketRes.isCompleted -> "completed"
                        isFull -> "active"
                        else -> latest.status
                    }
                    val payload = mutableMapOf<String, Any>(
                        "participantScores" to updatedScores,
                        "bracketMatches" to bracketRes.matches.map(::encodeBracketMatch),
                        "status" to nextStatus,
                        "openLobby" to if (bracketRes.isCompleted || isFull) false else latest.openLobby,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (bracketRes.tournamentWinnerUid != null) {
                        payload["winnerId"] = bracketRes.tournamentWinnerUid
                    }
                    docRef.update(payload).await()
                }
                ContestFormat.SINGLE -> {
                    val allScored = latest.participantUids.size >= 2 &&
                        latest.participantUids.all { (updatedScores[it] ?: 0L) > 0L }
                    val winner = if (allScored) {
                        determineContestWinner(updatedScores, latest.participantUids)
                    } else null

                    // Automatic sudden-death OT tiebreaker if all participants tied with > 0 score!
                    if (allScored && winner == null && latest.currentRound < 5L) {
                        val nextRound = (latest.currentRound + 1L).coerceAtMost(5L)
                        val tieEntry = com.example.core.social.encodeSeriesRoundEntry(
                            com.example.core.social.SeriesRoundEntry(
                                roundNumber = latest.currentRound.toInt(),
                                scores = updatedScores,
                                winnerUid = null
                            )
                        )
                        val zeroScores = latest.participantUids.associateWith { 0L }
                        docRef.update(
                            mapOf(
                                "participantScores" to zeroScores,
                                "status" to "active",
                                "openLobby" to false,
                                "currentRound" to nextRound,
                                "roundHistory" to (latest.roundHistory + tieEntry).take(12),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } else {
                        val nextStatus = when {
                            allScored -> "completed"
                            latest.participantUids.size >= 2 -> "active"
                            else -> "open"
                        }
                        val nextOpenLobby = when {
                            allScored -> false
                            latest.participantUids.size >= maxPlayersForMode(latest.mode, latest.format) -> false
                            else -> latest.openLobby
                        }
                        val payload = mutableMapOf<String, Any>(
                            "participantScores" to updatedScores,
                            "status" to nextStatus,
                            "openLobby" to nextOpenLobby,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (winner != null) payload["winnerId"] = winner
                        docRef.update(payload).await()
                    }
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

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid/notifications/$notificationId"
            db.collection("users").document(uid)
                .collection("notifications").document(notificationId)
                .update(
                    mapOf(
                        "read" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun sendNotification(
        toUserId: String,
        type: String,
        title: String,
        message: String,
        referenceId: String?
    ) {
        val uid = auth.currentUser?.uid ?: return
        val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val payload = mapOf(
            "userId" to toUserId,
            "senderId" to uid,
            "type" to type,
            "title" to title.take(100),
            "message" to message.take(400),
            "read" to false,
            "referenceId" to referenceId,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        runCatching {
            db.collection("users").document(toUserId)
                .collection("notifications").document(notifId)
                .set(payload).await()
        }
    }
}
