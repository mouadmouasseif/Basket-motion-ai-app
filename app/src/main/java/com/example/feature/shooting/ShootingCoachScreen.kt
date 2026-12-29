package com.example.feature.shooting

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
import com.example.data.repository.ShootingCoachRequest
import com.example.domain.model.AiAnalysis
import com.example.domain.model.PlayerProfile
import com.example.domain.model.TrainingSession
import kotlinx.coroutines.launch

private data class LocalizedOption(val key: String, val labelRes: Int)

private val SHOT_TYPE_OPTIONS = listOf(
    LocalizedOption("Jump Shot", R.string.shot_jump_shot),
    LocalizedOption("Free Throw", R.string.shot_free_throw),
    LocalizedOption("Catch & Shoot", R.string.shot_catch_shoot),
    LocalizedOption("3-Point", R.string.shot_3pt),
    LocalizedOption("Step-Back", R.string.shot_step_back),
    LocalizedOption("Fadeaway", R.string.shot_fadeaway)
)

private val MISS_TENDENCY_OPTIONS = listOf(
    LocalizedOption("Form Check", R.string.tendency_form_check),
    LocalizedOption("Short", R.string.tendency_short),
    LocalizedOption("Long", R.string.tendency_long),
    LocalizedOption("Left", R.string.tendency_left),
    LocalizedOption("Right", R.string.tendency_right),
    LocalizedOption("Flat Arc", R.string.tendency_flat_arc)
)

@Composable
fun ShootingCoachScreen(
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
    onGenerateFeedback: (ShootingCoachRequest) -> Unit,
    onAskFollowUp: (String) -> Unit,
    onStartLiveShooting: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val shootingSessions = remember(sessions) { sessions.filter { it.moduleType == "SHOOTING" } }
    val latestSession = shootingSessions.firstOrNull()
    val savedReviews = remember(savedAnalyses) {
        savedAnalyses.filter { it.analysisType == "SESSION_REVIEW" }
    }

    var selectedShotType by remember { mutableStateOf(SHOT_TYPE_OPTIONS.first().key) }
    var selectedTendency by remember { mutableStateOf(MISS_TENDENCY_OPTIONS.first().key) }
    var playerNotes by remember { mutableStateOf("") }
    var followUpInput by remember { mutableStateOf("") }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var photoDecodeError by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            photoDecodeError = false
            scope.launch {
                val decoded = decodeResizedShootingBitmap(context, uri)
                if (decoded != null) {
                    selectedBitmap = decoded
                } else {
                    photoDecodeError = true
                }
            }
        }
    }

    fun submitRequest() {
        onGenerateFeedback(
            ShootingCoachRequest(
                shotType = selectedShotType,
                missTendency = selectedTendency,
                playerNotes = playerNotes.trim(),
                languageCode = languageCode,
                formPhoto = selectedBitmap
            )
        )
    }

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            BasketMotionTopBar(
                title = stringResource(R.string.shooting_coach_title),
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
            // Player & Latest Shooting Telemetry Card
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
                        text = stringResource(R.string.shooting_coach_heading),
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
                            ScoreRing(latestSession.overallScore.toInt(), stringResource(R.string.ring_overall), size = 64.dp, strokeWidth = 6.dp, accent = CourtGold)
                            ScoreRing(latestSession.balanceScore.toInt(), stringResource(R.string.ring_balance), size = 64.dp, strokeWidth = 6.dp, accent = ElectricCyan)
                            ScoreRing(latestSession.kneeScore.toInt(), stringResource(R.string.ring_knees), size = 64.dp, strokeWidth = 6.dp, accent = EmeraldSuccess)
                            ScoreRing(latestSession.elbowScore.toInt(), stringResource(R.string.ring_elbow), size = 64.dp, strokeWidth = 6.dp, accent = CourtAmber)
                        }
                    } else {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onStartLiveShooting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("shooting_coach_open_camera_button")
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp), tint = ElectricCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.record_live_shooting), color = ElectricCyan)
                        }
                    }
                }
            }

            // Shot Context & Optional Photo Picker Form
            item {
                GlassCourtCard(accentColor = BorderSubtle) {
                    Text(
                        text = stringResource(R.string.shot_focus_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SHOT_TYPE_OPTIONS, key = { it.key }) { shot ->
                            FilterChip(
                                selected = selectedShotType == shot.key,
                                onClick = { selectedShotType = shot.key },
                                label = { Text(stringResource(shot.labelRes)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CourtGold,
                                    selectedLabelColor = ObsidianBg,
                                    containerColor = CharcoalElevated,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.miss_tendency_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MISS_TENDENCY_OPTIONS, key = { it.key }) { tendency ->
                            FilterChip(
                                selected = selectedTendency == tendency.key,
                                onClick = { selectedTendency = tendency.key },
                                label = { Text(stringResource(tendency.labelRes)) },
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
                        placeholder = { Text(stringResource(R.string.notes_placeholder_shooting)) },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shooting_coach_notes_input")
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
                                    .testTag("shooting_coach_remove_photo_button")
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
                                .testTag("shooting_coach_attach_photo_button")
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
                            stringResource(R.string.generate_shooting_feedback)
                        },
                        onClick = { submitRequest() },
                        enabled = reportState !is UiState.Loading,
                        icon = Icons.Filled.AutoAwesome,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "shooting_coach_generate_button"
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
                        ErrorBanner(
                            message = reportState.message,
                            onRetry = { submitRequest() }
                        )
                    }
                }

                is UiState.Success -> {
                    val report = reportState.data
                    if (report != null) {
                        item {
                            ShootingReportSection(
                                report = report,
                                saveStatus = saveStatus
                            )
                        }

                        // Follow-up shooting Q&A card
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
                                            .testTag("shooting_coach_followup_input")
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
                                            .testTag("shooting_coach_followup_send_button")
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

            // Saved Shooting Review History from Firestore
            if (savedReviews.isNotEmpty()) {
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
                            text = stringResource(R.string.report_history_title, savedReviews.size),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                }

                items(savedReviews, key = { it.id }) { analysis ->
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
