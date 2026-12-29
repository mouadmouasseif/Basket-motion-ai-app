package com.example

import com.example.data.repository.parsePersonalTrainPlan
import com.example.domain.model.ElitePlayersCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PersonalTrainPlanParserTest {

    @Test
    fun parsePersonalTrainPlan_extractsScheduleAndMilestones() {
        val sampleJson = """
            {
              "title": "Guard Shooting & Cadence Blueprint",
              "dataAnalysis": "Your shooting balance score leads while elbow alignment drops late in sets.",
              "trainingModeNote": "Solo mode lets you repeat high-volume form reps at controlled fatigue.",
              "weeklySchedule": [
                {
                  "day": "Mon",
                  "focus": "One-Motion Shooting Form",
                  "durationMinutes": 60,
                  "intensity": "High",
                  "drills": ["Form shots 4x15", "Catch-and-shoot corners 50 makes"]
                },
                {
                  "day": "Wed",
                  "focus": "Weak-Hand Dribble Cadence",
                  "durationMinutes": 45,
                  "intensity": "Medium",
                  "drills": ["Low left pounds 3x60s", "Crossover chains 4x10"]
                }
              ],
              "keyMilestones": ["Hold elbow tuck on 40 straight form shots", "Complete 4 sessions/week for 4 weeks"]
            }
        """.trimIndent()

        val plan = parsePersonalTrainPlan(
            jsonStr = sampleJson,
            seasonPhase = "Off-Season",
            modelUsed = "gemini-4-hydrogen"
        )

        assertEquals("Guard Shooting & Cadence Blueprint", plan.title)
        assertEquals("Off-Season", plan.seasonPhase)
        assertEquals("gemini-4-hydrogen", plan.modelUsed)
        assertEquals(2, plan.weeklySchedule.size)
        assertEquals("Mon", plan.weeklySchedule[0].day)
        assertEquals(60, plan.weeklySchedule[0].durationMinutes)
        assertEquals(2, plan.weeklySchedule[0].drills.size)
        assertEquals(2, plan.keyMilestones.size)
    }

    @Test
    fun elitePlayersCatalog_containsAllSuperstarsAndLegendsWithSeasonSchedules() {
        val players = ElitePlayersCatalog.players
        assertEquals("Expected 13 total NBA profiles (6 current + 7 legends)", 13, players.size)

        val names = players.map { it.name }.toSet()
        listOf(
            "Stephen Curry", "Kyrie Irving", "Ja Morant", "LeBron James", "Kevin Durant", "Giannis Antetokounmpo",
            "Michael Jordan", "Kobe Bryant", "Shaquille O'Neal", "Allen Iverson", "Magic Johnson", "Tim Duncan", "Larry Bird"
        ).forEach { expected ->
            assertTrue("Missing $expected", names.contains(expected))
        }

        val legendsCount = players.count { it.era == com.example.domain.model.PlayerEra.LEGEND }
        assertEquals("Expected 7 NBA Legends", 7, legendsCount)

        players.forEach { player ->
            assertTrue("${player.name} off-season plan should not be empty", player.offSeasonPlan.isNotEmpty())
            assertTrue("${player.name} in-season plan should not be empty", player.inSeasonPlan.isNotEmpty())
            assertTrue("${player.name} PPG should not be blank", player.stats.ppg.isNotBlank())
            assertTrue("${player.name} should have default improvements", player.defaultFocusImprovements.isNotEmpty())
        }
    }
}
