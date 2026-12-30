package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.core.camera.DecodedPcmAudio
import com.example.core.camera.parseTtsAudioPayload
import com.example.domain.model.BasketMotionCatalog
import com.example.domain.model.PlayerProfile
import com.example.domain.model.TrainingSession
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiCoachRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TTS_MODEL = "gemini-3.1-flash-tts-preview"
private const val FALLBACK_TTS_MODEL = "gemini-3.8-flash-lite-tts"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val TTS_TIMEOUT_MS = 18_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class GeneratedTrainingPlan(
    val title: String,
    val summary: String,
    val focusAreas: List<String>,
    val recommendations: List<String>,
    val modelUsed: String
)

data class ShootingCoachRequest(
    val shotType: String,
    val missTendency: String,
    val playerNotes: String,
    val languageCode: String,
    val formPhoto: Bitmap? = null
)

data class ShootingCoachReport(
    val title: String,
    val summary: String,
    val mechanicalDiagnosis: String,
    val priorityFixes: List<String>,
    val recommendedDrills: List<String>,
    val focusCue: String,
    val formChecklist: List<String>,
    val modelUsed: String
)

enum class SkillCoachMode {
    DRIBBLING,
    ADVANCED_MOVE
}

data class SkillCoachRequest(
    val mode: SkillCoachMode,
    val focusSkill: String,
    val challengeArea: String,
    val playerNotes: String,
    val languageCode: String,
    val formPhoto: Bitmap? = null
)

internal fun parseShootingCoachReport(jsonStr: String, modelUsed: String): ShootingCoachReport {
    val json = JSONObject(jsonStr)
    fun readStringList(key: String): List<String> {
        val arr = json.optJSONArray(key) ?: return emptyList()
        return (0 until arr.length())
            .mapNotNull { index -> arr.optString(index).takeIf { it.isNotBlank() } }
    }
    return ShootingCoachReport(
        title = json.getString("title").trim(),
        summary = json.getString("summary").trim(),
        mechanicalDiagnosis = json.getString("mechanicalDiagnosis").trim(),
        priorityFixes = readStringList("priorityFixes"),
        recommendedDrills = readStringList("recommendedDrills"),
        focusCue = json.getString("focusCue").trim(),
        formChecklist = readStringList("formChecklist"),
        modelUsed = modelUsed
    )
}

data class PersonalTrainDay(
    val day: String,
    val focus: String,
    val durationMinutes: Int,
    val intensity: String,
    val drills: List<String>
)

data class PersonalTrainRequest(
    val improvements: List<String>,
    val customGoal: String,
    val trainMode: String,
    val seasonPhase: String,
    val daysPerWeek: Int,
    val sessionMinutes: Int,
    val selectedDays: List<String>,
    val languageCode: String,
    val inspiredByPlayer: String? = null
)

data class PersonalTrainPlan(
    val title: String,
    val dataAnalysis: String,
    val trainingModeNote: String,
    val seasonPhase: String,
    val weeklySchedule: List<PersonalTrainDay>,
    val keyMilestones: List<String>,
    val modelUsed: String
)

internal fun parsePersonalTrainPlan(
    jsonStr: String,
    seasonPhase: String,
    modelUsed: String
): PersonalTrainPlan {
    val json = JSONObject(jsonStr)
    val scheduleArr = json.optJSONArray("weeklySchedule")
    val schedule = if (scheduleArr != null) {
        (0 until scheduleArr.length()).mapNotNull { index ->
            val obj = scheduleArr.optJSONObject(index) ?: return@mapNotNull null
            val drillsArr = obj.optJSONArray("drills")
            val drills = if (drillsArr != null) {
                (0 until drillsArr.length())
                    .mapNotNull { dIdx -> drillsArr.optString(dIdx).takeIf { it.isNotBlank() } }
            } else {
                emptyList()
            }
            PersonalTrainDay(
                day = obj.optString("day").trim().ifBlank { "Day ${index + 1}" },
                focus = obj.optString("focus").trim(),
                durationMinutes = obj.optInt("durationMinutes", 45).coerceIn(15, 180),
                intensity = obj.optString("intensity").trim().ifBlank { "Medium" },
                drills = drills
            )
        }
    } else {
        emptyList()
    }
    val milestonesArr = json.optJSONArray("keyMilestones")
    val milestones = if (milestonesArr != null) {
        (0 until milestonesArr.length())
            .mapNotNull { idx -> milestonesArr.optString(idx).takeIf { it.isNotBlank() } }
    } else {
        emptyList()
    }
    return PersonalTrainPlan(
        title = json.getString("title").trim(),
        dataAnalysis = json.getString("dataAnalysis").trim(),
        trainingModeNote = json.getString("trainingModeNote").trim(),
        seasonPhase = seasonPhase,
        weeklySchedule = schedule,
        keyMilestones = milestones,
        modelUsed = modelUsed
    )
}

class AiCoachRepository {

    private val coachSystemInstruction = content {
        text(
            """
            You are BasketMotion AI Coach, an elite NBA-caliber basketball biomechanics and skill development specialist.
            You ground every recommendation in the player's actual position, skill level, dominant hand, and biomechanical telemetry.
            Never fabricate ball trajectory percentages or shot-make accuracy unless explicitly provided; analyze pose mechanics,
            balance, knee load, elbow alignment, release extension, dribble cadence, and footwork honestly.
            Keep answers crisp, actionable, and structured with concrete drills and rep targets.
            """.trimIndent()
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = coachSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val planSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise title for the personalized basketball training plan"),
            "summary" to Schema.string(description = "1-2 paragraph biomechanical diagnostic summary tailored to the player"),
            "focusAreas" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 key biomechanical or skill focus areas"
            ),
            "recommendations" to Schema.array(
                items = Schema.string(),
                description = "4 to 6 specific drills with sets, reps, and biomechanical cues"
            )
        )
    )

    private fun planConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = planSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryChatModel by lazy { createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackChatModel by lazy { createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val shootingCoachSystemInstruction = content {
        text(
            """
            You are BasketMotion AI Shooting Coach, an elite basketball shooting biomechanics specialist.
            Evaluate shooting form strictly using the provided player profile, pose telemetry scores (balance, knees, elbow, release, follow-through),
            user-reported shot type, miss tendency, notes, and any attached shooting-form photo.
            Never fabricate ball trajectory percentages, release angles not measured, or shot-make accuracy unless explicitly provided by the player.
            If a photo is provided, describe only clearly visible body mechanics (stance width, hip/knee load, shooting elbow position, guide hand placement,
            wrist/follow-through posture). Give crisp, actionable, encouraging coaching with concrete drills and rep targets.
            """.trimIndent()
        )
    }

    private val shootingCoachSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short, energizing title for this shooting form review"),
            "summary" to Schema.string(description = "Concise 2-4 sentence personalized overview of the player's shooting mechanics"),
            "mechanicalDiagnosis" to Schema.string(description = "Detailed breakdown of how stance, knees, balance, elbow, release, and follow-through connect to the reported tendency"),
            "priorityFixes" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 highest-impact mechanical adjustments ordered by priority"
            ),
            "recommendedDrills" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 specific shooting drills with sets, reps, and a coaching cue"
            ),
            "focusCue" to Schema.string(description = "One memorable 4 to 8 word on-court cue the player can repeat during reps"),
            "formChecklist" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 crisp pre-shot and follow-through checklist items"
            )
        )
    )

    private fun shootingCoachConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = shootingCoachSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            systemInstruction = coachSystemInstruction,
            generationConfig = planConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            systemInstruction = coachSystemInstruction,
            generationConfig = planConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryShootingCoachModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            systemInstruction = shootingCoachSystemInstruction,
            generationConfig = shootingCoachConfig(ThinkingLevel.LOW)
        )
    }

    private val dribblingCoachSystemInstruction = content {
        text(
            """
            You are BasketMotion AI Ball-Handling & Dribbling Coach, an elite basketball skills specialist.
            Evaluate dribbling cadence, hand balance, low athletic posture, crossover width, pocket control, and off-hand protection
            strictly using the provided player profile, pose telemetry scores, selected dribble focus, reported challenge, notes, and any attached photo.
            Never fabricate ball bounce speed, BPM not measured, or turnover percentages unless explicitly provided.
            If a photo is provided, describe only clearly visible body mechanics (hip/knee height, chest angle, head position, off-arm shield, foot base).
            Deliver crisp, actionable coaching with concrete drills and rep/tempo targets in the requested language.
            """.trimIndent()
        )
    }

    private val advancedMovesCoachSystemInstruction = content {
        text(
            """
            You are BasketMotion AI Footwork & Signature Moves Coach, an elite NBA-caliber movement specialist.
            Analyze the player's chosen signature move (Crossover, Between-the-Legs, Behind-the-Back, Spin Move, Euro Step, Step-Back, Fadeaway, Layup, or Jump Shot)
            strictly using the player profile, move biomechanical criteria, session telemetry, reported challenge, notes, and any attached photo.
            Never fabricate ball trajectory percentages or unmeasured metrics. Focus on footwork sequencing, separation mechanics, balance, knee load,
            shoulder/hip orientation, and safe landings. Deliver crisp, actionable coaching with concrete drills in the requested language.
            """.trimIndent()
        )
    }

    private val fallbackShootingCoachModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            systemInstruction = shootingCoachSystemInstruction,
            generationConfig = shootingCoachConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryDribblingCoachModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            systemInstruction = dribblingCoachSystemInstruction,
            generationConfig = shootingCoachConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackDribblingCoachModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            systemInstruction = dribblingCoachSystemInstruction,
            generationConfig = shootingCoachConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryMovesCoachModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            systemInstruction = advancedMovesCoachSystemInstruction,
            generationConfig = shootingCoachConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackMovesCoachModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            systemInstruction = advancedMovesCoachSystemInstruction,
            generationConfig = shootingCoachConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val personalTrainSystemInstruction = content {
        text(
            """
            You are BasketMotion AI Head Performance Coach, designing personalized weekly basketball training blueprints.
            Always ground your analysis strictly in the player's actual profile, ratings, logged biomechanical sessions, selected improvement areas,
            chosen training mode (Solo, Partner, Team Practice, Gym / Strength, Court Conditioning), season phase (Off-Season, Pre-Season, In-Season),
            and requested weekly schedule. Never fabricate unmeasured ball trajectory percentages or shot-make accuracy.
            Tailor drill volume, intensity, and recovery directly to the season phase and training mode.
            If an NBA player inspiration is provided, adapt that archetype's authentic skill principles safely for the player's level.
            Always respond strictly in the requested language.
            """.trimIndent()
        )
    }

    private val personalTrainSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Energizing concise title for the personal weekly training blueprint"),
            "dataAnalysis" to Schema.string(description = "2-4 sentence diagnostic connecting the player's telemetry, ratings, and selected weaknesses"),
            "trainingModeNote" to Schema.string(description = "1-2 sentence strategy explaining how the training mode and season phase shape the weekly load"),
            "weeklySchedule" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "day" to Schema.string(description = "Training day label e.g. Mon, Tue, Day 1"),
                        "focus" to Schema.string(description = "Main skill or physical focus for the session"),
                        "durationMinutes" to Schema.integer(description = "Planned duration in minutes"),
                        "intensity" to Schema.string(description = "Intensity label e.g. Low, Medium, High, Recovery"),
                        "drills" to Schema.array(
                            items = Schema.string(),
                            description = "3 to 4 concrete drills with sets, reps, and biomechanical cues"
                        )
                    )
                ),
                description = "Exact day-by-day schedule matching the player's requested training days and count"
            ),
            "keyMilestones" to Schema.array(
                items = Schema.string(),
                description = "3 to 4 measurable 4-week progress checkpoints"
            )
        )
    )

    private fun personalTrainConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = personalTrainSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPersonalTrainModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            systemInstruction = personalTrainSystemInstruction,
            generationConfig = personalTrainConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackPersonalTrainModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            systemInstruction = personalTrainSystemInstruction,
            generationConfig = personalTrainConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary AI model transient failure; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL) }
    }

    suspend fun streamCoachReply(
        userPrompt: String,
        history: List<Content>,
        profile: PlayerProfile?,
        recentSessions: List<TrainingSession>,
        languageCode: String,
        onPartialText: (String) -> Unit
    ): String {
        val contextHeader = buildPlayerContextPrompt(profile, recentSessions, languageCode)
        val fullPrompt = "$contextHeader\n\nPlayer question: $userPrompt"

        return runWithFallback(primaryChatModel, fallbackChatModel) { model, _ ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateStructuredTrainingPlan(
        profile: PlayerProfile?,
        recentSessions: List<TrainingSession>,
        languageCode: String,
        goalOverride: String? = null
    ): GeneratedTrainingPlan {
        val contextHeader = buildPlayerContextPrompt(profile, recentSessions, languageCode)
        val extraGoal = goalOverride?.takeIf { it.isNotBlank() }?.let { "\nFocus request: $it" }.orEmpty()
        val prompt = """
            $contextHeader$extraGoal

            Generate a personalized basketball training plan addressing the player's biomechanical weaknesses and positional demands.
        """.trimIndent()

        var usedModel = PRIMARY_MODEL
        val jsonStr = runWithFallback(primaryPlanModel, fallbackPlanModel) { model, modelName ->
            usedModel = modelName
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(jsonStr)
        val title = json.getString("title")
        val summary = json.getString("summary")
        val focusArr = json.getJSONArray("focusAreas")
        val recArr = json.getJSONArray("recommendations")
        val focusAreas = (0 until focusArr.length()).map { focusArr.getString(it) }
        val recommendations = (0 until recArr.length()).map { recArr.getString(it) }

        return GeneratedTrainingPlan(
            title = title,
            summary = summary,
            focusAreas = focusAreas,
            recommendations = recommendations,
            modelUsed = usedModel
        )
    }

    suspend fun generateShootingCoachingReport(
        request: ShootingCoachRequest,
        profile: PlayerProfile?,
        shootingSessions: List<TrainingSession>,
        onProgressChars: (Int) -> Unit = {}
    ): ShootingCoachReport {
        val contextHeader = buildPlayerContextPrompt(profile, shootingSessions, request.languageCode)
        val notesLine = request.playerNotes.trim().takeIf { it.isNotEmpty() }
            ?.let { "Player notes/concern: $it" }
            ?: "Player notes/concern: General shooting form optimization."
        val photoNote = if (request.formPhoto != null) {
            "A shooting-form photo is attached. Inspect visible posture, elbow alignment, guide hand, hips, knees, and base width directly from the image."
        } else {
            "No photo attached. Base your feedback strictly on the player profile, biomechanical telemetry, shot focus, and reported tendency."
        }

        val promptText = """
            $contextHeader

            Shooting Coaching Request:
            - Shot Type: ${request.shotType}
            - Reported Miss Tendency: ${request.missTendency}
            - $notesLine
            - $photoNote

            Deliver a structured, personalized basketball shooting coaching report in the requested language.
        """.trimIndent()

        val promptContent = content {
            text(promptText)
            request.formPhoto?.let { image(it) }
        }

        var usedModel = PRIMARY_MODEL
        val jsonStr = runWithFallback(primaryShootingCoachModel, fallbackShootingCoachModel) { model, modelName ->
            usedModel = modelName
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onProgressChars(buffer.length)
                }
            }
            buffer.toString()
        }

        if (jsonStr.isBlank()) {
            throw IllegalStateException("AI Coach returned an empty shooting report.")
        }

        return parseShootingCoachReport(jsonStr, usedModel)
    }

    suspend fun generateSkillCoachingReport(
        request: SkillCoachRequest,
        profile: PlayerProfile?,
        sessions: List<TrainingSession>,
        onProgressChars: (Int) -> Unit = {}
    ): ShootingCoachReport {
        val relevantSessions = when (request.mode) {
            SkillCoachMode.DRIBBLING -> sessions.filter { it.moduleType == "DRIBBLING" }
            SkillCoachMode.ADVANCED_MOVE -> sessions.filter {
                it.moduleType == "ADVANCED_MOVE" || it.moveName.equals(request.focusSkill, ignoreCase = true)
            }
        }
        val contextHeader = buildPlayerContextPrompt(profile, relevantSessions, request.languageCode)
        val notesLine = request.playerNotes.trim().takeIf { it.isNotEmpty() }
            ?.let { "Player notes/concern: $it" }
            ?: "Player notes/concern: General mechanical consistency and game-speed execution."
        val photoNote = if (request.formPhoto != null) {
            "A training photo is attached. Inspect visible posture, stance width, hips/knees, chest angle, head position, and limb alignment directly."
        } else {
            "No photo attached. Base your feedback strictly on the player profile, biomechanical criteria, telemetry, and reported challenge."
        }

        val moveSpecBlock = if (request.mode == SkillCoachMode.ADVANCED_MOVE) {
            val spec = BasketMotionCatalog.advancedMoves.firstOrNull {
                it.name.equals(request.focusSkill, ignoreCase = true)
            }
            if (spec != null) {
                """
                Move Specification:
                - Move: ${spec.name} (${spec.category}, ${spec.difficulty}, Target: ${spec.targetReps} reps)
                - Biomechanical Cue: ${spec.biomechanicalCue}
                - Detection Criteria: ${spec.detectionCriteria.joinToString("; ")}
                """.trimIndent()
            } else {
                ""
            }
        } else {
            ""
        }

        val modeLabel = if (request.mode == SkillCoachMode.DRIBBLING) {
            "Dribbling & Ball-Handling"
        } else {
            "Advanced Move"
        }

        val promptText = """
            $contextHeader
            $moveSpecBlock

            $modeLabel Coaching Request:
            - Focus Skill / Move: ${request.focusSkill}
            - Primary Challenge Area: ${request.challengeArea}
            - $notesLine
            - $photoNote

            Deliver a structured, personalized basketball coaching report in the requested language.
        """.trimIndent()

        val promptContent = content {
            text(promptText)
            request.formPhoto?.let { image(it) }
        }

        val (primary, fallback) = when (request.mode) {
            SkillCoachMode.DRIBBLING -> primaryDribblingCoachModel to fallbackDribblingCoachModel
            SkillCoachMode.ADVANCED_MOVE -> primaryMovesCoachModel to fallbackMovesCoachModel
        }

        var usedModel = PRIMARY_MODEL
        val jsonStr = runWithFallback(primary, fallback) { model, modelName ->
            usedModel = modelName
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onProgressChars(buffer.length)
                }
            }
            buffer.toString()
        }

        if (jsonStr.isBlank()) {
            throw IllegalStateException("AI Coach returned an empty coaching report.")
        }

        return parseShootingCoachReport(jsonStr, usedModel)
    }

    suspend fun generatePersonalTrainingPlan(
        request: PersonalTrainRequest,
        profile: PlayerProfile?,
        recentSessions: List<TrainingSession>,
        onProgressChars: (Int) -> Unit = {}
    ): PersonalTrainPlan {
        val contextHeader = buildPlayerContextPrompt(profile, recentSessions, request.languageCode)
        val improvementsLine = request.improvements.ifEmpty { listOf("Shooting", "Dribbling") }.joinToString(", ")
        val customGoalLine = request.customGoal.trim().takeIf { it.isNotEmpty() }
            ?.let { "Custom goal note: $it" }
            ?: "Custom goal note: Build balanced game-ready progression."
        val inspirationLine = request.inspiredByPlayer?.trim()?.takeIf { it.isNotEmpty() }
            ?.let { "Style inspiration (NBA archetype blueprint): $it" }
            ?: "Style inspiration: Tailored to player's own profile and data."
        val daysLine = request.selectedDays.ifEmpty {
            listOf("Mon", "Tue", "Thu", "Fri").take(request.daysPerWeek.coerceIn(1, 7))
        }.joinToString(", ")

        val prompt = """
            $contextHeader

            Personal Training Builder Request:
            - Areas to improve: $improvementsLine
            - $customGoalLine
            - Training mode: ${request.trainMode}
            - Season phase: ${request.seasonPhase}
            - Weekly schedule: ${request.daysPerWeek} days/week, ~${request.sessionMinutes} min per session
            - Training days: $daysLine
            - $inspirationLine

            Generate a complete structured weekly plan matching the requested days, duration, mode, and season phase. Respond in the requested language.
        """.trimIndent()

        var usedModel = PRIMARY_MODEL
        val jsonStr = runWithFallback(primaryPersonalTrainModel, fallbackPersonalTrainModel) { model, modelName ->
            usedModel = modelName
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onProgressChars(buffer.length)
                }
            }
            buffer.toString()
        }

        if (jsonStr.isBlank()) {
            throw IllegalStateException("AI Coach returned an empty personal training plan.")
        }

        return parsePersonalTrainPlan(jsonStr, request.seasonPhase, usedModel)
    }

    private fun buildPlayerContextPrompt(
        profile: PlayerProfile?,
        recentSessions: List<TrainingSession>,
        languageCode: String
    ): String {
        val langName = when (languageCode) {
            "fr" -> "French"
            "ar" -> "Arabic"
            else -> "English"
        }
        val profileLine = if (profile != null) {
            "Player: ${profile.displayName}, Position: ${profile.position}, Level: ${profile.skillLevel}, " +
                "Dominant Hand: ${profile.dominantHand}, Height: ${profile.heightCm}cm, Weight: ${profile.weightKg}kg, " +
                "Ratings(Overall=${profile.overallRating}, Shooting=${profile.shootingRating}, Dribbling=${profile.dribblingRating}), " +
                "Goal: ${profile.trainingGoal}."
        } else {
            "Player profile not yet completed."
        }

        val sessionsSummary = if (recentSessions.isEmpty()) {
            "No vision training sessions logged yet."
        } else {
            recentSessions.take(5).joinToString("\n") { s ->
                "- ${s.moduleType}/${s.moveName}: score=${s.overallScore}/100, reps=${s.repetitions}, " +
                    "duration=${s.durationSeconds}s, balance=${s.balanceScore}, knee=${s.kneeScore}, " +
                    "elbow=${s.elbowScore}, release=${s.releaseScore}, followThrough=${s.followThroughScore}. " +
                    "Notes: ${s.feedbackSummary}"
            }
        }

        return """
            Respond in $langName.
            $profileLine
            Recent biomechanical sessions:
            $sessionsSummary
        """.trimIndent()
    }

    private val ttsModelCache = mutableMapOf<String, GenerativeModel>()
    private val ttsAudioCache = object : LinkedHashMap<String, DecodedPcmAudio>(24, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, DecodedPcmAudio>?): Boolean =
            size > 24
    }

    @OptIn(PublicPreviewAPI::class)
    private fun getOrCreateTtsModel(modelName: String, bcp47Lang: String): GenerativeModel {
        val key = "$modelName|$bcp47Lang"
        return synchronized(ttsModelCache) {
            ttsModelCache.getOrPut(key) {
                val ttsConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.AUDIO)
                    speechConfig = SpeechConfig(
                        voice = Voice("Kore"),
                        languageCode = bcp47Lang
                    )
                }
                Firebase.ai.generativeModel(
                    modelName = modelName,
                    generationConfig = ttsConfig
                )
            }
        }
    }

    private fun toTtsBcp47Language(languageCode: String): String = when (languageCode.lowercase().take(2)) {
        "fr" -> "fr-FR"
        "ar" -> "ar-XA"
        else -> "en-US"
    }

    /**
     * Synthesizes a concise shooting form adjustment using Firebase AI Logic Text-to-Speech
     * (`gemini-3.1-flash-tts-preview` with fallback to `gemini-3.8-flash-lite-tts`).
     * Uses an in-memory LRU cache keyed by language and cue key so repeat cues trigger instantly.
     */
    suspend fun synthesizeCoachingSpeech(
        cueKey: String,
        cueText: String,
        languageCode: String
    ): Result<DecodedPcmAudio> {
        val normalizedLang = languageCode.lowercase().take(2)
        val cacheKey = "$normalizedLang|$cueKey|$cueText"
        val cached = synchronized(ttsAudioCache) { ttsAudioCache[cacheKey] }
        if (cached != null) {
            return Result.success(cached)
        }

        val bcp47 = toTtsBcp47Language(normalizedLang)
        val prompt = content { text(cueText) }

        return try {
            val audio = try {
                requestTtsAudio(getOrCreateTtsModel(PRIMARY_TTS_MODEL, bcp47), prompt)
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Primary TTS model timed out; failing over to $FALLBACK_TTS_MODEL", e)
                requestTtsAudio(getOrCreateTtsModel(FALLBACK_TTS_MODEL, bcp47), prompt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.message.orEmpty().lowercase()
                val shouldFallback = isTransientAiFailure(e) || "not found" in msg || "404" in msg
                if (!shouldFallback) throw e
                Log.w(TAG, "Primary TTS model unavailable; failing over to $FALLBACK_TTS_MODEL", e)
                requestTtsAudio(getOrCreateTtsModel(FALLBACK_TTS_MODEL, bcp47), prompt)
            }

            synchronized(ttsAudioCache) {
                ttsAudioCache[cacheKey] = audio
            }
            Result.success(audio)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI TTS synthesis failed for '$cueText'", e)
            Result.failure(e)
        }
    }

    private suspend fun requestTtsAudio(model: GenerativeModel, prompt: Content): DecodedPcmAudio {
        val response = withTimeout(TTS_TIMEOUT_MS) {
            model.generateContent(prompt)
        }
        val audioPart = response.candidates.firstOrNull()
            ?.content
            ?.parts
            ?.filterIsInstance<InlineDataPart>()
            ?.firstOrNull()
            ?: throw IllegalStateException("Firebase AI TTS returned no audio payload.")
        return parseTtsAudioPayload(audioPart.inlineData, audioPart.mimeType)
    }
}
