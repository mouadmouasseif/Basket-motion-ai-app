package com.example.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.core.database.ActivePlanDay
import com.example.core.database.ActiveWeeklyPlan
import java.util.Calendar
import java.util.Locale

data class ScheduledWorkoutReminder(
    val triggerAtMillis: Long,
    val dayLabel: String,
    val focusTitle: String,
    val durationMinutes: Int,
    val planTitle: String
)

fun parsePlanDayOfWeek(dayLabel: String): Int? {
    val norm = dayLabel.trim().lowercase(Locale.ROOT)
    return when {
        norm.startsWith("mon") || norm.startsWith("lun") || norm.contains("الإثنين") || norm.contains("الاثنين") -> Calendar.MONDAY
        norm.startsWith("tue") || norm.startsWith("mar") || norm.contains("الثلاثاء") -> Calendar.TUESDAY
        norm.startsWith("wed") || norm.startsWith("mer") || norm.contains("الأربعاء") -> Calendar.WEDNESDAY
        norm.startsWith("thu") || norm.startsWith("jeu") || norm.contains("الخميس") -> Calendar.THURSDAY
        norm.startsWith("fri") || norm.startsWith("ven") || norm.contains("الجمعة") -> Calendar.FRIDAY
        norm.startsWith("sat") || norm.startsWith("sam") || norm.contains("السبت") -> Calendar.SATURDAY
        norm.startsWith("sun") || norm.startsWith("dim") || norm.contains("الأحد") -> Calendar.SUNDAY
        else -> {
            val dayNum = Regex("\\d+").find(norm)?.value?.toIntOrNull()
            when (dayNum) {
                1 -> Calendar.MONDAY
                2 -> Calendar.TUESDAY
                3 -> Calendar.WEDNESDAY
                4 -> Calendar.THURSDAY
                5 -> Calendar.FRIDAY
                6 -> Calendar.SATURDAY
                7 -> Calendar.SUNDAY
                else -> null
            }
        }
    }
}

fun computeNextReminderTrigger(
    plan: ActiveWeeklyPlan?,
    hour: Int,
    minute: Int,
    nowMillis: Long = System.currentTimeMillis()
): ScheduledWorkoutReminder? {
    if (plan == null) return null
    val pendingDays = plan.days.filter { !it.completed }.ifEmpty { plan.days }
    if (pendingDays.isEmpty()) return null

    val clampedHour = hour.coerceIn(0, 23)
    val clampedMinute = minute.coerceIn(0, 59)

    val candidates = mutableListOf<ScheduledWorkoutReminder>()
    pendingDays.forEachIndexed { idx, day ->
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, clampedHour)
            set(Calendar.MINUTE, clampedMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val targetDow = parsePlanDayOfWeek(day.day)
        if (targetDow != null) {
            var safety = 0
            while (cal.get(Calendar.DAY_OF_WEEK) != targetDow && safety < 8) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
                safety++
            }
            if (cal.timeInMillis <= nowMillis) {
                cal.add(Calendar.DAY_OF_YEAR, 7)
            }
        } else {
            cal.add(Calendar.DAY_OF_YEAR, idx)
            if (cal.timeInMillis <= nowMillis) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        candidates += ScheduledWorkoutReminder(
            triggerAtMillis = cal.timeInMillis,
            dayLabel = day.day,
            focusTitle = day.focus.ifBlank { plan.trainMode.ifBlank { "Court Drill" } },
            durationMinutes = day.durationMinutes,
            planTitle = plan.title
        )
    }

    return candidates.minByOrNull { it.triggerAtMillis }
}

fun formatReminderTime(hour: Int, minute: Int): String =
    String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

object WorkoutReminderScheduler {
    private const val REQUEST_CODE = 4207

    fun sync(
        context: Context,
        plan: ActiveWeeklyPlan?,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        languageCode: String
    ): ScheduledWorkoutReminder? {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return null

        val cancelIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, WorkoutReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(cancelIntent)

        if (!enabled) return null
        val scheduled = computeNextReminderTrigger(plan, hour, minute) ?: return null

        val triggerIntent = Intent(context, WorkoutReminderReceiver::class.java).apply {
            putExtra(WorkoutReminderReceiver.EXTRA_PLAN_TITLE, scheduled.planTitle)
            putExtra(WorkoutReminderReceiver.EXTRA_DAY_LABEL, scheduled.dayLabel)
            putExtra(WorkoutReminderReceiver.EXTRA_FOCUS_TITLE, scheduled.focusTitle)
            putExtra(WorkoutReminderReceiver.EXTRA_DURATION_MIN, scheduled.durationMinutes)
            putExtra(WorkoutReminderReceiver.EXTRA_LANGUAGE_CODE, languageCode)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            triggerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Uses Play-compliant setAndAllowWhileIdle without requesting SCHEDULE_EXACT_ALARM
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            scheduled.triggerAtMillis,
            pending
        )
        return scheduled
    }

    fun sendPreviewNotification(
        context: Context,
        plan: ActiveWeeklyPlan?,
        languageCode: String
    ) {
        val day: ActivePlanDay? = plan?.nextPendingDay ?: plan?.days?.firstOrNull()
        WorkoutReminderReceiver.showNotification(
            context = context,
            planTitle = plan?.title ?: "BasketMotion AI",
            dayLabel = day?.day ?: "Today",
            focusTitle = day?.focus ?: "Shooting & Footwork Drill",
            durationMinutes = day?.durationMinutes ?: 30,
            languageCode = languageCode
        )
    }
}
