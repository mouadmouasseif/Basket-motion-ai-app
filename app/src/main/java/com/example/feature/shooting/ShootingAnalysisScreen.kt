package com.example.feature.shooting

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.SportsBasketball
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
import com.example.core.designsystem.CourtAmber
import com.example.core.designsystem.CourtGold
import com.example.core.designsystem.ElectricCyan
import com.example.core.designsystem.EmeraldSuccess
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCourtCard
import com.example.core.designsystem.GoldPrimaryButton
import com.example.core.designsystem.ObsidianBg
import com.example.core.designsystem.ScoreRing
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.TextPrimary
import com.example.core.designsystem.TextSecondary
import com.example.domain.model.TrainingSession

@Composable
fun ShootingAnalysisScreen(
    sessions: List<TrainingSession>,
    recordedSessionIds: Set<String> = emptySet(),
    onStartLiveShooting: () -> Unit,
    onOpenShootingCoach: () -> Unit,
    onOpenFrameScrubber: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val shootingSessions = sessions.filter { it.moduleType == "SHOOTING" }
    val latest = shootingSessions.firstOrNull()

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            BasketMotionTopBar(
                title = stringResource(R.string.shooting_analysis),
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
                GlassCourtCard(accentColor = CourtGold.copy(alpha = 0.45f)) {
                    Text(
                        text = stringResource(R.string.shooting_eval_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.shooting_eval_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    GoldPrimaryButton(
                        text = stringResource(R.string.shooting_start_camera),
                        onClick = onStartLiveShooting,
                        icon = Icons.Filled.CameraAlt,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "shooting_start_camera_button"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenShootingCoach,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("shooting_open_ai_coach_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = CourtGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.generate_shooting_feedback),
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onOpenFrameScrubber(latest?.id.orEmpty()) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("shooting_open_frame_scrubber_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SlowMotionVideo,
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

            if (latest != null) {
                item {
                    GlassCourtCard(accentColor = BorderSubtle) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.shooting_latest_breakdown), style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            StatusPill(text = "${latest.overallScore}/100", color = CourtGold)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ScoreRing(latest.balanceScore.toInt(), stringResource(R.string.ring_balance), size = 72.dp, accent = ElectricCyan)
                            ScoreRing(latest.kneeScore.toInt(), stringResource(R.string.ring_knees), size = 72.dp, accent = EmeraldSuccess)
                            ScoreRing(latest.elbowScore.toInt(), stringResource(R.string.ring_elbow), size = 72.dp, accent = CourtGold)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ScoreRing(latest.releaseScore.toInt(), stringResource(R.string.ring_release), size = 72.dp, accent = CourtAmber)
                            ScoreRing(latest.followThroughScore.toInt(), stringResource(R.string.ring_follow), size = 72.dp, accent = EmeraldSuccess)
                        }
                        if (latest.improvements.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(stringResource(R.string.shooting_key_adjustments), style = MaterialTheme.typography.labelLarge, color = CourtGold)
                            latest.improvements.forEach { tip ->
                                Text("• $tip", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.shooting_history_title, shootingSessions.size),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }

            if (shootingSessions.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.SportsBasketball,
                        title = stringResource(R.string.shooting_empty_title),
                        subtitle = stringResource(R.string.shooting_empty_desc),
                        actionLabel = stringResource(R.string.shooting_empty_action),
                        onAction = onStartLiveShooting
                    )
                }
            } else {
                items(shootingSessions, key = { it.id }) { session ->
                    val hasReplay = session.id in recordedSessionIds
                    GlassCourtCard(
                        accentColor = if (hasReplay) ElectricCyan.copy(alpha = 0.5f) else BorderSubtle,
                        onClick = if (hasReplay) ({ onOpenFrameScrubber(session.id) }) else null,
                        modifier = Modifier.testTag("shooting_session_card_${session.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(session.moveName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    stringResource(R.string.shots_duration_format, session.repetitions.toInt(), session.durationSeconds.toInt()),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            StatusPill(text = "${session.overallScore}/100", color = CourtGold)
                        }
                        if (session.feedbackSummary.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(session.feedbackSummary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        if (hasReplay) {
                            Spacer(modifier = Modifier.height(8.dp))
                            StatusPill(
                                text = stringResource(R.string.scrubber_replay_badge),
                                color = ElectricCyan
                            )
                        }
                    }
                }
            }
        }
    }
}
