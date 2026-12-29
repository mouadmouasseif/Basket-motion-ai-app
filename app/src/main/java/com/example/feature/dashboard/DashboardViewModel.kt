package com.example.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.common.UiState
import com.example.data.repository.PlayerRepository
import com.example.data.repository.SocialRepository
import com.example.data.repository.TrainingRepository
import com.example.domain.model.AiAnalysis
import com.example.domain.model.ExerciseHistory
import com.example.domain.model.NotificationItem
import com.example.domain.model.PlayerProfile
import com.example.domain.model.TrainingSession
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardBundle(
    val profile: PlayerProfile?,
    val sessions: List<TrainingSession>,
    val exerciseHistory: List<ExerciseHistory>,
    val aiAnalyses: List<AiAnalysis>,
    val notifications: List<NotificationItem>
) {
    val totalReps: Long get() = sessions.sumOf { it.repetitions }
    val totalDurationMin: Long get() = (sessions.sumOf { it.durationSeconds } / 60L)
    val avgShootingScore: Int
        get() = sessions.filter { it.moduleType == "SHOOTING" && it.overallScore > 0 }
            .map { it.overallScore.toInt() }.average().takeIf { !it.isNaN() }?.toInt()
            ?: (profile?.shootingRating?.toInt() ?: 0)
    val avgDribblingScore: Int
        get() = sessions.filter { it.moduleType == "DRIBBLING" && it.overallScore > 0 }
            .map { it.overallScore.toInt() }.average().takeIf { !it.isNaN() }?.toInt()
            ?: (profile?.dribblingRating?.toInt() ?: 0)
    val unreadNotifications: Int get() = notifications.count { !it.read }
}

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val playerRepository: PlayerRepository,
    private val trainingRepository: TrainingRepository,
    private val socialRepository: SocialRepository,
    private val currentUserId: String,
    private val offlineModeProvider: () -> Boolean = { false },
    private val fallbackProfileProvider: () -> PlayerProfile? = { null },
    private val isGuestOffline: Boolean = false
) : ViewModel() {

    private val _offlineFlag = MutableStateFlow(isGuestOffline || offlineModeProvider())

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    val pendingSyncCount: StateFlow<Int> = trainingRepository.observePendingSyncCount(currentUserId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = 0
        )

    fun setOfflineMode(offline: Boolean) {
        _offlineFlag.value = isGuestOffline || offline
    }

    val uiState: StateFlow<UiState<DashboardBundle>> = _offlineFlag
        .flatMapLatest { useOffline ->
            if (useOffline) {
                combine(
                    trainingRepository.observeOfflineSessionsAsDomain(currentUserId),
                    trainingRepository.observeOfflineExerciseHistoryAsDomain(currentUserId)
                ) { localSessions, localHistory ->
                    UiState.Success(
                        DashboardBundle(
                            profile = fallbackProfileProvider(),
                            sessions = localSessions,
                            exerciseHistory = localHistory,
                            aiAnalyses = emptyList(),
                            notifications = emptyList()
                        )
                    ) as UiState<DashboardBundle>
                }
            } else {
                combine(
                    playerRepository.observePlayerProfile(currentUserId),
                    trainingRepository.observeSessions(currentUserId),
                    trainingRepository.observeExerciseHistory(currentUserId),
                    trainingRepository.observeAiAnalyses(currentUserId),
                    socialRepository.observeNotifications(currentUserId)
                ) { profile, sessions, history, analyses, notifications ->
                    UiState.Success(
                        DashboardBundle(
                            profile = profile ?: fallbackProfileProvider(),
                            sessions = sessions,
                            exerciseHistory = history,
                            aiAnalyses = analyses,
                            notifications = notifications
                        )
                    ) as UiState<DashboardBundle>
                }
            }
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load dashboard telemetry"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    fun completeProgramDrill(
        programId: String,
        programTitle: String,
        category: String,
        difficulty: String,
        drillTitle: String,
        durationMinutes: Int
    ) {
        viewModelScope.launch {
            val offlineOnly = isGuestOffline || offlineModeProvider() || _offlineFlag.value
            val res = trainingRepository.logCompletedDrill(
                programId = programId,
                programTitle = programTitle,
                category = category,
                difficulty = difficulty,
                drillTitle = drillTitle,
                durationMinutes = durationMinutes,
                offlineOnly = offlineOnly,
                fallbackUserId = currentUserId
            )
            _actionMessage.value = res.fold(
                onSuccess = {
                    if (offlineOnly) "Saved offline: $drillTitle" else "Logged drill: $drillTitle"
                },
                onFailure = { it.localizedMessage ?: "Failed to log drill" }
            )
        }
    }

    fun markNotificationRead(notificationId: String) {
        if (isGuestOffline || _offlineFlag.value) return
        viewModelScope.launch {
            socialRepository.markNotificationRead(notificationId)
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }
}
