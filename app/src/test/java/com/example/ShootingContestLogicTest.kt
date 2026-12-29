package com.example

import com.example.core.social.computeLiveContestScore
import com.example.core.social.determineContestWinner
import com.example.core.social.maxPlayersForMode
import com.example.core.social.resolveContestInviteCandidates
import com.example.core.social.resolveContestPlayerName
import com.example.domain.model.Challenge
import com.example.domain.model.FriendRequest
import com.example.domain.model.PlayerProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShootingContestLogicTest {

    @Test
    fun computeLiveContestScore_balancesProgressAndFormQuality() {
        assertEquals(0, computeLiveContestScore(shotsDetected = 0, avgFormScore = 0, targetReps = 15))
        // Full target reps + 100 form = 100
        assertEquals(100, computeLiveContestScore(shotsDetected = 15, avgFormScore = 100, targetReps = 15))
        // Half reps (30 pts) + 50 form (20 pts) = 50
        assertEquals(50, computeLiveContestScore(shotsDetected = 10, avgFormScore = 50, targetReps = 20))
        // Over target reps caps progress cleanly at 60 pts; form 80 adds 32 => 92
        assertEquals(92, computeLiveContestScore(shotsDetected = 30, avgFormScore = 80, targetReps = 15))
    }

    @Test
    fun determineContestWinner_handlesClearWinTieAndIncomplete() {
        // Incomplete lobby (1 player)
        assertNull(determineContestWinner(mapOf("u1" to 85L), listOf("u1")))
        // Both scored zero
        assertNull(determineContestWinner(mapOf("u1" to 0L, "u2" to 0L), listOf("u1", "u2")))
        // Exact tie
        assertNull(determineContestWinner(mapOf("u1" to 78L, "u2" to 78L), listOf("u1", "u2")))
        // Clear winner
        assertEquals("u2", determineContestWinner(mapOf("u1" to 74L, "u2" to 88L), listOf("u1", "u2")))
    }

    @Test
    fun maxPlayersForMode_matchesExpectedCaps() {
        assertEquals(2, maxPlayersForMode("1v1"))
        assertEquals(6, maxPlayersForMode("3v3"))
        assertEquals(10, maxPlayersForMode("5v5"))
        assertEquals(2, maxPlayersForMode("unknown"))
    }

    @Test
    fun resolveContestPlayerName_prefersCurrentUserCreatorProfileThenFriendRequest() {
        val challenge = Challenge(id = "c1", creatorId = "u1", creatorName = "Creator A")
        val players = listOf(PlayerProfile(userId = "u2", displayName = "Sniper B"))
        val requests = listOf(FriendRequest(fromUid = "u3", toUid = "u1", fromName = "Friend C", toName = "Creator A"))

        assertEquals("Me Name", resolveContestPlayerName("me", challenge, "me", "Me Name", players, requests))
        assertEquals("Creator A", resolveContestPlayerName("u1", challenge, "me", "Me Name", players, requests))
        assertEquals("Sniper B", resolveContestPlayerName("u2", challenge, "me", "Me Name", players, requests))
        assertEquals("Friend C", resolveContestPlayerName("u3", challenge, "me", "Me Name", players, requests))
        assertEquals("Baller", resolveContestPlayerName("u99", challenge, "me", "Me Name", players, requests))
    }

    @Test
    fun resolveContestInviteCandidates_ranksAcceptedFriendsFirstAndExcludesSelfAndJoined() {
        val requests = listOf(
            FriendRequest(
                id = "r1",
                fromUid = "friend1",
                toUid = "me",
                fromName = "Kobe Jr",
                toName = "Me",
                fromPosition = "SG",
                status = "accepted"
            ),
            FriendRequest(
                id = "r2",
                fromUid = "joinedFriend",
                toUid = "me",
                fromName = "Already In",
                toName = "Me",
                status = "accepted"
            )
        )
        val players = listOf(
            PlayerProfile(userId = "me", displayName = "Me", shootingRating = 90L),
            PlayerProfile(userId = "joinedFriend", displayName = "Already In", shootingRating = 95L),
            PlayerProfile(userId = "strangerHigh", displayName = "Steph Fan", shootingRating = 99L),
            PlayerProfile(userId = "friend1", displayName = "Kobe Jr", shootingRating = 88L)
        )

        val candidates = resolveContestInviteCandidates(
            currentUserId = "me",
            excludedUids = setOf("joinedFriend"),
            friendRequests = requests,
            discoverablePlayers = players
        )

        assertEquals(2, candidates.size)
        assertEquals("friend1", candidates[0].userId)
        assertTrue(candidates[0].isAcceptedFriend)
        assertEquals("strangerHigh", candidates[1].userId)
        assertTrue(!candidates[1].isAcceptedFriend)
    }
}
