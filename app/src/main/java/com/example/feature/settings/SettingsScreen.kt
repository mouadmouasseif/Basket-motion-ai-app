package com.example.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.common.AppLanguage
import com.example.core.database.UserSettingsState
import com.example.core.designsystem.BasketMotionTopBar
import com.example.core.designsystem.BorderSubtle
import com.example.core.designsystem.CharcoalCard
import com.example.core.designsystem.CourtAmber
import com.example.core.designsystem.CourtGold
import com.example.core.designsystem.CrimsonAlert
import com.example.core.designsystem.ElectricCyan
import com.example.core.designsystem.EmeraldSuccess
import com.example.core.designsystem.ErrorBanner
import com.example.core.designsystem.GlassCourtCard
import com.example.core.designsystem.ObsidianBg
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.TextPrimary
import com.example.core.designsystem.TextSecondary
import com.example.core.notifications.WorkoutReminderScheduler
import com.example.core.notifications.computeNextReminderTrigger
import com.example.core.notifications.formatReminderTime

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettingsState,
    statusMessage: String?,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleSkeleton: (Boolean) -> Unit,
    onToggleAngles: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleAudioCues: (Boolean) -> Unit = {},
    onToggleVoiceCoach: (Boolean) -> Unit = {},
    onToggleNotifications: (Boolean) -> Unit,
    onToggleWorkoutReminder: (Boolean) -> Unit = {},
    onSetWorkoutReminderTime: (Int, Int) -> Unit = { _, _ -> },
    onSetRestTimerSeconds: (Int) -> Unit = {},
    onTogglePublicProfile: (Boolean) -> Unit,
    isDeviceOnline: Boolean = true,
    isGuestOffline: Boolean = false,
    pendingSyncCount: Int = 0,
    onToggleOfflineMode: (Boolean) -> Unit = {},
    onSyncPendingSessions: () -> Unit = {},
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var notificationDeniedNotice by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            notificationDeniedNotice = false
            onToggleWorkoutReminder(true)
        } else {
            notificationDeniedNotice = true
            onToggleWorkoutReminder(false)
        }
    }

    fun requestOrEnableReminder(targetEnabled: Boolean) {
        if (!targetEnabled) {
            notificationDeniedNotice = false
            onToggleWorkoutReminder(false)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        notificationDeniedNotice = false
        onToggleWorkoutReminder(true)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        BasketMotionTopBar(title = stringResource(R.string.settings_title), onBack = onBack)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (statusMessage != null) {
                item {
                    ErrorBanner(message = statusMessage)
                }
            }

            // Language (EN / FR / AR RTL)
            item {
                GlassCourtCard(accentColor = CourtGold.copy(alpha = 0.45f)) {
                    Text(
                        text = stringResource(R.string.language_label),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_language_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.language == lang,
                                onClick = { onSelectLanguage(lang) },
                                label = { Text(lang.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CourtGold,
                                    selectedLabelColor = ObsidianBg
                                ),
                                modifier = Modifier.testTag("lang_chip_${lang.code}")
                            )
                        }
                    }
                }
            }

            // Offline Training Mode
            item {
                val isEffectivelyOffline = isGuestOffline || settings.offlineTrainingMode || !isDeviceOnline
                GlassCourtCard(
                    accentColor = if (isEffectivelyOffline) CourtAmber.copy(alpha = 0.55f) else EmeraldSuccess.copy(alpha = 0.45f)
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
                            Icon(
                                imageVector = Icons.Filled.CloudOff,
                                contentDescription = stringResource(R.string.offline_mode_title),
                                tint = if (isEffectivelyOffline) CourtAmber else EmeraldSuccess
                            )
                            Text(
                                text = stringResource(R.string.offline_mode_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                        }
                        StatusPill(
                            text = when {
                                isGuestOffline -> stringResource(R.string.offline_status_guest)
                                settings.offlineTrainingMode -> stringResource(R.string.offline_status_manual)
                                !isDeviceOnline -> stringResource(R.string.offline_status_auto)
                                else -> stringResource(R.string.offline_status_online)
                            },
                            color = if (isEffectivelyOffline) CourtAmber else EmeraldSuccess
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.offline_mode_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    if (!isGuestOffline) {
                        SettingSwitchRow(
                            title = stringResource(R.string.offline_toggle_title),
                            subtitle = stringResource(R.string.offline_toggle_desc),
                            checked = settings.offlineTrainingMode,
                            onCheckedChange = onToggleOfflineMode
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.offline_whats_available),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    if (!isGuestOffline && pendingSyncCount > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onSyncPendingSessions,
                            enabled = isDeviceOnline && !settings.offlineTrainingMode,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldSuccess,
                                contentColor = ObsidianBg
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_sync_offline_button")
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null)
                            Spacer(modifier = Modifier.padding(4.dp))
                            Text(
                                text = stringResource(R.string.offline_sync_btn_fmt, pendingSyncCount),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Smart Workout Reminders & Rest Timer
            item {
                val nextTrigger = remember(
                    settings.activeWeeklyPlan,
                    settings.workoutReminderEnabled,
                    settings.workoutReminderHour,
                    settings.workoutReminderMinute
                ) {
                    if (settings.workoutReminderEnabled) {
                        computeNextReminderTrigger(
                            plan = settings.activeWeeklyPlan,
                            hour = settings.workoutReminderHour,
                            minute = settings.workoutReminderMinute
                        )
                    } else null
                }
                val timePresets = listOf(7 to 30, 12 to 30, 18 to 0, 20 to 0)
                val restPresets = listOf(30, 45, 60, 90)

                GlassCourtCard(
                    accentColor = if (settings.workoutReminderEnabled) EmeraldSuccess.copy(alpha = 0.55f) else CourtGold.copy(alpha = 0.45f)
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
                            Icon(Icons.Filled.Alarm, contentDescription = null, tint = CourtGold)
                            Text(
                                text = stringResource(R.string.reminders_section_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                        }
                        StatusPill(
                            text = formatReminderTime(settings.workoutReminderHour, settings.workoutReminderMinute),
                            color = if (settings.workoutReminderEnabled) EmeraldSuccess else TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    SettingSwitchRow(
                        title = stringResource(R.string.reminders_toggle_title),
                        subtitle = stringResource(R.string.reminders_toggle_desc),
                        checked = settings.workoutReminderEnabled,
                        onCheckedChange = ::requestOrEnableReminder,
                        switchTag = "settings_workout_reminder_switch"
                    )
                    if (notificationDeniedNotice) {
                        Text(
                            text = stringResource(R.string.reminders_permission_denied),
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonAlert
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Text(
                        text = stringResource(R.string.reminders_time_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        timePresets.forEach { (hr, min) ->
                            val selected = settings.workoutReminderHour == hr && settings.workoutReminderMinute == min
                            FilterChip(
                                selected = selected,
                                onClick = { onSetWorkoutReminderTime(hr, min) },
                                label = { Text(formatReminderTime(hr, min)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CourtGold,
                                    selectedLabelColor = ObsidianBg
                                ),
                                modifier = Modifier.testTag("reminder_time_${hr}_$min")
                            )
                        }
                    }
                    if (nextTrigger != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(
                                R.string.reminders_next_fmt,
                                nextTrigger.dayLabel,
                                formatReminderTime(settings.workoutReminderHour, settings.workoutReminderMinute),
                                nextTrigger.focusTitle
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSuccess
                        )
                    } else if (settings.workoutReminderEnabled && settings.activeWeeklyPlan == null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.reminders_no_plan_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = CourtAmber
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                WorkoutReminderScheduler.sendPreviewNotification(
                                    context = context,
                                    plan = settings.activeWeeklyPlan,
                                    languageCode = settings.language.code
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_test_reminder_button")
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = CourtGold)
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text(stringResource(R.string.reminders_test_button), color = CourtGold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.rest_timer_default_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        restPresets.forEach { sec ->
                            FilterChip(
                                selected = settings.restTimerSeconds == sec,
                                onClick = { onSetRestTimerSeconds(sec) },
                                label = { Text("${sec}s") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan,
                                    selectedLabelColor = ObsidianBg
                                ),
                                modifier = Modifier.testTag("settings_rest_preset_$sec")
                            )
                        }
                    }
                }
            }

            // AI Vision Settings
            item {
                GlassCourtCard(accentColor = ElectricCyan.copy(alpha = 0.45f)) {
                    Text(
                        text = stringResource(R.string.settings_vision_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_skeleton_title),
                        subtitle = stringResource(R.string.settings_skeleton_desc),
                        checked = settings.showSkeletonOverlay,
                        onCheckedChange = onToggleSkeleton
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_angles_title),
                        subtitle = stringResource(R.string.settings_angles_desc),
                        checked = settings.showAngleMetrics,
                        onCheckedChange = onToggleAngles
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_haptics_title),
                        subtitle = stringResource(R.string.settings_haptics_desc),
                        checked = settings.hapticFeedbackEnabled,
                        onCheckedChange = onToggleHaptics
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_audio_cues_title),
                        subtitle = stringResource(R.string.settings_audio_cues_desc),
                        checked = settings.audioCueEnabled,
                        onCheckedChange = onToggleAudioCues
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_voice_coach_title),
                        subtitle = stringResource(R.string.settings_voice_coach_desc),
                        checked = settings.voiceCoachEnabled,
                        onCheckedChange = onToggleVoiceCoach
                    )
                }
            }

            // Privacy & Notifications
            item {
                GlassCourtCard(accentColor = BorderSubtle) {
                    Text(
                        text = stringResource(R.string.settings_privacy_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_alerts_title),
                        subtitle = stringResource(R.string.settings_alerts_desc),
                        checked = settings.notificationsEnabled,
                        onCheckedChange = onToggleNotifications
                    )
                    Text(
                        text = stringResource(R.string.settings_fcm_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_public_title),
                        subtitle = stringResource(R.string.settings_public_desc),
                        checked = settings.publicProfile,
                        onCheckedChange = onTogglePublicProfile
                    )
                }
            }

            // Account Actions
            item {
                GlassCourtCard(accentColor = CrimsonAlert.copy(alpha = 0.4f)) {
                    Text(
                        text = stringResource(R.string.settings_account_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (isGuestOffline) {
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("settings_sign_in_google_button")
                        ) {
                            Text(stringResource(R.string.sign_in_google))
                        }
                    } else {
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("settings_sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                            Spacer(modifier = Modifier.padding(4.dp))
                            Text(stringResource(R.string.sign_out))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { showDeleteConfirm = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonAlert.copy(alpha = 0.18f),
                                contentColor = CrimsonAlert
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("settings_delete_account_button")
                        ) {
                            Icon(Icons.Filled.DeleteForever, contentDescription = null)
                            Spacer(modifier = Modifier.padding(4.dp))
                            Text(stringResource(R.string.delete_account), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CharcoalCard,
            title = { Text("Delete Account Permanently?", color = CrimsonAlert) },
            text = {
                Text(
                    text = "This permanently deletes your player profile, training sessions, AI analyses, and authentication account.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonAlert,
                        contentColor = TextPrimary
                    )
                ) {
                    Text("Delete Forever")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (switchTag != null) Modifier.testTag(switchTag) else Modifier
        )
    }
}
