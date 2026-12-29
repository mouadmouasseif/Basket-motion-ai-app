package com.example.feature.training

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.core.designsystem.GlassCourtCard
import com.example.core.designsystem.GoldPrimaryButton
import com.example.core.designsystem.ObsidianBg
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.TextPrimary
import com.example.core.designsystem.TextSecondary
import com.example.domain.model.BasketMotionCatalog
import com.example.domain.model.ExerciseHistory

@Composable
fun TrainingDashboardScreen(
    onOpenCamera: () -> Unit,
    onOpenPersonalTrain: () -> Unit,
    onOpenElitePlayers: () -> Unit,
    onOpenShooting: () -> Unit,
    onOpenDribbling: () -> Unit,
    onOpenMoves: () -> Unit,
    onOpenPrograms: () -> Unit,
    onOpenStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cards = listOf(
        TrainingHubItem(
            title = stringResource(R.string.personal_train_title),
            subtitle = stringResource(R.string.personal_train_card_desc),
            badge = stringResource(R.string.personal_train_card_badge),
            accent = CourtGold,
            icon = Icons.Filled.AutoAwesome,
            testTag = "training_card_personal",
            onClick = onOpenPersonalTrain
        ),
        TrainingHubItem(
            title = stringResource(R.string.elite_players_title),
            subtitle = stringResource(R.string.elite_players_card_desc),
            badge = stringResource(R.string.elite_players_card_badge),
            accent = CourtAmber,
            icon = Icons.Filled.EmojiEvents,
            testTag = "training_card_elite",
            onClick = onOpenElitePlayers
        ),
        TrainingHubItem(
            title = stringResource(R.string.shooting_analysis),
            subtitle = stringResource(R.string.training_shooting_card_desc),
            badge = "6 METRICS",
            accent = CourtGold,
            icon = Icons.Filled.SportsBasketball,
            testTag = "training_card_shooting",
            onClick = onOpenShooting
        ),
        TrainingHubItem(
            title = stringResource(R.string.dribbling_analysis),
            subtitle = stringResource(R.string.training_dribbling_card_desc),
            badge = "8 SIGNATURES",
            accent = ElectricCyan,
            icon = Icons.Filled.Speed,
            testTag = "training_card_dribbling",
            onClick = onOpenDribbling
        ),
        TrainingHubItem(
            title = stringResource(R.string.advanced_moves),
            subtitle = stringResource(R.string.training_moves_card_desc),
            badge = "9 MOVES",
            accent = CourtAmber,
            icon = Icons.AutoMirrored.Filled.DirectionsRun,
            testTag = "training_card_moves",
            onClick = onOpenMoves
        ),
        TrainingHubItem(
            title = stringResource(R.string.training_programs),
            subtitle = stringResource(R.string.training_programs_card_desc),
            badge = "4 TIERS",
            accent = EmeraldSuccess,
            icon = Icons.Filled.FitnessCenter,
            testTag = "training_card_programs",
            onClick = onOpenPrograms
        ),
        TrainingHubItem(
            title = stringResource(R.string.stats_title),
            subtitle = stringResource(R.string.training_stats_card_desc),
            badge = "ANALYTICS",
            accent = CourtGold,
            icon = Icons.Filled.Assessment,
            testTag = "training_card_stats",
            onClick = onOpenStats
        )
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.training_hub_title),
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.training_hub_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        item {
            GoldPrimaryButton(
                text = stringResource(R.string.training_launch_camera_cta),
                onClick = onOpenCamera,
                icon = Icons.Filled.CameraAlt,
                modifier = Modifier.fillMaxWidth(),
                testTag = "training_launch_camera_button"
            )
        }

        items(cards, key = { it.testTag }) { card ->
            GlassCourtCard(
                modifier = Modifier.testTag(card.testTag),
                accentColor = card.accent.copy(alpha = 0.45f),
                onClick = card.onClick
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(card.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(card.icon, contentDescription = card.title, tint = card.accent)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill(text = card.badge, color = card.accent)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(card.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(card.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = TextSecondary
                    )
                }
            }
        }
    }
}

private data class TrainingHubItem(
    val title: String,
    val subtitle: String,
    val badge: String,
    val accent: Color,
    val icon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun TrainingProgramsScreen(
    completedHistory: List<ExerciseHistory>,
    onBack: () -> Unit,
    onCompleteDrill: (
        programId: String,
        programTitle: String,
        category: String,
        difficulty: String,
        drillTitle: String,
        durationMinutes: Int
    ) -> Unit,
    onLaunchVision: (String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedDifficulty by remember { mutableStateOf("All") }
    val completedKeys = remember(completedHistory) {
        completedHistory.map { "${it.programId}:${it.drillTitle}" }.toSet()
    }

    val filtered = remember(selectedCategory, selectedDifficulty) {
        BasketMotionCatalog.trainingPrograms.filter { p ->
            (selectedCategory == "All" || p.category == selectedCategory) &&
                (selectedDifficulty == "All" || p.difficulty == selectedDifficulty)
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            BasketMotionTopBar(
                title = stringResource(R.string.training_programs),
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
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BasketMotionCatalog.programDifficulties) { tier ->
                        FilterChip(
                            selected = selectedDifficulty == tier,
                            onClick = { selectedDifficulty = tier },
                            label = { Text(tier) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CourtGold,
                                selectedLabelColor = ObsidianBg
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BasketMotionCatalog.programCategories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = ObsidianBg
                            )
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { program ->
                GlassCourtCard(accentColor = BorderSubtle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(text = "${program.difficulty} • ${program.category}", color = CourtGold)
                        Text(
                            text = "${program.durationMinutes} min",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(program.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(program.objective, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(modifier = Modifier.height(12.dp))

                    program.drills.forEach { drill ->
                        val isDone = "${program.id}:${drill.title}" in completedKeys
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onCompleteDrill(
                                        program.id,
                                        program.title,
                                        program.category,
                                        program.difficulty,
                                        drill.title,
                                        drill.durationMinutes
                                    )
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = if (isDone) {
                                    stringResource(R.string.programs_completed_desc)
                                } else {
                                    stringResource(R.string.programs_mark_complete_desc)
                                },
                                tint = if (isDone) EmeraldSuccess else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.programs_drill_meta, drill.title, drill.targetReps, drill.durationMinutes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = stringResource(R.string.programs_drill_desc, drill.description, drill.objective),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { onLaunchVision(program.category) }) {
                            Text(stringResource(R.string.programs_track_camera), color = CourtGold)
                        }
                    }
                }
            }
        }
    }
}
