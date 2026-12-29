package com.example.core.social

import com.example.domain.model.Challenge
import com.example.domain.model.FriendRequest
import com.example.domain.model.PlayerProfile
import kotlin.math.roundToInt

data class ContestFriend(
    val userId: String,
    val displayName: String,
    val position: String,
    val shootingRating: Long,
    val overallRating: Long,
    val isAcceptedFriend: Boolean
)

/**
 * Computes a live competitive 1v1 shooting score on a 0..100 scale.
 * - 60% comes from completing target reps.
 * - 40% comes from average biomechanical shooting form quality.
 */
fun computeLiveContestScore(
    shotsDetected: Int,
    avgFormScore: Int,
    targetReps: Int
): Int {
    if (shotsDetected <= 0 && avgFormScore <= 0) return 0
    val safeTarget = targetReps.coerceAtLeast(1)
    val repRatio = (shotsDetected.toDouble() / safeTarget.toDouble()).coerceIn(0.0, 1.0)
    val formRatio = avgFormScore.coerceIn(0, 100).toDouble() / 100.0
    val raw = (repRatio * 60.0) + (formRatio * 40.0)
    return raw.roundToInt().coerceIn(0, 100)
}

/**
 * Determines the contest winner UID from participant scores.
 * Returns null when fewer than 2 participants exist, no positive score is recorded,
 * or the top score is tied.
 */
fun determineContestWinner(
    participantScores: Map<String, Long>,
    participantUids: List<String>
): String? {
    if (participantUids.size < 2) return null
    val ranked = participantUids
        .distinct()
        .map { uid -> uid to (participantScores[uid] ?: 0L) }
        .sortedByDescending { it.second }
    val top = ranked.firstOrNull() ?: return null
    val runnerUp = ranked.getOrNull(1) ?: return null
    if (top.second <= 0L) return null
    if (top.second == runnerUp.second) return null
    return top.first
}

/**
 * Returns the maximum number of players allowed for a challenge mode.
 */
fun maxPlayersForMode(mode: String): Int = when (mode) {
    "1v1" -> 2
    "3v3" -> 6
    "5v5" -> 10
    else -> 2
}

/**
 * Resolves a human-readable display name for any participant UID in a challenge.
 */
fun resolveContestPlayerName(
    uid: String,
    challenge: Challenge,
    currentUserId: String,
    currentUserName: String,
    discoverablePlayers: List<PlayerProfile>,
    friendRequests: List<FriendRequest>
): String {
    if (uid == currentUserId && currentUserName.isNotBlank()) return currentUserName
    if (uid == challenge.creatorId && challenge.creatorName.isNotBlank()) return challenge.creatorName
    discoverablePlayers.firstOrNull { it.userId == uid }?.displayName?.takeIf { it.isNotBlank() }?.let { return it }
    friendRequests.firstOrNull { it.fromUid == uid }?.fromName?.takeIf { it.isNotBlank() }?.let { return it }
    friendRequests.firstOrNull { it.toUid == uid }?.toName?.takeIf { it.isNotBlank() }?.let { return it }
    return "Baller"
}

/**
 * Builds the invite picker list with accepted friends ranked first, followed by
 * other discoverable players (excluding self and already-joined participants).
 */
fun resolveContestInviteCandidates(
    currentUserId: String,
    excludedUids: Set<String>,
    friendRequests: List<FriendRequest>,
    discoverablePlayers: List<PlayerProfile>
): List<ContestFriend> {
    val profileByUid = discoverablePlayers.associateBy { it.userId }
    val acceptedMap = linkedMapOf<String, ContestFriend>()

    friendRequests
        .filter { it.status == "accepted" }
        .forEach { req ->
            val peerUid = if (req.fromUid == currentUserId) req.toUid else req.fromUid
            if (peerUid.isBlank() || peerUid == currentUserId || peerUid in excludedUids) return@forEach
            val peerName = if (req.fromUid == currentUserId) req.toName else req.fromName
            val p = profileByUid[peerUid]
            acceptedMap[peerUid] = ContestFriend(
                userId = peerUid,
                displayName = p?.displayName?.ifBlank { peerName } ?: peerName,
                position = p?.position ?: req.fromPosition.ifBlank { "PG" },
                shootingRating = p?.shootingRating ?: 72L,
                overallRating = p?.overallRating ?: 72L,
                isAcceptedFriend = true
            )
        }

    val others = discoverablePlayers
        .filter { it.userId.isNotBlank() && it.userId != currentUserId && it.userId !in excludedUids && it.userId !in acceptedMap }
        .sortedByDescending { it.shootingRating }
        .map { p ->
            ContestFriend(
                userId = p.userId,
                displayName = p.displayName,
                position = p.position,
                shootingRating = p.shootingRating,
                overallRating = p.overallRating,
                isAcceptedFriend = false
            )
        }

    return acceptedMap.values.toList() + others
}
