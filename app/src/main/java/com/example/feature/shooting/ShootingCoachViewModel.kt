package com.example.feature.shooting

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.common.UiState
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.ShootingCoachReport
import com.example.data.repository.ShootingCoachRequest
import com.example.data.repository.TrainingRepository
import com.example.domain.model.PlayerProfile
import com.example.domain.model.TrainingSession
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "ShootingCoachVM"

data class ShootingFollowUpMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String
)

class ShootingCoachViewModel(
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

    fun generateFeedback(
        request: ShootingCoachRequest,
        profile: PlayerProfile?,
        sessions: List<TrainingSession>
    ) {
        val shootingSessions = sessions.filter { it.moduleType == "SHOOTING" }
        _reportState.value = UiState.Loading
        _progressChars.value = 0
        _saveStatus.value = null

        viewModelScope.launch {
            try {
                val report = aiCoachRepository.generateShootingCoachingReport(
                    request = request,
                    profile = profile,
                    shootingSessions = shootingSessions,
                    onProgressChars = { count -> _progressChars.value = count }
                )
                _reportState.value = UiState.Success(report)

                // Seed follow-up context with the generated report summary
                followUpHistory.clear()
                followUpHistory.add(
                    content("user") {
                        text("Review my ${request.shotType} mechanics (tendency: ${request.missTendency}). ${request.playerNotes}".trim())
                    }
                )
                followUpHistory.add(
                    content("model") {
                        text("${report.title}\n${report.summary}\nDiagnosis: ${report.mechanicalDiagnosis}\nFocus Cue: ${report.focusCue}")
                    }
                )

                // Persist to Firestore using the schema-allowed SESSION_REVIEW type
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
                    add(request.shotType)
                    if (request.missTendency != "Form Check") add(request.missTendency)
                    if (report.focusCue.isNotBlank()) add(report.focusCue)
                }.distinct().take(8).map { it.take(80) }

                val saveResult = trainingRepository.saveAiAnalysis(
                    analysisType = "SESSION_REVIEW",
                    title = report.title.take(120),
                    summary = combinedSummary.take(4000),
                    recommendations = combinedRecommendations,
                    focusAreas = focusAreas,
                    modelUsed = report.modelUsed.take(60)
                )
                _saveStatus.value = saveResult.fold(
                    onSuccess = { "Saved to your AI review history." },
                    onFailure = { "Report ready, but failed to save: ${it.localizedMessage ?: "unknown error"}" }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Shooting coaching request timed out", e)
                _reportState.value = UiState.Error("Coaching request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Shooting coaching request failed", e)
                _reportState.value = UiState.Error(
                    e.localizedMessage ?: "Failed to generate shooting coaching feedback."
                )
            }
        }
    }

    fun askFollowUp(
        question: String,
        profile: PlayerProfile?,
        sessions: List<TrainingSession>,
        languageCode: String
    ) {
        val clean = question.trim()
        if (clean.isEmpty()) return

        val shootingSessions = sessions.filter { it.moduleType == "SHOOTING" }
        _followUpMessages.value = _followUpMessages.value + ShootingFollowUpMessage(
            id = "su_${System.currentTimeMillis()}",
            isFromUser = true,
            text = clean
        )
        _streamingFollowUp.value = ""
        _followUpState.value = UiState.Loading

        viewModelScope.launch {
            try {
                val reply = aiCoachRepository.streamCoachReply(
                    userPrompt = "Shooting mechanics follow-up: $clean",
                    history = followUpHistory.toList(),
                    profile = profile,
                    recentSessions = shootingSessions,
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
                        id = "sm_${System.currentTimeMillis()}",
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
                Log.e(TAG, "Shooting follow-up timed out", e)
                _streamingFollowUp.value = ""
                _followUpState.value = UiState.Error("Follow-up timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Shooting follow-up failed", e)
                _streamingFollowUp.value = ""
                _followUpState.value = UiState.Error(e.localizedMessage ?: "Follow-up request failed.")
            }
        }
    }

    fun clearSaveStatus() {
        _saveStatus.value = null
    }

    fun clearFollowUpError() {
        _followUpState.value = UiState.Success("Ready")
    }
}
