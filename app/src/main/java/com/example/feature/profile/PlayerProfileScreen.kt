package com.example.feature.profile

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.common.UiState
import com.example.core.database.LocalAvatarStorage
import com.example.core.designsystem.BasketMotionTopBar
import com.example.core.designsystem.BorderSubtle
import com.example.core.designsystem.CharcoalCard
import com.example.core.designsystem.CourtAmber
import com.example.core.designsystem.CourtGold
import com.example.core.designsystem.ElectricCyan
import com.example.core.designsystem.EmeraldSuccess
import com.example.core.designsystem.ErrorBanner
import com.example.core.designsystem.GlassCourtCard
import com.example.core.designsystem.GoldPrimaryButton
import com.example.core.designsystem.ObsidianBg
import com.example.core.designsystem.ScoreRing
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.TelemetryStatCard
import com.example.core.designsystem.TextMuted
import com.example.core.designsystem.TextPrimary
import com.example.core.designsystem.TextSecondary
import com.example.domain.model.BasketMotionCatalog
import com.example.domain.model.PlayerProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerProfileScreen(
    profileState: UiState<PlayerProfile?>,
    isSaving: Boolean,
    onUpdateProfile: (
        displayName: String,
        position: String,
        skillLevel: String,
        dominantHand: String,
        heightCm: Int,
        weightKg: Int,
        trainingGoal: String
    ) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser = remember { Firebase.auth.currentUser }
    val userId = currentUser?.uid.orEmpty()

    var showEditDialog by remember { mutableStateOf(false) }
    var localAvatarBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(userId) {
        if (userId.isNotBlank()) {
            localAvatarBitmap = LocalAvatarStorage.loadAvatar(context, userId)
        }
    }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && userId.isNotBlank()) {
            scope.launch {
                val saved = LocalAvatarStorage.saveAvatarFromUri(context, userId, uri)
                if (saved != null) {
                    localAvatarBitmap = saved
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        BasketMotionTopBar(
            title = stringResource(R.string.profile_title),
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("profile_settings_icon")
                ) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.settings_title),
                        tint = TextPrimary
                    )
                }
            }
        )

        when (profileState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CourtGold)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorBanner(message = profileState.message)
                }
            }

            is UiState.Success -> {
                val profile = profileState.data
                if (profile == null) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ErrorBanner(message = stringResource(R.string.profile_title))
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            GlassCourtCard(accentColor = CourtGold.copy(alpha = 0.5f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clickable {
                                                avatarPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                            .testTag("profile_avatar_picker_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(68.dp)
                                                .clip(CircleShape)
                                                .background(CourtGold.copy(alpha = 0.16f))
                                                .border(1.5.dp, CourtGold.copy(alpha = 0.6f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val avatar = localAvatarBitmap
                                            when {
                                                avatar != null -> {
                                                    Image(
                                                        bitmap = avatar.asImageBitmap(),
                                                        contentDescription = profile.displayName,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                                currentUser?.photoUrl != null -> {
                                                    AsyncImage(
                                                        model = currentUser.photoUrl,
                                                        contentDescription = profile.displayName,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                                else -> {
                                                    Icon(
                                                        Icons.Filled.Person,
                                                        contentDescription = profile.displayName,
                                                        tint = CourtGold,
                                                        modifier = Modifier.size(34.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(CourtGold)
                                                .border(1.5.dp, ObsidianBg, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CameraAlt,
                                                contentDescription = stringResource(R.string.profile_avatar_change),
                                                tint = ObsidianBg,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = profile.displayName,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = TextPrimary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            StatusPill(text = profile.position, color = CourtGold)
                                            StatusPill(text = profile.skillLevel, color = ElectricCyan)
                                        }
                                    }
                                    if (localAvatarBitmap != null) {
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    LocalAvatarStorage.deleteAvatar(context, userId)
                                                    localAvatarBitmap = null
                                                }
                                            },
                                            modifier = Modifier.testTag("profile_avatar_remove_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = stringResource(R.string.profile_avatar_remove),
                                                tint = TextSecondary
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.profile_avatar_local_note),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                GoldPrimaryButton(
                                    text = stringResource(
                                        if (isSaving) R.string.profile_saving else R.string.profile_edit_btn
                                    ),
                                    icon = Icons.Filled.Edit,
                                    enabled = !isSaving,
                                    onClick = { showEditDialog = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "edit_profile_button"
                                )
                            }
                        }

                        item {
                            GlassCourtCard(accentColor = BorderSubtle) {
                                Text(
                                    text = stringResource(R.string.profile_ratings),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    ScoreRing(profile.overallRating.toInt(), stringResource(R.string.profile_rating_overall), accent = CourtGold)
                                    ScoreRing(profile.shootingRating.toInt(), stringResource(R.string.profile_rating_shooting), accent = CourtAmber)
                                    ScoreRing(profile.dribblingRating.toInt(), stringResource(R.string.profile_rating_handles), accent = ElectricCyan)
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                TelemetryStatCard(
                                    label = stringResource(R.string.profile_sessions),
                                    value = "${profile.totalSessions}",
                                    icon = Icons.Filled.SportsBasketball,
                                    accent = CourtGold,
                                    subtitle = "${profile.streakDays}d",
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryStatCard(
                                    label = stringResource(R.string.profile_total_reps),
                                    value = "${profile.totalReps}",
                                    icon = Icons.Filled.FitnessCenter,
                                    accent = EmeraldSuccess,
                                    subtitle = "${profile.totalMinutes}m",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        item {
                            GlassCourtCard(accentColor = BorderSubtle) {
                                Text(
                                    text = stringResource(R.string.profile_specs),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                SpecRow(stringResource(R.string.profile_dominant_hand), profile.dominantHand)
                                SpecRow(stringResource(R.string.profile_height), "${profile.heightCm} cm")
                                SpecRow(stringResource(R.string.profile_weight), "${profile.weightKg} kg")
                                SpecRow(
                                    stringResource(R.string.profile_discoverable),
                                    stringResource(if (profile.discoverable) R.string.profile_public else R.string.profile_private)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.profile_goal),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CourtGold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = profile.trainingGoal,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    if (showEditDialog) {
                        var name by remember { mutableStateOf(profile.displayName) }
                        var position by remember { mutableStateOf(profile.position) }
                        var level by remember { mutableStateOf(profile.skillLevel) }
                        var hand by remember { mutableStateOf(profile.dominantHand) }
                        var height by remember { mutableStateOf(profile.heightCm.toString()) }
                        var weight by remember { mutableStateOf(profile.weightKg.toString()) }
                        var goal by remember { mutableStateOf(profile.trainingGoal) }

                        AlertDialog(
                            onDismissRequest = { showEditDialog = false },
                            containerColor = CharcoalCard,
                            title = { Text(stringResource(R.string.profile_update_title), color = TextPrimary) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = name,
                                        onValueChange = { name = it },
                                        label = { Text(stringResource(R.string.profile_display_name)) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BasketMotionCatalog.positions.forEach { pos ->
                                            FilterChip(
                                                selected = position == pos,
                                                onClick = { position = pos },
                                                label = { Text(pos) }
                                            )
                                        }
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BasketMotionCatalog.skillLevels.forEach { lvl ->
                                            FilterChip(
                                                selected = level == lvl,
                                                onClick = { level = lvl },
                                                label = { Text(lvl) }
                                            )
                                        }
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BasketMotionCatalog.dominantHands.forEach { h ->
                                            FilterChip(
                                                selected = hand == h,
                                                onClick = { hand = h },
                                                label = { Text(h) }
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = height,
                                            onValueChange = { height = it.filter(Char::isDigit).take(3) },
                                            label = { Text("${stringResource(R.string.profile_height)} (cm)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = weight,
                                            onValueChange = { weight = it.filter(Char::isDigit).take(3) },
                                            label = { Text("${stringResource(R.string.profile_weight)} (kg)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    OutlinedTextField(
                                        value = goal,
                                        onValueChange = { goal = it },
                                        label = { Text(stringResource(R.string.profile_goal)) },
                                        maxLines = 2,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        onUpdateProfile(
                                            name,
                                            position,
                                            level,
                                            hand,
                                            height.toIntOrNull() ?: profile.heightCm.toInt(),
                                            weight.toIntOrNull() ?: profile.weightKg.toInt(),
                                            goal
                                        )
                                        showEditDialog = false
                                    },
                                    enabled = name.trim().length >= 2,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CourtGold,
                                        contentColor = ObsidianBg
                                    )
                                ) {
                                    Text(stringResource(R.string.profile_save), fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showEditDialog = false }) {
                                    Text(stringResource(R.string.profile_cancel), color = TextSecondary)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
    }
}
