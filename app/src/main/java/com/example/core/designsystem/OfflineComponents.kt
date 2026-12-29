package com.example.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun OfflineModeBanner(
    visible: Boolean,
    isGuestOffline: Boolean,
    isDeviceOnline: Boolean,
    pendingSyncCount: Int,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(),
        exit = shrinkVertically(),
        modifier = modifier
    ) {
        val accent = if (isDeviceOnline && pendingSyncCount > 0 && !isGuestOffline) {
            EmeraldSuccess
        } else {
            CourtAmber
        }
        Surface(
            color = CharcoalElevated,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("offline_mode_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isDeviceOnline && pendingSyncCount > 0 && !isGuestOffline) {
                            Icons.Filled.Sync
                        } else {
                            Icons.Filled.CloudOff
                        },
                        contentDescription = stringResource(R.string.offline_mode_title),
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isGuestOffline -> stringResource(R.string.offline_banner_guest)
                                !isDeviceOnline -> stringResource(R.string.offline_banner_no_net)
                                else -> stringResource(R.string.offline_banner_manual)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (pendingSyncCount > 0 && !isGuestOffline) {
                            Text(
                                text = stringResource(R.string.offline_pending_sync_fmt, pendingSyncCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                maxLines = 1
                            )
                        }
                    }
                }
                TextButton(
                    onClick = onActionClick,
                    modifier = Modifier.testTag("offline_banner_action_button")
                ) {
                    Text(
                        text = when {
                            isGuestOffline -> stringResource(R.string.offline_sign_in_btn)
                            isDeviceOnline && pendingSyncCount > 0 -> stringResource(R.string.offline_sync_now)
                            isDeviceOnline -> stringResource(R.string.offline_go_online_btn)
                            else -> stringResource(R.string.settings_title)
                        },
                        color = accent,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
fun OfflineCloudUnavailableCard(
    featureTitle: String,
    isGuestOffline: Boolean,
    onOpenCamera: () -> Unit,
    onSecondaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianBg)
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlassCourtCard(
            accentColor = CourtAmber.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.CloudOff,
                    contentDescription = stringResource(R.string.offline_mode_title),
                    tint = CourtAmber,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    StatusPill(
                        text = stringResource(R.string.offline_badge),
                        color = CourtAmber
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = featureTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isGuestOffline) {
                    stringResource(R.string.offline_cloud_guest_desc)
                } else {
                    stringResource(R.string.offline_cloud_desc)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onOpenCamera,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CourtGold,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("offline_open_camera_cta")
            ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.offline_train_camera_cta),
                    fontWeight = FontWeight.Bold
                )
            }
            if (onSecondaryAction != null && secondaryActionLabel != null) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onSecondaryAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("offline_secondary_cta")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudDone,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = secondaryActionLabel, color = ElectricCyan)
                }
            }
        }
    }
}
