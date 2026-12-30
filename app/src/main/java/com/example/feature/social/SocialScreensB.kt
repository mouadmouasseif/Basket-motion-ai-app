package com.example.feature.social

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.camera.QrCodeUtils
import com.example.core.camera.QrScannerPreview
import com.example.core.common.UiState
import com.example.core.designsystem.BasketMotionTopBar
import com.example.core.designsystem.BorderSubtle
import com.example.core.designsystem.CharcoalCard
import com.example.core.designsystem.CourtAmber
import com.example.core.designsystem.CourtGold
import com.example.core.designsystem.ElectricCyan
import com.example.core.designsystem.EmeraldSuccess
import com.example.core.designsystem.EmptyStatePanel
import com.example.core.designsystem.ErrorBanner
import com.example.core.designsystem.GlassCourtCard
import com.example.core.designsystem.GoldPrimaryButton
import com.example.core.designsystem.ObsidianBg
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.TextPrimary
import com.example.core.designsystem.TextSecondary
import androidx.compose.material.icons.filled.SportsBasketball
import com.example.core.designsystem.CharcoalElevated
import com.example.core.designsystem.CrimsonAlert
import com.example.core.social.ContestFormat
import com.example.core.social.ContestFriend
import com.example.core.social.computePlayerSeasonRecord
import com.example.core.social.maxPlayersForMode
import com.example.core.social.resolveContestInviteCandidates
import com.example.domain.model.Challenge
import com.example.domain.model.NotificationItem
import com.example.domain.model.Team
import androidx.compose.foundation.layout.heightIn

@Composable
fun TeamsScreen(
    state: UiState<SocialBundle>,
    feedbackMessage: String?,
    onCreateTeam: (name: String, tag: String) -> Unit,
    onJoinTeamByCode: (code: String) -> Unit,
    onClearFeedback: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var showQrTeam by remember { mutableStateOf<Team?>(null) }
    var showScannerDialog by remember { mutableStateOf(false) }
    var joinCodeInput by remember { mutableStateOf("") }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) showScannerDialog = true
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        topBar = {
            BasketMotionTopBar(
                title = stringResource(R.string.teams_title),
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = {
                            if (hasCameraPermission) {
                                showScannerDialog = true
                            } else {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.testTag("scan_team_qr_button")
                    ) {
                        Icon(
                            Icons.Filled.QrCodeScanner,
                            contentDescription = "Scan Team QR",
                            tint = ElectricCyan
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = CourtGold,
                contentColor = ObsidianBg,
                modifier = Modifier.testTag("create_team_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Create Team")
            }
        }
    ) { innerPadding ->
        when (state) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = CourtGold)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorBanner(message = state.message)
                }
            }

            is UiState.Success -> {
                val bundle = state.data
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

                    // Join by code or QR
                    item {
                        GlassCourtCard(accentColor = ElectricCyan.copy(alpha = 0.45f)) {
                            Text(
                                text = stringResource(R.string.teams_join_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = joinCodeInput,
                                    onValueChange = { joinCodeInput = it.uppercase().take(6) },
                                    label = { Text(stringResource(R.string.teams_join_code_label)) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("team_join_code_input")
                                )
                                Button(
                                    onClick = {
                                        onJoinTeamByCode(joinCodeInput)
                                        joinCodeInput = ""
                                    },
                                    enabled = joinCodeInput.trim().length == 6,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricCyan,
                                        contentColor = ObsidianBg
                                    ),
                                    modifier = Modifier
                                        .height(54.dp)
                                        .testTag("team_join_submit_button")
                                ) {
                                    Text(stringResource(R.string.teams_join_btn), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = stringResource(R.string.teams_my_squads_fmt, bundle.myTeams.size),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }

                    if (bundle.myTeams.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Filled.Group,
                                title = stringResource(R.string.teams_empty_title),
                                subtitle = stringResource(R.string.teams_empty_desc)
                            )
                        }
                    } else {
                        items(bundle.myTeams, key = { it.id }) { team ->
                            GlassCourtCard(accentColor = CourtGold.copy(alpha = 0.4f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            StatusPill(text = team.tag, color = CourtGold)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = team.name,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = TextPrimary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Code: ${team.joinCode} • ${team.memberUids.size} members • ${team.wins}W-${team.losses}L",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                        if (team.memberNames.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Roster: ${team.memberNames.joinToString(", ")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ElectricCyan
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { showQrTeam = team },
                                        modifier = Modifier.testTag("team_qr_button_${team.id}")
                                    ) {
                                        Icon(
                                            Icons.Filled.QrCode2,
                                            contentDescription = "Show Team QR",
                                            tint = CourtGold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val otherTeams = bundle.discoverableTeams.filter { pub ->
                        bundle.myTeams.none { it.id == pub.id }
                    }
                    if (otherTeams.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.teams_discover_fmt, otherTeams.size),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                        }
                        items(otherTeams, key = { it.id }) { team ->
                            GlassCourtCard(accentColor = BorderSubtle) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "[${team.tag}] ${team.name}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "${team.memberUids.size} • ${team.joinCode}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                    OutlinedButton(onClick = { onJoinTeamByCode(team.joinCode) }) {
                                        Text(stringResource(R.string.teams_join_btn))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var tag by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = CharcoalCard,
            title = { Text(stringResource(R.string.teams_create_dialog_title), color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(50) },
                        label = { Text(stringResource(R.string.teams_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("create_team_name_input")
                    )
                    OutlinedTextField(
                        value = tag,
                        onValueChange = { tag = it.uppercase().take(5) },
                        label = { Text(stringResource(R.string.teams_tag_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("create_team_tag_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateTeam(name, tag)
                        showCreateDialog = false
                    },
                    enabled = name.trim().length >= 2,
                    colors = ButtonDefaults.buttonColors(containerColor = CourtGold, contentColor = ObsidianBg)
                ) {
                    Text(stringResource(R.string.teams_create_btn), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(stringResource(R.string.profile_cancel), color = TextSecondary)
                }
            }
        )
    }

    val qrTarget = showQrTeam
    if (qrTarget != null) {
        val qrBitmap = remember(qrTarget.joinCode) {
            QrCodeUtils.generateQrBitmap("BASKETMOTION:TEAM:${qrTarget.joinCode}", 512)
        }
        AlertDialog(
            onDismissRequest = { showQrTeam = null },
            containerColor = CharcoalCard,
            title = { Text("[${qrTarget.tag}] ${qrTarget.name}", color = TextPrimary) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Team QR Code",
                            modifier = Modifier
                                .size(220.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    StatusPill(text = qrTarget.joinCode, color = CourtGold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.teams_qr_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showQrTeam = null }) {
                    Text(stringResource(R.string.teams_done_btn), color = CourtGold)
                }
            }
        )
    }

    if (showScannerDialog && hasCameraPermission) {
        AlertDialog(
            onDismissRequest = { showScannerDialog = false },
            containerColor = CharcoalCard,
            title = { Text(stringResource(R.string.teams_scan_qr_title), color = TextPrimary) },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    QrScannerPreview(
                        onCodeScanned = { rawCode ->
                            showScannerDialog = false
                            onJoinTeamByCode(rawCode)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showScannerDialog = false }) {
                    Text(stringResource(R.string.teams_close_btn), color = TextSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChallengesScreen(
    state: UiState<SocialBundle>,
    currentUserId: String,
    feedbackMessage: String?,
    onCreateChallenge: (title: String, mode: String, category: String, targetReps: Int, format: String) -> Unit,
    onStartShootingContest: (title: String, targetReps: Int, invitedFriendUid: String?, format: String) -> Unit,
    onOpenArena: (challengeId: String) -> Unit,
    onAcceptInvite: (NotificationItem) -> Unit,
    onJoinChallenge: (Challenge) -> Unit,
    onSubmitScore: (Challenge, Int) -> Unit,
    onClearFeedback: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var modeFilter by remember { mutableStateOf("All") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showQuickContestDialog by remember { mutableStateOf(false) }
    var scoreTargetChallenge by remember { mutableStateOf<Challenge?>(null) }
    val modes = listOf("All", "1v1", "3v3", "5v5")

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        topBar = {
            BasketMotionTopBar(title = stringResource(R.string.challenges_title), onBack = onBack)
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = CourtGold,
                contentColor = ObsidianBg,
                modifier = Modifier.testTag("create_challenge_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Create Challenge")
            }
        }
    ) { innerPadding ->
        when (state) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = CourtGold)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorBanner(message = state.message)
                }
            }

            is UiState.Success -> {
                val filtered = remember(state.data.challenges, modeFilter) {
                    state.data.challenges.filter { modeFilter == "All" || it.mode == modeFilter }
                }
                val incomingInvites = remember(state.data.notifications) {
                    state.data.notifications.filter {
                        it.type == "CHALLENGE_INVITE" && !it.read && !it.referenceId.isNullOrBlank()
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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

                    // Season W-L Banner
                    item {
                        val season = remember(state.data.challenges, currentUserId) {
                            computePlayerSeasonRecord(state.data.challenges, currentUserId)
                        }
                        GlassCourtCard(
                            accentColor = ElectricCyan.copy(alpha = 0.45f),
                            modifier = Modifier.testTag("challenges_season_record")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.season_record_title),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.season_record_wl_fmt,
                                            season.wins,
                                            season.losses,
                                            season.ties
                                        ),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(
                                        text = stringResource(R.string.season_streak_fmt, season.currentStreak),
                                        color = if (season.currentStreak > 0) EmeraldSuccess else TextSecondary
                                    )
                                    StatusPill(
                                        text = stringResource(R.string.season_trophies_fmt, season.tournamentsWon),
                                        color = CourtGold
                                    )
                                }
                            }
                        }
                    }

                    // Featured Live Shooting Contest / Bracket Hero Card
                    item {
                        GlassCourtCard(
                            accentColor = CourtGold.copy(alpha = 0.7f),
                            onClick = { showQuickContestDialog = true },
                            modifier = Modifier.testTag("start_1v1_contest_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(text = stringResource(R.string.contest_status_live), color = CrimsonAlert)
                                StatusPill(text = "1v1 • BO3 • 4P BRACKET", color = ElectricCyan)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.contest_hero_title),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.contest_hero_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            GoldPrimaryButton(
                                text = stringResource(R.string.contest_hero_cta),
                                onClick = { showQuickContestDialog = true },
                                testTag = "start_1v1_contest_button"
                            )
                        }
                    }

                    // Incoming Friend Challenge Invites
                    if (incomingInvites.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.contest_invites_header_fmt, incomingInvites.size),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = ElectricCyan
                            )
                        }
                        items(incomingInvites, key = { it.id }) { invite ->
                            GlassCourtCard(
                                accentColor = ElectricCyan.copy(alpha = 0.6f),
                                onClick = { onAcceptInvite(invite) },
                                modifier = Modifier.testTag("accept_invite_${invite.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = invite.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = invite.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = { onAcceptInvite(invite) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ElectricCyan,
                                            contentColor = ObsidianBg
                                        ),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text(stringResource(R.string.contest_open_arena_btn), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(modes) { mode ->
                                FilterChip(
                                    selected = modeFilter == mode,
                                    onClick = { modeFilter = mode },
                                    label = { Text(if (mode == "All") stringResource(R.string.stats_filter_all) else mode) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CourtGold,
                                        selectedLabelColor = ObsidianBg
                                    )
                                )
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Filled.EmojiEvents,
                                title = stringResource(R.string.challenges_empty_title),
                                subtitle = stringResource(R.string.challenges_empty_desc),
                                actionLabel = stringResource(R.string.challenges_host_cta),
                                onAction = { showCreateDialog = true }
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { challenge ->
                            val joined = currentUserId in challenge.participantUids
                            val myScore = challenge.participantScores[currentUserId] ?: 0L
                            val modeAccent = when (challenge.mode) {
                                "1v1" -> CourtGold
                                "3v3" -> ElectricCyan
                                else -> CourtAmber
                            }

                            GlassCourtCard(
                                accentColor = modeAccent.copy(alpha = 0.45f),
                                onClick = { onOpenArena(challenge.id) },
                                modifier = Modifier.testTag("challenge_card_${challenge.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(text = challenge.mode, color = modeAccent)
                                        when (ContestFormat.fromWire(challenge.format)) {
                                            ContestFormat.BEST_OF_3 -> StatusPill(
                                                text = stringResource(R.string.contest_format_bo3_short),
                                                color = ElectricCyan
                                            )
                                            ContestFormat.BRACKET_4 -> StatusPill(
                                                text = stringResource(R.string.contest_format_bracket_short),
                                                color = CourtGold
                                            )
                                            ContestFormat.SINGLE -> StatusPill(text = challenge.category, color = TextSecondary)
                                        }
                                    }
                                    StatusPill(
                                        text = when (challenge.status) {
                                            "active" -> stringResource(R.string.contest_status_live)
                                            "completed" -> stringResource(R.string.contest_status_final)
                                            else -> challenge.status.uppercase()
                                        },
                                        color = when (challenge.status) {
                                            "completed" -> EmeraldSuccess
                                            "active" -> CrimsonAlert
                                            else -> ElectricCyan
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = challenge.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val cap = maxPlayersForMode(challenge.mode, challenge.format)
                                Text(
                                    text = "${challenge.creatorName} • ${challenge.targetReps} reps • ${challenge.participantUids.size}/$cap",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )

                                if (challenge.participantScores.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    val bestScore = challenge.participantScores.values.maxOrNull() ?: 0L
                                    Text(
                                        text = "$bestScore | $myScore" +
                                            if (challenge.winnerId == currentUserId) " • 🏆" else "",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (challenge.winnerId == currentUserId) EmeraldSuccess else CourtGold
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (!joined && challenge.status == "open") {
                                        GoldPrimaryButton(
                                            text = stringResource(R.string.challenges_join_fmt, challenge.mode),
                                            onClick = { onJoinChallenge(challenge) },
                                            modifier = Modifier.weight(1f),
                                            testTag = "join_challenge_${challenge.id}"
                                        )
                                    } else {
                                        GoldPrimaryButton(
                                            text = stringResource(R.string.contest_open_arena_btn),
                                            onClick = { onOpenArena(challenge.id) },
                                            modifier = Modifier.weight(1f),
                                            testTag = "open_arena_${challenge.id}"
                                        )
                                    }
                                    if (joined && challenge.status != "completed") {
                                        OutlinedButton(
                                            onClick = { scoreTargetChallenge = challenge },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("submit_score_${challenge.id}")
                                        ) {
                                            Text(
                                                if (myScore > 0L) {
                                                    stringResource(R.string.challenges_update_score)
                                                } else {
                                                    stringResource(R.string.challenges_submit_score)
                                                }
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

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var mode by remember { mutableStateOf("1v1") }
        var category by remember { mutableStateOf("SHOOTING") }
        var format by remember { mutableStateOf(ContestFormat.SINGLE) }
        var repsInput by remember { mutableStateOf("25") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = CharcoalCard,
            title = { Text(stringResource(R.string.challenges_create_title), color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(70) },
                        label = { Text(stringResource(R.string.challenges_title_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("challenge_title_input")
                    )
                    Text(stringResource(R.string.contest_format_label), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ContestFormat.entries.forEach { fmt ->
                            FilterChip(
                                selected = format == fmt,
                                onClick = {
                                    format = fmt
                                    if (fmt != ContestFormat.SINGLE) mode = "1v1"
                                },
                                label = {
                                    Text(
                                        when (fmt) {
                                            ContestFormat.SINGLE -> stringResource(R.string.contest_format_single)
                                            ContestFormat.BEST_OF_3 -> stringResource(R.string.contest_format_bo3)
                                            ContestFormat.BRACKET_4 -> stringResource(R.string.contest_format_bracket)
                                        }
                                    )
                                },
                                modifier = Modifier.testTag("create_format_chip_${fmt.wireValue}")
                            )
                        }
                    }
                    if (format == ContestFormat.SINGLE) {
                        Text(stringResource(R.string.challenges_mode_label), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("1v1", "3v3", "5v5").forEach { m ->
                                FilterChip(
                                    selected = mode == m,
                                    onClick = { mode = m },
                                    label = { Text(m) }
                                )
                            }
                        }
                    }
                    Text(stringResource(R.string.challenges_category_label), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("SHOOTING", "DRIBBLING", "MOVES").forEach { c ->
                            FilterChip(
                                selected = category == c,
                                onClick = { category = c },
                                label = { Text(c) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = repsInput,
                        onValueChange = { repsInput = it.filter(Char::isDigit).take(3) },
                        label = { Text(stringResource(R.string.challenges_target_reps_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateChallenge(
                            title,
                            mode,
                            category,
                            repsInput.toIntOrNull() ?: 25,
                            format.wireValue
                        )
                        showCreateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CourtGold, contentColor = ObsidianBg)
                ) {
                    Text(stringResource(R.string.challenges_launch_lobby), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(stringResource(R.string.profile_cancel), color = TextSecondary)
                }
            }
        )
    }

    val target = scoreTargetChallenge
    if (target != null) {
        var scoreInput by remember { mutableStateOf("84") }
        AlertDialog(
            onDismissRequest = { scoreTargetChallenge = null },
            containerColor = CharcoalCard,
            title = { Text(stringResource(R.string.challenges_submit_dialog_title, target.mode), color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.challenges_submit_dialog_desc, target.title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = scoreInput,
                        onValueChange = { scoreInput = it.filter(Char::isDigit).take(3) },
                        label = { Text(stringResource(R.string.challenges_score_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("challenge_score_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val score = (scoreInput.toIntOrNull() ?: 75).coerceIn(1, 100)
                        onSubmitScore(target, score)
                        scoreTargetChallenge = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CourtGold, contentColor = ObsidianBg)
                ) {
                    Text(stringResource(R.string.challenges_submit_btn), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { scoreTargetChallenge = null }) {
                    Text(stringResource(R.string.profile_cancel), color = TextSecondary)
                }
            }
        )
    }

    if (showQuickContestDialog) {
        val bundle = (state as? UiState.Success)?.data
        val inviteCandidates = remember(currentUserId, bundle?.friendRequests, bundle?.discoverablePlayers) {
            resolveContestInviteCandidates(
                currentUserId = currentUserId,
                excludedUids = emptySet(),
                friendRequests = bundle?.friendRequests.orEmpty(),
                discoverablePlayers = bundle?.discoverablePlayers.orEmpty()
            )
        }
        var title by remember { mutableStateOf("1v1 Shooting Showdown") }
        var targetReps by remember { mutableStateOf(15) }
        var selectedFormat by remember { mutableStateOf(ContestFormat.SINGLE) }
        var selectedFriendUid by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showQuickContestDialog = false },
            containerColor = CharcoalCard,
            title = { Text(stringResource(R.string.contest_quick_dialog_title), color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(70) },
                        label = { Text(stringResource(R.string.challenges_title_label)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_contest_title_input")
                    )
                    Text(
                        text = stringResource(R.string.contest_format_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ContestFormat.entries.forEach { fmt ->
                            FilterChip(
                                selected = selectedFormat == fmt,
                                onClick = { selectedFormat = fmt },
                                label = {
                                    Text(
                                        when (fmt) {
                                            ContestFormat.SINGLE -> stringResource(R.string.contest_format_single)
                                            ContestFormat.BEST_OF_3 -> stringResource(R.string.contest_format_bo3)
                                            ContestFormat.BRACKET_4 -> stringResource(R.string.contest_format_bracket)
                                        }
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan,
                                    selectedLabelColor = ObsidianBg
                                ),
                                modifier = Modifier.testTag("quick_format_chip_${fmt.wireValue}")
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.challenges_target_reps_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 15, 25, 50).forEach { reps ->
                            FilterChip(
                                selected = targetReps == reps,
                                onClick = { targetReps = reps },
                                label = { Text("$reps") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CourtGold,
                                    selectedLabelColor = ObsidianBg
                                )
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.contest_invite_optional_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    if (inviteCandidates.isEmpty()) {
                        Text(
                            text = stringResource(R.string.contest_open_lobby_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 160.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedFriendUid == null,
                                    onClick = { selectedFriendUid = null },
                                    label = { Text(stringResource(R.string.contest_open_lobby_chip)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricCyan,
                                        selectedLabelColor = ObsidianBg
                                    )
                                )
                            }
                            items(inviteCandidates, key = { it.userId }) { candidate ->
                                FilterChip(
                                    selected = selectedFriendUid == candidate.userId,
                                    onClick = { selectedFriendUid = candidate.userId },
                                    label = {
                                        Text(
                                            text = if (candidate.isAcceptedFriend) {
                                                "★ ${candidate.displayName} (SHT ${candidate.shootingRating})"
                                            } else {
                                                "${candidate.displayName} (SHT ${candidate.shootingRating})"
                                            }
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CourtGold,
                                        selectedLabelColor = ObsidianBg
                                    )
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onStartShootingContest(title, targetReps, selectedFriendUid, selectedFormat.wireValue)
                        showQuickContestDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CourtGold, contentColor = ObsidianBg),
                    modifier = Modifier.testTag("launch_1v1_contest_confirm_button")
                ) {
                    Text(stringResource(R.string.contest_launch_cta), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickContestDialog = false }) {
                    Text(stringResource(R.string.profile_cancel), color = TextSecondary)
                }
            }
        )
    }
}
