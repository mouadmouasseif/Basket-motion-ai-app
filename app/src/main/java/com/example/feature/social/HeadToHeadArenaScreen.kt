package com.example.feature.social

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.common.UiState
import com.example.core.designsystem.BasketMotionTopBar
import com.example.core.designsystem.BorderSubtle
import com.example.core.designsystem.CharcoalCard
import com.example.core.designsystem.CharcoalElevated
import com.example.core.designsystem.CourtAmber
import com.example.core.designsystem.CourtGold
import com.example.core.designsystem.CrimsonAlert
import com.example.core.designsystem.ElectricCyan
import com.example.core.designsystem.EmeraldSuccess
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.GlassCourtCard
import com.example.core.designsystem.GoldPrimaryButton
import com.example.core.designsystem.ObsidianBg
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.TextPrimary
import com.example.core.designsystem.TextSecondary
import com.example.core.social.BracketMatch
import com.example.core.social.ContestFormat
import com.example.core.social.ContestFriend
import com.example.core.social.computeSeriesProgress
import com.example.core.social.maxPlayersForMode
import com.example.core.social.resolveContestInviteCandidates
import com.example.core.social.resolveContestPlayerName
import com.example.core.social.syncBracketRoster
import com.example.domain.model.Challenge

@Composable
fun HeadToHeadArenaScreen(
    challenge: Challenge?,
    socialState: UiState<SocialBundle>,
    currentUserId: String,
    currentUserName: String,
    feedbackMessage: String?,
    onJoinContest: (Challenge) -> Unit,
    onShootLive: (Challenge) -> Unit,
    onInviteFriend: (Challenge, ContestFriend) -> Unit,
    onSubmitScore: (Challenge, Int) -> Unit,
    onFinalizeContest: (Challenge) -> Unit,
    onClearFeedback: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showInviteDialog by remember { mutableStateOf(false) }
    var showScoreDialog by remember { mutableStateOf(false) }
    var showFinalizeDialog by remember { mutableStateOf(false) }
    var invitedUids by remember(challenge?.id) { mutableStateOf(setOf<String>()) }

    val bundle = (socialState as? UiState.Success)?.data
    val players = bundle?.discoverablePlayers.orEmpty()
    val friendRequests = bundle?.friendRequests.orEmpty()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        topBar = {
            BasketMotionTopBar(
                title = stringResource(R.string.contest_arena_title),
                onBack = onBack
            )
        }
    ) { innerPadding ->
        if (challenge == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStatePanel(
                    icon = Icons.Filled.SportsBasketball,
                    title = stringResource(R.string.contest_loading_title),
                    subtitle = stringResource(R.string.contest_loading_desc)
                )
            }
            return@Scaffold
        }

        val joined = currentUserId in challenge.participantUids
        val format = ContestFormat.fromWire(challenge.format)
        val maxPlayers = maxPlayersForMode(challenge.mode, challenge.format)
        val hasOpenSlot = challenge.participantUids.size < maxPlayers && challenge.status != "completed"
        val seriesProgress = remember(challenge) { computeSeriesProgress(challenge) }
        val bracketMatches = remember(challenge.bracketMatches, challenge.participantUids) {
            if (format == ContestFormat.BRACKET_4) {
                syncBracketRoster(challenge.bracketMatches, challenge.participantUids)
            } else {
                emptyList()
            }
        }
        val myScore = challenge.participantScores[currentUserId] ?: 0L

        val opponentUid = challenge.participantUids.firstOrNull { it != currentUserId }
        val opponentScore = opponentUid?.let { challenge.participantScores[it] ?: 0L } ?: 0L

        val leftUid = if (joined) currentUserId else challenge.participantUids.firstOrNull().orEmpty()
        val rightUid = if (joined) opponentUid else challenge.participantUids.getOrNull(1)
        val leftScore = challenge.participantScores[leftUid] ?: 0L
        val rightScore = rightUid?.let { challenge.participantScores[it] ?: 0L } ?: 0L

        val leftName = if (leftUid.isNotBlank()) {
            resolveContestPlayerName(leftUid, challenge, currentUserId, currentUserName, players, friendRequests)
        } else {
            stringResource(R.string.contest_waiting_opponent)
        }
        val rightName = rightUid?.let {
            resolveContestPlayerName(it, challenge, currentUserId, currentUserName, players, friendRequests)
        }

        val inviteCandidates = remember(currentUserId, challenge.participantUids, friendRequests, players) {
            resolveContestInviteCandidates(
                currentUserId = currentUserId,
                excludedUids = challenge.participantUids.toSet(),
                friendRequests = friendRequests,
                discoverablePlayers = players
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (feedbackMessage != null) {
                item {
                    GlassCourtCard(
                        accentColor = EmeraldSuccess.copy(alpha = 0.55f),
                        onClick = onClearFeedback
                    ) {
                        Text(
                            text = feedbackMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldSuccess
                        )
                    }
                }
            }

            // Broadcast header + live status
            item {
                val isLive = challenge.status == "active"
                val isCompleted = challenge.status == "completed"
                val pulseTransition = rememberInfiniteTransition(label = "livePulse")
                val pulseAlpha by pulseTransition.animateFloat(
                    initialValue = 0.4f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
                    label = "pulseAlpha"
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = when {
                                isLive -> CrimsonAlert.copy(alpha = 0.2f)
                                isCompleted -> EmeraldSuccess.copy(alpha = 0.18f)
                                else -> CourtGold.copy(alpha = 0.18f)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isLive) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .alpha(pulseAlpha)
                                            .clip(CircleShape)
                                            .background(CrimsonAlert)
                                    )
                                }
                                Text(
                                    text = when {
                                        isLive -> stringResource(R.string.contest_status_live)
                                        isCompleted -> stringResource(R.string.contest_status_final)
                                        else -> stringResource(R.string.contest_status_waiting)
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        isLive -> CrimsonAlert
                                        isCompleted -> EmeraldSuccess
                                        else -> CourtGold
                                    }
                                )
                            }
                        }
                        StatusPill(text = challenge.mode, color = CourtGold)
                        when (format) {
                            ContestFormat.BEST_OF_3 -> StatusPill(
                                text = stringResource(
                                    R.string.contest_round_pill_fmt,
                                    seriesProgress.currentRound
                                ),
                                color = if (seriesProgress.isOvertime) CrimsonAlert else ElectricCyan
                            )
                            ContestFormat.BRACKET_4 -> StatusPill(
                                text = stringResource(R.string.contest_format_bracket_short),
                                color = ElectricCyan
                            )
                            ContestFormat.SINGLE -> {
                                if (challenge.currentRound > 1L) {
                                    StatusPill(
                                        text = stringResource(R.string.contest_ot_pill_fmt, (challenge.currentRound - 1L).toInt()),
                                        color = CrimsonAlert
                                    )
                                } else {
                                    StatusPill(
                                        text = stringResource(R.string.contest_target_reps_pill, challenge.targetReps.toInt()),
                                        color = ElectricCyan
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = challenge.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Winner / Tie Banner when completed
            if (challenge.status == "completed") {
                item {
                    val winnerId = challenge.winnerId
                    val isWinner = winnerId == currentUserId
                    val isTie = winnerId.isNullOrBlank()
                    val bannerColor = when {
                        isWinner -> EmeraldSuccess
                        isTie -> CourtGold
                        else -> ElectricCyan
                    }
                    val winnerName = winnerId?.let {
                        resolveContestPlayerName(it, challenge, currentUserId, currentUserName, players, friendRequests)
                    }
                    GlassCourtCard(accentColor = bannerColor.copy(alpha = 0.7f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(bannerColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.EmojiEvents,
                                    contentDescription = stringResource(R.string.contest_final_result),
                                    tint = bannerColor,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        isWinner -> stringResource(R.string.contest_result_win)
                                        isTie -> stringResource(R.string.contest_result_tie)
                                        else -> stringResource(R.string.contest_result_loss_fmt, winnerName.orEmpty())
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = bannerColor
                                )
                                Text(
                                    text = stringResource(R.string.contest_final_score_fmt, myScore.toInt(), opponentScore.toInt()),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Head-to-Head Split Scoreboard Card
            item {
                val leftLeads = leftScore > rightScore && leftScore > 0L
                val rightLeads = rightScore > leftScore && rightScore > 0L
                val leftProgress by animateFloatAsState(
                    targetValue = (leftScore.toFloat() / 100f).coerceIn(0f, 1f),
                    animationSpec = tween(450),
                    label = "leftScoreProg"
                )
                val rightProgress by animateFloatAsState(
                    targetValue = (rightScore.toFloat() / 100f).coerceIn(0f, 1f),
                    animationSpec = tween(450),
                    label = "rightScoreProg"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    CharcoalElevated,
                                    CharcoalCard,
                                    CharcoalElevated
                                )
                            )
                        )
                        .border(1.dp, CourtGold.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                        .padding(18.dp)
                        .testTag("contest_live_scoreboard")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ScoreboardSide(
                                name = if (joined) stringResource(R.string.contest_you_label) else leftName,
                                subtitle = leftName,
                                score = leftScore.toInt(),
                                isLeading = leftLeads,
                                accent = CourtGold,
                                modifier = Modifier.weight(1f)
                            )

                            Surface(
                                shape = CircleShape,
                                color = ObsidianBg,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp)
                                    .size(44.dp)
                                    .border(1.dp, BorderSubtle, CircleShape)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "VS",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                        color = TextSecondary
                                    )
                                }
                            }

                            if (rightUid != null && rightName != null) {
                                ScoreboardSide(
                                    name = rightName,
                                    subtitle = stringResource(R.string.contest_opponent_label),
                                    score = rightScore.toInt(),
                                    isLeading = rightLeads,
                                    accent = ElectricCyan,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(ObsidianBg.copy(alpha = 0.6f))
                                            .border(1.dp, BorderSubtle, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.PersonAdd,
                                            contentDescription = stringResource(R.string.contest_waiting_opponent),
                                            tint = TextSecondary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = stringResource(R.string.contest_open_slot),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "--",
                                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 36.sp),
                                        color = TextSecondary
                                    )
                                }
                            }
                        }

                        // Dual progress bars
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = leftName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CourtGold,
                                    modifier = Modifier.width(84.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                LinearProgressIndicator(
                                    progress = { leftProgress },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp)),
                                    color = CourtGold,
                                    trackColor = ObsidianBg
                                )
                                Text(
                                    text = "$leftScore",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary
                                )
                            }
                            if (rightUid != null && rightName != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = rightName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan,
                                        modifier = Modifier.width(84.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    LinearProgressIndicator(
                                        progress = { rightProgress },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp)),
                                        color = ElectricCyan,
                                        trackColor = ObsidianBg
                                    )
                                    Text(
                                        text = "$rightScore",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }

                        // Momentum indicator
                        if (joined && challenge.status != "completed" && rightUid != null) {
                            val momentumText = when {
                                myScore > opponentScore -> stringResource(R.string.contest_momentum_leading, (myScore - opponentScore).toInt())
                                opponentScore > myScore -> stringResource(R.string.contest_momentum_trailing, (opponentScore - myScore).toInt())
                                myScore > 0L -> stringResource(R.string.contest_momentum_tied)
                                else -> stringResource(R.string.contest_momentum_ready)
                            }
                            val momentumColor = when {
                                myScore > opponentScore -> EmeraldSuccess
                                opponentScore > myScore -> CourtAmber
                                else -> ElectricCyan
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = momentumColor.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = momentumText,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = momentumColor,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Best-of-3 Series Scorecard & Round History
            if (format == ContestFormat.BEST_OF_3 || seriesProgress.rounds.isNotEmpty()) {
                item {
                    val leftWins = seriesProgress.winsByUid[leftUid] ?: 0
                    val rightWins = rightUid?.let { seriesProgress.winsByUid[it] } ?: 0
                    GlassCourtCard(
                        accentColor = if (seriesProgress.isOvertime) CrimsonAlert.copy(alpha = 0.65f) else CourtGold.copy(alpha = 0.55f),
                        modifier = Modifier.testTag("contest_series_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (seriesProgress.isOvertime) {
                                    stringResource(R.string.contest_ot_header)
                                } else {
                                    stringResource(R.string.contest_series_header)
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (seriesProgress.isOvertime) CrimsonAlert else CourtGold
                            )
                            StatusPill(
                                text = "$leftWins - $rightWins",
                                color = EmeraldSuccess
                            )
                        }
                        if (seriesProgress.rounds.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            seriesProgress.rounds.forEach { round ->
                                val lScore = round.scores[leftUid] ?: 0L
                                val rScore = rightUid?.let { round.scores[it] } ?: 0L
                                val winnerText = round.winnerUid?.let {
                                    resolveContestPlayerName(it, challenge, currentUserId, currentUserName, players, friendRequests)
                                } ?: stringResource(R.string.contest_round_tied_ot)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (round.roundNumber > 3) "OT${round.roundNumber - 3}" else "G${round.roundNumber}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = "$lScore - $rScore • $winnerText",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (round.winnerUid == currentUserId) EmeraldSuccess else TextPrimary
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.contest_series_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // 4-Player Knockout Tournament Bracket Tree
            if (format == ContestFormat.BRACKET_4) {
                item {
                    GlassCourtCard(
                        accentColor = ElectricCyan.copy(alpha = 0.6f),
                        modifier = Modifier.testTag("contest_bracket_tree")
                    ) {
                        Text(
                            text = stringResource(R.string.contest_bracket_tree_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                R.string.contest_bracket_roster_fmt,
                                challenge.participantUids.size,
                                4
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        bracketMatches.forEach { match ->
                            BracketMatchRow(
                                match = match,
                                challenge = challenge,
                                currentUserId = currentUserId,
                                currentUserName = currentUserName,
                                players = players,
                                friendRequests = friendRequests
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }

            // Primary Action Controls
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!joined && challenge.status == "open") {
                        GoldPrimaryButton(
                            text = stringResource(R.string.contest_join_now_cta),
                            onClick = { onJoinContest(challenge) },
                            testTag = "contest_join_now_button"
                        )
                    } else if (joined && challenge.status != "completed") {
                        Button(
                            onClick = { onShootLive(challenge) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CourtGold,
                                contentColor = ObsidianBg
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("contest_shoot_live_button")
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.contest_shoot_live_cta),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showScoreDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("contest_manual_score_button")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.contest_manual_score_cta), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (hasOpenSlot) {
                                OutlinedButton(
                                    onClick = { showInviteDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("contest_invite_friend_button")
                                ) {
                                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.contest_invite_friend_cta), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            } else if (challenge.participantScores.values.any { it > 0L }) {
                                OutlinedButton(
                                    onClick = { showFinalizeDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("contest_finish_match_button")
                                ) {
                                    Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.contest_finish_cta), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.contest_scoring_hint, challenge.targetReps.toInt()),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Full Standings Table (for 1v1 and 3v3/5v5 matches)
            if (challenge.participantUids.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.contest_standings_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }
                val rankedUids = challenge.participantUids
                    .distinct()
                    .sortedByDescending { challenge.participantScores[it] ?: 0L }

                itemsIndexed(rankedUids, key = { _, uid -> uid }) { index, pUid ->
                    val score = challenge.participantScores[pUid] ?: 0L
                    val name = resolveContestPlayerName(pUid, challenge, currentUserId, currentUserName, players, friendRequests)
                    val isMe = pUid == currentUserId
                    GlassCourtCard(accentColor = if (isMe) CourtGold.copy(alpha = 0.55f) else BorderSubtle) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (index == 0) CourtGold else TextSecondary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = if (isMe) stringResource(R.string.leaderboard_you_suffix, name) else name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "$score / 100",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (index == 0 && score > 0L) EmeraldSuccess else ElectricCyan
                            )
                        }
                    }
                }
            }
        }
    }

    if (showInviteDialog && challenge != null) {
        val inviteCandidates = remember(currentUserId, challenge.participantUids, friendRequests, players) {
            resolveContestInviteCandidates(
                currentUserId = currentUserId,
                excludedUids = challenge.participantUids.toSet(),
                friendRequests = friendRequests,
                discoverablePlayers = players
            )
        }
        AlertDialog(
            onDismissRequest = { showInviteDialog = false },
            containerColor = CharcoalCard,
            title = { Text(stringResource(R.string.contest_invite_dialog_title), color = TextPrimary) },
            text = {
                if (inviteCandidates.isEmpty()) {
                    Text(
                        text = stringResource(R.string.contest_no_friends_to_invite),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(inviteCandidates, key = { it.userId }) { candidate ->
                            val alreadySent = candidate.userId in invitedUids
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CharcoalElevated,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = candidate.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (candidate.isAcceptedFriend) {
                                                StatusPill(text = stringResource(R.string.contest_friend_badge), color = EmeraldSuccess)
                                            }
                                        }
                                        Text(
                                            text = "${candidate.position} • SHT ${candidate.shootingRating} • OVR ${candidate.overallRating}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    if (alreadySent) {
                                        StatusPill(text = stringResource(R.string.contest_invited_badge), color = ElectricCyan)
                                    } else {
                                        Button(
                                            onClick = {
                                                onInviteFriend(challenge, candidate)
                                                invitedUids = invitedUids + candidate.userId
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = CourtGold,
                                                contentColor = ObsidianBg
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("invite_candidate_${candidate.userId}")
                                        ) {
                                            Text(stringResource(R.string.contest_send_invite_btn), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInviteDialog = false }) {
                    Text(stringResource(R.string.teams_done_btn), color = CourtGold)
                }
            }
        )
    }

    if (showScoreDialog && challenge != null) {
        val currentScore = challenge.participantScores[currentUserId] ?: 0L
        var scoreInput by remember { mutableStateOf(if (currentScore > 0L) "$currentScore" else "80") }
        AlertDialog(
            onDismissRequest = { showScoreDialog = false },
            containerColor = CharcoalCard,
            title = { Text(stringResource(R.string.challenges_submit_dialog_title, challenge.mode), color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.challenges_submit_dialog_desc, challenge.title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = scoreInput,
                        onValueChange = { scoreInput = it.filter(Char::isDigit).take(3) },
                        label = { Text(stringResource(R.string.challenges_score_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("arena_score_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val score = (scoreInput.toIntOrNull() ?: 75).coerceIn(1, 100)
                        onSubmitScore(challenge, score)
                        showScoreDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CourtGold, contentColor = ObsidianBg)
                ) {
                    Text(stringResource(R.string.challenges_submit_btn), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showScoreDialog = false }) {
                    Text(stringResource(R.string.profile_cancel), color = TextSecondary)
                }
            }
        )
    }

    if (showFinalizeDialog && challenge != null) {
        AlertDialog(
            onDismissRequest = { showFinalizeDialog = false },
            containerColor = CharcoalCard,
            title = { Text(stringResource(R.string.contest_finish_confirm_title), color = TextPrimary) },
            text = {
                Text(
                    text = stringResource(R.string.contest_finish_confirm_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onFinalizeContest(challenge)
                        showFinalizeDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CourtGold, contentColor = ObsidianBg)
                ) {
                    Text(stringResource(R.string.contest_finish_cta), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinalizeDialog = false }) {
                    Text(stringResource(R.string.profile_cancel), color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ScoreboardSide(
    name: String,
    subtitle: String,
    score: Int,
    isLeading: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .border(
                        width = if (isLeading) 2.dp else 1.dp,
                        color = if (isLeading) EmeraldSuccess else accent.copy(alpha = 0.6f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = name.take(2).uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
            }
            if (isLeading) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = stringResource(R.string.contest_leader_badge),
                    tint = EmeraldSuccess,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "$score",
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 38.sp, fontWeight = FontWeight.Black),
            color = if (isLeading) EmeraldSuccess else accent
        )
    }
}

@Composable
private fun BracketMatchRow(
    match: BracketMatch,
    challenge: Challenge,
    currentUserId: String,
    currentUserName: String,
    players: List<com.example.domain.model.PlayerProfile>,
    friendRequests: List<com.example.domain.model.FriendRequest>
) {
    val nameA = if (match.playerA.isNotBlank()) {
        resolveContestPlayerName(match.playerA, challenge, currentUserId, currentUserName, players, friendRequests)
    } else stringResource(R.string.contest_bracket_tbd)
    val nameB = if (match.playerB.isNotBlank()) {
        resolveContestPlayerName(match.playerB, challenge, currentUserId, currentUserName, players, friendRequests)
    } else stringResource(R.string.contest_bracket_tbd)

    val slotLabel = when (match.slot) {
        "SF1" -> stringResource(R.string.contest_bracket_sf1)
        "SF2" -> stringResource(R.string.contest_bracket_sf2)
        else -> stringResource(R.string.contest_bracket_final)
    }
    val involvesMe = match.playerA == currentUserId || match.playerB == currentUserId

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CharcoalElevated,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = when {
                    match.isCompleted -> EmeraldSuccess.copy(alpha = 0.55f)
                    involvesMe -> CourtGold.copy(alpha = 0.7f)
                    else -> BorderSubtle
                },
                shape = RoundedCornerShape(12.dp)
            )
            .testTag("bracket_match_${match.slot}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = slotLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (match.slot == "FINAL") CourtGold else ElectricCyan
                )
                if (match.otCount > 0) {
                    StatusPill(
                        text = stringResource(R.string.contest_ot_pill_fmt, match.otCount),
                        color = CrimsonAlert
                    )
                } else if (match.isCompleted) {
                    StatusPill(
                        text = stringResource(R.string.contest_status_final),
                        color = EmeraldSuccess
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (match.winnerUid == match.playerA && match.winnerUid.isNotBlank()) "🏆 $nameA" else nameA,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (match.winnerUid == match.playerA && match.winnerUid.isNotBlank()) EmeraldSuccess else TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${match.scoreA}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (match.winnerUid == match.playerA && match.winnerUid.isNotBlank()) EmeraldSuccess else CourtGold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (match.winnerUid == match.playerB && match.winnerUid.isNotBlank()) "🏆 $nameB" else nameB,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (match.winnerUid == match.playerB && match.winnerUid.isNotBlank()) EmeraldSuccess else TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${match.scoreB}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (match.winnerUid == match.playerB && match.winnerUid.isNotBlank()) EmeraldSuccess else ElectricCyan
                )
            }
        }
    }
}
