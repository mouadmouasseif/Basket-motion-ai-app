package com.example.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.camera.DrillCueFeedbackController
import kotlinx.coroutines.delay
import java.util.Locale

private val REST_PRESET_SECONDS = listOf(30, 45, 60, 90)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RestTimerWidget(
    defaultDurationSeconds: Int,
    hapticsEnabled: Boolean,
    audioCuesEnabled: Boolean,
    onSelectDefaultDuration: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val feedback = remember(context) { DrillCueFeedbackController(context) }
    DisposableEffect(feedback) {
        onDispose { feedback.release() }
    }

    var selectedDuration by remember(defaultDurationSeconds) {
        mutableIntStateOf(defaultDurationSeconds.coerceIn(15, 300))
    }
    var remainingSeconds by remember(defaultDurationSeconds) {
        mutableIntStateOf(defaultDurationSeconds.coerceIn(15, 300))
    }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning) {
        while (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
            if (remainingSeconds == 0) {
                isRunning = false
                feedback.triggerRestTimerComplete(hapticsEnabled, audioCuesEnabled)
            }
        }
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)
    val progress = if (selectedDuration <= 0) 0f else (remainingSeconds.toFloat() / selectedDuration.toFloat()).coerceIn(0f, 1f)

    GlassCourtCard(
        accentColor = if (isRunning) ElectricCyan.copy(alpha = 0.7f) else BorderSubtle,
        modifier = modifier.testTag("rest_timer_widget")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Timer, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = stringResource(R.string.rest_timer_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = if (remainingSeconds == 0 && !isRunning) {
                            stringResource(R.string.rest_timer_done)
                        } else {
                            stringResource(R.string.rest_timer_subtitle)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (remainingSeconds == 0 && !isRunning) EmeraldSuccess else TextSecondary
                    )
                }
            }
            StatusPill(
                text = formatted,
                color = when {
                    remainingSeconds == 0 -> EmeraldSuccess
                    isRunning -> ElectricCyan
                    else -> CourtGold
                }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = if (remainingSeconds == 0) EmeraldSuccess else ElectricCyan,
            trackColor = CharcoalElevated,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )

        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            REST_PRESET_SECONDS.forEach { preset ->
                FilterChip(
                    selected = selectedDuration == preset,
                    onClick = {
                        isRunning = false
                        selectedDuration = preset
                        remainingSeconds = preset
                        onSelectDefaultDuration(preset)
                    },
                    label = { Text("${preset}s") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyan,
                        selectedLabelColor = ObsidianBg
                    ),
                    modifier = Modifier.testTag("rest_timer_preset_$preset")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    if (remainingSeconds == 0) {
                        remainingSeconds = selectedDuration
                    }
                    isRunning = !isRunning
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) CourtAmber else ElectricCyan,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("rest_timer_toggle_button")
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isRunning) {
                        stringResource(R.string.rest_timer_pause)
                    } else {
                        stringResource(R.string.rest_timer_start)
                    },
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(
                onClick = {
                    isRunning = false
                    remainingSeconds = selectedDuration
                },
                modifier = Modifier.testTag("rest_timer_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.rest_timer_reset),
                    tint = TextSecondary
                )
            }
        }
    }
}
