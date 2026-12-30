package com.example

import com.example.core.social.ContestFormat
import com.example.core.social.applyBracketScore
import com.example.core.social.computePlayerSeasonRecord
import com.example.core.social.computeSeriesProgress
import com.example.core.social.encodeBracketMatch
import com.example.core.social.maxPlayersForMode
import com.example.core.social.resolveSeriesScoreSubmission
import com.example.core.social.syncBracketRoster
import com.example.domain.model.Challenge
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiRoundBracketTest {

    @Test
    fun resolveSeriesScoreSubmission_handlesBestOf3AndAutomaticOvertime() {
        var challenge = Challenge(
            id = "bo3_1",
            mode = "1v1",
            format = ContestFormat.BEST_OF_3.wireValue,
            participantUids = listOf("u1", "u2"),
            currentRound = 1L,
            status = "active"
        )

        // Round 1: u1 wins 88 vs 81 -> advance to Round 2 with reset scores
        val r1 = resolveSeriesScoreSubmission(challenge, mapOf("u1" to 88L, "u2" to 81L))
        assertEquals("active", r1.status)
        assertEquals(2L, r1.currentRound)
        assertNull(r1.winnerId)
        assertEquals(0L, r1.nextScores["u1"])

        challenge = challenge.copy(currentRound = r1.currentRound, roundHistory = r1.roundHistory)

        // Round 2: u2 wins 90 vs 82 -> tied 1-1
        val r2 = resolveSeriesScoreSubmission(challenge, mapOf("u1" to 82L, "u2" to 90L))
        assertEquals("active", r2.status)
        assertEquals(3L, r2.currentRound)

        challenge = challenge.copy(currentRound = r2.currentRound, roundHistory = r2.roundHistory)

        // Round 3: Exact tie 85-85 -> Automatic Sudden-Death OT (Round 4)
        val r3Tie = resolveSeriesScoreSubmission(challenge, mapOf("u1" to 85L, "u2" to 85L))
        assertEquals("active", r3Tie.status)
        assertEquals(4L, r3Tie.currentRound)
        assertNull(r3Tie.winnerId)

        challenge = challenge.copy(currentRound = r3Tie.currentRound, roundHistory = r3Tie.roundHistory)
        assertTrue(computeSeriesProgress(challenge).isOvertime)

        // OT Round 4: u2 wins 94 vs 88 -> u2 wins series 2-1
        val r4Win = resolveSeriesScoreSubmission(challenge, mapOf("u1" to 88L, "u2" to 94L))
        assertEquals("completed", r4Win.status)
        assertEquals("u2", r4Win.winnerId)
    }

    @Test
    fun fourPlayerBracket_advancesWinnersTriggersOtOnTieAndCrowsChampion() {
        assertEquals(4, maxPlayersForMode("1v1", ContestFormat.BRACKET_4.wireValue))
        val roster = listOf("p1", "p2", "p3", "p4")
        var matches = syncBracketRoster(emptyList(), roster)
        assertEquals(3, matches.size)
        assertEquals("p1", matches[0].playerA)
        assertEquals("p2", matches[0].playerB)
        assertEquals("p3", matches[1].playerA)
        assertEquals("p4", matches[1].playerB)

        // SF1: p1 vs p2 tie 80-80 -> triggers OT reset and otCount = 1
        applyBracketScore(matches, "p1", 80L).also { matches = it.matches }
        val sf1Ot = applyBracketScore(matches, "p2", 80L)
        matches = sf1Ot.matches
        assertEquals(1, matches[0].otCount)
        assertEquals(0L, matches[0].scoreA)
        assertEquals("", matches[0].winnerUid)

        // SF1 OT: p2 wins 91 vs 86 -> p2 advances to FINAL slot playerA
        applyBracketScore(matches, "p1", 86L).also { matches = it.matches }
        matches = applyBracketScore(matches, "p2", 91L).matches
        assertEquals("p2", matches[0].winnerUid)
        assertEquals("p2", matches[2].playerA)

        // SF2: p3 beats p4 84 vs 79 -> p3 advances to FINAL slot playerB
        matches = applyBracketScore(matches, "p3", 84L).matches
        matches = applyBracketScore(matches, "p4", 79L).matches
        assertEquals("p3", matches[1].winnerUid)
        assertEquals("p3", matches[2].playerB)

        // Sync check preserves encoded round-trip
        val encoded = matches.map(::encodeBracketMatch)
        assertEquals(3, syncBracketRoster(encoded, roster).size)

        // FINAL: p3 defeats p2 95 vs 89 -> tournament champion is p3
        matches = applyBracketScore(matches, "p2", 89L).matches
        val finalResult = applyBracketScore(matches, "p3", 95L)
        assertTrue(finalResult.isCompleted)
        assertEquals("p3", finalResult.tournamentWinnerUid)
        assertFalse(finalResult.matches[2].winnerUid.isBlank())
    }

    @Test
    fun computePlayerSeasonRecord_talliesWinsLossesTrophiesAndStreak() {
        val challenges = listOf(
            Challenge(
                id = "c1",
                status = "completed",
                participantUids = listOf("me", "opp1"),
                winnerId = "opp1",
                format = ContestFormat.SINGLE.wireValue,
                updatedAt = Timestamp(100, 0)
            ),
            Challenge(
                id = "c2",
                status = "completed",
                participantUids = listOf("me", "opp2"),
                winnerId = "me",
                format = ContestFormat.BEST_OF_3.wireValue,
                updatedAt = Timestamp(200, 0)
            ),
            Challenge(
                id = "c3",
                status = "completed",
                participantUids = listOf("me", "opp2", "opp3", "opp4"),
                winnerId = "me",
                format = ContestFormat.BRACKET_4.wireValue,
                updatedAt = Timestamp(300, 0)
            )
        )

        val record = computePlayerSeasonRecord(challenges, "me")
        assertEquals(2, record.wins)
        assertEquals(1, record.losses)
        assertEquals(0, record.ties)
        assertEquals(1, record.tournamentsWon)
        assertEquals(2, record.currentStreak)
        assertEquals(3, record.completedCount)
    }
}
