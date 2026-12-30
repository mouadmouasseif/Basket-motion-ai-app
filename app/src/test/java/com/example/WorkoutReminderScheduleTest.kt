package com.example

import com.example.core.database.ActivePlanDay
import com.example.core.database.ActiveWeeklyPlan
import com.example.core.notifications.computeNextReminderTrigger
import com.example.core.notifications.formatReminderTime
import com.example.core.notifications.parsePlanDayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class WorkoutReminderScheduleTest {

    @Test
    fun parsePlanDayOfWeek_supportsEnglishFrenchArabicAndNumberedDays() {
        assertEquals(Calendar.MONDAY, parsePlanDayOfWeek("Mon"))
        assertEquals(Calendar.TUESDAY, parsePlanDayOfWeek("Mardi"))
        assertEquals(Calendar.WEDNESDAY, parsePlanDayOfWeek("الأربعاء"))
        assertEquals(Calendar.FRIDAY, parsePlanDayOfWeek("Ven"))
        assertEquals(Calendar.SATURDAY, parsePlanDayOfWeek("Day 6"))
        assertNull(parsePlanDayOfWeek("Rest"))
    }

    @Test
    fun computeNextReminderTrigger_picksSoonestUnfinishedPlanDay() {
        val mondayMorning = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.MARCH)
            set(Calendar.DAY_OF_MONTH, 2) // Monday
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val plan = ActiveWeeklyPlan(
            id = "plan_test",
            title = "Sharpshooter Week",
            seasonPhase = "In-Season",
            trainMode = "Shooting",
            days = listOf(
                ActivePlanDay("Mon", "Catch & Shoot", 30, "Medium", listOf("Spot 3s"), completed = true),
                ActivePlanDay("Wed", "Corner 3s", 35, "High", listOf("Corner 3s x50"), completed = false),
                ActivePlanDay("Fri", "Off-Dribble Pull-ups", 40, "High", listOf("Pull-ups"), completed = false)
            )
        )

        val next = computeNextReminderTrigger(
            plan = plan,
            hour = 18,
            minute = 30,
            nowMillis = mondayMorning
        )
        assertNotNull(next)
        assertEquals("Wed", next!!.dayLabel)
        assertEquals("Corner 3s", next.focusTitle)
        assertTrue(next.triggerAtMillis > mondayMorning)

        val cal = Calendar.getInstance().apply { timeInMillis = next.triggerAtMillis }
        assertEquals(Calendar.WEDNESDAY, cal.get(Calendar.DAY_OF_WEEK))
        assertEquals(18, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, cal.get(Calendar.MINUTE))
    }

    @Test
    fun formatReminderTime_zeroPadsHoursAndMinutes() {
        assertEquals("07:05", formatReminderTime(7, 5))
        assertEquals("18:00", formatReminderTime(18, 0))
    }
}
