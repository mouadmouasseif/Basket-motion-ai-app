package com.example.feature.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.designsystem.BasketMotionTopBar
import com.example.core.designsystem.BorderSubtle
import com.example.core.designsystem.CharcoalElevated
import com.example.core.designsystem.CourtAmber
import com.example.core.designsystem.CourtGold
import com.example.core.designsystem.ElectricCyan
import com.example.core.designsystem.EmeraldSuccess
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCourtCard
import com.example.core.designsystem.ObsidianBg
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.TelemetryStatCard
import com.example.core.designsystem.TextPrimary
import com.example.core.ai.RecordedSessionReplay
import com.example.core.database.ActiveWeeklyPlan
import com.example.core.designsystem.TextSecondary
import com.example.core.export.ExportPdfDialog
import com.example.core.export.buildTrainingReportData
import com.example.domain.model.PlayerProfile
import com.example.domain.model.TrainingSession

private enum class StatsModuleFilter(val moduleKey: String?, val labelRes: Int) {
    ALL(null, R.string.stats_filter_all),
    SHOOTING("SHOOTING", R.string.stats_filter_shooting),
    DRIBBLING("DRIBBLING", R.string.stats_filter_dribbling),
    ADVANCED_MOVE("ADVANCED_MOVE", R.string.stats_filter_moves)
}

@Composable
fun StatisticsScreen(
    sessions: List<TrainingSession>,
    profile: PlayerProfile? = null,
    activePlan: ActiveWeeklyPlan? = null,
    recordedSessionIds: Set<String> = emptySet(),
    recordedReplays: List<RecordedSessionReplay> = emptyList(),
    onOpenFrameScrubber: (String) -> Unit = {},
    onBack: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf(StatsModuleFilter.ALL) }
    var showExportDialog by remember { mutableStateOf(false) }

    val filtered = remember(sessions, selectedFilter) {
        val key = selectedFilter.moduleKey
        if (key == null) sessions else sessions.filter { it.moduleType == key }
    }

    val totalMinutes = (filtered.sumOf { it.durationSeconds } / 60L).toInt()
    val totalReps = filtered.sumOf { it.repetitions }
    val bestScore = filtered.maxOfOrNull { it.overallScore.toInt() } ?: 0
    val avgScore = filtered.map { it.overallScore.toInt() }.average().takeIf { !it.isNaN() }?.toInt() ?: 0
    val orderedForChart = filtered.take(10).reversed()

    val avgBalance = remember(filtered) { filtered.avgLong { it.balanceScore } }
    val avgKnees = remember(filtered) { filtered.avgLong { it.kneeScore } }
    val avgElbow = remember(filtered) { filtered.avgLong { it.elbowScore } }
    val avgRelease = remember(filtered) { filtered.avgLong { it.releaseScore } }
    val avgFollow = remember(filtered) { filtered.avgLong { it.followThroughScore } }
    val filterDisplayLabel = stringResource(selectedFilter.labelRes)
    val heatmapData = remember(filtered, recordedReplays, selectedFilter) {
        val matchingReplays = if (selectedFilter.moduleKey == null) {
            recordedReplays
        } else {
            recordedReplays.filter { it.moduleType == selectedFilter.moduleKey }
        }
        computeBiomechanicsHeatmapData(filtered, matchingReplays)
    }

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            BasketMotionTopBar(
                title = stringResource(R.string.stats_title),
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = { showExportDialog = true },
                        modifier = Modifier.testTag("stats_export_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = stringResource(R.string.pdf_export_button),
                            tint = CourtGold
                        )
                    }
                }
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
            // Module Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StatsModuleFilter.entries) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(stringResource(filter.labelRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CourtGold,
                                selectedLabelColor = ObsidianBg,
                                containerColor = CharcoalElevated,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.testTag("stats_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TelemetryStatCard(
                        label = stringResource(R.string.stats_training_time),
                        value = "${totalMinutes}m",
                        icon = Icons.Filled.Timer,
                        accent = ElectricCyan,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatCard(
                        label = stringResource(R.string.stats_total_reps),
                        value = "$totalReps",
                        icon = Icons.Filled.FitnessCenter,
                        accent = CourtGold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TelemetryStatCard(
                        label = stringResource(R.string.stats_personal_best),
                        value = "$bestScore",
                        icon = Icons.Filled.EmojiEvents,
                        accent = EmeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatCard(
                        label = stringResource(R.string.stats_average_score),
                        value = "$avgScore",
                        icon = Icons.Filled.Assessment,
                        accent = CourtAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 5 Biomechanics Sub-Scores Breakdown Card
            item {
                GlassCourtCard(
                    accentColor = ElectricCyan.copy(alpha = 0.45f),
                    modifier = Modifier.testTag("stats_biomechanics_card")
                ) {
                    Text(
                        text = stringResource(R.string.stats_biomechanics_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    if (filtered.isEmpty()) {
                        Text(
                            text = stringResource(R.string.stats_biomechanics_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.stats_biomechanics_subtitle, filtered.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        BiomechanicMetricRow(stringResource(R.string.ring_balance), avgBalance, CourtGold)
                        BiomechanicMetricRow(stringResource(R.string.ring_knees), avgKnees, ElectricCyan)
                        BiomechanicMetricRow(stringResource(R.string.ring_elbow), avgElbow, CourtAmber)
                        BiomechanicMetricRow(stringResource(R.string.ring_release), avgRelease, EmeraldSuccess)
                        BiomechanicMetricRow(stringResource(R.string.ring_follow), avgFollow, CourtGold)
                    }
                }
            }

            // Visual Biomechanics Joint Stress Heatmap & Shooting Arc Trajectories
            item {
                BiomechanicsHeatmapCard(heatmapData = heatmapData)
            }

            item {
                GlassCourtCard(accentColor = CourtGold.copy(alpha = 0.4f)) {
                    Text(
                        text = stringResource(R.string.stats_evolution_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (orderedForChart.isEmpty()) {
                        Text(
                            text = stringResource(R.string.stats_evolution_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    } else {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        ) {
                            val w = size.width
                            val h = size.height
                            for (pct in listOf(0.25f, 0.5f, 0.75f)) {
                                drawLine(
                                    color = CharcoalElevated,
                                    start = Offset(0f, h * pct),
                                    end = Offset(w, h * pct),
                                    strokeWidth = 2f
                                )
                            }
                            val count = orderedForChart.size
                            val stepX = if (count > 1) w / (count - 1).toFloat() else w
                            val path = Path()
                            orderedForChart.forEachIndexed { idx, s ->
                                val x = if (count == 1) w / 2f else idx * stepX
                                val y = h - ((s.overallScore.coerceIn(0L, 100L) / 100f) * (h - 24f)) - 12f
                                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            if (count > 1) {
                                drawPath(
                                    path = path,
                                    color = CourtGold,
                                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                                )
                            }
                            orderedForChart.forEachIndexed { idx, s ->
                                val x = if (count == 1) w / 2f else idx * stepX
                                val y = h - ((s.overallScore.coerceIn(0L, 100L) / 100f) * (h - 24f)) - 12f
                                drawCircle(color = ElectricCyan, radius = 9f, center = Offset(x, y))
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.stats_history_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.Assessment,
                        title = stringResource(R.string.stats_empty_title),
                        subtitle = stringResource(R.string.stats_empty_desc)
                    )
                }
            } else {
                items(filtered, key = { it.id }) { s ->
                    val hasReplay = s.id in recordedSessionIds
                    GlassCourtCard(
                        accentColor = if (hasReplay) ElectricCyan.copy(alpha = 0.5f) else BorderSubtle,
                        onClick = if (hasReplay) ({ onOpenFrameScrubber(s.id) }) else null,
                        modifier = Modifier.testTag("stats_session_card_${s.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${s.moveName} • ${s.moduleType}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    "${s.repetitions} reps • ${s.durationSeconds}s",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            StatusPill(
                                text = "${s.overallScore}/100",
                                color = if (s.overallScore >= 80) EmeraldSuccess else CourtGold
                            )
                        }
                        if (hasReplay) {
                            Spacer(modifier = Modifier.height(6.dp))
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

    if (showExportDialog) {
        val report = remember(profile, filtered, activePlan, filterDisplayLabel) {
            buildTrainingReportData(
                profile = profile,
                sessions = filtered,
                activePlan = activePlan,
                filterLabel = filterDisplayLabel
            )
        }
        ExportPdfDialog(
            report = report,
            onDismiss = { showExportDialog = false }
        )
    }
}

@Composable
private fun BiomechanicMetricRow(
    label: String,
    score: Int,
    accent: Color
) {
    Column(modifier = Modifier.padding(vertical = 5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            Text(
                text = "$score/100",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (score.coerceIn(0, 100) / 100f) },
            color = accent,
            trackColor = CharcoalElevated,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

private fun List<TrainingSession>.avgLong(selector: (TrainingSession) -> Long): Int {
    if (isEmpty()) return 0
    return map { selector(it).coerceIn(0L, 100L) }.average().toInt()
}
