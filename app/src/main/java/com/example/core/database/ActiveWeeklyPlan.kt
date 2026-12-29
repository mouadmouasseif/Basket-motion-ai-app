package com.example.core.database

import com.example.data.repository.PersonalTrainPlan
import com.example.domain.model.AiAnalysis
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ActivePlanDay(
    val day: String,
    val focus: String,
    val durationMinutes: Int,
    val intensity: String,
    val drills: List<String>,
    val completed: Boolean = false
)

data class ActiveWeeklyPlan(
    val id: String,
    val title: String,
    val seasonPhase: String,
    val trainMode: String,
    val inspiredBy: String = "",
    val days: List<ActivePlanDay>,
    val pinnedAtMillis: Long = System.currentTimeMillis()
) {
    val completedCount: Int get() = days.count { it.completed }
    val progressFraction: Float
        get() = if (days.isEmpty()) 0f else (completedCount.toFloat() / days.size.toFloat()).coerceIn(0f, 1f)
    val nextPendingDay: ActivePlanDay? get() = days.firstOrNull { !it.completed } ?: days.firstOrNull()
}

fun encodeActiveWeeklyPlan(plan: ActiveWeeklyPlan): String {
    val root = JSONObject().apply {
        put("id", plan.id)
        put("title", plan.title)
        put("seasonPhase", plan.seasonPhase)
        put("trainMode", plan.trainMode)
        put("inspiredBy", plan.inspiredBy)
        put("pinnedAtMillis", plan.pinnedAtMillis)
        val daysArr = JSONArray()
        plan.days.forEach { d ->
            val obj = JSONObject().apply {
                put("day", d.day)
                put("focus", d.focus)
                put("durationMinutes", d.durationMinutes)
                put("intensity", d.intensity)
                put("completed", d.completed)
                val drillsArr = JSONArray()
                d.drills.forEach { drillsArr.put(it) }
                put("drills", drillsArr)
            }
            daysArr.put(obj)
        }
        put("days", daysArr)
    }
    return root.toString()
}

fun decodeActiveWeeklyPlan(jsonStr: String?): ActiveWeeklyPlan? {
    if (jsonStr.isNullOrBlank()) return null
    return runCatching {
        val root = JSONObject(jsonStr)
        val daysArr = root.optJSONArray("days") ?: JSONArray()
        val days = (0 until daysArr.length()).mapNotNull { idx ->
            val obj = daysArr.optJSONObject(idx) ?: return@mapNotNull null
            val drillsArr = obj.optJSONArray("drills") ?: JSONArray()
            val drills = (0 until drillsArr.length()).mapNotNull { dIdx ->
                drillsArr.optString(dIdx).takeIf { it.isNotBlank() }
            }
            ActivePlanDay(
                day = obj.optString("day").ifBlank { "Day ${idx + 1}" },
                focus = obj.optString("focus"),
                durationMinutes = obj.optInt("durationMinutes", 45).coerceIn(10, 240),
                intensity = obj.optString("intensity").ifBlank { "Medium" },
                drills = drills,
                completed = obj.optBoolean("completed", false)
            )
        }
        if (days.isEmpty()) return null
        ActiveWeeklyPlan(
            id = root.optString("id").ifBlank { "plan_${UUID.randomUUID()}" },
            title = root.optString("title").ifBlank { "Personal Training Plan" },
            seasonPhase = root.optString("seasonPhase"),
            trainMode = root.optString("trainMode"),
            inspiredBy = root.optString("inspiredBy"),
            days = days,
            pinnedAtMillis = root.optLong("pinnedAtMillis", System.currentTimeMillis())
        )
    }.getOrNull()
}

fun PersonalTrainPlan.toActiveWeeklyPlan(
    trainMode: String,
    inspiredBy: String
): ActiveWeeklyPlan = ActiveWeeklyPlan(
    id = "plan_${System.currentTimeMillis()}",
    title = title,
    seasonPhase = seasonPhase,
    trainMode = trainMode,
    inspiredBy = inspiredBy,
    days = weeklySchedule.map { day ->
        ActivePlanDay(
            day = day.day,
            focus = day.focus,
            durationMinutes = day.durationMinutes,
            intensity = day.intensity,
            drills = day.drills,
            completed = false
        )
    }
)

fun AiAnalysis.toActiveWeeklyPlan(): ActiveWeeklyPlan? {
    if (recommendations.isEmpty()) return null
    val parsedDays = recommendations.mapIndexed { idx, rec ->
        val dayPrefix = rec.substringBefore("(", missingDelimiterValue = "").trim()
            .ifBlank { "Day ${idx + 1}" }
        val duration = Regex("(\\d+)m").find(rec)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 45
        val intensity = Regex("\\d+m,\\s*([^)]+)\\)").find(rec)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            .ifBlank { "Medium" }
        val afterColon = rec.substringAfter(":", missingDelimiterValue = rec).trim()
        val focusPart = afterColon.substringBefore("—").trim().ifBlank { afterColon.take(60) }
        val drillsPart = afterColon.substringAfter("—", missingDelimiterValue = "")
            .split(";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        ActivePlanDay(
            day = dayPrefix,
            focus = focusPart,
            durationMinutes = duration,
            intensity = intensity,
            drills = drillsPart,
            completed = false
        )
    }
    return ActiveWeeklyPlan(
        id = id.ifBlank { "saved_${System.currentTimeMillis()}" },
        title = title.ifBlank { "Personal Training Plan" },
        seasonPhase = focusAreas.getOrNull(1).orEmpty(),
        trainMode = focusAreas.firstOrNull().orEmpty(),
        inspiredBy = focusAreas.firstOrNull { it.startsWith("Style:") }?.removePrefix("Style:")?.trim().orEmpty(),
        days = parsedDays
    )
}
