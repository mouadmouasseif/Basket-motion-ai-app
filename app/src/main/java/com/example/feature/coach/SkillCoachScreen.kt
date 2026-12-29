package com.example.feature.coach

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.UiState
import com.example.core.designsystem.BasketMotionTopBar
import com.example.core.designsystem.BorderSubtle
import com.example.core.designsystem.CharcoalElevated
import com.example.core.designsystem.CourtAmber
import com.example.core.designsystem.CourtGold
import com.example.core.designsystem.ElectricCyan
import com.example.core.designsystem.EmeraldSuccess
import com.example.core.designsystem.ErrorBanner
import com.example.core.designsystem.GlassCourtCard
import com.example.core.designsystem.GoldPrimaryButton
import com.example.core.designsystem.ObsidianBg
import com.example.core.designsystem.ScoreRing
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.TextMuted
import com.example.core.designsystem.TextPrimary
import com.example.core.designsystem.TextSecondary
import com.example.data.repository.ShootingCoachReport
import com.example.data.repository.SkillCoachMode
import com.example.data.repository.SkillCoachRequest
import com.example.domain.model.AiAnalysis
import com.example.domain.model.BasketMotionCatalog
import com.example.domain.model.PlayerProfile
import com.example.domain.model.TrainingSession
import com.example.feature.shooting.SavedShootingReviewCard
import com.example.feature.shooting.ShootingFollowUpMessage
import com.example.feature.shooting.ShootingReportSection
import com.example.feature.shooting.decodeResizedShootingBitmap
import kotlinx.coroutines.launch

private data class SkillOption(val key: String, val labelRes: Int)

private val DRIBBLE_FOCUS_OPTIONS = listOf(
    SkillOption("Crossover", R.string.dribble_crossover),
    SkillOption("Right-Hand", R.string.dribble_right_hand),
    SkillOption("Left-Hand", R.string.dribble_left_hand),
    SkillOption("Alternating", R.string.dribble_alternating),
    SkillOption("Low Dribble", R.string.dribble_low),
    SkillOption("High Dribble", R.string.dribble_high),
    SkillOption("Between-the-Legs", R.string.dribble_between_legs),
    SkillOption("Behind-the-Back", R.string.dribble_behind_back)
)

private val DRIBBLE_CHALLENGE_OPTIONS = listOf(
    SkillOption("Cadence / Speed", R.string.challenge_cadence),
    SkillOption("Weak Hand", R.string.challenge_weak_hand),
    SkillOption("Low Posture", R.string.challenge_posture),
    SkillOption("Off-Hand Shield", R.string.challenge_offhand),
    SkillOption("Pound Consistency", R.string.challenge_consistency),
    SkillOption("Control", R.string.challenge_control)
)

private val ADVANCED_MOVE_OPTIONS = listOf(
    SkillOption("Crossover", R.string.dribble_crossover),
    SkillOption("Between-the-Legs", R.string.dribble_between_legs),
    SkillOption("Behind-the-Back", R.string.dribble_behind_back),
    SkillOption("Spin Move", R.string.move_spin),
    SkillOption("Euro Step", R.string.move_euro_step),
    SkillOption("Step-Back", R.string.shot_step_back),
    SkillOption("Fadeaway", R.string.shot_fadeaway),
    SkillOption("Layup", R.string.move_layup),
    SkillOption("Jump Shot", R.string.shot_jump_shot)
)

private val MOVE_CHALLENGE_OPTIONS = listOf(
    SkillOption("Footwork", R.string.challenge_footwork),
    SkillOption("Separation", R.string.challenge_separation),
    SkillOption("Balance & Landing", R.string.challenge_landing),
    SkillOption("Explosiveness", R.string.challenge_explosiveness),
    SkillOption("Defender Read", R.string.challenge_defender_read),
    SkillOption("Change of Pace", R.string.challenge_change_pace)
)

@Composable
fun SkillCoachScreen(
    mode: SkillCoachMode,
    initialFocus: String,
    profile: PlayerProfile?,
    sessions: List<TrainingSession>,
    savedAnalyses: List<AiAnalysis>,
    reportState: UiState<ShootingCoachReport?>,
    progressChars: Int,
    saveStatus: String?,
    followUpMessages: List<ShootingFollowUpMessage>,
    followUpState: UiState<String>,
    streamingFollowUp: String,
    languageCode: String,
    onModeActive: (SkillCoachMode) -> Unit,
    onGenerateFeedback: (SkillCoachRequest) -> Unit,
    onAskFollowUp: (String) -> Unit,
    onPracticeInCamera: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(mode) { onModeActive(mode) }

    val focusOptions = if (mode == SkillCoachMode.DRIBBLING) DRIBBLE_FOCUS_OPTIONS else ADVANCED_MOVE_OPTIONS
    val challengeOptions = if (mode == SkillCoachMode.DRIBBLING) DRIBBLE_CHALLENGE_OPTIONS else MOVE_CHALLENGE_OPTIONS

    var selectedFocus by remember(mode, initialFocus) {
        mutableStateOf(
            focusOptions.firstOrNull { it.key.equals(initialFocus, ignoreCase = true) }?.key
                ?: focusOptions.first().key
        )
    }
    var selectedChallenge by remember(mode) { mutableStateOf(challengeOptions.first().key) }
    var playerNotes by remember(mode) { mutableStateOf("") }
    var followUpInput by remember { mutableStateOf("") }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var photoDecodeError by remember { mutableStateOf(false) }

    val matchingSessions = remember(sessions, mode) {
        if (mode == SkillCoachMode.DRIBBLING) {
            sessions.filter { it.moduleType == "DRIBBLING" }
        } else {
            sessions.filter { it.moduleType == "ADVANCED_MOVE" }
        }
    }
    val latestSession = matchingSessions.firstOrNull()
    val savedTips = remember(savedAnalyses, mode) {
        val tag = if (mode == SkillCoachMode.DRIBBLING) "Dribbling" else "Advanced Move"
        savedAnalyses.filter { it.analysisType == "COACH_TIP" && it.focusAreas.contains(tag) }
    }
    val activeMoveSpec = remember(mode, selectedFocus) {
        if (mode == SkillCoachMode.ADVANCED_MOVE) {
            BasketMotionCatalog.advancedMoves.firstOrNull {
                it.name.equals(selectedFocus, ignoreCase = true)
            }
        } else null
    }

    val localizedSaveStatus = when (saveStatus) {
        null -> null
        "OK" -> stringResource(R.string.report_saved_history)
        else -> stringResource(R.string.report_save_failed, saveStatus)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            photoDecodeError = false
            scope.launch {
                val decoded = decodeResizedShootingBitmap(context, uri)
                if (decoded != null) selectedBitmap = decoded else photoDecodeError = true
            }
        }
    }

    fun submitRequest() {
        onGenerateFeedback(
            SkillCoachRequest(
                mode = mode,
                focusSkill = selectedFocus,
                challengeArea = selectedChallenge,
                playerNotes = playerNotes.trim(),
                languageCode = languageCode,
                formPhoto = selectedBitmap
            )
        )
    }

    val titleRes = if (mode == SkillCoachMode.DRIBBLING) R.string.dribbling_coach_title else R.string.moves_coach_title
    val headingRes = if (mode == SkillCoachMode.DRIBBLING) R.string.dribbling_coach_heading else R.string.moves_coach_heading
    val ctaRes = if (mode == SkillCoachMode.DRIBBLING) R.string.dribbling_coach_cta else R.string.moves_coach_cta
    val focusLabelRes = if (mode == SkillCoachMode.DRIBBLING) R.string.dribble_focus_label else R.string.moves_focus_label
    val notesPlaceholderRes = if (mode == SkillCoachMode.DRIBBLING) R.string.notes_placeholder_dribbling else R.string.notes_placeholder_moves
    val badgeRes = if (mode == SkillCoachMode.DRIBBLING) R.string.ai_skill_review_badge else R.string.ai_moves_review_badge

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            BasketMotionTopBar(
                title = stringResource(titleRes),
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header & Telemetry Card
            item {
                GlassCourtCard(accentColor = CourtGold.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(text = stringResource(R.string.ai_logic_badge), color = ElectricCyan)
                        if (profile != null) {
                            Text(
                                text = stringResource(R.string.position_hand_format, profile.position, profile.dominantHand),
                                style = MaterialTheme.typography.labelSmall,
                                color = CourtGold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(headingRes),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (latestSession != null) {
                            stringResource(
                                R.string.grounded_in_latest,
                                latestSession.moveName,
                                latestSession.repetitions.toInt(),
                                profile?.skillLevel ?: "Intermediate"
                            )
                        } else {
                            stringResource(R.string.no_session_record_prompt)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    if (latestSession != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ScoreRing(latestSession.overallScore.toInt(), stringResource(R.string.ring_overall), size = 66.dp, strokeWidth = 6.dp, accent = CourtGold)
                            ScoreRing(latestSession.balanceScore.toInt(), stringResource(R.string.ring_balance), size = 66.dp, strokeWidth = 6.dp, accent = ElectricCyan)
                            ScoreRing(latestSession.kneeScore.toInt(), stringResource(R.string.ring_knees), size = 66.dp, strokeWidth = 6.dp, accent = EmeraldSuccess)
                        }
                    } else {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { onPracticeInCamera(selectedFocus) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("skill_coach_open_camera_button")
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp), tint = ElectricCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (mode == SkillCoachMode.DRIBBLING) {
                                    stringResource(R.string.record_live_dribbling)
                                } else {
                                    stringResource(R.string.record_live_move, selectedFocus)
                                },
                                color = ElectricCyan
                            )
                        }
                    }
                }
            }

            // Skill / Move Focus Form
            item {
                GlassCourtCard(accentColor = BorderSubtle) {
                    Text(
                        text = stringResource(focusLabelRes),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(focusOptions, key = { it.key }) { option ->
                            FilterChip(
                                selected = selectedFocus == option.key,
                                onClick = { selectedFocus = option.key },
                                label = { Text(stringResource(option.labelRes)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CourtGold,
                                    selectedLabelColor = ObsidianBg,
                                    containerColor = CharcoalElevated,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    if (activeMoveSpec != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(CharcoalElevated)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.moves_criteria_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = CourtAmber
                            )
                            Text(
                                text = activeMoveSpec.biomechanicalCue,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            activeMoveSpec.detectionCriteria.forEach { criterion ->
                                Text(
                                    text = "✓ $criterion",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CourtGold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.challenge_area_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(challengeOptions, key = { it.key }) { challenge ->
                            FilterChip(
                                selected = selectedChallenge == challenge.key,
                                onClick = { selectedChallenge = challenge.key },
                                label = { Text(stringResource(challenge.labelRes)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CourtAmber,
                                    selectedLabelColor = ObsidianBg,
                                    containerColor = CharcoalElevated,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = playerNotes,
                        onValueChange = { playerNotes = it },
                        label = { Text(stringResource(R.string.notes_label)) },
                        placeholder = { Text(stringResource(notesPlaceholderRes)) },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("skill_coach_notes_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    val previewBitmap = selectedBitmap
                    if (previewBitmap != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, CourtGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .background(CharcoalElevated)
                        ) {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = stringResource(R.string.photo_preview_desc),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            IconButton(
                                onClick = { selectedBitmap = null },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .background(ObsidianBg.copy(alpha = 0.78f), RoundedCornerShape(50))
                                    .testTag("skill_coach_remove_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.remove_photo_desc),
                                    tint = TextPrimary
                                )
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("skill_coach_attach_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = null,
                                tint = CourtGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.attach_photo_optional), color = TextPrimary)
                        }
                    }

                    if (photoDecodeError) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.photo_decode_error),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    GoldPrimaryButton(
                        text = if (reportState is UiState.Loading) {
                            stringResource(R.string.analyzing_form)
                        } else {
                            stringResource(ctaRes)
                        },
                        onClick = { submitRequest() },
                        enabled = reportState !is UiState.Loading,
                        icon = Icons.Filled.AutoAwesome,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "skill_coach_generate_button"
                    )
                }
            }

            // Live Coaching Report State
            when (reportState) {
                is UiState.Loading -> {
                    item {
                        GlassCourtCard(accentColor = CourtGold.copy(alpha = 0.55f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = CourtGold,
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.building_feedback),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = if (progressChars > 0) {
                                            stringResource(R.string.streaming_chars, progressChars)
                                        } else {
                                            stringResource(R.string.connecting_gemini)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        ErrorBanner(message = reportState.message, onRetry = { submitRequest() })
                    }
                }

                is UiState.Success -> {
                    val report = reportState.data
                    if (report != null) {
                        item {
                            ShootingReportSection(
                                report = report,
                                saveStatus = localizedSaveStatus,
                                badgeRes = badgeRes,
                                checklistTitleRes = R.string.skill_checklist,
                                disclaimerRes = R.string.coach_disclaimer_skill
                            )
                        }

                        // Follow-Up Q&A
                        item {
                            GlassCourtCard(accentColor = BorderSubtle) {
                                Text(
                                    text = stringResource(R.string.ask_followup_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                followUpMessages.forEach { msg ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = if (msg.isFromUser) Arrangement.End else Arrangement.Start
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (msg.isFromUser) CourtGold else CharcoalElevated,
                                            modifier = Modifier.fillMaxWidth(0.9f)
                                        ) {
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (msg.isFromUser) ObsidianBg else TextPrimary,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }
                                }

                                if (streamingFollowUp.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = CharcoalElevated,
                                        modifier = Modifier
                                            .fillMaxWidth(0.9f)
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = streamingFollowUp,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                } else if (followUpState is UiState.Loading) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = CourtGold,
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(stringResource(R.string.coach_typing), color = TextSecondary)
                                    }
                                } else if (followUpState is UiState.Error) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    ErrorBanner(message = followUpState.message)
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = followUpInput,
                                        onValueChange = { followUpInput = it },
                                        placeholder = { Text(stringResource(R.string.followup_placeholder)) },
                                        maxLines = 2,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("skill_coach_followup_input")
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    IconButton(
                                        onClick = {
                                            val q = followUpInput
                                            followUpInput = ""
                                            onAskFollowUp(q)
                                        },
                                        enabled = followUpInput.isNotBlank() && followUpState !is UiState.Loading,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .background(CourtGold, RoundedCornerShape(12.dp))
                                            .testTag("skill_coach_followup_send_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = stringResource(R.string.send_followup_desc),
                                            tint = ObsidianBg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (savedTips.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = CourtGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.report_history_title, savedTips.size),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                }

                items(savedTips, key = { it.id }) { analysis ->
                    SavedShootingReviewCard(analysis = analysis)
                }
            } else {
                item {
                    Text(
                        text = stringResource(R.string.report_history_sync_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}
