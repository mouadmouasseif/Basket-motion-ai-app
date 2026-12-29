package com.example.feature.coach

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.UiState
import com.example.core.designsystem.BorderSubtle
import com.example.core.designsystem.CharcoalCard
import com.example.core.designsystem.CharcoalElevated
import com.example.core.designsystem.CourtGold
import com.example.core.designsystem.ElectricCyan
import com.example.core.designsystem.ErrorBanner
import com.example.core.designsystem.GlassCourtCard
import com.example.core.designsystem.ObsidianBg
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.TextPrimary
import com.example.core.designsystem.TextSecondary
import com.example.data.repository.GeneratedTrainingPlan
import com.example.domain.model.PlayerProfile
import com.example.domain.model.TrainingSession

@Composable
fun AiCoachScreen(
    messages: List<CoachChatMessage>,
    chatState: UiState<String>,
    streamingDraft: String,
    planState: UiState<GeneratedTrainingPlan?>,
    profile: PlayerProfile?,
    sessions: List<TrainingSession>,
    languageCode: String,
    onSendQuestion: (String) -> Unit,
    onGeneratePlan: (String?) -> Unit,
    onOpenShootingCoach: () -> Unit,
    onOpenDribblingCoach: () -> Unit,
    onOpenMovesCoach: () -> Unit,
    modifier: Modifier = Modifier
) {
    var input by remember { mutableStateOf("") }
    val quickPrompts = listOf(
        "Fix my jump shot elbow alignment",
        "7-day weak-hand dribbling plan",
        "Analyze my latest session stats",
        "Best drills for ${profile?.position ?: "PG"} footwork"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(CharcoalCard)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_coach_banner),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(0.45f)
                    )
                    Column(modifier = Modifier.padding(16.dp)) {
                        StatusPill(text = "GEMINI COACH ENGINE", color = ElectricCyan)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.ai_coach_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Grounded in your ${profile?.position ?: "PG"} profile & ${sessions.size} tracked sessions.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onGeneratePlan(null) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CourtGold,
                                    contentColor = ObsidianBg
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("coach_generate_plan_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.generate_program))
                            }
                            OutlinedButton(
                                onClick = {
                                    onSendQuestion("Analyze my latest training session metrics and tell me the #1 mechanical adjustment to make next.")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.analyze_last_session), color = ElectricCyan)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenShootingCoach,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("coach_open_shooting_coach_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = CourtGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.open_shooting_coach), color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenDribblingCoach,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("coach_open_dribbling_coach_button")
                            ) {
                                Text(stringResource(R.string.open_dribbling_coach), color = TextPrimary, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenMovesCoach,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("coach_open_moves_coach_button")
                            ) {
                                Text(stringResource(R.string.open_moves_coach), color = TextPrimary, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Structured JSON Plan Card
            when (planState) {
                is UiState.Loading -> {
                    item {
                        GlassCourtCard(accentColor = CourtGold.copy(alpha = 0.5f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = CourtGold, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Generating structured training program…", color = TextPrimary)
                            }
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        ErrorBanner(message = planState.message, onRetry = { onGeneratePlan(null) })
                    }
                }

                is UiState.Success -> {
                    val plan = planState.data
                    if (plan != null) {
                        item {
                            GlassCourtCard(accentColor = CourtGold.copy(alpha = 0.6f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    StatusPill(text = "SAVED PLAN", color = CourtGold)
                                    Text(plan.modelUsed, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(plan.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(plan.summary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Focus Areas", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                                plan.focusAreas.forEach { area ->
                                    Text("• $area", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Prescribed Drills", style = MaterialTheme.typography.labelLarge, color = CourtGold)
                                plan.recommendations.forEachIndexed { i, rec ->
                                    Text("${i + 1}. $rec", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // Quick prompts
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickPrompts) { prompt ->
                        AssistChip(
                            onClick = { onSendQuestion(prompt) },
                            label = { Text(prompt, color = TextPrimary) }
                        )
                    }
                }
            }

            // Conversation messages
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isFromUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (msg.isFromUser) CourtGold else CharcoalElevated,
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (msg.isFromUser) ObsidianBg else TextPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (streamingDraft.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CharcoalElevated,
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        Text(
                            text = streamingDraft,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            } else if (chatState is UiState.Loading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = ElectricCyan, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Coach is analyzing telemetry…", color = TextSecondary)
                    }
                }
            } else if (chatState is UiState.Error) {
                item {
                    ErrorBanner(message = chatState.message)
                }
            }
        }

        // Bottom input bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalCard)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(stringResource(R.string.coach_placeholder)) },
                maxLines = 3,
                modifier = Modifier
                    .weight(1f)
                    .testTag("coach_question_input")
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    val q = input
                    input = ""
                    onSendQuestion(q)
                },
                enabled = input.isNotBlank() && chatState !is UiState.Loading,
                modifier = Modifier
                    .size(48.dp)
                    .background(CourtGold, RoundedCornerShape(12.dp))
                    .testTag("coach_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = ObsidianBg)
            }
        }
    }
}
