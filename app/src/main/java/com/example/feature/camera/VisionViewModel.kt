package com.example.feature.camera

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ai.MovementAnalysisEngine
import com.example.core.ai.PoseFrame
import com.example.core.ai.RecordedPoseFrame
import com.example.core.ai.RecordedSessionReplay
import com.example.core.ai.VisionLiveState
import com.example.core.ai.VisionMode
import com.example.core.ai.buildRecordedPoseFrame
import com.example.core.camera.PoseReplayStore
import com.example.data.repository.TrainingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class VisionViewModel(
    private val trainingRepository: TrainingRepository,
    private val currentUserId: String,
    private val replayStore: PoseReplayStore? = null,
    private val isOfflineProvider: () -> Boolean = { false }
) : ViewModel() {

    private val engine = MovementAnalysisEngine(preferRightHand = true)
    private val recordedFrames = ArrayList<RecordedPoseFrame>(320)
    private var recordingStartMs = 0L

    private val _liveState = MutableStateFlow(VisionLiveState())
    val liveState: StateFlow<VisionLiveState> = _liveState.asStateFlow()

    private val _useFrontCamera = MutableStateFlow(false)
    val useFrontCamera: StateFlow<Boolean> = _useFrontCamera.asStateFlow()

    private val _recordedFrameCount = MutableStateFlow(0)
    val recordedFrameCount: StateFlow<Int> = _recordedFrameCount.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _saveFeedback = MutableStateFlow<String?>(null)
    val saveFeedback: StateFlow<String?> = _saveFeedback.asStateFlow()

    private val _lastSavedSessionId = MutableStateFlow<String?>(null)
    val lastSavedSessionId: StateFlow<String?> = _lastSavedSessionId.asStateFlow()

    fun configureSession(mode: VisionMode, focusMove: String) {
        engine.configure(mode, focusMove)
        recordedFrames.clear()
        recordingStartMs = 0L
        _recordedFrameCount.value = 0
        _lastSavedSessionId.value = null
        _liveState.value = VisionLiveState(
            mode = mode,
            focusMove = focusMove
        )
    }

    fun toggleCameraFacing() {
        _useFrontCamera.value = !_useFrontCamera.value
    }

    fun resetSession() {
        val current = _liveState.value
        engine.reset()
        recordedFrames.clear()
        recordingStartMs = 0L
        _recordedFrameCount.value = 0
        _lastSavedSessionId.value = null
        _liveState.value = VisionLiveState(
            mode = current.mode,
            focusMove = current.focusMove
        )
    }

    fun onPoseFrame(frame: PoseFrame) {
        val next = engine.onPoseFrame(frame)
        _liveState.value = next

        if (frame.hasCoreBody) {
            if (recordingStartMs == 0L) recordingStartMs = frame.timestampMs
            // Keep up to 900 recent frames in memory; downsample cleanly on save
            if (recordedFrames.size >= 900) {
                recordedFrames.removeAt(0)
            }
            recordedFrames.add(
                buildRecordedPoseFrame(
                    frame = frame,
                    startTimeMs = recordingStartMs,
                    preferRightHand = true,
                    phase = next.shooting.phase
                )
            )
            _recordedFrameCount.value = recordedFrames.size
        }
    }

    fun saveCurrentSession(onSaved: (String) -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            _saveFeedback.value = null
            val offlineOnly = isOfflineProvider()
            val stateSnapshot = _liveState.value
            val framesSnapshot = recordedFrames.toList()
            val session = engine.buildSessionRecord(currentUserId, stateSnapshot)
            val result = trainingRepository.recordTrainingSession(session, offlineOnly = offlineOnly)
            _isSaving.value = false
            result.onSuccess { sessionId ->
                if (replayStore != null && framesSnapshot.isNotEmpty()) {
                    val replay = RecordedSessionReplay(
                        sessionId = sessionId,
                        moduleType = stateSnapshot.mode.name,
                        moveName = stateSnapshot.focusMove,
                        recordedAtMs = System.currentTimeMillis(),
                        preferRightHand = true,
                        totalDurationMs = framesSnapshot.lastOrNull()?.timestampMs ?: 0L,
                        frames = framesSnapshot
                    )
                    replayStore.saveReplay(replay)
                    _lastSavedSessionId.value = sessionId
                }
                _saveFeedback.value = if (offlineOnly) {
                    "Saved offline (${session.repetitions} reps, score ${session.overallScore}/100)"
                } else {
                    "Session saved (${session.repetitions} reps, score ${session.overallScore}/100)"
                }
                onSaved(sessionId)
            }.onFailure { err ->
                _saveFeedback.value = err.localizedMessage ?: "Failed to save session"
            }
        }
    }

    fun clearFeedback() {
        _saveFeedback.value = null
    }
}
