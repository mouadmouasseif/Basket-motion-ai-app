package com.example.feature.coach

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.common.UiState
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.ShootingCoachReport
import com.example.data.repository.SkillCoachMode
import com.example.data.repository.SkillCoachRequest
import com.example.data.repository.TrainingRepository
import com.example.domain.model.PlayerProfile
import com.example.domain.model.TrainingSession
import com.example.feature.shooting.ShootingFollowUpMessage
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "SkillCoachVM"

class SkillCoachViewModel(
    private val aiCoachRepository: AiCoachRepository,
    private val trainingRepository: TrainingRepository
) : ViewModel() {

    private val _reportState = MutableStateFlow<UiState<ShootingCoachReport?>>(UiState.Success(null))
    val reportState: StateFlow<UiState<ShootingCoachReport?>> = _reportState.asStateFlow()

    private val _progressChars = MutableStateFlow(0)
    val progressChars: StateFlow<Int> = _progressChars.asStateFlow()

    private val _saveStatus = MutableStateFlow<String?>(null)
    val saveStatus: StateFlow<String?> = _saveStatus.asStateFlow()

    private val _followUpMessages = MutableStateFlow<List<ShootingFollowUpMessage>>(emptyList())
    val followUpMessages: StateFlow<List<ShootingFollowUpMessage>> = _followUpMessages.asStateFlow()

    private val _followUpState = MutableStateFlow<UiState<String>>(UiState.Success("Ready"))
    val followUpState: StateFlow<UiState<String>> = _followUpState.asStateFlow()

    private val _streamingFollowUp = MutableStateFlow("")
    val streamingFollowUp: StateFlow<String> = _streamingFollowUp.asStateFlow()

    private val followUpHistory = mutableListOf<Content>()
    private var activeMode: SkillCoachMode = SkillCoachMode.DRIBBLING

    fun resetForMode(mode: SkillCoachMode) {
        if (activeMode != mode) {
            activeMode = mode
            _reportState.value = UiState.Success(null)
            _progressChars.value = 0
            _saveStatus.value = null
            _followUpMessages.value = emptyList()
            _followUpState.value = UiState.Success("Ready")
            _streamingFollowUp.value = ""
            followUpHistory.clear()
        }
    }

    fun generateFeedback(
        request: SkillCoachRequest,
        profile: PlayerProfile?,
        sessions: List<TrainingSession>
    ) {
        activeMode = request.mode
        _reportState.value = UiState.Loading
        _progressChars.value = 0
        _saveStatus.value = null

        viewModelScope.launch {
            try {
                val report = aiCoachRepository.generateSkillCoachingReport(
                    request = request,
                    profile = profile,
                    sessions = sessions,
                    onProgressChars = { count -> _progressChars.value = count }
                )
                _reportState.value = UiState.Success(report)

                followUpHistory.clear()
                followUpHistory.add(
                    content("user") {
                        text("Coach me on ${request.focusSkill} (${request.challengeArea}). ${request.playerNotes}".trim())
                    }
                )
                followUpHistory.add(
                    content("model") {
                        text("${report.title}\n${report.summary}\nDiagnosis: ${report.mechanicalDiagnosis}\nFocus Cue: ${report.focusCue}")
                    }
                )

                val combinedSummary = buildString {
                    append(report.summary)
                    if (report.mechanicalDiagnosis.isNotBlank()) {
                        append("\n\nDiagnosis: ")
                        append(report.mechanicalDiagnosis)
                    }
                    if (report.focusCue.isNotBlank()) {
                        append("\n\nFocus Cue: ")
                        append(report.focusCue)
                    }
                }
                val combinedRecommendations = (
                    report.priorityFixes.map { "Fix: $it" } +
                        report.recommendedDrills.map { "Drill: $it" }
                    ).take(12).map { it.take(300) }

                val focusAreas = buildList {
                    add(if (request.mode == SkillCoachMode.DRIBBLING) "Dribbling" else "Advanced Move")
                    add(request.focusSkill)
                    add(request.challengeArea)
                }.distinct().take(8).map { it.take(80) }

                val saveResult = trainingRepository.saveAiAnalysis(
                    analysisType = "COACH_TIP",
                    title = report.title.take(120),
                    summary = combinedSummary.take(4000),
                    recommendations = combinedRecommendations,
                    focusAreas = focusAreas,
                    modelUsed = report.modelUsed.take(60)
                )
                _saveStatus.value = saveResult.fold(
                    onSuccess = { "OK" },
                    onFailure = { it.localizedMessage ?: "error" }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Skill coaching request timed out", e)
                _reportState.value = UiState.Error("Coaching request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Skill coaching request failed", e)
                _reportState.value = UiState.Error(
                    e.localizedMessage ?: "Failed to generate coaching feedback."
                )
            }
        }
    }

    fun askFollowUp(
        question: String,
        mode: SkillCoachMode,
        profile: PlayerProfile?,
        sessions: List<TrainingSession>,
        languageCode: String
    ) {
        val clean = question.trim()
        if (clean.isEmpty()) return

        val filteredSessions = if (mode == SkillCoachMode.DRIBBLING) {
            sessions.filter { it.moduleType == "DRIBBLING" }
        } else {
            sessions.filter { it.moduleType == "ADVANCED_MOVE" }
        }
        val topicPrefix = if (mode == SkillCoachMode.DRIBBLING) "Dribbling follow-up" else "Advanced move follow-up"

        _followUpMessages.value = _followUpMessages.value + ShootingFollowUpMessage(
            id = "sku_${System.currentTimeMillis()}",
            isFromUser = true,
            text = clean
        )
        _streamingFollowUp.value = ""
        _followUpState.value = UiState.Loading

        viewModelScope.launch {
            try {
                val reply = aiCoachRepository.streamCoachReply(
                    userPrompt = "$topicPrefix: $clean",
                    history = followUpHistory.toList(),
                    profile = profile,
                    recentSessions = filteredSessions,
                    languageCode = languageCode,
                    onPartialText = { partial ->
                        if (partial.isNotBlank()) {
                            _streamingFollowUp.value = partial
                        }
                    }
                )
                if (reply.isNotBlank()) {
                    followUpHistory.add(content("user") { text(clean) })
                    followUpHistory.add(content("model") { text(reply) })
                    _followUpMessages.value = _followUpMessages.value + ShootingFollowUpMessage(
                        id = "skm_${System.currentTimeMillis()}",
                        isFromUser = false,
                        text = reply
                    )
                    _streamingFollowUp.value = ""
                    _followUpState.value = UiState.Success(reply)
                } else {
                    _streamingFollowUp.value = ""
                    _followUpState.value = UiState.Error("Coach returned an empty follow-up reply.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Skill follow-up timed out", e)
                _streamingFollowUp.value = ""
                _followUpState.value = UiState.Error("Follow-up timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Skill follow-up failed", e)
                _streamingFollowUp.value = ""
                _followUpState.value = UiState.Error(e.localizedMessage ?: "Follow-up request failed.")
            }
        }
    }
}
