package com.example.core.social

import com.example.domain.model.Challenge
import com.example.domain.model.FriendRequest
import com.example.domain.model.PlayerProfile
import kotlin.math.roundToInt

enum class ContestFormat(val wireValue: String) {
    SINGLE("SINGLE"),
    BEST_OF_3("BEST_OF_3"),
    BRACKET_4("BRACKET_4");

    companion object {
        fun fromWire(value: String?): ContestFormat =
            entries.firstOrNull { it.wireValue == value } ?: SINGLE
    }
}

data class SeriesRoundEntry(
    val roundNumber: Int,
    val scores: Map<String, Long>,
    val winnerUid: String? // null when tied / OT
)

data class SeriesProgress(
    val rounds: List<SeriesRoundEntry>,
    val winsByUid: Map<String, Int>,
    val currentRound: Int,
    val isOvertime: Boolean,
    val seriesWinnerUid: String?
)

data class BracketMatch(
    val slot: String, // "SF1", "SF2", "FINAL"
    val playerA: String,
    val playerB: String,
    val scoreA: Long,
    val scoreB: Long,
    val winnerUid: String,
    val otCount: Int = 0
) {
    val isReady: Boolean get() = playerA.isNotBlank() && playerB.isNotBlank()
    val isCompleted: Boolean get() = winnerUid.isNotBlank()
}

data class PlayerSeasonRecord(
    val wins: Int,
    val losses: Int,
    val ties: Int,
    val tournamentsWon: Int,
    val currentStreak: Int,
    val completedCount: Int
)

data class ContestFriend(
    val userId: String,
    val displayName: String,
    val position: String,
    val shootingRating: Long,
    val overallRating: Long,
    val isAcceptedFriend: Boolean
)

/**
 * Computes a live competitive shooting score on a 0..100 scale.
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

fun maxPlayersForMode(mode: String, format: String = ContestFormat.SINGLE.wireValue): Int {
    if (format == ContestFormat.BRACKET_4.wireValue) return 4
    return when (mode) {
        "1v1" -> 2
        "3v3" -> 6
        "5v5" -> 10
        else -> 2
    }
}

// --- Multi-Round Best-of-3 & Sudden-Death OT ---

fun encodeSeriesRoundEntry(entry: SeriesRoundEntry): String {
    val scoresPart = entry.scores.entries.joinToString(",") { "${it.key}:${it.value}" }
    val winnerPart = entry.winnerUid.orEmpty()
    return "${entry.roundNumber}|$scoresPart|$winnerPart"
}

fun parseSeriesRoundHistory(raw: List<String>): List<SeriesRoundEntry> =
    raw.mapNotNull { line ->
        val parts = line.split("|")
        if (parts.size < 3) return@mapNotNull null
        val roundNum = parts[0].toIntOrNull() ?: return@mapNotNull null
        val scores = linkedMapOf<String, Long>()
        parts[1].split(",").forEach { pair ->
            val kv = pair.split(":")
            if (kv.size == 2 && kv[0].isNotBlank()) {
                scores[kv[0]] = kv[1].toLongOrNull() ?: 0L
            }
        }
        val winner = parts[2].ifBlank { null }
        SeriesRoundEntry(roundNumber = roundNum, scores = scores, winnerUid = winner)
    }

fun computeSeriesProgress(challenge: Challenge): SeriesProgress {
    val rounds = parseSeriesRoundHistory(challenge.roundHistory)
    val wins = linkedMapOf<String, Int>()
    rounds.forEach { r ->
        val w = r.winnerUid
        if (!w.isNullOrBlank()) {
            wins[w] = (wins[w] ?: 0) + 1
        }
    }
    val sortedWins = wins.entries.sortedByDescending { it.value }
    val leader = sortedWins.firstOrNull()
    val runnerUpWins = sortedWins.getOrNull(1)?.value ?: 0
    val seriesWinner = if (leader != null && leader.value >= 2 && leader.value > runnerUpWins) {
        leader.key
    } else if (challenge.status == "completed" && !challenge.winnerId.isNullOrBlank()) {
        challenge.winnerId
    } else null

    val currentRound = challenge.currentRound.toInt().coerceIn(1, 5)
    val isOt = currentRound > 3 || (rounds.size >= 2 && (leader?.value ?: 0) == runnerUpWins)

    return SeriesProgress(
        rounds = rounds,
        winsByUid = wins,
        currentRound = currentRound,
        isOvertime = isOt,
        seriesWinnerUid = seriesWinner
    )
}

data class SeriesResolutionResult(
    val status: String,
    val openLobby: Boolean,
    val currentRound: Long,
    val roundHistory: List<String>,
    val nextScores: Map<String, Long>,
    val winnerId: String?
)

/**
 * Evaluates a score submission inside a BEST_OF_3 series (or sudden-death OT tiebreaker).
 * Automatically crowns a winner at 2 round wins (or breaking a tie in OT) or resets round scores
 * and advances to the next round / OT tiebreaker.
 */
fun resolveSeriesScoreSubmission(
    challenge: Challenge,
    updatedScores: Map<String, Long>
): SeriesResolutionResult {
    val participants = challenge.participantUids.distinct()
    val currentRoundInt = challenge.currentRound.toInt().coerceIn(1, 5)
    val existingRounds = parseSeriesRoundHistory(challenge.roundHistory)
    val allScored = participants.size >= 2 && participants.all { (updatedScores[it] ?: 0L) > 0L }

    if (!allScored) {
        return SeriesResolutionResult(
            status = if (participants.size >= 2) "active" else "open",
            openLobby = participants.size < maxPlayersForMode(challenge.mode, challenge.format) && challenge.openLobby,
            currentRound = currentRoundInt.toLong(),
            roundHistory = challenge.roundHistory,
            nextScores = updatedScores,
            winnerId = null
        )
    }

    val roundWinner = determineContestWinner(updatedScores, participants)
    val newEntry = SeriesRoundEntry(
        roundNumber = currentRoundInt,
        scores = updatedScores,
        winnerUid = roundWinner
    )
    val newHistoryList = existingRounds + newEntry
    val newHistoryStrings = newHistoryList.map(::encodeSeriesRoundEntry).take(12)

    val winsByUid = linkedMapOf<String, Int>()
    newHistoryList.forEach { entry ->
        entry.winnerUid?.let { winsByUid[it] = (winsByUid[it] ?: 0) + 1 }
    }
    val rankedWins = participants.map { it to (winsByUid[it] ?: 0) }.sortedByDescending { it.second }
    val topWins = rankedWins.firstOrNull()
    val secondWins = rankedWins.getOrNull(1)?.second ?: 0

    // Best-of-3 finishes once a player has >= 2 wins AND leads (or after round 5 if someone leads)
    val hasSeriesWinner = topWins != null && (
        (topWins.second >= 2 && topWins.second > secondWins) ||
            (currentRoundInt >= 5 && topWins.second > secondWins)
        )

    if (hasSeriesWinner) {
        return SeriesResolutionResult(
            status = "completed",
            openLobby = false,
            currentRound = currentRoundInt.toLong(),
            roundHistory = newHistoryStrings,
            nextScores = updatedScores,
            winnerId = topWins!!.first
        )
    }

    if (currentRoundInt >= 5) {
        // Max round reached cleanly; pick top total score if tiebreaker still even
        val cumulativeWinner = participants.maxByOrNull { uid ->
            newHistoryList.sumOf { it.scores[uid] ?: 0L }
        }
        return SeriesResolutionResult(
            status = "completed",
            openLobby = false,
            currentRound = 5L,
            roundHistory = newHistoryStrings,
            nextScores = updatedScores,
            winnerId = cumulativeWinner
        )
    }

    // Advance to next round (or Sudden-Death OT if tied!) and reset current round scores to 0
    val zeroScores = participants.associateWith { 0L }
    return SeriesResolutionResult(
        status = "active",
        openLobby = false,
        currentRound = (currentRoundInt + 1).coerceAtMost(5).toLong(),
        roundHistory = newHistoryStrings,
        nextScores = zeroScores,
        winnerId = null
    )
}

// --- 4-Player Elimination Bracket ---

fun encodeBracketMatch(match: BracketMatch): String =
    "${match.slot}|${match.playerA}|${match.playerB}|${match.scoreA}|${match.scoreB}|${match.winnerUid}|${match.otCount}"

fun parseBracketMatches(raw: List<String>): List<BracketMatch> =
    raw.mapNotNull { line ->
        val parts = line.split("|")
        if (parts.size < 6) return@mapNotNull null
        BracketMatch(
            slot = parts[0],
            playerA = parts[1],
            playerB = parts[2],
            scoreA = parts[3].toLongOrNull() ?: 0L,
            scoreB = parts[4].toLongOrNull() ?: 0L,
            winnerUid = parts[5],
            otCount = parts.getOrNull(6)?.toIntOrNull() ?: 0
        )
    }

fun syncBracketRoster(
    existingRaw: List<String>,
    participantUids: List<String>
): List<BracketMatch> {
    val bySlot = parseBracketMatches(existingRaw).associateBy { it.slot }.toMutableMap()
    val p0 = participantUids.getOrNull(0).orEmpty()
    val p1 = participantUids.getOrNull(1).orEmpty()
    val p2 = participantUids.getOrNull(2).orEmpty()
    val p3 = participantUids.getOrNull(3).orEmpty()

    val sf1Existing = bySlot["SF1"]
    val sf1 = BracketMatch(
        slot = "SF1",
        playerA = sf1Existing?.playerA?.ifBlank { p0 } ?: p0,
        playerB = sf1Existing?.playerB?.ifBlank { p1 } ?: p1,
        scoreA = sf1Existing?.scoreA ?: 0L,
        scoreB = sf1Existing?.scoreB ?: 0L,
        winnerUid = sf1Existing?.winnerUid.orEmpty(),
        otCount = sf1Existing?.otCount ?: 0
    )

    val sf2Existing = bySlot["SF2"]
    val sf2 = BracketMatch(
        slot = "SF2",
        playerA = sf2Existing?.playerA?.ifBlank { p2 } ?: p2,
        playerB = sf2Existing?.playerB?.ifBlank { p3 } ?: p3,
        scoreA = sf2Existing?.scoreA ?: 0L,
        scoreB = sf2Existing?.scoreB ?: 0L,
        winnerUid = sf2Existing?.winnerUid.orEmpty(),
        otCount = sf2Existing?.otCount ?: 0
    )

    val finalExisting = bySlot["FINAL"]
    val finalMatch = BracketMatch(
        slot = "FINAL",
        playerA = finalExisting?.playerA?.ifBlank { sf1.winnerUid } ?: sf1.winnerUid,
        playerB = finalExisting?.playerB?.ifBlank { sf2.winnerUid } ?: sf2.winnerUid,
        scoreA = finalExisting?.scoreA ?: 0L,
        scoreB = finalExisting?.scoreB ?: 0L,
        winnerUid = finalExisting?.winnerUid.orEmpty(),
        otCount = finalExisting?.otCount ?: 0
    )

    return listOf(sf1, sf2, finalMatch)
}

data class BracketScoreResult(
    val matches: List<BracketMatch>,
    val tournamentWinnerUid: String?,
    val isCompleted: Boolean
)

/**
 * Records a player's score in their active 4-player bracket match (FINAL if advanced, else SF1/SF2).
 * Automatically advances semifinal winners to FINAL and triggers OT score reset if a match ties.
 */
fun applyBracketScore(
    matchesInput: List<BracketMatch>,
    playerUid: String,
    score: Long
): BracketScoreResult {
    val cleanScore = score.coerceIn(1L, 100L)
    val bySlot = matchesInput.associateBy { it.slot }.toMutableMap()
    val sf1 = bySlot["SF1"] ?: BracketMatch("SF1", "", "", 0, 0, "")
    val sf2 = bySlot["SF2"] ?: BracketMatch("SF2", "", "", 0, 0, "")
    val finalM = bySlot["FINAL"] ?: BracketMatch("FINAL", sf1.winnerUid, sf2.winnerUid, 0, 0, "")

    val targetSlot = when {
        !finalM.isCompleted && (finalM.playerA == playerUid || finalM.playerB == playerUid) -> "FINAL"
        !sf1.isCompleted && (sf1.playerA == playerUid || sf1.playerB == playerUid) -> "SF1"
        !sf2.isCompleted && (sf2.playerA == playerUid || sf2.playerB == playerUid) -> "SF2"
        else -> null
    } ?: return BracketScoreResult(
        matches = listOf(sf1, sf2, finalM),
        tournamentWinnerUid = finalM.winnerUid.ifBlank { null },
        isCompleted = finalM.isCompleted
    )

    fun resolveMatch(m: BracketMatch): BracketMatch {
        var nextA = if (m.playerA == playerUid) cleanScore else m.scoreA
        var nextB = if (m.playerB == playerUid) cleanScore else m.scoreB
        if (m.playerA.isBlank() || m.playerB.isBlank() || nextA <= 0L || nextB <= 0L) {
            return m.copy(scoreA = nextA, scoreB = nextB)
        }
        return when {
            nextA > nextB -> m.copy(scoreA = nextA, scoreB = nextB, winnerUid = m.playerA)
            nextB > nextA -> m.copy(scoreA = nextA, scoreB = nextB, winnerUid = m.playerB)
            else -> {
                // Tiebreaker OT! Reset scores to 0 so both finalists shoot Sudden-Death OT.
                m.copy(scoreA = 0L, scoreB = 0L, winnerUid = "", otCount = (m.otCount + 1).coerceAtMost(5))
            }
        }
    }

    val updatedSf1 = if (targetSlot == "SF1") resolveMatch(sf1) else sf1
    val updatedSf2 = if (targetSlot == "SF2") resolveMatch(sf2) else sf2
    val syncedFinal = finalM.copy(
        playerA = finalM.playerA.ifBlank { updatedSf1.winnerUid },
        playerB = finalM.playerB.ifBlank { updatedSf2.winnerUid }
    )
    val updatedFinal = if (targetSlot == "FINAL") resolveMatch(syncedFinal) else syncedFinal

    return BracketScoreResult(
        matches = listOf(updatedSf1, updatedSf2, updatedFinal),
        tournamentWinnerUid = updatedFinal.winnerUid.ifBlank { null },
        isCompleted = updatedFinal.isCompleted
    )
}

fun findActiveBracketMatchForPlayer(
    matches: List<BracketMatch>,
    playerUid: String
): BracketMatch? =
    matches.firstOrNull { !it.isCompleted && (it.playerA == playerUid || it.playerB == playerUid) }

// --- Season Win/Loss & Streak Records ---

fun computePlayerSeasonRecord(
    challenges: List<Challenge>,
    userId: String
): PlayerSeasonRecord {
    if (userId.isBlank()) return PlayerSeasonRecord(0, 0, 0, 0, 0, 0)
    val completed = challenges
        .filter { it.status == "completed" && userId in it.participantUids }
        .sortedBy { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }

    var wins = 0
    var losses = 0
    var ties = 0
    var tournamentsWon = 0
    var streak = 0

    completed.forEach { ch ->
        when {
            ch.winnerId == userId -> {
                wins += 1
                streak += 1
                if (ch.format == ContestFormat.BRACKET_4.wireValue) {
                    tournamentsWon += 1
                }
            }
            ch.winnerId.isNullOrBlank() -> {
                ties += 1
                streak = 0
            }
            else -> {
                losses += 1
                streak = 0
            }
        }
    }
    return PlayerSeasonRecord(
        wins = wins,
        losses = losses,
        ties = ties,
        tournamentsWon = tournamentsWon,
        currentStreak = streak,
        completedCount = completed.size
    )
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
