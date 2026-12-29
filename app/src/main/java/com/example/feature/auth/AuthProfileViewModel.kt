package com.example.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.common.UiState
import com.example.data.repository.PlayerRepository
import com.example.domain.model.PlayerProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AuthProfileViewModel(
    private val playerRepository: PlayerRepository,
    private val currentUserId: String
) : ViewModel() {

    val playerProfileState: StateFlow<UiState<PlayerProfile?>> =
        playerRepository.observePlayerProfile(currentUserId)
            .map<PlayerProfile?, UiState<PlayerProfile?>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).message ?: "Failed to load player profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _saveError = MutableStateFlow<String?>(null)
    val saveError: StateFlow<String?> = _saveError.asStateFlow()

    init {
        viewModelScope.launch {
            playerRepository.ensureUserAccount()
        }
    }

    fun savePlayerProfile(
        displayName: String,
        position: String,
        skillLevel: String,
        dominantHand: String,
        heightCm: Int,
        weightKg: Int,
        trainingGoal: String,
        discoverable: Boolean = true,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            _saveError.value = null
            val result = playerRepository.savePlayerProfile(
                displayName = displayName,
                position = position,
                skillLevel = skillLevel,
                dominantHand = dominantHand,
                heightCm = heightCm,
                weightKg = weightKg,
                trainingGoal = trainingGoal,
                discoverable = discoverable
            )
            _isSaving.value = false
            result.onSuccess { onComplete() }
                .onFailure { _saveError.value = it.localizedMessage ?: "Failed to save profile" }
        }
    }

    fun clearError() {
        _saveError.value = null
    }
}
