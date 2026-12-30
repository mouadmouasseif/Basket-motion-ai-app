package com.example.feature.camera

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.ai.AngleFeedbackZone
import com.example.core.ai.BodyJoint
import com.example.core.ai.GhostComparisonMetrics
import com.example.core.ai.GhostLegendPreset
import com.example.core.ai.KeyPhaseMarkers
import com.example.core.ai.NormalizedJoint
import com.example.core.ai.PoseFrame
import com.example.core.ai.PoseGeometry
import com.example.core.ai.RecordedPoseFrame
import com.example.core.ai.RecordedSessionReplay
import com.example.core.ai.ShootingPhase
import com.example.core.ai.classifyElbowAngle
import com.example.core.ai.classifyKneeFlexion
import com.example.core.ai.classifyStanceRatio
import com.example.core.ai.classifyWristSnap
import com.example.core.ai.computeGhostComparisonMetrics
import com.example.core.ai.computeWristSnapAngle
import com.example.core.ai.findAlignedGhostFrame
import com.example.core.ai.findKeyPhaseMarkers
import com.example.core.ai.synthesizeLegendGhostPose
import com.example.core.camera.PoseReplayStore
import com.example.core.camera.VideoPoseExtractor
import com.example.core.designsystem.BasketMotionTopBar
import com.example.core.designsystem.BorderSubtle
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val PLAYBACK_SPEEDS = listOf(0.1f, 0.25f, 0.5f, 1.0f)

@Composable
fun FrameScrubberScreen(
    initialSessionId: String,
    replayStore: PoseReplayStore,
    onOpenCamera: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isLoading by remember { mutableStateOf(true) }
    var replay by remember { mutableStateOf<RecordedSessionReplay?>(null) }
    var allReplays by remember { mutableStateOf<List<RecordedSessionReplay>>(emptyList()) }
    var videoBitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var extractionProgress by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var currentIndex by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(0.25f) }
    var zoomShootingArm by remember { mutableStateOf(false) }
    var useRightArm by remember { mutableStateOf(true) }
    var ghostMode by remember { mutableStateOf("LEGEND") } // "OFF", "LEGEND", "REPLAY"
    var legendPreset by remember { mutableStateOf(GhostLegendPreset.PRO_IDEAL) }
    var ghostReplayId by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            videoBitmaps.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    LaunchedEffect(initialSessionId) {
        isLoading = true
        val savedList = replayStore.listAllReplays()
        allReplays = savedList
        val target = if (initialSessionId.isNotBlank()) {
            replayStore.loadReplay(initialSessionId) ?: savedList.firstOrNull()
        } else {
            savedList.firstOrNull()
        }
        replay = target
        useRightArm = target?.preferRightHand ?: true
        currentIndex = 0
        isLoading = false
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isPlaying = false
                errorMessage = null
                extractionProgress = 0 to 42
                videoBitmaps.forEach { if (!it.isRecycled) it.recycle() }
                videoBitmaps = emptyList()
                val res = VideoPoseExtractor.extractFromUri(
                    context = context,
                    videoUri = uri,
                    preferRightHand = useRightArm,
                    onProgress = { cur, tot -> extractionProgress = cur to tot }
                )
                extractionProgress = null
                res.onSuccess { extracted ->
                    replay = extracted.replay
                    videoBitmaps = extracted.frameBitmaps
                    currentIndex = 0
                    replayStore.saveReplay(extracted.replay)
                    allReplays = replayStore.listAllReplays()
                }.onFailure { err ->
                    errorMessage = err.localizedMessage ?: context.getString(R.string.scrubber_video_error)
                }
            }
        }
    }

    val frames = replay?.frames.orEmpty()
    val safeIndex = currentIndex.coerceIn(0, (frames.size - 1).coerceAtLeast(0))
    val currentFrame = frames.getOrNull(safeIndex)
    val markers = remember(frames) { findKeyPhaseMarkers(frames) }

    // Slow-motion playback engine honoring real frame deltas scaled by selected speed
    LaunchedEffect(isPlaying, safeIndex, playbackSpeed, frames.size) {
        if (!isPlaying || frames.size <= 1) return@LaunchedEffect
        val curTs = frames[safeIndex].timestampMs
        val nextIdx = if (safeIndex < frames.lastIndex) safeIndex + 1 else 0
        val rawDeltaMs = if (nextIdx > safeIndex) {
            (frames[nextIdx].timestampMs - curTs).coerceIn(28L, 180L)
        } else {
            66L
        }
        val scaledDelayMs = (rawDeltaMs / playbackSpeed).toLong().coerceIn(32L, 1200L)
        delay(scaledDelayMs)
        currentIndex = nextIdx
    }

    // Recompute live elbow + wrist snap for active arm selection on the scrubbed frame
    val currentPose = remember(currentFrame) { currentFrame?.toPoseFrame() }
    val activeElbowAngle = remember(currentPose, useRightArm, currentFrame) {
        val shoulder = currentPose?.joint(if (useRightArm) BodyJoint.RIGHT_SHOULDER else BodyJoint.LEFT_SHOULDER, 0.25f)
        val elbow = currentPose?.joint(if (useRightArm) BodyJoint.RIGHT_ELBOW else BodyJoint.LEFT_ELBOW, 0.25f)
        val wrist = currentPose?.joint(if (useRightArm) BodyJoint.RIGHT_WRIST else BodyJoint.LEFT_WRIST, 0.25f)
        if (shoulder != null && elbow != null && wrist != null) {
            PoseGeometry.angleDegrees(shoulder, elbow, wrist)
        } else {
            currentFrame?.elbowAngleDeg ?: 0f
        }
    }
    val (activeWristSnap, activeHasIndex) = remember(currentPose, useRightArm, currentFrame) {
        val elbow = currentPose?.joint(if (useRightArm) BodyJoint.RIGHT_ELBOW else BodyJoint.LEFT_ELBOW, 0.25f)
        val wrist = currentPose?.joint(if (useRightArm) BodyJoint.RIGHT_WRIST else BodyJoint.LEFT_WRIST, 0.25f)
        val index = currentPose?.joint(if (useRightArm) BodyJoint.RIGHT_INDEX else BodyJoint.LEFT_INDEX, 0.25f)
        if (elbow != null && wrist != null) {
            computeWristSnapAngle(elbow, wrist, index)
        } else {
            (currentFrame?.wristSnapDeg ?: 0f) to (currentFrame?.hasIndexLandmark ?: false)
        }
    }

    val elbowZone = classifyElbowAngle(activeElbowAngle, currentFrame?.phase.orEmpty())
    val wristZone = classifyWristSnap(activeWristSnap, currentFrame?.phase.orEmpty(), activeHasIndex)
    val kneeAngleDeg = currentFrame?.kneeAngleDeg ?: 0f
    val stanceRatio = currentFrame?.stanceRatio ?: 1.0f
    val stanceZone = classifyStanceRatio(stanceRatio)
    val kneeZone = classifyKneeFlexion(kneeAngleDeg)

    val otherReplays = remember(allReplays, replay?.sessionId) {
        allReplays.filter { it.sessionId != replay?.sessionId && it.frames.isNotEmpty() }
    }
    val selectedGhostReplay = remember(otherReplays, ghostReplayId) {
        otherReplays.firstOrNull { it.sessionId == ghostReplayId } ?: otherReplays.firstOrNull()
    }
    val normalizedProgress = if (frames.size > 1) safeIndex.toFloat() / frames.lastIndex.toFloat() else 0f

    val ghostComparison: Pair<PoseFrame?, GhostComparisonMetrics?> = remember(
        ghostMode,
        legendPreset,
        selectedGhostReplay,
        currentPose,
        currentFrame,
        useRightArm,
        activeElbowAngle,
        activeWristSnap,
        kneeAngleDeg,
        normalizedProgress
    ) {
        if (currentPose == null || ghostMode == "OFF") {
            null to null
        } else if (ghostMode == "REPLAY" && selectedGhostReplay != null) {
            val aligned = findAlignedGhostFrame(currentPose, selectedGhostReplay, normalizedProgress)
            if (aligned != null) {
                val (gPose, gRec) = aligned
                val metrics = computeGhostComparisonMetrics(
                    userElbowDeg = activeElbowAngle,
                    userWristDeg = activeWristSnap,
                    userKneeDeg = kneeAngleDeg,
                    ghostElbowDeg = gRec.elbowAngleDeg,
                    ghostWristDeg = gRec.wristSnapDeg,
                    ghostKneeDeg = gRec.kneeAngleDeg
                )
                gPose to metrics
            } else null to null
        } else {
            val (gPose, rawMetrics) = synthesizeLegendGhostPose(
                userFrame = currentPose,
                phase = currentFrame?.phase.orEmpty(),
                preferRightHand = useRightArm,
                preset = legendPreset
            )
            val metrics = computeGhostComparisonMetrics(
                userElbowDeg = activeElbowAngle,
                userWristDeg = activeWristSnap,
                userKneeDeg = kneeAngleDeg,
                ghostElbowDeg = rawMetrics.ghostElbowDeg,
                ghostWristDeg = rawMetrics.ghostWristDeg,
                ghostKneeDeg = rawMetrics.ghostKneeDeg
            )
            gPose to metrics
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        topBar = {
            BasketMotionTopBar(
                title = stringResource(R.string.scrubber_title),
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        modifier = Modifier.testTag("scrubber_import_video_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VideoFile,
                            contentDescription = stringResource(R.string.scrubber_import_video_cta),
                            tint = CourtGold
                        )
                    }
                }
            )
        }
    ) { padding ->
        when {
            extractionProgress != null -> {
                val (cur, total) = extractionProgress!!
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCourtCard(accentColor = CourtGold.copy(alpha = 0.55f)) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CircularProgressIndicator(color = CourtGold)
                            Text(
                                text = stringResource(R.string.scrubber_extracting_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.scrubber_extracting_progress, cur, total),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = CourtGold)
                }
            }

            replay == null || frames.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        EmptyStatePanel(
                            icon = Icons.Filled.SlowMotionVideo,
                            title = stringResource(R.string.scrubber_empty_title),
                            subtitle = stringResource(R.string.scrubber_empty_desc),
                            actionLabel = stringResource(R.string.scrubber_record_drill_cta),
                            onAction = onOpenCamera
                        )
                        OutlinedButton(
                            onClick = {
                                videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("scrubber_empty_import_video_button")
                        ) {
                            Icon(Icons.Filled.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.scrubber_import_video_cta))
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (errorMessage != null) {
                        item {
                            GlassCourtCard(accentColor = CrimsonAlert.copy(alpha = 0.6f)) {
                                Text(errorMessage.orEmpty(), color = CrimsonAlert, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    // Header info + arm switcher & zoom toggle
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = replay!!.moveName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(
                                        R.string.scrubber_frame_counter_fmt,
                                        safeIndex + 1,
                                        frames.size,
                                        formatReplayTime(currentFrame?.timestampMs ?: 0L)
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = useRightArm,
                                    onClick = { useRightArm = !useRightArm },
                                    label = { Text(if (useRightArm) "R" else "L", fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CourtGold,
                                        selectedLabelColor = ObsidianBg,
                                        containerColor = CharcoalElevated
                                    ),
                                    modifier = Modifier.testTag("scrubber_arm_toggle")
                                )
                                IconButton(
                                    onClick = { zoomShootingArm = !zoomShootingArm },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (zoomShootingArm) CourtGold else CharcoalElevated)
                                        .testTag("scrubber_zoom_button")
                                ) {
                                    Icon(
                                        imageVector = if (zoomShootingArm) Icons.Filled.ZoomOut else Icons.Filled.ZoomIn,
                                        contentDescription = stringResource(R.string.scrubber_zoom_arm),
                                        tint = if (zoomShootingArm) ObsidianBg else TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Biomechanics Frame Viewport
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(CharcoalCard)
                                .border(1.dp, CourtGold.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                                .testTag("scrubber_viewport")
                        ) {
                            val activeBitmap = videoBitmaps.getOrNull(safeIndex)
                            if (activeBitmap != null && !activeBitmap.isRecycled && !zoomShootingArm) {
                                Image(
                                    bitmap = activeBitmap.asImageBitmap(),
                                    contentDescription = stringResource(R.string.scrubber_frame_image_desc),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (currentPose != null) {
                                ShootingFrameOverlayCanvas(
                                    frame = currentPose,
                                    ghostFrame = ghostComparison.first,
                                    preferRightHand = useRightArm,
                                    zoomShootingArm = zoomShootingArm,
                                    elbowAngleDeg = activeElbowAngle,
                                    wristSnapDeg = activeWristSnap,
                                    elbowColor = zoneColor(elbowZone),
                                    wristColor = zoneColor(wristZone),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Top-left Phase badge
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ObsidianBg.copy(alpha = 0.82f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = formatPhaseLabel(currentFrame?.phase.orEmpty()),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CourtGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            // Top-right speed badge
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ObsidianBg.copy(alpha = 0.82f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "${formatSpeed(playbackSpeed)}×",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            // Bottom-left quick degree pills inside viewport
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (replay?.moduleType == "DRIBBLING" || replay?.moduleType == "ADVANCED_MOVE") {
                                    StatusPill(
                                        text = "BASE ${(stanceRatio * 100f).roundToInt()}%",
                                        color = zoneColor(stanceZone)
                                    )
                                    StatusPill(
                                        text = "KNEE ${if (kneeAngleDeg > 0f) "${kneeAngleDeg.roundToInt()}°" else "--"}",
                                        color = zoneColor(kneeZone)
                                    )
                                } else {
                                    StatusPill(
                                        text = "ELB ${if (activeElbowAngle > 0f) "${activeElbowAngle.roundToInt()}°" else "--"}",
                                        color = zoneColor(elbowZone)
                                    )
                                    StatusPill(
                                        text = "WRIST ${if (activeWristSnap > 0f) "${activeWristSnap.roundToInt()}°" else "--"}",
                                        color = zoneColor(wristZone)
                                    )
                                }
                            }
                        }
                    }

                    // Side-by-Side Ghost Form Comparison Selector & Telemetry
                    item {
                        GlassCourtCard(
                            accentColor = if (ghostMode == "OFF") BorderSubtle else EmeraldSuccess.copy(alpha = 0.55f),
                            modifier = Modifier.testTag("scrubber_ghost_card")
                        ) {
                            Text(
                                text = stringResource(R.string.ghost_compare_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    FilterChip(
                                        selected = ghostMode == "OFF",
                                        onClick = { ghostMode = "OFF" },
                                        label = { Text(stringResource(R.string.ghost_mode_off)) },
                                        modifier = Modifier.testTag("ghost_mode_off_chip")
                                    )
                                }
                                items(GhostLegendPreset.entries) { preset ->
                                    FilterChip(
                                        selected = ghostMode == "LEGEND" && legendPreset == preset,
                                        onClick = {
                                            ghostMode = "LEGEND"
                                            legendPreset = preset
                                        },
                                        label = { Text(ghostPresetLabel(preset)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldSuccess,
                                            selectedLabelColor = ObsidianBg,
                                            containerColor = CharcoalElevated
                                        ),
                                        modifier = Modifier.testTag("ghost_legend_${preset.id}")
                                    )
                                }
                                if (otherReplays.isNotEmpty()) {
                                    item {
                                        FilterChip(
                                            selected = ghostMode == "REPLAY",
                                            onClick = {
                                                ghostMode = "REPLAY"
                                                if (ghostReplayId == null) {
                                                    ghostReplayId = selectedGhostReplay?.sessionId
                                                }
                                            },
                                            label = {
                                                Text(
                                                    text = stringResource(
                                                        R.string.ghost_mode_replay_fmt,
                                                        selectedGhostReplay?.moveName.orEmpty().take(14)
                                                    )
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ElectricCyan,
                                                selectedLabelColor = ObsidianBg,
                                                containerColor = CharcoalElevated
                                            ),
                                            modifier = Modifier.testTag("ghost_mode_replay_chip")
                                        )
                                    }
                                }
                            }
                            val metrics = ghostComparison.second
                            if (metrics != null && ghostMode != "OFF") {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GhostDeltaStat(
                                        label = stringResource(R.string.ghost_metric_elbow),
                                        userVal = activeElbowAngle,
                                        ghostVal = metrics.ghostElbowDeg,
                                        deltaVal = metrics.elbowDeltaDeg,
                                        modifier = Modifier.weight(1f)
                                    )
                                    GhostDeltaStat(
                                        label = stringResource(R.string.ghost_metric_wrist),
                                        userVal = activeWristSnap,
                                        ghostVal = metrics.ghostWristDeg,
                                        deltaVal = metrics.wristDeltaDeg,
                                        modifier = Modifier.weight(1f)
                                    )
                                    GhostDeltaStat(
                                        label = stringResource(R.string.ghost_metric_knee),
                                        userVal = kneeAngleDeg,
                                        ghostVal = metrics.ghostKneeDeg,
                                        deltaVal = metrics.kneeDeltaDeg,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Dual Angle Sparkline + Scrubber Slider
                    item {
                        GlassCourtCard(accentColor = BorderSubtle) {
                            AngleSparklineTimeline(
                                frames = frames,
                                currentIndex = safeIndex,
                                markers = markers,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                            )
                            Slider(
                                value = safeIndex.toFloat(),
                                onValueChange = { value ->
                                    isPlaying = false
                                    currentIndex = value.roundToInt().coerceIn(0, frames.lastIndex)
                                },
                                valueRange = 0f..frames.lastIndex.coerceAtLeast(1).toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = CourtGold,
                                    activeTrackColor = CourtGold,
                                    inactiveTrackColor = CharcoalElevated
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("scrubber_frame_slider")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(stringResource(R.string.scrubber_legend_elbow), style = MaterialTheme.typography.labelSmall, color = CourtGold)
                                Text(stringResource(R.string.scrubber_legend_wrist), style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            }
                        }
                    }

                    // Transport Controls & Speed Selector
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        isPlaying = false
                                        currentIndex = (safeIndex - 1).coerceAtLeast(0)
                                    },
                                    enabled = safeIndex > 0,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier
                                        .size(52.dp)
                                        .testTag("scrubber_prev_frame_button")
                                ) {
                                    Icon(
                                        Icons.Filled.SkipPrevious,
                                        contentDescription = stringResource(R.string.scrubber_prev_frame)
                                    )
                                }

                                Button(
                                    onClick = { isPlaying = !isPlaying },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CourtGold,
                                        contentColor = ObsidianBg
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("scrubber_play_pause_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isPlaying) {
                                            stringResource(R.string.scrubber_pause)
                                        } else {
                                            stringResource(R.string.scrubber_play_slow_mo)
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        isPlaying = false
                                        currentIndex = (safeIndex + 1).coerceAtMost(frames.lastIndex)
                                    },
                                    enabled = safeIndex < frames.lastIndex,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier
                                        .size(52.dp)
                                        .testTag("scrubber_next_frame_button")
                                ) {
                                    Icon(
                                        Icons.Filled.SkipNext,
                                        contentDescription = stringResource(R.string.scrubber_next_frame)
                                    )
                                }
                            }

                            // Playback speed chips
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(PLAYBACK_SPEEDS) { spd ->
                                    FilterChip(
                                        selected = playbackSpeed == spd,
                                        onClick = { playbackSpeed = spd },
                                        label = { Text("${formatSpeed(spd)}×") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ElectricCyan,
                                            selectedLabelColor = ObsidianBg,
                                            containerColor = CharcoalElevated
                                        ),
                                        modifier = Modifier.testTag("scrubber_speed_${formatSpeed(spd)}")
                                    )
                                }
                                if (markers.pocketIndex != null) {
                                    item {
                                        FilterChip(
                                            selected = safeIndex == markers.pocketIndex,
                                            onClick = {
                                                isPlaying = false
                                                currentIndex = markers.pocketIndex
                                            },
                                            label = { Text(stringResource(R.string.scrubber_jump_pocket)) },
                                            modifier = Modifier.testTag("scrubber_jump_pocket")
                                        )
                                    }
                                }
                                if (markers.releaseIndex != null) {
                                    item {
                                        FilterChip(
                                            selected = safeIndex == markers.releaseIndex,
                                            onClick = {
                                                isPlaying = false
                                                currentIndex = markers.releaseIndex
                                            },
                                            label = { Text(stringResource(R.string.scrubber_jump_release)) },
                                            modifier = Modifier.testTag("scrubber_jump_release")
                                        )
                                    }
                                }
                                if (markers.peakWristSnapIndex != null) {
                                    item {
                                        FilterChip(
                                            selected = safeIndex == markers.peakWristSnapIndex,
                                            onClick = {
                                                isPlaying = false
                                                currentIndex = markers.peakWristSnapIndex
                                            },
                                            label = { Text(stringResource(R.string.scrubber_jump_snap)) },
                                            modifier = Modifier.testTag("scrubber_jump_snap")
                                        )
                                    }
                                }
                                if (markers.wideStanceIndex != null) {
                                    item {
                                        FilterChip(
                                            selected = safeIndex == markers.wideStanceIndex,
                                            onClick = {
                                                isPlaying = false
                                                currentIndex = markers.wideStanceIndex
                                            },
                                            label = { Text(stringResource(R.string.scrubber_jump_wide_base)) },
                                            modifier = Modifier.testTag("scrubber_jump_wide_base")
                                        )
                                    }
                                }
                                if (markers.lowestDribbleIndex != null && replay?.moduleType == "DRIBBLING") {
                                    item {
                                        FilterChip(
                                            selected = safeIndex == markers.lowestDribbleIndex,
                                            onClick = {
                                                isPlaying = false
                                                currentIndex = markers.lowestDribbleIndex
                                            },
                                            label = { Text(stringResource(R.string.scrubber_jump_low_dribble)) },
                                            modifier = Modifier.testTag("scrubber_jump_low_dribble")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Detailed Frame Biomechanics Cards (adapts to Shooting vs Dribbling/Moves)
                    item {
                        if (replay?.moduleType == "DRIBBLING" || replay?.moduleType == "ADVANCED_MOVE") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AngleDetailCard(
                                    title = stringResource(R.string.scrubber_stance_card_title),
                                    angleDeg = stanceRatio * 100f,
                                    zone = stanceZone,
                                    cue = if (stanceZone == AngleFeedbackZone.OPTIMAL) {
                                        stringResource(R.string.scrubber_stance_good)
                                    } else {
                                        stringResource(R.string.scrubber_stance_fix)
                                    },
                                    unitSuffix = "%",
                                    modifier = Modifier.weight(1f)
                                )
                                AngleDetailCard(
                                    title = stringResource(R.string.scrubber_knee_card_title),
                                    angleDeg = kneeAngleDeg,
                                    zone = kneeZone,
                                    cue = if (kneeZone == AngleFeedbackZone.OPTIMAL) {
                                        stringResource(R.string.scrubber_knee_good)
                                    } else {
                                        stringResource(R.string.scrubber_knee_fix)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AngleDetailCard(
                                    title = stringResource(R.string.scrubber_elbow_card_title),
                                    angleDeg = activeElbowAngle,
                                    zone = elbowZone,
                                    cue = elbowCueText(elbowZone, currentFrame?.phase.orEmpty()),
                                    modifier = Modifier.weight(1f)
                                )
                                AngleDetailCard(
                                    title = stringResource(R.string.scrubber_wrist_card_title),
                                    angleDeg = activeWristSnap,
                                    zone = wristZone,
                                    cue = wristCueText(wristZone, activeHasIndex),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Switch between recorded sessions
                    if (allReplays.size > 1) {
                        item {
                            Text(
                                text = stringResource(R.string.scrubber_other_recordings_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        items(allReplays, key = { it.sessionId }) { itemReplay ->
                            val selected = itemReplay.sessionId == replay?.sessionId
                            GlassCourtCard(
                                accentColor = if (selected) CourtGold else BorderSubtle,
                                onClick = {
                                    isPlaying = false
                                    videoBitmaps.forEach { if (!it.isRecycled) it.recycle() }
                                    videoBitmaps = emptyList()
                                    replay = itemReplay
                                    useRightArm = itemReplay.preferRightHand
                                    currentIndex = 0
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(itemReplay.moveName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(
                                            text = stringResource(
                                                R.string.scrubber_recording_meta_fmt,
                                                itemReplay.frames.size,
                                                formatReplayTime(itemReplay.totalDurationMs)
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    if (selected) {
                                        StatusPill(text = stringResource(R.string.scrubber_active_badge), color = CourtGold)
                                    }
                                }
                            }
                        }
                    }

                    // Quick shortcut to record a fresh drill
                    item {
                        OutlinedButton(
                            onClick = onOpenCamera,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("scrubber_record_new_button")
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.scrubber_record_drill_cta))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShootingFrameOverlayCanvas(
    frame: PoseFrame,
    ghostFrame: PoseFrame? = null,
    preferRightHand: Boolean,
    zoomShootingArm: Boolean,
    elbowAngleDeg: Float,
    wristSnapDeg: Float,
    elbowColor: Color,
    wristColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val shoulderId = if (preferRightHand) BodyJoint.RIGHT_SHOULDER else BodyJoint.LEFT_SHOULDER
        val elbowId = if (preferRightHand) BodyJoint.RIGHT_ELBOW else BodyJoint.LEFT_ELBOW
        val wristId = if (preferRightHand) BodyJoint.RIGHT_WRIST else BodyJoint.LEFT_WRIST
        val indexId = if (preferRightHand) BodyJoint.RIGHT_INDEX else BodyJoint.LEFT_INDEX

        val shoulder = frame.joint(shoulderId, 0.2f)
        val elbow = frame.joint(elbowId, 0.2f)
        val wrist = frame.joint(wristId, 0.2f)
        val index = frame.joint(indexId, 0.2f)

        // Compute normalized viewport transform (either full frame or zoomed tightly on shooting arm)
        val transform: (NormalizedJoint) -> Offset = if (zoomShootingArm && shoulder != null && elbow != null && wrist != null) {
            val pts = listOfNotNull(shoulder, elbow, wrist, index)
            val minX = (pts.minOf { it.x } - 0.10f).coerceIn(0f, 1f)
            val maxX = (pts.maxOf { it.x } + 0.10f).coerceIn(0f, 1f)
            val minY = (pts.minOf { it.y } - 0.10f).coerceIn(0f, 1f)
            val maxY = (pts.maxOf { it.y } + 0.10f).coerceIn(0f, 1f)
            val spanX = (maxX - minX).coerceAtLeast(0.18f)
            val spanY = (maxY - minY).coerceAtLeast(0.18f)
            val span = maxOf(spanX, spanY)
            val cx = (minX + maxX) / 2f
            val cy = (minY + maxY) / 2f
            val left = cx - span / 2f
            val top = cy - span / 2f
            { j -> Offset(((j.x - left) / span) * size.width, ((j.y - top) / span) * size.height) }
        } else {
            { j -> Offset(j.x * size.width, j.y * size.height) }
        }

        // Subtle court grid when zoomed
        if (zoomShootingArm) {
            for (i in 1..3) {
                val fx = size.width * (i / 4f)
                val fy = size.height * (i / 4f)
                drawLine(BorderSubtle.copy(alpha = 0.25f), Offset(fx, 0f), Offset(fx, size.height), 1.5f)
                drawLine(BorderSubtle.copy(alpha = 0.25f), Offset(0f, fy), Offset(size.width, fy), 1.5f)
            }
        }

        // Draw Ghost Target / Comparison Skeleton behind user skeleton
        if (ghostFrame != null) {
            for ((aId, bId) in PoseGeometry.skeletonConnections) {
                val ga = ghostFrame.joint(aId, 0.2f) ?: continue
                val gb = ghostFrame.joint(bId, 0.2f) ?: continue
                drawLine(
                    color = EmeraldSuccess.copy(alpha = 0.45f),
                    start = transform(ga),
                    end = transform(gb),
                    strokeWidth = 7f,
                    cap = StrokeCap.Round
                )
            }
            ghostFrame.joints.values.forEach { gj ->
                if (gj.confidence >= 0.2f) {
                    val gpt = transform(gj)
                    drawCircle(EmeraldSuccess.copy(alpha = 0.55f), radius = 6f, center = gpt)
                }
            }
        }

        val shootingPairs = setOf(
            shoulderId to elbowId, elbowId to shoulderId,
            elbowId to wristId, wristId to elbowId,
            wristId to indexId, indexId to wristId
        )

        // Draw user skeleton lines
        for ((aId, bId) in PoseGeometry.skeletonConnections) {
            val a = frame.joint(aId, 0.25f) ?: continue
            val b = frame.joint(bId, 0.25f) ?: continue
            val isShootingSegment = (aId to bId) in shootingPairs
            drawLine(
                color = if (isShootingSegment) CourtGold else ElectricCyan.copy(alpha = 0.42f),
                start = transform(a),
                end = transform(b),
                strokeWidth = if (isShootingSegment) 10f else 4f,
                cap = StrokeCap.Round
            )
        }

        // Draw Elbow Protractor Arc
        if (shoulder != null && elbow != null && wrist != null && elbowAngleDeg > 0f) {
            drawProtractorArc(
                vertex = transform(elbow),
                armA = transform(shoulder),
                armB = transform(wrist),
                radius = if (zoomShootingArm) 62f else 34f,
                color = elbowColor
            )
        }

        // Draw Wrist Snap Gooseneck Arc
        if (elbow != null && wrist != null && index != null && wristSnapDeg > 0f) {
            drawProtractorArc(
                vertex = transform(wrist),
                armA = transform(elbow),
                armB = transform(index),
                radius = if (zoomShootingArm) 48f else 26f,
                color = wristColor
            )
        }

        // Draw joint dots
        frame.joints.forEach { (jointId, joint) ->
            if (joint.confidence < 0.25f) return@forEach
            val pt = transform(joint)
            val isFocus = jointId == elbowId || jointId == wristId
            val color = when (jointId) {
                elbowId -> elbowColor
                wristId -> wristColor
                shoulderId, indexId -> CourtGold
                else -> ElectricCyan.copy(alpha = 0.7f)
            }
            drawCircle(Color.Black.copy(alpha = 0.7f), radius = if (isFocus) 15f else 7f, center = pt)
            drawCircle(color, radius = if (isFocus) 10f else 4.5f, center = pt)
        }
    }
}

private fun DrawScope.drawProtractorArc(
    vertex: Offset,
    armA: Offset,
    armB: Offset,
    radius: Float,
    color: Color
) {
    val angA = Math.toDegrees(atan2((armA.y - vertex.y).toDouble(), (armA.x - vertex.x).toDouble())).toFloat()
    val angB = Math.toDegrees(atan2((armB.y - vertex.y).toDouble(), (armB.x - vertex.x).toDouble())).toFloat()
    var sweep = angB - angA
    while (sweep > 180f) sweep -= 360f
    while (sweep < -180f) sweep += 360f

    drawArc(
        color = color.copy(alpha = 0.28f),
        startAngle = angA,
        sweepAngle = sweep,
        useCenter = true,
        topLeft = Offset(vertex.x - radius, vertex.y - radius),
        size = Size(radius * 2f, radius * 2f)
    )
    drawArc(
        color = color,
        startAngle = angA,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(vertex.x - radius, vertex.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = 4f, cap = StrokeCap.Round)
    )
}

@Composable
private fun AngleSparklineTimeline(
    frames: List<RecordedPoseFrame>,
    currentIndex: Int,
    markers: KeyPhaseMarkers,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (frames.isEmpty()) return@Canvas
        val w = size.width
        val h = size.height
        val count = frames.size
        val xFor: (Int) -> Float = { idx ->
            if (count <= 1) w / 2f else (idx.toFloat() / (count - 1).toFloat()) * w
        }
        val yForDeg: (Float) -> Float = { deg ->
            h - ((deg.coerceIn(0f, 180f) / 180f) * (h - 14f)) - 7f
        }

        // Reference lines (90° pocket & 160° release)
        drawLine(BorderSubtle.copy(alpha = 0.5f), Offset(0f, yForDeg(90f)), Offset(w, yForDeg(90f)), 1.5f)
        drawLine(BorderSubtle.copy(alpha = 0.5f), Offset(0f, yForDeg(160f)), Offset(w, yForDeg(160f)), 1.5f)

        // Elbow curve
        val elbowPath = Path()
        var startedElb = false
        frames.forEachIndexed { idx, f ->
            if (f.elbowAngleDeg > 0f) {
                val x = xFor(idx)
                val y = yForDeg(f.elbowAngleDeg)
                if (!startedElb) {
                    elbowPath.moveTo(x, y)
                    startedElb = true
                } else elbowPath.lineTo(x, y)
            }
        }
        if (startedElb) {
            drawPath(elbowPath, CourtGold, style = Stroke(width = 4f, cap = StrokeCap.Round))
        }

        // Wrist snap curve
        val wristPath = Path()
        var startedWrist = false
        frames.forEachIndexed { idx, f ->
            if (f.wristSnapDeg > 0f) {
                val x = xFor(idx)
                val y = yForDeg(f.wristSnapDeg)
                if (!startedWrist) {
                    wristPath.moveTo(x, y)
                    startedWrist = true
                } else wristPath.lineTo(x, y)
            }
        }
        if (startedWrist) {
            drawPath(wristPath, ElectricCyan, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
        }

        // Phase marker ticks
        listOfNotNull(
            markers.pocketIndex?.let { it to CourtAmber },
            markers.releaseIndex?.let { it to EmeraldSuccess }
        ).forEach { (idx, color) ->
            val mx = xFor(idx)
            drawCircle(color, radius = 5f, center = Offset(mx, 5f))
        }

        // Live playhead line
        val px = xFor(currentIndex)
        drawLine(Color.White, Offset(px, 0f), Offset(px, h), strokeWidth = 3f)
    }
}

@Composable
private fun AngleDetailCard(
    title: String,
    angleDeg: Float,
    zone: AngleFeedbackZone,
    cue: String,
    unitSuffix: String = "°",
    modifier: Modifier = Modifier
) {
    val accent = zoneColor(zone)
    GlassCourtCard(accentColor = accent.copy(alpha = 0.5f), modifier = modifier) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (angleDeg > 0f) "${angleDeg.roundToInt()}$unitSuffix" else "--",
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, fontWeight = FontWeight.Black),
            color = accent
        )
        Spacer(modifier = Modifier.height(4.dp))
        StatusPill(text = zoneLabel(zone), color = accent)
        Spacer(modifier = Modifier.height(6.dp))
        Text(cue, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}

@Composable
private fun GhostDeltaStat(
    label: String,
    userVal: Float,
    ghostVal: Float,
    deltaVal: Float?,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = CharcoalElevated,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(
                text = "${if (userVal > 0f) "${userVal.roundToInt()}°" else "--"} / ${ghostVal.roundToInt()}°",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
            if (deltaVal != null) {
                val rounded = deltaVal.roundToInt()
                val sign = if (rounded > 0) "+" else ""
                val deltaColor = when {
                    kotlin.math.abs(rounded) <= 8 -> EmeraldSuccess
                    kotlin.math.abs(rounded) <= 18 -> CourtAmber
                    else -> CrimsonAlert
                }
                Text(
                    text = "$sign${rounded}°",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = deltaColor
                )
            }
        }
    }
}

@Composable
private fun ghostPresetLabel(preset: GhostLegendPreset): String = when (preset) {
    GhostLegendPreset.PRO_IDEAL -> stringResource(R.string.ghost_legend_pro)
    GhostLegendPreset.QUICK_RELEASE -> stringResource(R.string.ghost_legend_quick)
    GhostLegendPreset.HIGH_APEX -> stringResource(R.string.ghost_legend_apex)
}

private fun zoneColor(zone: AngleFeedbackZone): Color = when (zone) {
    AngleFeedbackZone.OPTIMAL -> EmeraldSuccess
    AngleFeedbackZone.ACCEPTABLE -> CourtAmber
    AngleFeedbackZone.NEEDS_ADJUSTMENT -> CrimsonAlert
}

@Composable
private fun zoneLabel(zone: AngleFeedbackZone): String = when (zone) {
    AngleFeedbackZone.OPTIMAL -> stringResource(R.string.scrubber_zone_optimal)
    AngleFeedbackZone.ACCEPTABLE -> stringResource(R.string.scrubber_zone_ok)
    AngleFeedbackZone.NEEDS_ADJUSTMENT -> stringResource(R.string.scrubber_zone_adjust)
}

@Composable
private fun elbowCueText(zone: AngleFeedbackZone, phase: String): String = when (phase) {
    ShootingPhase.LOADING.name, ShootingPhase.PREPARATION.name -> when (zone) {
        AngleFeedbackZone.OPTIMAL -> stringResource(R.string.scrubber_elbow_pocket_good)
        else -> stringResource(R.string.scrubber_elbow_pocket_fix)
    }
    ShootingPhase.RELEASE.name, ShootingPhase.FOLLOW_THROUGH.name -> when (zone) {
        AngleFeedbackZone.OPTIMAL -> stringResource(R.string.scrubber_elbow_release_good)
        else -> stringResource(R.string.scrubber_elbow_release_fix)
    }
    else -> stringResource(R.string.scrubber_elbow_general)
}

@Composable
private fun wristCueText(zone: AngleFeedbackZone, hasIndex: Boolean): String = when {
    !hasIndex -> stringResource(R.string.scrubber_wrist_estimated_tip)
    zone == AngleFeedbackZone.OPTIMAL -> stringResource(R.string.scrubber_wrist_good)
    else -> stringResource(R.string.scrubber_wrist_fix)
}

@Composable
private fun formatPhaseLabel(phase: String): String = when (phase) {
    ShootingPhase.PREPARATION.name -> stringResource(R.string.scrubber_phase_prep)
    ShootingPhase.LOADING.name -> stringResource(R.string.scrubber_phase_loading)
    ShootingPhase.RELEASE.name -> stringResource(R.string.scrubber_phase_release)
    ShootingPhase.FOLLOW_THROUGH.name -> stringResource(R.string.scrubber_phase_follow)
    else -> stringResource(R.string.scrubber_phase_ready)
}

private fun formatReplayTime(ms: Long): String {
    val totalSec = ms / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val hundredths = (ms % 1000L) / 10L
    return String.format(Locale.US, "%02d:%02d.%02d", mins, secs, hundredths)
}

private fun formatSpeed(speed: Float): String = when {
    speed == 1.0f -> "1.0"
    speed == 0.5f -> "0.5"
    speed == 0.25f -> "0.25"
    else -> "0.1"
}
