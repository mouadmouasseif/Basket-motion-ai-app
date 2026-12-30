package com.example.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.common.AppLanguage
import com.example.core.database.PreferencesManager
import com.example.core.database.UserSettingsState
import com.example.data.repository.PlayerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesManager: PreferencesManager,
    private val playerRepository: PlayerRepository
) : ViewModel() {

    val settingsState: StateFlow<UserSettingsState> = preferencesManager.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserSettingsState()
        )

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun setOnboardingCompleted(completed: Boolean) {
        viewModelScope.launch { preferencesManager.setOnboardingCompleted(completed) }
    }

    fun setLanguage(language: AppLanguage, isAuthenticated: Boolean) {
        viewModelScope.launch {
            preferencesManager.setLanguage(language)
            if (isAuthenticated) {
                playerRepository.updateUserPreferences(language = language.code)
            }
        }
    }

    fun setSkeletonOverlay(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setSkeletonOverlay(enabled) }
    }

    fun setAngleMetrics(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setAngleMetrics(enabled) }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setHapticFeedback(enabled) }
    }

    fun setAudioCues(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setAudioCueEnabled(enabled) }
    }

    fun setVoiceCoach(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setVoiceCoachEnabled(enabled) }
    }

    fun setNotifications(enabled: Boolean, isAuthenticated: Boolean) {
        viewModelScope.launch {
            preferencesManager.setNotificationsEnabled(enabled)
            if (isAuthenticated) {
                playerRepository.updateUserPreferences(notificationsEnabled = enabled)
            }
        }
    }

    fun setWorkoutReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setWorkoutReminderEnabled(enabled) }
    }

    fun setWorkoutReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch { preferencesManager.setWorkoutReminderTime(hour, minute) }
    }

    fun setRestTimerSeconds(seconds: Int) {
        viewModelScope.launch { preferencesManager.setRestTimerSeconds(seconds) }
    }

    fun setPublicProfile(enabled: Boolean, isAuthenticated: Boolean) {
        viewModelScope.launch {
            preferencesManager.setPublicProfile(enabled)
            if (isAuthenticated) {
                playerRepository.updateUserPreferences(publicProfile = enabled)
            }
        }
    }

    fun setOfflineTrainingMode(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setOfflineTrainingMode(enabled) }
    }

    fun setOfflineGuestActive(active: Boolean) {
        viewModelScope.launch { preferencesManager.setOfflineGuestActive(active) }
    }

    fun cacheProfile(profile: com.example.domain.model.PlayerProfile) {
        viewModelScope.launch { preferencesManager.setCachedProfile(profile) }
    }

    fun syncPendingSessions(
        trainingRepository: com.example.data.repository.TrainingRepository,
        userId: String
    ) {
        viewModelScope.launch {
            val res = trainingRepository.syncPendingSessions(userId)
            _statusMessage.value = res.fold(
                onSuccess = { count ->
                    if (count == 0) "All sessions are already synced."
                    else "Synced $count offline session(s) to cloud."
                },
                onFailure = { err ->
                    err.localizedMessage ?: "Unable to sync offline sessions right now."
                }
            )
        }
    }

    fun pinActivePlan(plan: com.example.core.database.ActiveWeeklyPlan) {
        viewModelScope.launch { preferencesManager.setActiveWeeklyPlan(plan) }
    }

    fun toggleActivePlanDay(dayIndex: Int) {
        viewModelScope.launch { preferencesManager.toggleActivePlanDay(dayIndex) }
    }

    fun resetActivePlanWeek() {
        viewModelScope.launch { preferencesManager.resetActivePlanCheckoffs() }
    }

    fun clearActivePlan() {
        viewModelScope.launch { preferencesManager.clearActiveWeeklyPlan() }
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            val res = playerRepository.deleteAccountDataAndAuth()
            res.onSuccess {
                onDeleted()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage
                    ?: "Re-authenticate with Google before deleting your account."
            }
        }
    }

    fun clearStatus() {
        _statusMessage.value = null
    }
}
