package com.example.feature.social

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.UiState
import com.example.core.designsystem.BasketMotionTopBar
import com.example.core.designsystem.BorderSubtle
import com.example.core.designsystem.CourtAmber
import com.example.core.designsystem.CourtGold
import com.example.core.designsystem.CrimsonAlert
import com.example.core.designsystem.ElectricCyan
import com.example.core.designsystem.EmeraldSuccess
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.ErrorBanner
import com.example.core.designsystem.GlassCourtCard
import com.example.core.designsystem.ObsidianBg
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.TelemetryStatCard
import com.example.core.designsystem.TextPrimary
import com.example.core.designsystem.TextSecondary
import com.example.core.designsystem.VioletAccent
import com.example.core.social.computePlayerSeasonRecord
import com.example.domain.model.BasketMotionCatalog
import com.example.domain.model.PlayerProfile

@Composable
fun CompeteHubScreen(
    state: UiState<SocialBundle>,
    currentUserId: String,
    onOpenFriends: () -> Unit,
    onOpenTeams: () -> Unit,
    onOpenChallenges: () -> Unit,
    onOpenLeaderboards: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        BasketMotionTopBar(title = stringResource(R.string.compete_hub_title))

        when (state) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CourtGold)
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    ErrorBanner(message = state.message)
                }
            }

            is UiState.Success -> {
                val bundle = state.data
                val friendsCount = bundle.friendRequests.count { it.status == "accepted" }
                val pendingIncoming = bundle.friendRequests.count {
                    it.status == "pending" && it.toUid == currentUserId
                }
                val activeChallenges = bundle.challenges.count { it.status != "completed" }
                val seasonRecord = remember(bundle.challenges, currentUserId) {
                    computePlayerSeasonRecord(bundle.challenges, currentUserId)
                }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        GlassCourtCard(
                            accentColor = if (seasonRecord.wins > 0) EmeraldSuccess.copy(alpha = 0.55f) else CourtGold.copy(alpha = 0.45f),
                            modifier = Modifier.testTag("compete_season_record_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.season_record_title),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CourtGold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(
                                            R.string.season_record_wl_fmt,
                                            seasonRecord.wins,
                                            seasonRecord.losses,
                                            seasonRecord.ties
                                        ),
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusPill(
                                        text = stringResource(R.string.season_streak_fmt, seasonRecord.currentStreak),
                                        color = if (seasonRecord.currentStreak > 0) EmeraldSuccess else TextSecondary
                                    )
                                    if (seasonRecord.tournamentsWon > 0) {
                                        StatusPill(
                                            text = stringResource(R.string.season_trophies_fmt, seasonRecord.tournamentsWon),
                                            color = CourtGold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TelemetryStatCard(
                                label = stringResource(R.string.social_friends_label),
                                value = "$friendsCount",
                                icon = Icons.Filled.PersonAdd,
                                accent = ElectricCyan,
                                subtitle = if (pendingIncoming > 0) {
                                    stringResource(R.string.social_new_fmt, pendingIncoming)
                                } else {
                                    stringResource(R.string.social_connected)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryStatCard(
                                label = stringResource(R.string.social_open_arenas),
                                value = "$activeChallenges",
                                icon = Icons.Filled.EmojiEvents,
                                accent = CourtGold,
                                subtitle = stringResource(R.string.social_teams_fmt, bundle.myTeams.size),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        ArenaDestinationCard(
                            title = stringResource(R.string.challenges_title),
                            subtitle = stringResource(R.string.social_challenges_desc),
                            badge = stringResource(R.string.social_active_fmt, activeChallenges),
                            icon = Icons.Filled.EmojiEvents,
                            accent = CourtGold,
                            testTag = "compete_challenges_card",
                            onClick = onOpenChallenges
                        )
                    }

                    item {
                        ArenaDestinationCard(
                            title = stringResource(R.string.teams_title),
                            subtitle = stringResource(R.string.social_teams_desc),
                            badge = stringResource(R.string.social_squads_fmt, bundle.myTeams.size),
                            icon = Icons.Filled.Group,
                            accent = ElectricCyan,
                            testTag = "compete_teams_card",
                            onClick = onOpenTeams
                        )
                    }

                    item {
                        ArenaDestinationCard(
                            title = stringResource(R.string.friends_title),
                            subtitle = stringResource(R.string.social_friends_desc),
                            badge = if (pendingIncoming > 0) {
                                stringResource(R.string.social_pending_fmt, pendingIncoming)
                            } else {
                                stringResource(R.string.social_active_fmt, friendsCount)
                            },
                            icon = Icons.Filled.PersonAdd,
                            accent = EmeraldSuccess,
                            testTag = "compete_friends_card",
                            onClick = onOpenFriends
                        )
                    }

                    item {
                        ArenaDestinationCard(
                            title = stringResource(R.string.leaderboards_title),
                            subtitle = stringResource(R.string.social_leaderboards_desc),
                            badge = stringResource(R.string.social_ranked_fmt, bundle.discoverablePlayers.size),
                            icon = Icons.Filled.Leaderboard,
                            accent = VioletAccent,
                            testTag = "compete_leaderboards_card",
                            onClick = onOpenLeaderboards
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArenaDestinationCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    GlassCourtCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        accentColor = accent.copy(alpha = 0.45f),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(text = badge, color = accent)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun FriendsScreen(
    state: UiState<SocialBundle>,
    currentUserId: String,
    myProfile: PlayerProfile?,
    feedbackMessage: String?,
    onSendRequest: (PlayerProfile) -> Unit,
    onRespondRequest: (String, Boolean) -> Unit,
    onClearFeedback: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        BasketMotionTopBar(title = stringResource(R.string.friends_title), onBack = onBack)

        when (state) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CourtGold)
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    ErrorBanner(message = state.message)
                }
            }

            is UiState.Success -> {
                val bundle = state.data
                val incomingPending = bundle.friendRequests.filter {
                    it.status == "pending" && it.toUid == currentUserId
                }
                val accepted = bundle.friendRequests.filter { it.status == "accepted" }
                val connectedUids = bundle.friendRequests
                    .filter { it.status == "pending" || it.status == "accepted" }
                    .flatMap { listOf(it.fromUid, it.toUid) }
                    .toSet()

                val discoverable = bundle.discoverablePlayers.filter { p ->
                    p.userId != currentUserId &&
                        (searchQuery.isBlank() ||
                            p.displayName.contains(searchQuery, ignoreCase = true) ||
                            p.position.contains(searchQuery, ignoreCase = true))
                }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (feedbackMessage != null) {
                        item {
                            GlassCourtCard(
                                accentColor = EmeraldSuccess.copy(alpha = 0.5f),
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

                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(stringResource(R.string.friends_search_hint)) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("friends_search_input")
                        )
                    }

                    if (incomingPending.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.friends_incoming_fmt, incomingPending.size),
                                style = MaterialTheme.typography.titleLarge,
                                color = CourtGold
                            )
                        }
                        items(incomingPending, key = { it.id }) { req ->
                            GlassCourtCard(accentColor = CourtGold.copy(alpha = 0.45f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = req.fromName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = stringResource(R.string.friends_wants_connect, req.fromPosition),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        IconButton(
                                            onClick = { onRespondRequest(req.id, false) },
                                            modifier = Modifier.testTag("decline_friend_${req.id}")
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.friends_decline), tint = CrimsonAlert)
                                        }
                                        IconButton(
                                            onClick = { onRespondRequest(req.id, true) },
                                            modifier = Modifier.testTag("accept_friend_${req.id}")
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.friends_accept), tint = EmeraldSuccess)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = stringResource(R.string.friends_connected_fmt, accepted.size),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }

                    if (accepted.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Filled.PersonAdd,
                                title = stringResource(R.string.friends_empty_title),
                                subtitle = stringResource(R.string.friends_empty_desc)
                            )
                        }
                    } else {
                        items(accepted, key = { it.id }) { req ->
                            val peerUid = if (req.fromUid == currentUserId) req.toUid else req.fromUid
                            val peerName = if (req.fromUid == currentUserId) req.toName else req.fromName
                            val peerProfile = bundle.discoverablePlayers.firstOrNull { it.userId == peerUid }
                            GlassCourtCard(accentColor = EmeraldSuccess.copy(alpha = 0.35f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = peerProfile?.displayName ?: peerName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = if (peerProfile != null) {
                                                "${peerProfile.position} • ${peerProfile.shootingRating} / ${peerProfile.dribblingRating}"
                                            } else {
                                                stringResource(R.string.social_connected)
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                    if (peerProfile != null) {
                                        val myOvr = myProfile?.overallRating ?: 72L
                                        val delta = myOvr - peerProfile.overallRating
                                        StatusPill(
                                            text = "OVR ${peerProfile.overallRating} (${if (delta >= 0) "+$delta" else "$delta"})",
                                            color = if (delta >= 0) EmeraldSuccess else ElectricCyan
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.friends_discover_fmt, discoverable.size),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }

                    items(discoverable, key = { it.userId }) { player ->
                        val alreadyLinked = player.userId in connectedUids
                        GlassCourtCard(accentColor = BorderSubtle) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = player.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${player.position} • ${player.skillLevel} • OVR ${player.overallRating}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                if (alreadyLinked) {
                                    StatusPill(text = stringResource(R.string.friends_linked), color = ElectricCyan)
                                } else {
                                    OutlinedButton(
                                        onClick = { onSendRequest(player) },
                                        modifier = Modifier.testTag("add_friend_${player.userId}")
                                    ) {
                                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.friends_add))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LeaderboardsScreen(
    state: UiState<SocialBundle>,
    currentUserId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedMetric by remember { mutableStateOf("Overall") }
    var selectedPosition by remember { mutableStateOf("All") }
    val metrics = listOf("Overall", "Shooting", "Dribbling", "Total Reps")
    val positions = listOf("All") + BasketMotionCatalog.positions

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        BasketMotionTopBar(title = stringResource(R.string.leaderboards_title), onBack = onBack)

        when (state) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CourtGold)
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    ErrorBanner(message = state.message)
                }
            }

            is UiState.Success -> {
                val ranked = remember(state.data.discoverablePlayers, selectedMetric, selectedPosition) {
                    state.data.discoverablePlayers
                        .filter { selectedPosition == "All" || it.position == selectedPosition }
                        .sortedByDescending { p ->
                            when (selectedMetric) {
                                "Shooting" -> p.shootingRating
                                "Dribbling" -> p.dribblingRating
                                "Total Reps" -> p.totalReps
                                else -> p.overallRating
                            }
                        }
                }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(metrics) { metric ->
                                val metricLabel = when (metric) {
                                    "Shooting" -> stringResource(R.string.leaderboard_metric_shooting)
                                    "Dribbling" -> stringResource(R.string.leaderboard_metric_dribbling)
                                    "Total Reps" -> stringResource(R.string.leaderboard_metric_reps)
                                    else -> stringResource(R.string.leaderboard_metric_overall)
                                }
                                FilterChip(
                                    selected = selectedMetric == metric,
                                    onClick = { selectedMetric = metric },
                                    label = { Text(metricLabel) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CourtGold,
                                        selectedLabelColor = ObsidianBg
                                    )
                                )
                            }
                        }
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(positions) { pos ->
                                FilterChip(
                                    selected = selectedPosition == pos,
                                    onClick = { selectedPosition = pos },
                                    label = { Text(if (pos == "All") stringResource(R.string.stats_filter_all) else pos) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricCyan,
                                        selectedLabelColor = ObsidianBg
                                    )
                                )
                            }
                        }
                    }

                    if (ranked.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Filled.Leaderboard,
                                title = stringResource(R.string.leaderboard_empty_title),
                                subtitle = stringResource(R.string.leaderboard_empty_desc)
                            )
                        }
                    } else {
                        itemsIndexed(ranked, key = { _, p -> p.userId }) { index, player ->
                            val isMe = player.userId == currentUserId
                            val metricVal = when (selectedMetric) {
                                "Shooting" -> "${player.shootingRating}"
                                "Dribbling" -> "${player.dribblingRating}"
                                "Total Reps" -> "${player.totalReps}"
                                else -> "${player.overallRating}"
                            }
                            val metricLabel = when (selectedMetric) {
                                "Shooting" -> stringResource(R.string.leaderboard_metric_shooting)
                                "Dribbling" -> stringResource(R.string.leaderboard_metric_dribbling)
                                "Total Reps" -> stringResource(R.string.leaderboard_metric_reps)
                                else -> stringResource(R.string.leaderboard_metric_overall)
                            }
                            val rankColor = when (index) {
                                0 -> CourtGold
                                1 -> ElectricCyan
                                2 -> CourtAmber
                                else -> TextSecondary
                            }

                            GlassCourtCard(
                                accentColor = if (isMe) CourtGold else BorderSubtle
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(rankColor.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "#${index + 1}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = rankColor
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isMe) stringResource(R.string.leaderboard_you_suffix, player.displayName) else player.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "${player.position} • ${player.skillLevel} • ${player.totalSessions}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = metricVal,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = rankColor
                                        )
                                        Text(
                                            text = metricLabel.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
