package com.example.feature.coach

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.common.UiState
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.GeneratedTrainingPlan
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

private const val TAG = "AiCoachVM"

data class CoachChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String
)

class AiCoachViewModel(
    private val aiCoachRepository: AiCoachRepository,
    private val trainingRepository: TrainingRepository
) : ViewModel() {

    private val _messages = MutableStateFlow<List<CoachChatMessage>>(emptyList())
    val messages: StateFlow<List<CoachChatMessage>> = _messages.asStateFlow()

    private val _chatState = MutableStateFlow<UiState<String>>(UiState.Success("Ready"))
    val chatState: StateFlow<UiState<String>> = _chatState.asStateFlow()

    private val _streamingDraft = MutableStateFlow("")
    val streamingDraft: StateFlow<String> = _streamingDraft.asStateFlow()

    private val _planState = MutableStateFlow<UiState<GeneratedTrainingPlan?>>(UiState.Success(null))
    val planState: StateFlow<UiState<GeneratedTrainingPlan?>> = _planState.asStateFlow()

    private val conversationHistory = mutableListOf<Content>()

    fun sendQuestion(
        question: String,
        profile: PlayerProfile?,
        sessions: List<TrainingSession>,
        languageCode: String
    ) {
        val clean = question.trim()
        if (clean.isEmpty()) return

        _messages.value = _messages.value + CoachChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isFromUser = true,
            text = clean
        )
        _streamingDraft.value = ""
        _chatState.value = UiState.Loading

        viewModelScope.launch {
            try {
                val reply = aiCoachRepository.streamCoachReply(
                    userPrompt = clean,
                    history = conversationHistory.toList(),
                    profile = profile,
                    recentSessions = sessions,
                    languageCode = languageCode,
                    onPartialText = { partial ->
                        _streamingDraft.value = partial
                    }
                )
                if (reply.isNotBlank()) {
                    conversationHistory.add(content("user") { text(clean) })
                    conversationHistory.add(content("model") { text(reply) })
                    _messages.value = _messages.value + CoachChatMessage(
                        id = "m_${System.currentTimeMillis()}",
                        isFromUser = false,
                        text = reply
                    )
                    _streamingDraft.value = ""
                    _chatState.value = UiState.Success(reply)
                } else {
                    _streamingDraft.value = ""
                    _chatState.value = UiState.Error("Coach returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Coach timed out", e)
                _streamingDraft.value = ""
                _chatState.value = UiState.Error("Coach request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Coach failed", e)
                _streamingDraft.value = ""
                _chatState.value = UiState.Error(e.localizedMessage ?: "AI Coach failed.")
            }
        }
    }

    fun generateCustomPlan(
        profile: PlayerProfile?,
        sessions: List<TrainingSession>,
        languageCode: String,
        goalOverride: String? = null
    ) {
        _planState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val plan = aiCoachRepository.generateStructuredTrainingPlan(
                    profile = profile,
                    recentSessions = sessions,
                    languageCode = languageCode,
                    goalOverride = goalOverride
                )
                trainingRepository.saveAiAnalysis(
                    analysisType = "CUSTOM_PROGRAM",
                    title = plan.title,
                    summary = plan.summary,
                    recommendations = plan.recommendations,
                    focusAreas = plan.focusAreas,
                    modelUsed = plan.modelUsed
                )
                _planState.value = UiState.Success(plan)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Plan generation timed out", e)
                _planState.value = UiState.Error("Plan generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Plan generation failed", e)
                _planState.value = UiState.Error(e.localizedMessage ?: "Failed to generate custom plan.")
            }
        }
    }
}
