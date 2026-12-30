package com.example.feature.dashboard

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.UiState
import com.example.core.database.ActiveWeeklyPlan
import com.example.core.designsystem.BorderSubtle
import com.example.core.designsystem.CharcoalCard
import com.example.core.designsystem.CharcoalElevated
import com.example.core.designsystem.CourtAmber
import com.example.core.designsystem.CourtGold
import com.example.core.designsystem.ElectricCyan
import com.example.core.designsystem.EmeraldSuccess
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.ErrorBanner
import com.example.core.designsystem.GlassCourtCard
import com.example.core.designsystem.GoldPrimaryButton
import com.example.core.designsystem.ObsidianBg
import com.example.core.designsystem.RestTimerWidget
import com.example.core.designsystem.ScoreRing
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.TelemetryStatCard
import com.example.core.designsystem.TextPrimary
import com.example.core.designsystem.TextSecondary
import com.example.core.export.ExportPdfDialog
import com.example.core.export.buildTrainingReportData
import com.example.core.notifications.formatReminderTime

@Composable
fun HomeDashboardScreen(
    state: UiState<DashboardBundle>,
    activePlan: ActiveWeeklyPlan?,
    workoutReminderEnabled: Boolean = false,
    workoutReminderHour: Int = 18,
    workoutReminderMinute: Int = 0,
    restTimerSeconds: Int = 60,
    hapticsEnabled: Boolean = true,
    audioCuesEnabled: Boolean = true,
    onSelectRestTimerSeconds: (Int) -> Unit = {},
    onTogglePlanDay: (Int) -> Unit,
    onResetPlanWeek: () -> Unit,
    onClearActivePlan: () -> Unit,
    onOpenVision: () -> Unit,
    onOpenVisionFocus: (mode: String, focusMove: String) -> Unit,
    onOpenPersonalTrain: () -> Unit,
    onOpenElitePlayers: () -> Unit,
    onOpenShooting: () -> Unit,
    onOpenDribbling: () -> Unit,
    onOpenMoves: () -> Unit,
    onOpenPrograms: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenCoach: () -> Unit,
    onOpenChallenges: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (state) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CourtGold)
            }
        }

        is UiState.Error -> {
            Box(modifier = modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                ErrorBanner(message = state.message)
            }
        }

        is UiState.Success -> {
            val bundle = state.data
            val profile = bundle.profile
            val displayName = profile?.displayName ?: stringResource(R.string.home_athlete_fallback)
            val modules = listOf(
                Triple(stringResource(R.string.home_tile_vision), Icons.Filled.CameraAlt, onOpenVision),
                Triple(stringResource(R.string.home_tile_personal), Icons.Filled.AutoAwesome, onOpenPersonalTrain),
                Triple(stringResource(R.string.home_tile_elites), Icons.Filled.EmojiEvents, onOpenElitePlayers),
                Triple(stringResource(R.string.home_tile_shooting), Icons.Filled.SportsBasketball, onOpenShooting),
                Triple(stringResource(R.string.home_tile_dribbling), Icons.Filled.Speed, onOpenDribbling),
                Triple(stringResource(R.string.home_tile_moves), Icons.AutoMirrored.Filled.TrendingUp, onOpenMoves),
                Triple(stringResource(R.string.home_tile_programs), Icons.Filled.FitnessCenter, onOpenPrograms),
                Triple(stringResource(R.string.home_tile_stats), Icons.AutoMirrored.Filled.TrendingUp, onOpenStats),
                Triple(stringResource(R.string.home_tile_arena), Icons.Filled.EmojiEvents, onOpenChallenges)
            )

            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .background(ObsidianBg),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top Header Bar
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_app_icon_fg),
                                contentDescription = stringResource(R.string.app_name),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.dashboard_welcome),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CourtGold
                                )
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = onOpenProfile,
                                modifier = Modifier.testTag("home_profile_button")
                            ) {
                                Icon(
                                    Icons.Filled.Person,
                                    contentDescription = stringResource(R.string.profile_title),
                                    tint = TextPrimary
                                )
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("home_settings_button")
                            ) {
                                Icon(
                                    Icons.Filled.Settings,
                                    contentDescription = stringResource(R.string.settings_title),
                                    tint = TextSecondary
                                )
                            }
                        }
                    }
                }

                // Hero Card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .background(CharcoalCard)
                            .clickable(onClick = onOpenVision)
                            .testTag("home_hero_vision_card")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_court),
                            contentDescription = stringResource(R.string.home_hero_title),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                                .alpha(0.45f)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(ObsidianBg.copy(alpha = 0.92f), ObsidianBg.copy(alpha = 0.55f))
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                StatusPill(
                                    text = "${profile?.position ?: "PG"} • ${profile?.skillLevel ?: "Intermediate"}",
                                    color = CourtGold
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.home_hero_title),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.home_hero_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            ScoreRing(
                                score = profile?.overallRating?.toInt() ?: 72,
                                label = stringResource(R.string.home_ovr_label),
                                accent = CourtGold
                            )
                        }
                    }
                }

                // Active Weekly Plan Tracker (Pinned from Personal Train)
                item {
                    ActiveWeeklyPlanCard(
                        plan = activePlan,
                        profile = profile,
                        sessions = bundle.sessions,
                        workoutReminderEnabled = workoutReminderEnabled,
                        reminderTimeLabel = formatReminderTime(workoutReminderHour, workoutReminderMinute),
                        onOpenReminderSettings = onOpenSettings,
                        onToggleDay = onTogglePlanDay,
                        onResetWeek = onResetPlanWeek,
                        onUnpin = onClearActivePlan,
                        onBuildPlan = onOpenPersonalTrain,
                        onLaunchDay = { day ->
                            val camMode = when {
                                day.focus.contains("dribbl", ignoreCase = true) ||
                                    day.focus.contains("handle", ignoreCase = true) -> "DRIBBLING"
                                day.focus.contains("shoot", ignoreCase = true) ||
                                    day.focus.contains("shot", ignoreCase = true) ||
                                    day.focus.contains("tir", ignoreCase = true) -> "SHOOTING"
                                else -> "ADVANCED_MOVE"
                            }
                            onOpenVisionFocus(camMode, day.focus.take(40))
                        }
                    )
                }

                // Inter-set Rest-Interval Timer
                item {
                    RestTimerWidget(
                        defaultDurationSeconds = restTimerSeconds,
                        hapticsEnabled = hapticsEnabled,
                        audioCuesEnabled = audioCuesEnabled,
                        onSelectDefaultDuration = onSelectRestTimerSeconds
                    )
                }

                // KPI Grid
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TelemetryStatCard(
                            label = stringResource(R.string.home_shooting_rating),
                            value = "${bundle.avgShootingScore}",
                            icon = Icons.Filled.SportsBasketball,
                            accent = CourtGold,
                            subtitle = stringResource(R.string.home_form_badge),
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryStatCard(
                            label = stringResource(R.string.home_dribbling_rating),
                            value = "${bundle.avgDribblingScore}",
                            icon = Icons.Filled.Speed,
                            accent = ElectricCyan,
                            subtitle = stringResource(R.string.home_handle_badge),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TelemetryStatCard(
                            label = stringResource(R.string.home_total_reps),
                            value = "${bundle.totalReps}",
                            icon = Icons.Filled.FitnessCenter,
                            accent = EmeraldSuccess,
                            subtitle = stringResource(R.string.home_sessions_badge, bundle.sessions.size),
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryStatCard(
                            label = stringResource(R.string.home_court_minutes),
                            value = "${bundle.totalDurationMin}m",
                            icon = Icons.AutoMirrored.Filled.TrendingUp,
                            accent = CourtAmber,
                            subtitle = stringResource(R.string.home_streak_badge, profile?.streakDays ?: 0),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Quick Access Modules
                item {
                    Text(
                        text = stringResource(R.string.quick_access),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(modules) { (title, icon, action) ->
                            QuickModuleTile(title = title, icon = icon, onClick = action)
                        }
                    }
                }

                // Daily Objectives
                item {
                    val repsProgress = (bundle.totalReps.coerceAtMost(100L) / 100f)
                    GlassCourtCard(accentColor = BorderSubtle) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.daily_objectives),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            StatusPill(
                                text = "${(repsProgress * 100).toInt()}%",
                                color = EmeraldSuccess
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { repsProgress },
                            color = CourtGold,
                            trackColor = CharcoalElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        ObjectiveRow(stringResource(R.string.home_obj_vision), bundle.sessions.isNotEmpty())
                        ObjectiveRow(stringResource(R.string.home_obj_reps, bundle.totalReps), bundle.totalReps >= 100)
                        ObjectiveRow(stringResource(R.string.home_obj_drill, bundle.exerciseHistory.size), bundle.exerciseHistory.isNotEmpty())
                    }
                }

                // AI Coach Insight Card
                item {
                    val latestInsight = bundle.aiAnalyses.firstOrNull()
                    GlassCourtCard(
                        accentColor = ElectricCyan.copy(alpha = 0.5f),
                        onClick = onOpenCoach
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ElectricCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.ai_recommendations),
                                style = MaterialTheme.typography.titleMedium,
                                color = ElectricCyan
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = latestInsight?.title ?: stringResource(R.string.home_ai_insight_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = latestInsight?.summary
                                ?: stringResource(R.string.home_ai_insight_empty_desc, profile?.position ?: "PG"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Recent Sessions
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.recent_sessions),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.home_view_all),
                            style = MaterialTheme.typography.labelLarge,
                            color = CourtGold,
                            modifier = Modifier
                                .clickable(onClick = onOpenStats)
                                .padding(horizontal = 8.dp, vertical = 12.dp)
                        )
                    }
                }

                if (bundle.sessions.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Filled.CameraAlt,
                            title = stringResource(R.string.home_empty_sessions_title),
                            subtitle = stringResource(R.string.home_empty_sessions_desc),
                            actionLabel = stringResource(R.string.home_open_camera),
                            onAction = onOpenVision
                        )
                    }
                } else {
                    items(bundle.sessions.take(4), key = { it.id }) { session ->
                        GlassCourtCard(accentColor = BorderSubtle) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${session.moveName} (${session.moduleType})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${session.repetitions} reps • ${session.durationSeconds}s • ${session.feedbackSummary}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                StatusPill(
                                    text = "${session.overallScore}/100",
                                    color = if (session.overallScore >= 80) EmeraldSuccess else CourtGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveWeeklyPlanCard(
    plan: ActiveWeeklyPlan?,
    profile: com.example.domain.model.PlayerProfile?,
    sessions: List<com.example.domain.model.TrainingSession>,
    workoutReminderEnabled: Boolean,
    reminderTimeLabel: String,
    onOpenReminderSettings: () -> Unit,
    onToggleDay: (Int) -> Unit,
    onResetWeek: () -> Unit,
    onUnpin: () -> Unit,
    onBuildPlan: () -> Unit,
    onLaunchDay: (com.example.core.database.ActivePlanDay) -> Unit
) {
    if (plan == null) {
        GlassCourtCard(
            accentColor = CourtGold.copy(alpha = 0.45f),
            modifier = Modifier.testTag("home_active_plan_empty")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = CourtGold)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.active_plan_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.active_plan_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            GoldPrimaryButton(
                text = stringResource(R.string.active_plan_build_cta),
                onClick = onBuildPlan,
                icon = Icons.Filled.AutoAwesome,
                modifier = Modifier.fillMaxWidth(),
                testTag = "home_build_personal_plan_button"
            )
        }
        return
    }

    val allDone = plan.days.isNotEmpty() && plan.completedCount == plan.days.size
    var showExportDialog by remember { mutableStateOf(false) }
    GlassCourtCard(
        accentColor = if (allDone) EmeraldSuccess.copy(alpha = 0.7f) else CourtGold.copy(alpha = 0.7f),
        modifier = Modifier.testTag("home_active_plan_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = CourtGold)
                Text(
                    text = stringResource(R.string.active_plan_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = CourtGold
                )
            }
            Row {
                IconButton(
                    onClick = { showExportDialog = true },
                    modifier = Modifier.testTag("active_plan_export_pdf_button")
                ) {
                    Icon(
                        Icons.Filled.PictureAsPdf,
                        contentDescription = stringResource(R.string.pdf_export_button),
                        tint = CourtGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onResetWeek,
                    modifier = Modifier.testTag("active_plan_reset_button")
                ) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.active_plan_reset_week),
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onUnpin,
                    modifier = Modifier.testTag("active_plan_unpin_button")
                ) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = stringResource(R.string.active_plan_unpin),
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        if (showExportDialog) {
            val report = remember(plan, profile, sessions) {
                buildTrainingReportData(
                    profile = profile,
                    sessions = sessions,
                    activePlan = plan,
                    filterLabel = "Weekly Plan"
                )
            }
            ExportPdfDialog(
                report = report,
                onDismiss = { showExportDialog = false }
            )
        }

        Text(
            text = plan.title,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (allDone) {
                    stringResource(R.string.active_plan_all_done)
                } else {
                    stringResource(R.string.active_plan_progress_fmt, plan.completedCount, plan.days.size)
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (allDone) EmeraldSuccess else TextSecondary
            )
            if (plan.seasonPhase.isNotBlank()) {
                StatusPill(text = plan.seasonPhase.uppercase(), color = ElectricCyan)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { plan.progressFraction },
            color = if (allDone) EmeraldSuccess else CourtGold,
            trackColor = CharcoalElevated,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        )
        Spacer(modifier = Modifier.height(10.dp))

        plan.days.forEachIndexed { index, day ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onToggleDay(index) }
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .testTag("active_plan_day_row_$index"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (day.completed) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = day.day,
                    tint = if (day.completed) EmeraldSuccess else CourtGold,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${day.day} • ${day.focus}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDecoration = if (day.completed) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (day.completed) TextSecondary else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${day.durationMinutes} min • ${day.intensity}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        val nextDay = plan.nextPendingDay
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onOpenReminderSettings,
                modifier = Modifier.testTag("active_plan_reminder_chip")
            ) {
                Text(
                    text = if (workoutReminderEnabled) {
                        stringResource(R.string.reminders_pill_on_fmt, reminderTimeLabel)
                    } else {
                        stringResource(R.string.reminders_pill_off)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (workoutReminderEnabled) EmeraldSuccess else TextSecondary
                )
            }
            if (nextDay != null && !allDone) {
                TextButton(
                    onClick = { onLaunchDay(nextDay) },
                    modifier = Modifier.testTag("active_plan_train_today_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = null,
                        tint = CourtGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${stringResource(R.string.active_plan_start_day)} (${nextDay.day})",
                        color = CourtGold
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickModuleTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    GlassCourtCard(
        modifier = Modifier.width(108.dp),
        onClick = onClick,
        contentPadding = PaddingValues(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(CourtGold.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = CourtGold, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ObjectiveRow(label: String, done: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Icon(
            imageVector = if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (done) EmeraldSuccess else TextSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (done) TextPrimary else TextSecondary
        )
    }
}
