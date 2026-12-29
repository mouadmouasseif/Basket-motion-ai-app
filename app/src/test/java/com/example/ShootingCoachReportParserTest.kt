package com.example

import com.example.data.repository.parseShootingCoachReport
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShootingCoachReportParserTest {

    @Test
    fun parseShootingCoachReport_readsAllStructuredFields() {
        val rawJson = """
            {
              "title": "Tighten Your Elbow Stack",
              "summary": "Your knee load is solid, while slight elbow flare causes lateral misses.",
              "mechanicalDiagnosis": "Starting the ball slightly outside the hip forces a sideways push at release.",
              "priorityFixes": ["Tuck shooting elbow under the ball", "Hold gooseneck follow-through"],
              "recommendedDrills": ["Form Shooting 3x10 at 4 ft", "One-Hand Wall Flicks 2x15"],
              "focusCue": "Elbow high, snap through the rim",
              "formChecklist": ["Balanced base", "Eyes on front rim", "Soft guide hand"]
            }
        """.trimIndent()

        val report = parseShootingCoachReport(rawJson, "gemini-4-hydrogen")

        assertEquals("Tighten Your Elbow Stack", report.title)
        assertEquals("gemini-4-hydrogen", report.modelUsed)
        assertEquals("Elbow high, snap through the rim", report.focusCue)
        assertEquals(2, report.priorityFixes.size)
        assertEquals(2, report.recommendedDrills.size)
        assertEquals(3, report.formChecklist.size)
    }

    @Test(expected = JSONException::class)
    fun parseShootingCoachReport_throwsOnMalformedJson() {
        parseShootingCoachReport("not valid json", "gemini-4-hydrogen")
    }
}
