package com.example.feature.moves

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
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
import com.example.core.designsystem.GlassCourtCard
import com.example.core.designsystem.ObsidianBg
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.TextPrimary
import com.example.core.designsystem.TextSecondary
import com.example.domain.model.BasketMotionCatalog

@Composable
fun AdvancedMovesScreen(
    onPracticeMoveInCamera: (String) -> Unit,
    onOpenMoveAiCoach: (String) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            BasketMotionTopBar(
                title = stringResource(R.string.advanced_moves),
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCourtCard(accentColor = CourtGold.copy(alpha = 0.45f)) {
                    Text(
                        text = stringResource(R.string.moves_subtitle_header),
                        style = MaterialTheme.typography.titleMedium,
                        color = CourtGold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.moves_subtitle_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onOpenMoveAiCoach("Crossover") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("moves_open_ai_coach_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = CourtGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.moves_open_ai_coach), color = TextPrimary)
                    }
                }
            }

            items(BasketMotionCatalog.advancedMoves, key = { it.id }) { move ->
                GlassCourtCard(accentColor = BorderSubtle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(text = move.category, color = ElectricCyan)
                        StatusPill(text = move.difficulty, color = CourtAmber)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(move.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(move.biomechanicalCue, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    move.detectionCriteria.forEach { criterion ->
                        Text("✓ $criterion", style = MaterialTheme.typography.labelSmall, color = CourtGold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onPracticeMoveInCamera(move.name) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CourtGold,
                                contentColor = ObsidianBg
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.moves_train_cta, move.name, move.targetReps),
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = { onOpenMoveAiCoach(move.name) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("moves_ai_coach_${move.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = stringResource(R.string.moves_ai_feedback_btn),
                                tint = CourtGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
