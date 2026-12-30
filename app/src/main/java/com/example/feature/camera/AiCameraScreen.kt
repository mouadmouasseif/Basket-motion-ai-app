package com.example.feature.camera

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.ai.LiveVoiceCueCoordinator
import com.example.core.ai.ShotClockPreset
import com.example.core.ai.VisionLiveState
import com.example.core.ai.VisionMode
import com.example.core.ai.computeShotClockProgress
import com.example.core.ai.formatShotClockTime
import com.example.core.camera.CameraPoseView
import com.example.core.camera.DecodedPcmAudio
import com.example.core.camera.DrillCueFeedbackController
import com.example.core.camera.LiveAudioCoachPlayer
import com.example.core.camera.RepCueEvent
import com.example.core.camera.classifyRepCueEvent
import com.example.core.designsystem.CharcoalCard
import com.example.core.designsystem.CharcoalElevated
import com.example.core.designsystem.CourtAmber
import com.example.core.designsystem.CourtGold
import com.example.core.designsystem.CrimsonAlert
import com.example.core.designsystem.ElectricCyan
import com.example.core.designsystem.EmeraldSuccess
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCourtCard
import com.example.core.designsystem.ObsidianBg
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.TextPrimary
import com.example.core.designsystem.TextSecondary
import com.example.core.social.computeLiveContestScore
import com.example.domain.model.BasketMotionCatalog
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

@Composable
fun AiCameraScreen(
    initialMode: VisionMode,
    initialFocusMove: String,
    liveState: VisionLiveState,
    useFrontCamera: Boolean,
    preferRightHand: Boolean = true,
    shotClockPreset: ShotClockPreset = ShotClockPreset.OPEN,
    showSkeletonOverlay: Boolean,
    showAngleMetrics: Boolean,
    hapticsEnabled: Boolean = true,
    audioCuesEnabled: Boolean = true,
    voiceCoachEnabled: Boolean = true,
    isOffline: Boolean = false,
    languageCode: String = "en",
    isSaving: Boolean,
    saveFeedback: String?,
    onConfigure: (VisionMode, String) -> Unit,
    onToggleCamera: () -> Unit,
    onToggleDominantHand: () -> Unit = {},
    onSelectShotClockPreset: (ShotClockPreset) -> Unit = {},
    onToggleHaptics: (Boolean) -> Unit = {},
    onToggleAudioCues: (Boolean) -> Unit = {},
    onToggleVoiceCoach: (Boolean) -> Unit = {},
    onSynthesizeVoiceCue: (suspend (cueKey: String, cueText: String, languageCode: String) -> Result<DecodedPcmAudio>)? = null,
    onReset: () -> Unit,
    onPoseFrame: (com.example.core.ai.PoseFrame) -> Unit,
    onSaveSession: () -> Unit,
    onBack: () -> Unit,
    activeContestTitle: String? = null,
    activeContestMyScore: Int? = null,
    activeContestOpponentScore: Int? = null,
    activeContestOpponentName: String? = null,
    activeContestTargetReps: Int = 15,
    onContestScoreChanged: ((Int) -> Unit)? = null,
    recordedFrameCount: Int = 0,
    lastSavedSessionId: String? = null,
    onReviewReplay: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val cueController = remember(context) { DrillCueFeedbackController(context) }
    val voiceAudioPlayer = remember { LiveAudioCoachPlayer() }
    val voiceCueCoordinator = remember(liveState.mode, liveState.focusMove) { LiveVoiceCueCoordinator() }
    DisposableEffect(cueController, voiceAudioPlayer) {
        onDispose {
            cueController.release()
            voiceAudioPlayer.stopAndRelease()
        }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(initialMode, initialFocusMove) {
        onConfigure(initialMode, initialFocusMove)
    }

    val currentReps = when (liveState.mode) {
        VisionMode.SHOOTING -> liveState.shooting.shotsDetected
        VisionMode.DRIBBLING -> liveState.dribbling.totalReps
        VisionMode.ADVANCED_MOVE -> liveState.advancedMove.repsCompleted
    }
    var lastTrackedReps by remember(liveState.mode, liveState.focusMove) { mutableIntStateOf(currentReps) }
    var lastCueEvent by remember(liveState.mode, liveState.focusMove) { mutableStateOf(RepCueEvent.NONE) }

    LaunchedEffect(currentReps, liveState.mode, liveState.focusMove, hapticsEnabled, audioCuesEnabled) {
        val event = classifyRepCueEvent(lastTrackedReps, currentReps)
        if (event != RepCueEvent.NONE) {
            cueController.triggerRepCue(
                event = event,
                hapticsEnabled = hapticsEnabled,
                audioEnabled = audioCuesEnabled
            )
            lastCueEvent = event
        }
        lastTrackedReps = currentReps
    }

    // Shot-Clock Progress, Final 3-2-1 Countdown Tick & Completion Buzzer
    val clockProgress = remember(shotClockPreset, liveState.elapsedSeconds, currentReps) {
        computeShotClockProgress(shotClockPreset, liveState.elapsedSeconds, currentReps)
    }
    var clockBuzzerFired by remember(shotClockPreset, liveState.mode, liveState.focusMove) { mutableStateOf(false) }
    var lastTickSecond by remember(shotClockPreset) { mutableIntStateOf(-1) }
    LaunchedEffect(clockProgress.remainingSeconds, clockProgress.isFinished, shotClockPreset) {
        if (shotClockPreset == ShotClockPreset.OPEN) {
            clockBuzzerFired = false
            lastTickSecond = -1
            return@LaunchedEffect
        }
        val rem = clockProgress.remainingSeconds
        if (rem != null && rem in 1..3 && rem != lastTickSecond) {
            lastTickSecond = rem
            cueController.triggerClockTick(hapticsEnabled, audioCuesEnabled)
        }
        if (clockProgress.isFinished && !clockBuzzerFired) {
            clockBuzzerFired = true
            cueController.triggerClockBuzzer(hapticsEnabled, audioCuesEnabled)
        }
    }

    LaunchedEffect(saveFeedback) {
        if (saveFeedback != null) {
            cueController.triggerSessionSaved(hapticsEnabled, audioCuesEnabled)
        }
    }

    var activeVoiceCueText by remember { mutableStateOf<String?>(null) }
    var isVoiceSpeaking by remember { mutableStateOf(false) }
    var voiceErrorNote by remember { mutableStateOf<String?>(null) }
    val latestLiveState by rememberUpdatedState(liveState)

    // Live Voice Coach across ALL 3 VisionModes (Shooting, Dribbling, and 9 Advanced Moves)
    LaunchedEffect(voiceCoachEnabled, isOffline, languageCode, liveState.mode, onSynthesizeVoiceCue) {
        if (!voiceCoachEnabled || isOffline || onSynthesizeVoiceCue == null) {
            voiceAudioPlayer.stopAndRelease()
            activeVoiceCueText = null
            isVoiceSpeaking = false
            voiceErrorNote = null
            return@LaunchedEffect
        }
        while (isActive) {
            delay(250L)
            val currentSnapshot = latestLiveState
            val selectedCue = voiceCueCoordinator.evaluate(
                state = currentSnapshot,
                nowMs = SystemClock.elapsedRealtime(),
                languageCode = languageCode
            )
            if (selectedCue != null) {
                activeVoiceCueText = selectedCue.spokenText
                voiceErrorNote = null
                isVoiceSpeaking = true
                val synthesisResult = onSynthesizeVoiceCue(
                    selectedCue.cueKey,
                    selectedCue.spokenText,
                    languageCode
                )
                synthesisResult.onSuccess { audio ->
                    voiceAudioPlayer.play(audio)
                }.onFailure { err ->
                    voiceErrorNote = err.localizedMessage ?: "Firebase AI TTS unavailable"
                }
                isVoiceSpeaking = false
            }
        }
    }

    val liveContestScore = if (activeContestTitle != null && liveState.mode == VisionMode.SHOOTING) {
        computeLiveContestScore(
            shotsDetected = liveState.shooting.shotsDetected,
            avgFormScore = liveState.shooting.averageScore,
            targetReps = activeContestTargetReps
        )
    } else 0
    var lastPushedContestScore by remember(activeContestTitle) { mutableIntStateOf(-1) }
    LaunchedEffect(liveContestScore, activeContestTitle) {
        if (activeContestTitle != null && onContestScoreChanged != null && liveContestScore > 0 && liveContestScore != lastPushedContestScore) {
            lastPushedContestScore = liveContestScore
            onContestScoreChanged(liveContestScore)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        if (hasCameraPermission) {
            CameraPoseView(
                useFrontCamera = useFrontCamera,
                showSkeletonOverlay = showSkeletonOverlay,
                latestPoseFrame = liveState.currentFrame,
                onPoseDetected = onPoseFrame,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStatePanel(
                    icon = Icons.Filled.Videocam,
                    title = stringResource(R.string.ai_camera_title),
                    subtitle = stringResource(R.string.camera_permission_needed),
                    actionLabel = stringResource(R.string.grant_camera),
                    onAction = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                )
            }
        }

        // Top HUD Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ObsidianBg.copy(alpha = 0.72f))
                        .testTag("camera_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }

                StatusPill(
                    text = if (liveState.personDetected) {
                        "POSE LOCKED • ${(liveState.poseConfidence * 100).roundToInt()}% • ${liveState.fpsEstimate} FPS"
                    } else {
                        "SCANNING FOR ATHLETE"
                    },
                    color = if (liveState.personDetected) EmeraldSuccess else CourtGold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = {
                            cueController.triggerReset(hapticsEnabled)
                            voiceAudioPlayer.stopAndRelease()
                            voiceCueCoordinator.reset()
                            activeVoiceCueText = null
                            isVoiceSpeaking = false
                            voiceErrorNote = null
                            lastTrackedReps = 0
                            lastCueEvent = RepCueEvent.NONE
                            clockBuzzerFired = false
                            lastTickSecond = -1
                            onReset()
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ObsidianBg.copy(alpha = 0.72f))
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reset", tint = TextPrimary)
                    }
                    IconButton(
                        onClick = onToggleCamera,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ObsidianBg.copy(alpha = 0.72f))
                            .testTag("camera_switch_button")
                    ) {
                        Icon(Icons.Filled.Cameraswitch, contentDescription = "Switch camera", tint = CourtGold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (activeContestTitle != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBg.copy(alpha = 0.86f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("camera_live_contest_hud")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = stringResource(R.string.contest_status_live),
                            color = CrimsonAlert
                        )
                        Text(
                            text = stringResource(
                                R.string.contest_camera_hud_fmt,
                                activeContestMyScore ?: liveContestScore,
                                activeContestOpponentName ?: stringResource(R.string.contest_open_slot),
                                activeContestOpponentScore ?: 0
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = CourtGold
                        )
                    }
                }
            }

            // Active Shot-Clock Countdown Banner when a timed/streak preset is active
            if (shotClockPreset != ShotClockPreset.OPEN) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (clockProgress.isFinished) {
                        EmeraldSuccess.copy(alpha = 0.9f)
                    } else if ((clockProgress.remainingSeconds ?: 99) <= 5) {
                        CrimsonAlert.copy(alpha = 0.9f)
                    } else {
                        ObsidianBg.copy(alpha = 0.88f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .testTag("camera_shot_clock_banner")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = null,
                                    tint = if (clockProgress.isFinished) ObsidianBg else CourtGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = shotClockLabel(shotClockPreset),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (clockProgress.isFinished) ObsidianBg else TextPrimary
                                )
                            }
                            Text(
                                text = when {
                                    clockProgress.isFinished -> stringResource(R.string.shot_clock_complete_badge)
                                    clockProgress.remainingSeconds != null -> formatShotClockTime(clockProgress.remainingSeconds)
                                    clockProgress.targetReps != null -> "${clockProgress.completedReps}/${clockProgress.targetReps}"
                                    else -> ""
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = if (clockProgress.isFinished) ObsidianBg else CourtGold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { clockProgress.progressFraction },
                            color = if (clockProgress.isFinished) ObsidianBg else ElectricCyan,
                            trackColor = CharcoalElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }

            // Mode selector pills
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VisionMode.entries) { mode ->
                    FilterChip(
                        selected = liveState.mode == mode,
                        onClick = {
                            val defaultMove = when (mode) {
                                VisionMode.SHOOTING -> "Jump Shot"
                                VisionMode.DRIBBLING -> "Ball Handling"
                                VisionMode.ADVANCED_MOVE -> BasketMotionCatalog.advancedMoves.first().name
                            }
                            onConfigure(mode, defaultMove)
                        },
                        label = { Text(mode.title) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CharcoalCard.copy(alpha = 0.85f),
                            selectedContainerColor = CourtGold,
                            selectedLabelColor = ObsidianBg
                        )
                    )
                }
            }

            if (liveState.mode == VisionMode.ADVANCED_MOVE) {
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BasketMotionCatalog.advancedMoves) { move ->
                        FilterChip(
                            selected = liveState.focusMove.equals(move.name, ignoreCase = true),
                            onClick = { onConfigure(VisionMode.ADVANCED_MOVE, move.name) },
                            label = { Text(move.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CharcoalCard.copy(alpha = 0.85f),
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = ObsidianBg
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            // Shot-Clock Drill Mode Selector Row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ShotClockPreset.entries) { preset ->
                    FilterChip(
                        selected = shotClockPreset == preset,
                        onClick = { onSelectShotClockPreset(preset) },
                        leadingIcon = if (preset != ShotClockPreset.OPEN) {
                            {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else null,
                        label = { Text(shotClockLabel(preset)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CharcoalCard.copy(alpha = 0.82f),
                            selectedContainerColor = CourtAmber,
                            selectedLabelColor = ObsidianBg,
                            selectedLeadingIconColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("shot_clock_chip_${preset.id}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            // Quick HUD Toggles: L/R Hand Calibration, Haptics, Audio Beeps, AI Voice Coach
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    FilterChip(
                        selected = true,
                        onClick = onToggleDominantHand,
                        label = {
                            Text(
                                text = if (preferRightHand) {
                                    stringResource(R.string.hand_calibration_right)
                                } else {
                                    stringResource(R.string.hand_calibration_left)
                                },
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (preferRightHand) CourtGold else ElectricCyan,
                            selectedLabelColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("camera_toggle_hand_chip")
                    )
                }
                item {
                    FilterChip(
                        selected = hapticsEnabled,
                        onClick = { onToggleHaptics(!hapticsEnabled) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Vibration,
                                contentDescription = stringResource(R.string.camera_cue_vibrate),
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(stringResource(R.string.camera_cue_vibrate)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CharcoalCard.copy(alpha = 0.85f),
                            selectedContainerColor = CourtGold,
                            selectedLabelColor = ObsidianBg,
                            selectedLeadingIconColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("camera_toggle_haptics_chip")
                    )
                }
                item {
                    FilterChip(
                        selected = audioCuesEnabled,
                        onClick = { onToggleAudioCues(!audioCuesEnabled) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (audioCuesEnabled) {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeOff
                                },
                                contentDescription = stringResource(R.string.camera_cue_beep),
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(stringResource(R.string.camera_cue_beep)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CharcoalCard.copy(alpha = 0.85f),
                            selectedContainerColor = ElectricCyan,
                            selectedLabelColor = ObsidianBg,
                            selectedLeadingIconColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("camera_toggle_audio_chip")
                    )
                }
                item {
                    FilterChip(
                        selected = voiceCoachEnabled && !isOffline,
                        onClick = { onToggleVoiceCoach(!voiceCoachEnabled) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (voiceCoachEnabled) {
                                    Icons.Filled.RecordVoiceOver
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeOff
                                },
                                contentDescription = stringResource(R.string.camera_cue_voice_coach),
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(stringResource(R.string.camera_cue_voice_coach)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CharcoalCard.copy(alpha = 0.85f),
                            selectedContainerColor = CourtAmber,
                            selectedLabelColor = ObsidianBg,
                            selectedLeadingIconColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("camera_toggle_voice_coach_chip")
                    )
                }
                if (lastCueEvent == RepCueEvent.MILESTONE_REP) {
                    item {
                        StatusPill(
                            text = stringResource(R.string.camera_milestone_badge, currentReps),
                            color = EmeraldSuccess
                        )
                    }
                }
                if (recordedFrameCount > 0) {
                    item {
                        StatusPill(
                            text = stringResource(R.string.camera_rec_frames_badge, recordedFrameCount),
                            color = CrimsonAlert
                        )
                    }
                }
            }
        }

        // Bottom Biomechanical Telemetry HUD
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(12.dp)
        ) {
            if (saveFeedback != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldSuccess.copy(alpha = 0.9f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = saveFeedback,
                            style = MaterialTheme.typography.labelLarge,
                            color = ObsidianBg,
                            modifier = Modifier.weight(1f)
                        )
                        if (lastSavedSessionId != null && onReviewReplay != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onReviewReplay(lastSavedSessionId) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ObsidianBg,
                                    contentColor = CourtGold
                                ),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("camera_review_replay_button")
                            ) {
                                Text(stringResource(R.string.camera_review_frames_btn), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (voiceCoachEnabled) {
                if (isOffline) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CharcoalCard.copy(alpha = 0.88f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.voice_coach_offline_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = CourtAmber,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                } else if (activeVoiceCueText != null || voiceErrorNote != null) {
                    val isError = voiceErrorNote != null
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isError) CrimsonAlert.copy(alpha = 0.88f) else ObsidianBg.copy(alpha = 0.9f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .testTag("camera_voice_coach_pill")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RecordVoiceOver,
                                contentDescription = stringResource(R.string.camera_cue_voice_coach),
                                tint = if (isError) TextPrimary else if (isVoiceSpeaking) CourtAmber else ElectricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = voiceErrorNote ?: stringResource(
                                    R.string.voice_coach_live_pill_fmt,
                                    activeVoiceCueText.orEmpty()
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (isVoiceSpeaking && !isError) {
                                StatusPill(
                                    text = stringResource(R.string.voice_coach_speaking_badge),
                                    color = CourtAmber
                                )
                            }
                        }
                    }
                }
            }

            GlassCourtCard(
                accentColor = CourtGold.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                val (reps, score, cue) = when (liveState.mode) {
                    VisionMode.SHOOTING -> Triple(
                        liveState.shooting.shotsDetected,
                        liveState.shooting.averageScore,
                        liveState.shooting.liveCue
                    )
                    VisionMode.DRIBBLING -> Triple(
                        liveState.dribbling.totalReps,
                        liveState.dribbling.controlScore,
                        liveState.dribbling.liveCue
                    )
                    VisionMode.ADVANCED_MOVE -> Triple(
                        liveState.advancedMove.repsCompleted,
                        liveState.advancedMove.averageScore,
                        liveState.advancedMove.liveCue
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudMetric("REPS", "$reps", CourtGold)
                    HudMetric("SCORE", if (score > 0) "$score" else "--", ElectricCyan)
                    HudMetric("TIME", "${liveState.elapsedSeconds}s", TextPrimary)
                    if (showAngleMetrics && liveState.mode == VisionMode.SHOOTING) {
                        HudMetric("KNEE", "${liveState.shooting.kneeAngleDeg.roundToInt()}°", EmeraldSuccess)
                        HudMetric("ELBOW", "${liveState.shooting.elbowAngleDeg.roundToInt()}°", CourtGold)
                    } else if (liveState.mode == VisionMode.DRIBBLING) {
                        HudMetric("BPM", "${liveState.dribbling.dribblesPerMinute}", EmeraldSuccess)
                        HudMetric("WEAK", "${liveState.dribbling.weakHandReps}", CourtAmber)
                    } else if (liveState.mode == VisionMode.ADVANCED_MOVE) {
                        HudMetric("BASE", "${liveState.advancedMove.stanceRatio.times(100).roundToInt()}%", EmeraldSuccess)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = cue,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )

                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onSaveSession,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (clockProgress.isFinished) EmeraldSuccess else CourtGold,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("camera_save_session_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ObsidianBg, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (clockProgress.isFinished) {
                                stringResource(R.string.shot_clock_save_completed)
                            } else {
                                stringResource(R.string.stop_analysis)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun shotClockLabel(preset: ShotClockPreset): String = when (preset) {
    ShotClockPreset.OPEN -> stringResource(R.string.shot_clock_open)
    ShotClockPreset.CORNER_60S -> stringResource(R.string.shot_clock_corner_60s)
    ShotClockPreset.FREE_THROW_10 -> stringResource(R.string.shot_clock_ft_10)
    ShotClockPreset.DRIBBLE_SPRINT_45S -> stringResource(R.string.shot_clock_dribble_45s)
    ShotClockPreset.MOVES_BLITZ_45S -> stringResource(R.string.shot_clock_moves_45s)
}

@Composable
private fun HudMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
