package com.example.feature.shooting

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.BorderSubtle
import com.example.core.designsystem.CharcoalElevated
import com.example.core.designsystem.CourtAmber
import com.example.core.designsystem.CourtGold
import com.example.core.designsystem.ElectricCyan
import com.example.core.designsystem.EmeraldSuccess
import com.example.core.designsystem.GlassCourtCard
import com.example.core.designsystem.ObsidianBg
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.TextMuted
import com.example.core.designsystem.TextPrimary
import com.example.core.designsystem.TextSecondary
import com.example.data.repository.ShootingCoachReport
import com.example.domain.model.AiAnalysis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

private const val MAX_PHOTO_DIMENSION_PX = 1024
private const val TAG = "ShootingCoachPhoto"

suspend fun decodeResizedShootingBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
    try {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = max(info.size.width, info.size.height)
                if (longest > MAX_PHOTO_DIMENSION_PX) {
                    val scale = MAX_PHOTO_DIMENSION_PX.toFloat() / longest.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * scale).roundToInt().coerceAtLeast(1),
                        (info.size.height * scale).roundToInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } ?: return@withContext null

        val longest = max(raw.width, raw.height)
        if (longest <= MAX_PHOTO_DIMENSION_PX) {
            raw
        } else {
            val scale = MAX_PHOTO_DIMENSION_PX.toFloat() / longest.toFloat()
            val targetW = (raw.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (raw.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(raw, targetW, targetH, true)
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to decode shooting form image", e)
        null
    }
}

@Composable
fun ShootingReportSection(
    report: ShootingCoachReport,
    saveStatus: String?,
    modifier: Modifier = Modifier,
    badgeRes: Int = com.example.R.string.ai_form_review_badge,
    checklistTitleRes: Int = com.example.R.string.form_checklist,
    disclaimerRes: Int = com.example.R.string.coach_disclaimer_shooting
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Overview header card
        GlassCourtCard(accentColor = CourtGold.copy(alpha = 0.7f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = androidx.compose.ui.res.stringResource(badgeRes),
                    color = CourtGold
                )
                Text(
                    text = report.modelUsed,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = report.title,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = report.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            if (saveStatus != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = saveStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldSuccess
                )
            }
        }

        // Highlighted On-Court Focus Cue
        if (report.focusCue.isNotBlank()) {
            GlassCourtCard(accentColor = CourtAmber.copy(alpha = 0.75f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(CourtAmber.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.on_court_focus_cue),
                            tint = CourtAmber,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = androidx.compose.ui.res.stringResource(com.example.R.string.on_court_focus_cue),
                            style = MaterialTheme.typography.labelSmall,
                            color = CourtAmber
                        )
                        Text(
                            text = "\"${report.focusCue}\"",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Mechanical Diagnosis
        if (report.mechanicalDiagnosis.isNotBlank()) {
            GlassCourtCard(accentColor = BorderSubtle) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Psychology,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.example.R.string.mechanical_diagnosis),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = report.mechanicalDiagnosis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Priority Fixes
        if (report.priorityFixes.isNotEmpty()) {
            GlassCourtCard(accentColor = CourtGold.copy(alpha = 0.45f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        tint = CourtGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.example.R.string.priority_adjustments),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    report.priorityFixes.forEachIndexed { index, fix ->
                        Row(verticalAlignment = Alignment.Top) {
                            Surface(
                                shape = CircleShape,
                                color = CourtGold,
                                modifier = Modifier.size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ObsidianBg,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = fix,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Prescribed Drills
        if (report.recommendedDrills.isNotEmpty()) {
            GlassCourtCard(accentColor = BorderSubtle) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.FitnessCenter,
                        contentDescription = null,
                        tint = CourtAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.example.R.string.prescribed_drills),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    report.recommendedDrills.forEach { drill ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(CharcoalElevated)
                                .padding(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(CourtGold)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = drill,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Form / Execution Checklist
        if (report.formChecklist.isNotEmpty()) {
            GlassCourtCard(accentColor = EmeraldSuccess.copy(alpha = 0.4f)) {
                Text(
                    text = androidx.compose.ui.res.stringResource(checklistTitleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    report.formChecklist.forEach { item ->
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldSuccess,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = androidx.compose.ui.res.stringResource(disclaimerRes),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
fun SavedShootingReviewCard(
    analysis: AiAnalysis,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    GlassCourtCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        accentColor = BorderSubtle
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = analysis.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                if (analysis.focusAreas.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = analysis.focusAreas.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = CourtGold
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = androidx.compose.ui.res.stringResource(
                    if (expanded) com.example.R.string.collapse_review else com.example.R.string.expand_review
                ),
                tint = TextSecondary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = analysis.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = if (expanded) Int.MAX_VALUE else 2
        )
        if (expanded && analysis.recommendations.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            analysis.recommendations.forEach { rec ->
                Text(
                    text = "• $rec",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
        if (expanded) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = androidx.compose.ui.res.stringResource(com.example.R.string.model_label, analysis.modelUsed),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}
