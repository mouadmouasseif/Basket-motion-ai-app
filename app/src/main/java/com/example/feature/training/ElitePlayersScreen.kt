package com.example.feature.training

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.designsystem.BasketMotionTopBar
import com.example.core.designsystem.BorderSubtle
import com.example.core.designsystem.CharcoalElevated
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
import com.example.domain.model.EliteDayPlan
import com.example.domain.model.ElitePlayerProfile
import com.example.domain.model.ElitePlayersCatalog
import com.example.domain.model.PlayerEra
import com.example.domain.model.SeasonPhase

private enum class EraFilter {
    ALL,
    LEGENDS,
    CURRENT_STARS
}

@Composable
fun ElitePlayersScreen(
    onTrainLikePlayer: (player: ElitePlayerProfile) -> Unit,
    onLaunchVision: (mode: String, focusMove: String) -> Unit,
    onBack: () -> Unit
) {
    var selectedEra by remember { mutableStateOf(EraFilter.ALL) }
    val filteredPlayers = remember(selectedEra) {
        when (selectedEra) {
            EraFilter.ALL -> ElitePlayersCatalog.players
            EraFilter.LEGENDS -> ElitePlayersCatalog.players.filter { it.era == PlayerEra.LEGEND }
            EraFilter.CURRENT_STARS -> ElitePlayersCatalog.players.filter { it.era == PlayerEra.CURRENT_STAR }
        }
    }
    var selectedPlayerId by remember { mutableStateOf(ElitePlayersCatalog.players.first().id) }
    var selectedSeason by remember { mutableStateOf(SeasonPhase.OFF_SEASON) }

    val activePlayer = remember(selectedPlayerId, filteredPlayers) {
        filteredPlayers.firstOrNull { it.id == selectedPlayerId } ?: filteredPlayers.first()
    }
    val activeSchedule = remember(activePlayer, selectedSeason) {
        when (selectedSeason) {
            SeasonPhase.OFF_SEASON -> activePlayer.offSeasonPlan
            SeasonPhase.IN_SEASON -> activePlayer.inSeasonPlan
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            BasketMotionTopBar(
                title = stringResource(R.string.elite_players_title),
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
                // Header
                item {
                    Column {
                        StatusPill(
                            text = stringResource(R.string.elite_badge),
                            color = CourtAmber
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.elite_heading),
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.elite_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }

                // Era Filter Chips (All / Legends / Current Stars)
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedEra == EraFilter.ALL,
                                onClick = { selectedEra = EraFilter.ALL },
                                label = { Text(stringResource(R.string.elite_filter_all)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CourtGold,
                                    selectedLabelColor = ObsidianBg,
                                    containerColor = CharcoalElevated,
                                    labelColor = TextPrimary
                                ),
                                modifier = Modifier.testTag("elite_era_all")
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedEra == EraFilter.LEGENDS,
                                onClick = {
                                    selectedEra = EraFilter.LEGENDS
                                    val firstLegend = ElitePlayersCatalog.players.firstOrNull { it.era == PlayerEra.LEGEND }
                                    if (firstLegend != null) selectedPlayerId = firstLegend.id
                                },
                                label = { Text(stringResource(R.string.elite_filter_legends)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CourtAmber,
                                    selectedLabelColor = ObsidianBg,
                                    containerColor = CharcoalElevated,
                                    labelColor = TextPrimary
                                ),
                                modifier = Modifier.testTag("elite_era_legends")
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedEra == EraFilter.CURRENT_STARS,
                                onClick = {
                                    selectedEra = EraFilter.CURRENT_STARS
                                    val firstStar = ElitePlayersCatalog.players.firstOrNull { it.era == PlayerEra.CURRENT_STAR }
                                    if (firstStar != null) selectedPlayerId = firstStar.id
                                },
                                label = { Text(stringResource(R.string.elite_filter_current)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan,
                                    selectedLabelColor = ObsidianBg,
                                    containerColor = CharcoalElevated,
                                    labelColor = TextPrimary
                                ),
                                modifier = Modifier.testTag("elite_era_current")
                            )
                        }
                    }
                }

                // Superstar & Legend Selector Chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredPlayers, key = { it.id }) { player ->
                            val isSelected = player.id == activePlayer.id
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedPlayerId = player.id },
                                label = {
                                    Text(
                                        text = player.name.substringAfterLast(" "),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEvents,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CourtGold,
                                    selectedLabelColor = ObsidianBg,
                                    selectedLeadingIconColor = ObsidianBg,
                                    containerColor = CharcoalElevated,
                                    labelColor = TextPrimary
                                ),
                                modifier = Modifier.testTag("elite_chip_${player.id}")
                            )
                        }
                    }
                }

                // Active Player Hero Card + Reference Stats
                item {
                    GlassCourtCard(accentColor = CourtGold.copy(alpha = 0.7f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(CourtGold.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SportsBasketball,
                                    contentDescription = activePlayer.name,
                                    tint = CourtGold,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(
                                        text = if (activePlayer.era == PlayerEra.LEGEND) {
                                            stringResource(R.string.elite_legend_badge)
                                        } else {
                                            stringResource(R.string.elite_current_badge)
                                        },
                                        color = if (activePlayer.era == PlayerEra.LEGEND) CourtGold else ElectricCyan
                                    )
                                    StatusPill(text = activePlayer.position, color = CourtAmber)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = activePlayer.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${activePlayer.team} • ${activePlayer.archetype}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = activePlayer.bioSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.elite_stats_label, activePlayer.stats.referenceLabel),
                            style = MaterialTheme.typography.labelSmall,
                            color = CourtGold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EliteStatBadge("PPG", activePlayer.stats.ppg, Modifier.weight(1f))
                            EliteStatBadge("APG", activePlayer.stats.apg, Modifier.weight(1f))
                            EliteStatBadge("RPG", activePlayer.stats.rpg, Modifier.weight(1f))
                            EliteStatBadge("FG%", activePlayer.stats.fgPct, Modifier.weight(1f))
                            EliteStatBadge("3P%", activePlayer.stats.threePtPct, Modifier.weight(1f))
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        GoldPrimaryButton(
                            text = stringResource(R.string.elite_train_like_cta, activePlayer.name.substringBefore(" ")),
                            onClick = { onTrainLikePlayer(activePlayer) },
                            icon = Icons.Filled.AutoAwesome,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "elite_train_like_${activePlayer.id}"
                        )
                    }
                }

                // Off-Season / In-Season Toggle
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.elite_planning_heading),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilterChip(
                                selected = selectedSeason == SeasonPhase.OFF_SEASON,
                                onClick = { selectedSeason = SeasonPhase.OFF_SEASON },
                                label = { Text(stringResource(R.string.season_off_season)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CourtGold,
                                    selectedLabelColor = ObsidianBg,
                                    containerColor = CharcoalElevated,
                                    labelColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("elite_season_off")
                            )
                            FilterChip(
                                selected = selectedSeason == SeasonPhase.IN_SEASON,
                                onClick = { selectedSeason = SeasonPhase.IN_SEASON },
                                label = { Text(stringResource(R.string.season_in_season)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan,
                                    selectedLabelColor = ObsidianBg,
                                    containerColor = CharcoalElevated,
                                    labelColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("elite_season_in")
                            )
                        }
                        Text(
                            text = stringResource(R.string.elite_benchmark_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                // Schedule Day Cards
                items(activeSchedule, key = { "${activePlayer.id}_${selectedSeason.name}_${it.day}" }) { dayPlan ->
                    EliteDayScheduleCard(
                        dayPlan = dayPlan,
                        onLaunchVision = { onLaunchVision(dayPlan.visionMode, activePlayer.archetype) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EliteStatBadge(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = CharcoalElevated
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = CourtGold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EliteDayScheduleCard(
    dayPlan: EliteDayPlan,
    onLaunchVision: () -> Unit
) {
    val intensityColor = when {
        dayPlan.intensity.contains("Very", ignoreCase = true) -> CourtAmber
        dayPlan.intensity.contains("High", ignoreCase = true) -> CourtGold
        dayPlan.intensity.contains("Low", ignoreCase = true) -> EmeraldSuccess
        else -> ElectricCyan
    }
    GlassCourtCard(accentColor = BorderSubtle) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(text = dayPlan.day.uppercase(), color = CourtGold)
                StatusPill(text = "${dayPlan.durationMinutes} min", color = ElectricCyan)
            }
            StatusPill(text = dayPlan.intensity, color = intensityColor)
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
            TextButton(onClick = onLaunchVision) {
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
