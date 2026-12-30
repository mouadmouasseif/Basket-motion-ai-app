package com.example.feature.camera

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ai.MovementAnalysisEngine
import com.example.core.ai.PoseFrame
import com.example.core.ai.RecordedPoseFrame
import com.example.core.ai.RecordedSessionReplay
import com.example.core.ai.ShotClockPreset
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
    private val isOfflineProvider: () -> Boolean = { false },
    initialPreferRightHand: Boolean = true
) : ViewModel() {

    private val engine = MovementAnalysisEngine(preferRightHand = initialPreferRightHand)
    private val recordedFrames = ArrayList<RecordedPoseFrame>(320)
    private var recordingStartMs = 0L

    private val _preferRightHand = MutableStateFlow(initialPreferRightHand)
    val preferRightHand: StateFlow<Boolean> = _preferRightHand.asStateFlow()

    private val _shotClockPreset = MutableStateFlow(ShotClockPreset.OPEN)
    val shotClockPreset: StateFlow<ShotClockPreset> = _shotClockPreset.asStateFlow()

    private val _liveState = MutableStateFlow(VisionLiveState(preferRightHand = initialPreferRightHand))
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

    fun setPreferRightHand(rightHand: Boolean) {
        if (_preferRightHand.value != rightHand) {
            _preferRightHand.value = rightHand
            engine.setPreferRightHand(rightHand)
            _liveState.value = _liveState.value.copy(preferRightHand = rightHand)
        }
    }

    fun toggleDominantHand() {
        setPreferRightHand(!_preferRightHand.value)
    }

    fun selectShotClockPreset(preset: ShotClockPreset) {
        _shotClockPreset.value = preset
        if (preset == ShotClockPreset.OPEN) {
            resetSession()
        } else {
            configureSession(preset.recommendedMode, preset.defaultMoveName)
        }
    }

    fun configureSession(mode: VisionMode, focusMove: String) {
        engine.configure(mode, focusMove)
        recordedFrames.clear()
        recordingStartMs = 0L
        _recordedFrameCount.value = 0
        _lastSavedSessionId.value = null
        _liveState.value = VisionLiveState(
            mode = mode,
            focusMove = focusMove,
            preferRightHand = _preferRightHand.value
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
            focusMove = current.focusMove,
            preferRightHand = _preferRightHand.value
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
            val rightHand = _preferRightHand.value
            val stanceOverride = when (next.mode) {
                VisionMode.DRIBBLING -> next.dribbling.stanceRatio
                VisionMode.ADVANCED_MOVE -> next.advancedMove.stanceRatio
                VisionMode.SHOOTING -> null
            }
            val dribbleHeightOverride = if (next.mode == VisionMode.DRIBBLING) {
                next.dribbling.dribbleHeightRatio
            } else null

            recordedFrames.add(
                buildRecordedPoseFrame(
                    frame = frame,
                    startTimeMs = recordingStartMs,
                    preferRightHand = rightHand,
                    phase = next.shooting.phase,
                    stanceRatioOverride = stanceOverride,
                    dribbleHeightOverride = dribbleHeightOverride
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
                        preferRightHand = _preferRightHand.value,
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
