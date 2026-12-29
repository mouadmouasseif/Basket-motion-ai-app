package com.example

import com.example.core.database.ActivePlanDay
import com.example.core.database.ActiveWeeklyPlan
import com.example.core.database.decodeActiveWeeklyPlan
import com.example.core.database.encodeActiveWeeklyPlan
import com.example.core.database.toActiveWeeklyPlan
import com.example.domain.model.AiAnalysis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ActiveWeeklyPlanTest {

    @Test
    fun encodeAndDecode_roundTripsPlanAndProgressHelpers() {
        val original = ActiveWeeklyPlan(
            id = "plan_123",
            title = "Mamba Mid-Range Week",
            seasonPhase = "Off-Season",
            trainMode = "Solo Court",
            inspiredBy = "Kobe Bryant",
            pinnedAtMillis = 1700000000000L,
            days = listOf(
                ActivePlanDay(
                    day = "Mon",
                    focus = "Footwork & Fadeaways",
                    durationMinutes = 60,
                    intensity = "High",
                    drills = listOf("Triple-threat pivots 3x10", "Elbow turnarounds 40 makes"),
                    completed = true
                ),
                ActivePlanDay(
                    day = "Wed",
                    focus = "Pull-Up Cadence",
                    durationMinutes = 45,
                    intensity = "Medium",
                    drills = listOf("One-dribble pull-up 30 makes"),
                    completed = false
                )
            )
        )

        val decoded = decodeActiveWeeklyPlan(encodeActiveWeeklyPlan(original))
        assertNotNull(decoded)
        decoded!!

        assertEquals(original.id, decoded.id)
        assertEquals(original.title, decoded.title)
        assertEquals(original.seasonPhase, decoded.seasonPhase)
        assertEquals(original.trainMode, decoded.trainMode)
        assertEquals(original.inspiredBy, decoded.inspiredBy)
        assertEquals(original.pinnedAtMillis, decoded.pinnedAtMillis)
        assertEquals(2, decoded.days.size)
        assertTrue(decoded.days[0].completed)
        assertEquals(1, decoded.completedCount)
        assertEquals(0.5f, decoded.progressFraction, 0.001f)
        assertEquals("Wed", decoded.nextPendingDay?.day)
    }

    @Test
    fun decodeActiveWeeklyPlan_returnsNullForMissingOrInvalidInput() {
        assertNull(decodeActiveWeeklyPlan(null))
        assertNull(decodeActiveWeeklyPlan("   "))
        assertNull(decodeActiveWeeklyPlan("{not-valid-json"))
        assertNull(decodeActiveWeeklyPlan("""{"id":"empty","title":"No Days","days":[]}"""))
    }

    @Test
    fun aiAnalysisToActiveWeeklyPlan_parsesSavedRecommendationLines() {
        val analysis = AiAnalysis(
            id = "saved_42",
            title = "Sharpshooter Weekly Blueprint",
            summary = "Focused on catch-and-shoot balance.",
            focusAreas = listOf("Solo Court", "In-Season", "Style: Stephen Curry"),
            recommendations = listOf(
                "Mon (60m, High): Shooting Mechanics — Form shots 4x15; Corner 3s 50 makes",
                "Thu (40m, Medium): Relocation Endurance — Wing relocations 3x10"
            )
        )

        val plan = analysis.toActiveWeeklyPlan()
        assertNotNull(plan)
        plan!!

        assertEquals("saved_42", plan.id)
        assertEquals("Sharpshooter Weekly Blueprint", plan.title)
        assertEquals("Solo Court", plan.trainMode)
        assertEquals("In-Season", plan.seasonPhase)
        assertEquals("Stephen Curry", plan.inspiredBy)
        assertEquals(2, plan.days.size)

        val mon = plan.days[0]
        assertEquals("Mon", mon.day)
        assertEquals(60, mon.durationMinutes)
        assertEquals("High", mon.intensity)
        assertEquals("Shooting Mechanics", mon.focus)
        assertEquals(listOf("Form shots 4x15", "Corner 3s 50 makes"), mon.drills)

        val thu = plan.days[1]
        assertEquals("Thu", thu.day)
        assertEquals(40, thu.durationMinutes)
        assertEquals("Medium", thu.intensity)
        assertEquals("Relocation Endurance", thu.focus)
        assertEquals(listOf("Wing relocations 3x10"), thu.drills)

        assertNull(analysis.copy(recommendations = emptyList()).toActiveWeeklyPlan())
    }
}
