package com.example.feature.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.common.UiState
import com.example.data.repository.PlayerRepository
import com.example.data.repository.SocialRepository
import com.example.domain.model.Challenge
import com.example.domain.model.FriendRequest
import com.example.domain.model.NotificationItem
import com.example.domain.model.PlayerProfile
import com.example.domain.model.Team
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SocialBundle(
    val discoverablePlayers: List<PlayerProfile>,
    val friendRequests: List<FriendRequest>,
    val myTeams: List<Team>,
    val discoverableTeams: List<Team>,
    val challenges: List<Challenge>,
    val notifications: List<NotificationItem> = emptyList()
)

class SocialViewModel(
    playerRepository: PlayerRepository,
    private val socialRepository: SocialRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val uiState: StateFlow<UiState<SocialBundle>> = combine(
        playerRepository.observeDiscoverablePlayers(),
        socialRepository.observeFriendRequests(currentUserId),
        socialRepository.observeMyTeams(currentUserId),
        socialRepository.observeDiscoverableTeams(),
        socialRepository.observeChallenges(currentUserId),
        socialRepository.observeNotifications(currentUserId)
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        UiState.Success(
            SocialBundle(
                discoverablePlayers = args[0] as List<PlayerProfile>,
                friendRequests = args[1] as List<FriendRequest>,
                myTeams = args[2] as List<Team>,
                discoverableTeams = args[3] as List<Team>,
                challenges = args[4] as List<Challenge>,
                notifications = args[5] as List<NotificationItem>
            )
        ) as UiState<SocialBundle>
    }.catch { error ->
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        emit(UiState.Error((fsError ?: error).message ?: "Failed to sync social arena"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    fun observeChallenge(challengeId: String): Flow<Challenge?> =
        socialRepository.observeChallenge(challengeId)

    fun sendFriendRequest(target: PlayerProfile, myName: String, myPosition: String) {
        viewModelScope.launch {
            val res = socialRepository.sendFriendRequest(
                toUid = target.userId,
                toName = target.displayName,
                fromName = myName,
                fromPosition = myPosition
            )
            _feedbackMessage.value = res.fold(
                onSuccess = { "Friend request sent to ${target.displayName}" },
                onFailure = { it.localizedMessage ?: "Unable to send friend request" }
            )
        }
    }

    fun respondToFriendRequest(requestId: String, accept: Boolean) {
        viewModelScope.launch {
            val res = socialRepository.respondFriendRequest(requestId, accept)
            _feedbackMessage.value = res.fold(
                onSuccess = { if (accept) "Friend request accepted" else "Friend request declined" },
                onFailure = { it.localizedMessage ?: "Failed to update request" }
            )
        }
    }

    fun createTeam(name: String, tag: String, ownerName: String) {
        viewModelScope.launch {
            val res = socialRepository.createTeam(name, tag, ownerName)
            _feedbackMessage.value = res.fold(
                onSuccess = { code -> "Team created! Share code: $code" },
                onFailure = { it.localizedMessage ?: "Failed to create team" }
            )
        }
    }

    fun joinTeamByCode(code: String, playerName: String) {
        viewModelScope.launch {
            val res = socialRepository.joinTeamByCode(code, playerName)
            _feedbackMessage.value = res.fold(
                onSuccess = { teamName -> "Joined $teamName" },
                onFailure = { it.localizedMessage ?: "Could not join team" }
            )
        }
    }

    fun createChallenge(
        title: String,
        mode: String,
        category: String,
        targetReps: Int,
        creatorName: String,
        format: String = com.example.core.social.ContestFormat.SINGLE.wireValue
    ) {
        viewModelScope.launch {
            val res = socialRepository.createChallenge(title, mode, category, targetReps, creatorName, format)
            _feedbackMessage.value = res.fold(
                onSuccess = { "$mode challenge lobby created" },
                onFailure = { it.localizedMessage ?: "Failed to create challenge" }
            )
        }
    }

    fun createShootingContest(
        title: String,
        targetReps: Int,
        creatorName: String,
        invitedFriendUid: String? = null,
        format: String = com.example.core.social.ContestFormat.SINGLE.wireValue,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = socialRepository.createShootingContest(
                title = title,
                targetReps = targetReps,
                creatorName = creatorName,
                invitedFriendUid = invitedFriendUid,
                format = format
            )
            res.onSuccess { challengeId ->
                _feedbackMessage.value = if (!invitedFriendUid.isNullOrBlank()) {
                    "Shooting Contest live! Invite sent."
                } else {
                    "Shooting Contest lobby live!"
                }
                onCreated(challengeId)
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to launch contest"
            }
        }
    }

    fun inviteFriendToChallenge(challenge: Challenge, friendUid: String, friendName: String, senderName: String) {
        viewModelScope.launch {
            val res = socialRepository.inviteFriendToChallenge(challenge, friendUid, senderName)
            _feedbackMessage.value = res.fold(
                onSuccess = { "Invite sent to $friendName!" },
                onFailure = { it.localizedMessage ?: "Could not send invite" }
            )
        }
    }

    fun joinChallenge(challenge: Challenge) {
        viewModelScope.launch {
            val res = socialRepository.joinChallenge(challenge)
            _feedbackMessage.value = res.fold(
                onSuccess = { "Joined ${challenge.title}" },
                onFailure = { it.localizedMessage ?: "Could not join challenge" }
            )
        }
    }

    fun pushLiveContestScore(challengeId: String, score: Int) {
        if (challengeId.isBlank()) return
        viewModelScope.launch {
            socialRepository.updateLiveContestScore(challengeId, score)
        }
    }

    fun triggerOvertimeTiebreaker(challengeId: String) {
        viewModelScope.launch {
            val res = socialRepository.triggerOvertimeTiebreaker(challengeId)
            _feedbackMessage.value = res.fold(
                onSuccess = { "Sudden-Death Overtime started!" },
                onFailure = { it.localizedMessage ?: "Could not start OT" }
            )
        }
    }

    fun finalizeContest(challengeId: String, finalScore: Int? = null) {
        viewModelScope.launch {
            val res = socialRepository.finalizeContest(challengeId, finalScore)
            _feedbackMessage.value = res.fold(
                onSuccess = { "Round / Contest updated!" },
                onFailure = { it.localizedMessage ?: "Failed to update contest" }
            )
        }
    }

    fun submitChallengeScore(challenge: Challenge, score: Int) {
        viewModelScope.launch {
            val res = socialRepository.submitChallengeScore(challenge, score)
            _feedbackMessage.value = res.fold(
                onSuccess = { "Score $score submitted for ${challenge.title}" },
                onFailure = { it.localizedMessage ?: "Failed to submit score" }
            )
        }
    }

    fun markInviteRead(notificationId: String) {
        if (notificationId.isBlank()) return
        viewModelScope.launch {
            socialRepository.markNotificationRead(notificationId)
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }
}
