package com.example.feature.dribbling

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.designsystem.BasketMotionTopBar
import com.example.core.designsystem.BorderSubtle
import com.example.core.designsystem.CourtGold
import com.example.core.designsystem.ElectricCyan
import com.example.core.designsystem.EmeraldSuccess
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCourtCard
import com.example.core.designsystem.GoldPrimaryButton
import com.example.core.designsystem.ObsidianBg
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.TextPrimary
import com.example.core.designsystem.TextSecondary
import com.example.domain.model.TrainingSession

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DribblingAnalysisScreen(
    sessions: List<TrainingSession>,
    recordedSessionIds: Set<String> = emptySet(),
    onStartLiveDribbling: () -> Unit,
    onOpenDribblingCoach: () -> Unit,
    onOpenFrameScrubber: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val dribblingSessions = sessions.filter { it.moduleType == "DRIBBLING" }
    val signatureResIds = listOf(
        R.string.dribble_right_hand,
        R.string.dribble_left_hand,
        R.string.dribble_alternating,
        R.string.dribble_low,
        R.string.dribble_high,
        R.string.dribble_crossover,
        R.string.dribble_between_legs,
        R.string.dribble_behind_back
    )

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            BasketMotionTopBar(
                title = stringResource(R.string.dribbling_analysis),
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
            item {
                GlassCourtCard(accentColor = ElectricCyan.copy(alpha = 0.45f)) {
                    Text(
                        text = stringResource(R.string.dribbling_eval_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.dribbling_eval_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        signatureResIds.forEach { resId ->
                            StatusPill(text = stringResource(resId), color = ElectricCyan)
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    GoldPrimaryButton(
                        text = stringResource(R.string.dribbling_start_camera),
                        onClick = onStartLiveDribbling,
                        icon = Icons.Filled.CameraAlt,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "dribbling_start_camera_button"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenDribblingCoach,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dribbling_open_ai_coach_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = CourtGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.dribbling_coach_cta),
                            color = TextPrimary
                        )
                    }
                    val firstReplayId = dribblingSessions.firstOrNull { it.id in recordedSessionIds }?.id
                    if (firstReplayId != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onOpenFrameScrubber(firstReplayId) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("dribbling_open_scrubber_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Speed,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.scrubber_open_studio_cta),
                                color = ElectricCyan
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.dribbling_history_title, dribblingSessions.size),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }

            if (dribblingSessions.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.Speed,
                        title = stringResource(R.string.dribbling_empty_title),
                        subtitle = stringResource(R.string.dribbling_empty_desc),
                        actionLabel = stringResource(R.string.dribbling_empty_action),
                        onAction = onStartLiveDribbling
                    )
                }
            } else {
                items(dribblingSessions, key = { it.id }) { session ->
                    GlassCourtCard(accentColor = BorderSubtle) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(session.moveName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    stringResource(R.string.reps_duration_format, session.repetitions.toInt(), session.durationSeconds.toInt()),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            StatusPill(
                                text = "${session.overallScore}/100",
                                color = if (session.overallScore >= 80) EmeraldSuccess else CourtGold
                            )
                        }
                        if (session.feedbackSummary.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(session.feedbackSummary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
