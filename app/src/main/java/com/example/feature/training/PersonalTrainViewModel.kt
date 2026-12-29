package com.example.feature.training

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.common.UiState
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.PersonalTrainPlan
import com.example.data.repository.PersonalTrainRequest
import com.example.data.repository.TrainingRepository
import com.example.domain.model.PlayerProfile
import com.example.domain.model.TrainingSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "PersonalTrainVM"

class PersonalTrainViewModel(
    private val aiCoachRepository: AiCoachRepository,
    private val trainingRepository: TrainingRepository
) : ViewModel() {

    private val _planState = MutableStateFlow<UiState<PersonalTrainPlan?>>(UiState.Success(null))
    val planState: StateFlow<UiState<PersonalTrainPlan?>> = _planState.asStateFlow()

    private val _progressChars = MutableStateFlow(0)
    val progressChars: StateFlow<Int> = _progressChars.asStateFlow()

    private val _saveStatus = MutableStateFlow<String?>(null)
    val saveStatus: StateFlow<String?> = _saveStatus.asStateFlow()

    fun generatePlan(
        request: PersonalTrainRequest,
        profile: PlayerProfile?,
        sessions: List<TrainingSession>
    ) {
        _planState.value = UiState.Loading
        _progressChars.value = 0
        _saveStatus.value = null

        viewModelScope.launch {
            try {
                val plan = aiCoachRepository.generatePersonalTrainingPlan(
                    request = request,
                    profile = profile,
                    recentSessions = sessions,
                    onProgressChars = { chars -> _progressChars.value = chars }
                )
                _planState.value = UiState.Success(plan)

                val summaryBuilder = buildString {
                    append(plan.dataAnalysis)
                    if (plan.trainingModeNote.isNotBlank()) {
                        append("\n\nMode Strategy (${request.trainMode} • ${request.seasonPhase}): ")
                        append(plan.trainingModeNote)
                    }
                    if (plan.keyMilestones.isNotEmpty()) {
                        append("\n\nMilestones: ")
                        append(plan.keyMilestones.joinToString(" | "))
                    }
                }
                val recommendations = plan.weeklySchedule.take(12).map { day ->
                    val drillsPreview = day.drills.take(3).joinToString("; ")
                    "${day.day} (${day.durationMinutes}m, ${day.intensity}): ${day.focus} — $drillsPreview".take(300)
                }
                val focusAreas = buildList {
                    add(request.trainMode)
                    add(request.seasonPhase)
                    request.inspiredByPlayer?.takeIf { it.isNotBlank() }?.let { add("Style: $it") }
                    addAll(request.improvements)
                }.distinct().take(8).map { it.take(80) }

                val saveResult = trainingRepository.saveAiAnalysis(
                    analysisType = "CUSTOM_PROGRAM",
                    title = plan.title.take(120),
                    summary = summaryBuilder.take(4000),
                    recommendations = recommendations,
                    focusAreas = focusAreas,
                    modelUsed = plan.modelUsed.take(60)
                )
                _saveStatus.value = saveResult.fold(
                    onSuccess = { "OK" },
                    onFailure = { it.localizedMessage ?: "error" }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Personal training plan generation timed out", e)
                _planState.value = UiState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Personal training plan generation failed", e)
                _planState.value = UiState.Error(
                    e.localizedMessage ?: "Failed to generate personal training plan."
                )
            }
        }
    }

    fun clearPlanError() {
        _planState.value = UiState.Success(null)
    }
}
