package com.example.feature.training

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.UiState
import com.example.core.database.ActiveWeeklyPlan
import com.example.core.database.toActiveWeeklyPlan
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
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.TextPrimary
import com.example.core.designsystem.TextSecondary
import com.example.data.repository.PersonalTrainDay
import com.example.data.repository.PersonalTrainPlan
import com.example.data.repository.PersonalTrainRequest
import com.example.domain.model.AiAnalysis
import com.example.domain.model.PlayerProfile
import com.example.domain.model.TrainingSession

private val ImprovementOptions = listOf(
    "Shooting" to R.string.pt_imp_shooting,
    "Dribbling" to R.string.pt_imp_dribbling,
    "Footwork" to R.string.pt_imp_footwork,
    "Finishing" to R.string.pt_imp_finishing,
    "Defense" to R.string.pt_imp_defense,
    "Vertical Jump" to R.string.pt_imp_vertical,
    "Speed & Agility" to R.string.pt_imp_speed,
    "Conditioning" to R.string.pt_imp_conditioning,
    "Basketball IQ" to R.string.pt_imp_iq
)

private val TrainModeOptions = listOf(
    "Solo" to R.string.pt_mode_solo,
    "Partner" to R.string.pt_mode_partner,
    "Team Practice" to R.string.pt_mode_team,
    "Gym / Strength" to R.string.pt_mode_gym,
    "Court Conditioning" to R.string.pt_mode_conditioning
)

private val SeasonPhaseOptions = listOf(
    "Off-Season" to R.string.season_off_season,
    "Pre-Season" to R.string.season_pre_season,
    "In-Season" to R.string.season_in_season
)

private val WeekdayOptions = listOf(
    "Mon" to R.string.day_mon,
    "Tue" to R.string.day_tue,
    "Wed" to R.string.day_wed,
    "Thu" to R.string.day_thu,
    "Fri" to R.string.day_fri,
    "Sat" to R.string.day_sat,
    "Sun" to R.string.day_sun
)

private val DurationOptions = listOf(30, 45, 60, 90)
private val DaysCountOptions = listOf(2, 3, 4, 5, 6, 7)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalTrainScreen(
    inspiredByPlayer: String,
    initialFocusCsv: String,
    initialTrainMode: String,
    profile: PlayerProfile?,
    sessions: List<TrainingSession>,
    savedAnalyses: List<AiAnalysis>,
    activePlanTitle: String?,
    planState: UiState<PersonalTrainPlan?>,
    progressChars: Int,
    saveStatus: String?,
    languageCode: String,
    onGeneratePlan: (PersonalTrainRequest) -> Unit,
    onPinPlan: (ActiveWeeklyPlan) -> Unit,
    onLaunchCamera: (mode: String, focusMove: String) -> Unit,
    onBack: () -> Unit
) {
    val parsedInitialFocus = remember(initialFocusCsv) {
        initialFocusCsv.split(",")
            .map { it.trim() }
            .filter { key -> ImprovementOptions.any { it.first == key } }
            .toSet()
            .ifEmpty { setOf("Shooting", "Dribbling") }
    }
    var selectedImprovements by remember(initialFocusCsv) { mutableStateOf(parsedInitialFocus) }
    var customGoal by remember { mutableStateOf("") }
    var selectedMode by remember(initialTrainMode) {
        mutableStateOf(
            if (TrainModeOptions.any { it.first == initialTrainMode }) initialTrainMode else "Solo"
        )
    }
    var selectedSeason by remember { mutableStateOf("Off-Season") }
    var daysPerWeek by remember { mutableIntStateOf(4) }
    var sessionMinutes by remember { mutableIntStateOf(60) }
    var selectedDays by remember { mutableStateOf(setOf("Mon", "Tue", "Thu", "Fri")) }

    val savedPrograms = remember(savedAnalyses) {
        savedAnalyses.filter { it.analysisType == "CUSTOM_PROGRAM" }
    }

    val avgShootingScore = remember(sessions) {
        val list = sessions.filter { it.moduleType == "SHOOTING" }
        if (list.isEmpty()) null else list.map { it.overallScore.toInt() }.average().toInt()
    }
    val avgDribblingScore = remember(sessions) {
        val list = sessions.filter { it.moduleType == "DRIBBLING" }
        if (list.isEmpty()) null else list.map { it.overallScore.toInt() }.average().toInt()
    }

    fun submitPlanRequest() {
        val orderedDays = WeekdayOptions.map { it.first }.filter { it in selectedDays }
        onGeneratePlan(
            PersonalTrainRequest(
                improvements = selectedImprovements.toList(),
                customGoal = customGoal,
                trainMode = selectedMode,
                seasonPhase = selectedSeason,
                daysPerWeek = daysPerWeek,
                sessionMinutes = sessionMinutes,
                selectedDays = orderedDays.ifEmpty { WeekdayOptions.take(daysPerWeek).map { it.first } },
                languageCode = languageCode,
                inspiredByPlayer = inspiredByPlayer.takeIf { it.isNotBlank() }
            )
        )
    }

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            BasketMotionTopBar(
                title = stringResource(R.string.personal_train_title),
                onBack = onBack
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header & Inspiration Banner
                item {
                    Column {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(text = stringResource(R.string.ai_logic_badge), color = CourtGold)
                            if (inspiredByPlayer.isNotBlank()) {
                                StatusPill(
                                    text = stringResource(R.string.pt_inspired_by_badge, inspiredByPlayer),
                                    color = CourtAmber
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.personal_train_heading),
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.personal_train_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }

                // Player Data Snapshot Card
                item {
                    GlassCourtCard(accentColor = CourtGold.copy(alpha = 0.5f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CourtGold.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Insights,
                                    contentDescription = stringResource(R.string.pt_data_snapshot_title),
                                    tint = CourtGold,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.pt_data_snapshot_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (profile != null) {
                                        stringResource(
                                            R.string.pt_data_profile_summary,
                                            profile.position,
                                            profile.skillLevel,
                                            profile.dominantHand
                                        )
                                    } else {
                                        stringResource(R.string.no_session_record_prompt)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SnapshotStatChip(
                                label = stringResource(R.string.profile_sessions),
                                value = "${sessions.size}",
                                modifier = Modifier.weight(1f)
                            )
                            SnapshotStatChip(
                                label = stringResource(R.string.profile_rating_shooting),
                                value = avgShootingScore?.let { "$it" } ?: (profile?.shootingRating?.toString() ?: "—"),
                                modifier = Modifier.weight(1f)
                            )
                            SnapshotStatChip(
                                label = stringResource(R.string.profile_rating_handles),
                                value = avgDribblingScore?.let { "$it" } ?: (profile?.dribblingRating?.toString() ?: "—"),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Improvements Selector Card
                item {
                    GlassCourtCard(accentColor = BorderSubtle) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.SportsBasketball,
                                contentDescription = null,
                                tint = CourtGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.pt_what_to_improve),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ImprovementOptions.forEach { (key, labelRes) ->
                                val selected = key in selectedImprovements
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedImprovements = if (selected && selectedImprovements.size > 1) {
                                            selectedImprovements - key
                                        } else {
                                            selectedImprovements + key
                                        }
                                    },
                                    label = { Text(stringResource(labelRes)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CourtGold,
                                        selectedLabelColor = ObsidianBg,
                                        containerColor = CharcoalElevated,
                                        labelColor = TextPrimary
                                    ),
                                    modifier = Modifier.testTag("pt_imp_${key.lowercase().replace(" ", "_").replace("&", "and")}")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = customGoal,
                            onValueChange = { if (it.length <= 280) customGoal = it },
                            label = { Text(stringResource(R.string.pt_custom_goal_label)) },
                            placeholder = { Text(stringResource(R.string.pt_custom_goal_hint)) },
                            singleLine = false,
                            maxLines = 3,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CourtGold,
                                unfocusedBorderColor = BorderSubtle,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = CourtGold,
                                unfocusedLabelColor = TextSecondary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pt_custom_goal_input")
                        )
                    }
                }

                // Training Mode & Season Phase Card
                item {
                    GlassCourtCard(accentColor = BorderSubtle) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.FitnessCenter,
                                contentDescription = null,
                                tint = CourtAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.pt_train_mode_label),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TrainModeOptions.forEach { (key, labelRes) ->
                                FilterChip(
                                    selected = selectedMode == key,
                                    onClick = { selectedMode = key },
                                    label = { Text(stringResource(labelRes)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CourtAmber,
                                        selectedLabelColor = ObsidianBg,
                                        containerColor = CharcoalElevated,
                                        labelColor = TextPrimary
                                    ),
                                    modifier = Modifier.testTag("pt_mode_${key.lowercase().replace(" ", "_").replace("/", "")}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.pt_season_phase_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SeasonPhaseOptions) { (key, labelRes) ->
                                FilterChip(
                                    selected = selectedSeason == key,
                                    onClick = { selectedSeason = key },
                                    label = { Text(stringResource(labelRes)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricCyan,
                                        selectedLabelColor = ObsidianBg,
                                        containerColor = CharcoalElevated,
                                        labelColor = TextPrimary
                                    ),
                                    modifier = Modifier.testTag("pt_season_${key.lowercase().replace("-", "_")}")
                                )
                            }
                        }
                    }
                }

                // Weekly Planning Card
                item {
                    GlassCourtCard(accentColor = BorderSubtle) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.pt_schedule_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.pt_days_per_week_label, daysPerWeek),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DaysCountOptions) { count ->
                                FilterChip(
                                    selected = daysPerWeek == count,
                                    onClick = { daysPerWeek = count },
                                    label = { Text("$count") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CourtGold,
                                        selectedLabelColor = ObsidianBg,
                                        containerColor = CharcoalElevated,
                                        labelColor = TextPrimary
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.pt_duration_label, sessionMinutes),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DurationOptions) { mins ->
                                FilterChip(
                                    selected = sessionMinutes == mins,
                                    onClick = { sessionMinutes = mins },
                                    label = { Text("${mins}m") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldSuccess,
                                        selectedLabelColor = ObsidianBg,
                                        containerColor = CharcoalElevated,
                                        labelColor = TextPrimary
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.pt_training_days_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WeekdayOptions.forEach { (key, labelRes) ->
                                val picked = key in selectedDays
                                FilterChip(
                                    selected = picked,
                                    onClick = {
                                        selectedDays = if (picked && selectedDays.size > 1) {
                                            selectedDays - key
                                        } else {
                                            selectedDays + key
                                        }
                                    },
                                    label = { Text(stringResource(labelRes)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CourtGold,
                                        selectedLabelColor = ObsidianBg,
                                        containerColor = CharcoalElevated,
                                        labelColor = TextPrimary
                                    )
                                )
                            }
                        }
                    }
                }

                // Generate Button
                item {
                    GoldPrimaryButton(
                        text = stringResource(R.string.pt_generate_cta),
                        onClick = { submitPlanRequest() },
                        enabled = planState !is UiState.Loading,
                        icon = Icons.Filled.AutoAwesome,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "personal_train_generate_button"
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.pt_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                // Live Result State
                when (planState) {
                    is UiState.Loading -> {
                        item {
                            GlassCourtCard(accentColor = CourtGold.copy(alpha = 0.6f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = CourtGold,
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 3.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.pt_generating_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = if (progressChars > 0) {
                                                stringResource(R.string.streaming_chars, progressChars)
                                            } else {
                                                stringResource(R.string.connecting_gemini)
                                            },
                                            style = MaterialTheme.typography.bodySmall,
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
                                message = planState.message,
                                onRetry = { submitPlanRequest() }
                            )
                        }
                    }

                    is UiState.Success -> {
                        val plan = planState.data
                        if (plan != null) {
                            item {
                                PersonalTrainResultCard(
                                    plan = plan,
                                    isPinned = activePlanTitle == plan.title,
                                    saveStatus = saveStatus,
                                    onPinPlan = {
                                        onPinPlan(
                                            plan.toActiveWeeklyPlan(
                                                trainMode = selectedMode,
                                                inspiredBy = inspiredByPlayer
                                            )
                                        )
                                    },
                                    onLaunchCamera = onLaunchCamera
                                )
                            }
                        }
                    }
                }

                // Saved Plans History
                if (savedPrograms.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.pt_saved_plans_title, savedPrograms.size),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    items(savedPrograms.take(6), key = { it.id.ifBlank { it.title + it.createdAt?.toDate()?.time } }) { item ->
                        SavedProgramHistoryCard(
                            analysis = item,
                            isPinned = activePlanTitle == item.title,
                            onPin = {
                                item.toActiveWeeklyPlan()?.let(onPinPlan)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapshotStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CharcoalElevated
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = CourtGold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PersonalTrainResultCard(
    plan: PersonalTrainPlan,
    isPinned: Boolean,
    saveStatus: String?,
    onPinPlan: () -> Unit,
    onLaunchCamera: (mode: String, focusMove: String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCourtCard(accentColor = CourtGold) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(text = plan.seasonPhase.uppercase(), color = CourtGold)
                    if (isPinned) {
                        StatusPill(text = stringResource(R.string.active_plan_pinned_badge), color = EmeraldSuccess)
                    }
                }
                Text(
                    text = stringResource(R.string.model_label, plan.modelUsed),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = plan.title,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            GoldPrimaryButton(
                text = if (isPinned) stringResource(R.string.active_plan_pinned_badge) else stringResource(R.string.active_plan_pin_cta),
                onClick = onPinPlan,
                enabled = !isPinned,
                icon = Icons.Filled.CheckCircle,
                modifier = Modifier.fillMaxWidth(),
                testTag = "pt_pin_active_plan_button"
            )
            if (saveStatus != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (saveStatus == "OK") {
                        stringResource(R.string.report_saved_history)
                    } else {
                        stringResource(R.string.report_save_failed, saveStatus)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (saveStatus == "OK") EmeraldSuccess else CourtAmber
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.pt_data_analysis_heading),
                style = MaterialTheme.typography.titleSmall,
                color = CourtGold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = plan.dataAnalysis,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            if (plan.trainingModeNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CharcoalElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = plan.trainingModeNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        // Weekly Schedule Day Cards
        Text(
            text = stringResource(R.string.pt_weekly_schedule_heading),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        plan.weeklySchedule.forEach { dayPlan ->
            PersonalDayScheduleCard(
                dayPlan = dayPlan,
                onLaunchCamera = {
                    val camMode = when {
                        dayPlan.focus.contains("dribbl", ignoreCase = true) ||
                            dayPlan.focus.contains("handle", ignoreCase = true) -> "DRIBBLING"
                        dayPlan.focus.contains("shoot", ignoreCase = true) ||
                            dayPlan.focus.contains("shot", ignoreCase = true) ||
                            dayPlan.focus.contains("tir", ignoreCase = true) -> "SHOOTING"
                        else -> "ADVANCED_MOVE"
                    }
                    onLaunchCamera(camMode, dayPlan.focus.take(40))
                }
            )
        }

        // Milestones
        if (plan.keyMilestones.isNotEmpty()) {
            GlassCourtCard(accentColor = EmeraldSuccess.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Flag,
                        contentDescription = null,
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.pt_milestones_heading),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                plan.keyMilestones.forEach { milestone ->
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldSuccess,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = milestone,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonalDayScheduleCard(
    dayPlan: PersonalTrainDay,
    onLaunchCamera: () -> Unit
) {
    GlassCourtCard(accentColor = BorderSubtle) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusPill(text = dayPlan.day.uppercase(), color = CourtGold)
                StatusPill(text = "${dayPlan.durationMinutes} min", color = ElectricCyan)
            }
            Text(
                text = dayPlan.intensity,
                style = MaterialTheme.typography.labelMedium,
                color = CourtAmber
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = dayPlan.focus,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        dayPlan.drills.forEach { drill ->
            Row(
                modifier = Modifier.padding(vertical = 3.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = CourtGold,
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .size(14.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = drill,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onLaunchCamera) {
                Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = null,
                    tint = CourtGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.pt_track_camera_btn), color = CourtGold)
            }
        }
    }
}

@Composable
private fun SavedProgramHistoryCard(
    analysis: AiAnalysis,
    isPinned: Boolean,
    onPin: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    GlassCourtCard(
        accentColor = if (isPinned) EmeraldSuccess.copy(alpha = 0.65f) else BorderSubtle,
        onClick = { expanded = !expanded }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = analysis.title.ifBlank { stringResource(R.string.personal_train_title) },
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isPinned) {
                        StatusPill(text = stringResource(R.string.active_plan_pinned_badge), color = EmeraldSuccess)
                    }
                }
                if (analysis.focusAreas.isNotEmpty()) {
                    Text(
                        text = analysis.focusAreas.take(3).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = CourtGold
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (expanded) {
                    stringResource(R.string.collapse_review)
                } else {
                    stringResource(R.string.expand_review)
                },
                tint = TextSecondary
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                HorizontalDivider(color = BorderSubtle)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = analysis.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                if (analysis.recommendations.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    analysis.recommendations.forEach { rec ->
                        Text(
                            text = "• $rec",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onPin,
                            enabled = !isPinned,
                            modifier = Modifier.testTag("pt_pin_saved_${analysis.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = if (isPinned) EmeraldSuccess else CourtGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isPinned) {
                                    stringResource(R.string.active_plan_pinned_badge)
                                } else {
                                    stringResource(R.string.active_plan_pin_cta)
                                },
                                color = if (isPinned) EmeraldSuccess else CourtGold
                            )
                        }
                    }
                }
            }
        }
    }
}
