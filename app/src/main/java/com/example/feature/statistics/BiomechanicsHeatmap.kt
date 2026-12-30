package com.example.feature.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.ai.BodyJoint
import com.example.core.ai.RecordedPoseFrame
import com.example.core.ai.RecordedSessionReplay
import com.example.core.ai.ShootingPhase
import com.example.core.designsystem.BorderSubtle
import com.example.core.designsystem.CharcoalCard
import com.example.core.designsystem.CharcoalElevated
import com.example.core.designsystem.CourtAmber
import com.example.core.designsystem.CourtGold
import com.example.core.designsystem.CrimsonAlert
import com.example.core.designsystem.ElectricCyan
import com.example.core.designsystem.EmeraldSuccess
import com.example.core.designsystem.GlassCourtCard
import com.example.core.designsystem.ObsidianBg
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.TextPrimary
import com.example.core.designsystem.TextSecondary
import com.example.domain.model.TrainingSession
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt

enum class HeatmapJointZone {
    SHOULDERS_CORE,
    SHOOTING_ELBOW,
    WRIST_RELEASE,
    KNEES,
    ANKLES_BASE
}

enum class StressSeverity {
    OPTIMAL,
    MODERATE,
    HIGH
}

data class JointStressPoint(
    val zone: HeatmapJointZone,
    val stressScore: Int,
    val subScoreAvg: Int,
    val severity: StressSeverity,
    val sessionCount: Int
)

data class ArcPoint(
    val normX: Float,
    val normY: Float
)

data class ShootingArcTrajectory(
    val sessionId: String,
    val label: String,
    val points: List<ArcPoint>,
    val releaseAngleDeg: Float,
    val apexHeightNorm: Float,
    val averageScore: Int,
    val isMeasuredReplay: Boolean
)

data class BiomechanicsHeatmapData(
    val jointStressPoints: List<JointStressPoint>,
    val highestStressZone: JointStressPoint?,
    val shootingArcs: List<ShootingArcTrajectory>,
    val idealBenchmarkArc: List<ArcPoint>,
    val hasMeasuredReplays: Boolean,
    val totalSessionsAnalyzed: Int
)

/**
 * Pure Kotlin aggregator combining recent [TrainingSession] biomechanics sub-scores
 * and any recorded [RecordedSessionReplay] pose kinematics into joint stress hotspots
 * and multi-session release arc trajectories.
 */
fun computeBiomechanicsHeatmapData(
    sessions: List<TrainingSession>,
    replays: List<RecordedSessionReplay> = emptyList()
): BiomechanicsHeatmapData {
    val recentSessions = sessions.take(15)
    val idealArc = buildIdealBenchmarkArc()
    if (recentSessions.isEmpty() && replays.isEmpty()) {
        return BiomechanicsHeatmapData(
            jointStressPoints = emptyList(),
            highestStressZone = null,
            shootingArcs = emptyList(),
            idealBenchmarkArc = idealArc,
            hasMeasuredReplays = false,
            totalSessionsAnalyzed = 0
        )
    }

    fun avgPositiveOrOverall(selector: (TrainingSession) -> Long): Pair<Int, Int> {
        val positive = recentSessions.map { selector(it).toInt() }.filter { it > 0 }
        if (positive.isNotEmpty()) {
            return positive.average().roundToInt().coerceIn(0, 100) to positive.size
        }
        val overall = recentSessions.map { it.overallScore.toInt() }.filter { it > 0 }
        return if (overall.isNotEmpty()) {
            overall.average().roundToInt().coerceIn(0, 100) to overall.size
        } else {
            72 to recentSessions.size
        }
    }

    val (avgBalance, balCount) = avgPositiveOrOverall { it.balanceScore }
    val (avgKnee, kneeCount) = avgPositiveOrOverall { it.kneeScore }
    val (avgElbow, elbowCount) = avgPositiveOrOverall { it.elbowScore }
    val (avgRelease, relCount) = avgPositiveOrOverall { it.releaseScore }
    val (avgFollow, folCount) = avgPositiveOrOverall { it.followThroughScore }

    // Incorporate replay elbow deviation when recorded shooting replays exist
    val matchingReplays = replays.filter { r ->
        recentSessions.isEmpty() || recentSessions.any { it.id == r.sessionId }
    }
    val replayElbowDeviation = matchingReplays
        .flatMap { it.frames }
        .filter { it.elbowAngleDeg > 0f && (it.phase == ShootingPhase.RELEASE.name || it.phase == ShootingPhase.LOADING.name) }
        .takeIf { it.isNotEmpty() }
        ?.let { frames ->
            frames.map { f ->
                val target = if (f.phase == ShootingPhase.RELEASE.name) 162f else 94f
                (abs(f.elbowAngleDeg - target) * 0.7f).coerceIn(0f, 35f)
            }.average().roundToInt()
        }

    val wristCombinedAvg = ((avgRelease * 0.55f) + (avgFollow * 0.45f)).roundToInt().coerceIn(0, 100)
    val baseCombinedAvg = ((avgBalance * 0.55f) + (avgKnee * 0.45f)).roundToInt().coerceIn(0, 100)

    val rawElbowStress = (100 - avgElbow).coerceIn(0, 100)
    val blendedElbowStress = if (replayElbowDeviation != null) {
        ((rawElbowStress * 0.7f) + (replayElbowDeviation * 0.3f)).roundToInt().coerceIn(0, 100)
    } else {
        rawElbowStress
    }

    val jointPoints = listOf(
        createStressPoint(HeatmapJointZone.SHOULDERS_CORE, avgBalance, 100 - avgBalance, balCount),
        createStressPoint(HeatmapJointZone.SHOOTING_ELBOW, avgElbow, blendedElbowStress, elbowCount),
        createStressPoint(HeatmapJointZone.WRIST_RELEASE, wristCombinedAvg, 100 - wristCombinedAvg, maxOf(relCount, folCount)),
        createStressPoint(HeatmapJointZone.KNEES, avgKnee, 100 - avgKnee, kneeCount),
        createStressPoint(HeatmapJointZone.ANKLES_BASE, baseCombinedAvg, 100 - baseCombinedAvg, maxOf(balCount, kneeCount))
    )

    val highest = jointPoints.maxByOrNull { it.stressScore }

    // Build shooting arc trajectories (up to 4 most recent shooting sessions/replays)
    val shootingSessions = recentSessions.filter {
        it.moduleType == "SHOOTING" || it.releaseScore > 0 || it.elbowScore > 0
    }.take(4)

    val arcs = mutableListOf<ShootingArcTrajectory>()
    var measuredCount = 0

    for (session in shootingSessions) {
        val replay = replays.firstOrNull { it.sessionId == session.id }
        val extracted = if (replay != null) extractWristReleaseArc(replay, session) else null
        if (extracted != null) {
            measuredCount++
            arcs.add(extracted)
        } else {
            arcs.add(synthesizeTelemetryEnvelopeArc(session))
        }
    }

    // If user imported a replay that doesn't match a Firestore session id yet, still show it!
    if (arcs.isEmpty() && replays.isNotEmpty()) {
        for (replay in replays.take(4)) {
            val extracted = extractWristReleaseArc(replay, null)
            if (extracted != null) {
                measuredCount++
                arcs.add(extracted)
            }
        }
    }

    return BiomechanicsHeatmapData(
        jointStressPoints = jointPoints,
        highestStressZone = highest,
        shootingArcs = arcs,
        idealBenchmarkArc = idealArc,
        hasMeasuredReplays = measuredCount > 0,
        totalSessionsAnalyzed = maxOf(recentSessions.size, replays.size)
    )
}

private fun createStressPoint(
    zone: HeatmapJointZone,
    subScoreAvg: Int,
    stressScore: Int,
    sessionCount: Int
): JointStressPoint {
    val clampedStress = stressScore.coerceIn(0, 100)
    val severity = when {
        clampedStress >= 38 -> StressSeverity.HIGH
        clampedStress >= 20 -> StressSeverity.MODERATE
        else -> StressSeverity.OPTIMAL
    }
    return JointStressPoint(
        zone = zone,
        stressScore = clampedStress,
        subScoreAvg = subScoreAvg.coerceIn(0, 100),
        severity = severity,
        sessionCount = sessionCount
    )
}

private fun buildIdealBenchmarkArc(): List<ArcPoint> {
    // Classic high-arc NBA wrist-to-release kinetic path: pocket -> set point -> high release -> follow-through
    val steps = 14
    return (0..steps).map { i ->
        val t = i / steps.toFloat()
        val y = (0.14f + 0.86f * (1f - (1f - t).pow(1.65f))).coerceIn(0.10f, 1.0f)
        ArcPoint(normX = t, normY = y)
    }
}

internal fun extractWristReleaseArc(
    replay: RecordedSessionReplay,
    session: TrainingSession?
): ShootingArcTrajectory? {
    if (replay.frames.size < 4) return null
    val wristKey = if (replay.preferRightHand) BodyJoint.RIGHT_WRIST.name else BodyJoint.LEFT_WRIST.name
    val shoulderKey = if (replay.preferRightHand) BodyJoint.RIGHT_SHOULDER.name else BodyJoint.LEFT_SHOULDER.name
    val hipKey = if (replay.preferRightHand) BodyJoint.RIGHT_HIP.name else BodyJoint.LEFT_HIP.name

    // Locate shot pocket -> release/follow-through window
    val loadingIdx = replay.frames.indexOfFirst {
        it.phase == ShootingPhase.LOADING.name || it.phase == ShootingPhase.PREPARATION.name
    }.takeIf { it >= 0 } ?: 0
    val tailFrames = replay.frames.drop(loadingIdx)
    val releaseEndIdx = tailFrames.indexOfLast {
        it.phase == ShootingPhase.RELEASE.name || it.phase == ShootingPhase.FOLLOW_THROUGH.name
    }.takeIf { it >= 3 } ?: tailFrames.lastIndex

    val window: List<RecordedPoseFrame> = tailFrames.take((releaseEndIdx + 1).coerceAtMost(tailFrames.size))
    if (window.size < 3) return null

    // Extract normalized height relative to hip (0) -> overhead reach (1)
    val rawPoints = window.mapNotNull { frame ->
        val wrist = frame.joints[wristKey] ?: return@mapNotNull null
        val shoulder = frame.joints[shoulderKey]
        val hip = frame.joints[hipKey]
        val torsoSpan = if (shoulder != null && hip != null) {
            abs(hip.y - shoulder.y).coerceAtLeast(0.12f)
        } else {
            0.28f
        }
        val baseLineY = hip?.y ?: (wrist.y + torsoSpan * 0.8f)
        // Image Y grows downward, so upward lift above hip = baseLineY - wrist.y
        val liftNorm = ((baseLineY - wrist.y) / (torsoSpan * 2.0f)).coerceIn(0.05f, 1.05f)
        liftNorm to wrist.x
    }

    if (rawPoints.size < 3) return null

    val resampled = resampleHeights(rawPoints.map { it.first }, targetCount = 15)
    val apex = resampled.maxOfOrNull { it.normY } ?: 0.8f
    val startY = resampled.first().normY
    val releaseIdx = (resampled.size * 0.72f).toInt().coerceIn(1, resampled.lastIndex)
    val dx = (resampled[releaseIdx].normX - resampled.first().normX).coerceAtLeast(0.2f)
    val dy = (resampled[releaseIdx].normY - startY).coerceAtLeast(0.05f)
    val angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat().coerceIn(28f, 68f)

    return ShootingArcTrajectory(
        sessionId = replay.sessionId,
        label = session?.moveName?.ifBlank { replay.moveName } ?: replay.moveName,
        points = resampled,
        releaseAngleDeg = angle,
        apexHeightNorm = apex,
        averageScore = session?.overallScore?.toInt() ?: 80,
        isMeasuredReplay = true
    )
}

private fun resampleHeights(heights: List<Float>, targetCount: Int): List<ArcPoint> {
    if (heights.isEmpty()) return emptyList()
    if (heights.size == 1) return listOf(ArcPoint(0f, heights[0]), ArcPoint(1f, heights[0]))
    return (0 until targetCount).map { idx ->
        val t = idx / (targetCount - 1).toFloat()
        val exact = t * (heights.size - 1)
        val lo = exact.toInt().coerceIn(0, heights.lastIndex)
        val hi = (lo + 1).coerceIn(0, heights.lastIndex)
        val frac = exact - lo
        val y = heights[lo] * (1f - frac) + heights[hi] * frac
        ArcPoint(normX = t, normY = y.coerceIn(0.05f, 1.05f))
    }
}

private fun synthesizeTelemetryEnvelopeArc(session: TrainingSession): ShootingArcTrajectory {
    val rel = (session.releaseScore.takeIf { it > 0 } ?: session.overallScore).coerceIn(40L, 100L) / 100f
    val elbow = (session.elbowScore.takeIf { it > 0 } ?: session.overallScore).coerceIn(40L, 100L) / 100f
    val apex = (0.48f + rel * 0.48f).coerceIn(0.45f, 0.98f)
    val startLift = (0.10f + elbow * 0.12f).coerceIn(0.08f, 0.24f)
    val steps = 14
    val pts = (0..steps).map { i ->
        val t = i / steps.toFloat()
        val curve = 1f - (1f - t).pow(1.35f + elbow * 0.55f)
        val y = (startLift + (apex - startLift) * curve).coerceIn(0.08f, 1.0f)
        ArcPoint(normX = t, normY = y)
    }
    val angle = (34f + rel * 24f).coerceIn(30f, 62f)
    return ShootingArcTrajectory(
        sessionId = session.id,
        label = session.moveName,
        points = pts,
        releaseAngleDeg = angle,
        apexHeightNorm = apex,
        averageScore = session.overallScore.toInt(),
        isMeasuredReplay = false
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BiomechanicsHeatmapCard(
    heatmapData: BiomechanicsHeatmapData,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Joint Stress, 1 = Shooting Arcs
    var selectedZone by remember(heatmapData.highestStressZone) {
        mutableStateOf(heatmapData.highestStressZone?.zone ?: HeatmapJointZone.SHOOTING_ELBOW)
    }

    GlassCourtCard(
        accentColor = CourtAmber.copy(alpha = 0.5f),
        modifier = modifier.testTag("stats_heatmap_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.heatmap_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = if (heatmapData.totalSessionsAnalyzed > 0) {
                        stringResource(R.string.heatmap_subtitle_fmt, heatmapData.totalSessionsAnalyzed)
                    } else {
                        stringResource(R.string.heatmap_empty_desc)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            if (heatmapData.highestStressZone != null) {
                StatusPill(
                    text = stringResource(
                        R.string.heatmap_peak_strain_badge,
                        heatmapData.highestStressZone.stressScore
                    ),
                    color = severityColor(heatmapData.highestStressZone.severity)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text(stringResource(R.string.heatmap_tab_joints)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CourtGold,
                    selectedLabelColor = ObsidianBg,
                    containerColor = CharcoalElevated,
                    labelColor = TextPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("stats_heatmap_tab_joints")
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = { Text(stringResource(R.string.heatmap_tab_arcs)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ElectricCyan,
                    selectedLabelColor = ObsidianBg,
                    containerColor = CharcoalElevated,
                    labelColor = TextPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("stats_heatmap_tab_arcs")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (heatmapData.totalSessionsAnalyzed == 0) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CharcoalElevated.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.heatmap_empty_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else if (selectedTab == 0) {
            JointStressHeatmapContent(
                points = heatmapData.jointStressPoints,
                selectedZone = selectedZone,
                onSelectZone = { selectedZone = it }
            )
        } else {
            ShootingArcTrajectoriesContent(
                arcs = heatmapData.shootingArcs,
                idealArc = heatmapData.idealBenchmarkArc,
                hasMeasuredReplays = heatmapData.hasMeasuredReplays
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JointStressHeatmapContent(
    points: List<JointStressPoint>,
    selectedZone: HeatmapJointZone,
    onSelectZone: (HeatmapJointZone) -> Unit
) {
    val activePoint = points.firstOrNull { it.zone == selectedZone } ?: points.firstOrNull()

    // Anatomical positions matching the shooter silhouette coordinates (fraction of Canvas size)
    val zoneCoords = remember {
        mapOf(
            HeatmapJointZone.WRIST_RELEASE to Offset(0.64f, 0.14f),
            HeatmapJointZone.SHOOTING_ELBOW to Offset(0.58f, 0.28f),
            HeatmapJointZone.SHOULDERS_CORE to Offset(0.45f, 0.30f),
            HeatmapJointZone.KNEES to Offset(0.50f, 0.68f),
            HeatmapJointZone.ANKLES_BASE to Offset(0.46f, 0.88f)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianBg.copy(alpha = 0.72f))
            .testTag("stats_joint_heatmap_canvas")
            .pointerInput(points) {
                detectTapGestures { tap ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val nearest = zoneCoords.minByOrNull { (_, norm) ->
                        hypot(tap.x - norm.x * w, tap.y - norm.y * h)
                    }
                    if (nearest != null) {
                        val dist = hypot(tap.x - nearest.value.x * w, tap.y - nearest.value.y * h)
                        if (dist < minOf(w, h) * 0.24f) {
                            onSelectZone(nearest.key)
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            fun pt(nx: Float, ny: Float) = Offset(nx * w, ny * h)

            // Subtle court key gridlines
            drawLine(
                color = CharcoalElevated,
                start = pt(0.14f, 0.90f),
                end = pt(0.86f, 0.90f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = CharcoalElevated.copy(alpha = 0.45f),
                start = pt(0.18f, 0.50f),
                end = pt(0.82f, 0.50f),
                strokeWidth = 1.5f
            )

            // Athlete jump-shot silhouette skeleton
            val limbColor = ElectricCyan.copy(alpha = 0.45f)
            val headCenter = pt(0.45f, 0.14f)
            drawCircle(
                color = limbColor,
                radius = minOf(w, h) * 0.055f,
                center = headCenter,
                style = Stroke(width = 4.5f)
            )
            // Torso & shoulders
            drawLine(limbColor, pt(0.39f, 0.28f), pt(0.51f, 0.28f), strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(limbColor, pt(0.45f, 0.22f), pt(0.44f, 0.51f), strokeWidth = 8f, cap = StrokeCap.Round)
            // Shooting arm (right arm raised into pocket/release)
            drawLine(limbColor, pt(0.51f, 0.28f), pt(0.58f, 0.28f), strokeWidth = 5.5f, cap = StrokeCap.Round)
            drawLine(limbColor, pt(0.58f, 0.28f), pt(0.64f, 0.14f), strokeWidth = 5f, cap = StrokeCap.Round)
            // Guide arm
            drawLine(limbColor, pt(0.39f, 0.28f), pt(0.47f, 0.21f), strokeWidth = 4.5f, cap = StrokeCap.Round)
            drawLine(limbColor, pt(0.47f, 0.21f), pt(0.59f, 0.16f), strokeWidth = 4f, cap = StrokeCap.Round)
            // Basketball sphere above shooting hand
            drawCircle(
                color = CourtGold.copy(alpha = 0.72f),
                radius = minOf(w, h) * 0.048f,
                center = pt(0.69f, 0.10f),
                style = Stroke(width = 3.5f)
            )
            // Hips & athletic split-stance legs
            drawLine(limbColor, pt(0.40f, 0.51f), pt(0.48f, 0.51f), strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(limbColor, pt(0.48f, 0.51f), pt(0.52f, 0.68f), strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(limbColor, pt(0.52f, 0.68f), pt(0.50f, 0.88f), strokeWidth = 5.5f, cap = StrokeCap.Round)
            drawLine(limbColor, pt(0.40f, 0.51f), pt(0.44f, 0.69f), strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(limbColor, pt(0.44f, 0.69f), pt(0.40f, 0.88f), strokeWidth = 5.5f, cap = StrokeCap.Round)

            // Thermal radial heat zones
            points.forEach { jp ->
                val norm = zoneCoords[jp.zone] ?: return@forEach
                val center = pt(norm.x, norm.y)
                val baseRadius = minOf(w, h) * (0.11f + (jp.stressScore / 100f) * 0.10f)
                val heatColor = severityColor(jp.severity)
                val isSelected = jp.zone == selectedZone

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            heatColor.copy(alpha = if (isSelected) 0.78f else 0.54f),
                            heatColor.copy(alpha = 0.20f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = baseRadius * if (isSelected) 1.32f else 1.0f
                    ),
                    radius = baseRadius * if (isSelected) 1.32f else 1.0f,
                    center = center
                )
                drawCircle(
                    color = heatColor,
                    radius = if (isSelected) 10f else 7f,
                    center = center
                )
                if (isSelected) {
                    drawCircle(
                        color = TextPrimary,
                        radius = 17f,
                        center = center,
                        style = Stroke(width = 3f)
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Legend row
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HeatmapLegendDot(EmeraldSuccess, stringResource(R.string.heatmap_severity_optimal))
        HeatmapLegendDot(CourtAmber, stringResource(R.string.heatmap_severity_moderate))
        HeatmapLegendDot(CrimsonAlert, stringResource(R.string.heatmap_severity_high))
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Interactive zone selector chips
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        points.forEach { jp ->
            val accent = severityColor(jp.severity)
            FilterChip(
                selected = jp.zone == selectedZone,
                onClick = { onSelectZone(jp.zone) },
                label = {
                    Text("${zoneLabel(jp.zone)} • ${jp.stressScore}%")
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accent,
                    selectedLabelColor = ObsidianBg,
                    containerColor = CharcoalElevated,
                    labelColor = TextPrimary
                ),
                modifier = Modifier.testTag("stats_heatmap_zone_${jp.zone.name.lowercase()}")
            )
        }
    }

    if (activePoint != null) {
        Spacer(modifier = Modifier.height(10.dp))
        val accent = severityColor(activePoint.severity)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CharcoalElevated.copy(alpha = 0.72f),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stats_heatmap_zone_detail")
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = zoneLabel(activePoint.zone),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    StatusPill(
                        text = severityLabel(activePoint.severity),
                        color = accent
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.heatmap_zone_metrics_fmt,
                        activePoint.stressScore,
                        activePoint.subScoreAvg
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = zoneAdvice(activePoint.zone, activePoint.severity),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun ShootingArcTrajectoriesContent(
    arcs: List<ShootingArcTrajectory>,
    idealArc: List<ArcPoint>,
    hasMeasuredReplays: Boolean
) {
    val palette = listOf(CourtGold, ElectricCyan, EmeraldSuccess, CourtAmber)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(215.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianBg.copy(alpha = 0.75f))
            .testTag("stats_arc_trajectory_canvas")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val padX = 28f
            val padY = 22f
            val plotW = (size.width - padX * 2f).coerceAtLeast(10f)
            val plotH = (size.height - padY * 2f).coerceAtLeast(10f)

            fun toOffset(ap: ArcPoint): Offset {
                val x = padX + ap.normX.coerceIn(0f, 1f) * plotW
                val y = padY + (1f - ap.normY.coerceIn(0f, 1.05f)) * plotH
                return Offset(x, y)
            }

            // Horizontal reference lines (Pocket / Shoulder / Release Apex)
            for (level in listOf(0.2f, 0.52f, 0.88f)) {
                val y = padY + (1f - level) * plotH
                drawLine(
                    color = CharcoalElevated,
                    start = Offset(padX, y),
                    end = Offset(padX + plotW, y),
                    strokeWidth = 1.8f
                )
            }

            // Ideal NBA release arc benchmark (dashed)
            if (idealArc.size > 1) {
                val idealPath = Path()
                idealArc.forEachIndexed { idx, p ->
                    val o = toOffset(p)
                    if (idx == 0) idealPath.moveTo(o.x, o.y) else idealPath.lineTo(o.x, o.y)
                }
                drawPath(
                    path = idealPath,
                    color = TextSecondary.copy(alpha = 0.55f),
                    style = Stroke(
                        width = 4f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                    )
                )
            }

            // Recent session release curves
            arcs.forEachIndexed { arcIdx, arc ->
                if (arc.points.size > 1) {
                    val color = palette[arcIdx % palette.size]
                    val path = Path()
                    arc.points.forEachIndexed { idx, p ->
                        val o = toOffset(p)
                        if (idx == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
                    }
                    val alpha = if (arcIdx == 0) 0.96f else 0.62f
                    drawPath(
                        path = path,
                        color = color.copy(alpha = alpha),
                        style = Stroke(
                            width = if (arcIdx == 0) 7f else 4.5f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                    // Highlight release apex peak point
                    val peakPt = arc.points.maxByOrNull { it.normY }
                    if (peakPt != null) {
                        drawCircle(
                            color = color,
                            radius = if (arcIdx == 0) 8f else 5.5f,
                            center = toOffset(peakPt)
                        )
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.heatmap_ideal_arc_legend),
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        StatusPill(
            text = if (hasMeasuredReplays) {
                stringResource(R.string.heatmap_source_measured)
            } else {
                stringResource(R.string.heatmap_source_telemetry)
            },
            color = if (hasMeasuredReplays) EmeraldSuccess else CourtAmber
        )
    }

    Spacer(modifier = Modifier.height(8.dp))

    if (arcs.isEmpty()) {
        Text(
            text = stringResource(R.string.heatmap_arcs_empty),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            arcs.forEachIndexed { idx, arc ->
                val color = palette[idx % palette.size]
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CharcoalCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Text(
                                text = arc.label,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.heatmap_arc_stats_fmt,
                                arc.releaseAngleDeg.roundToInt(),
                                (arc.apexHeightNorm * 100).roundToInt(),
                                arc.averageScore
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = color
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeatmapLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

private fun severityColor(severity: StressSeverity): Color = when (severity) {
    StressSeverity.OPTIMAL -> EmeraldSuccess
    StressSeverity.MODERATE -> CourtAmber
    StressSeverity.HIGH -> CrimsonAlert
}

@Composable
private fun severityLabel(severity: StressSeverity): String = when (severity) {
    StressSeverity.OPTIMAL -> stringResource(R.string.heatmap_severity_optimal)
    StressSeverity.MODERATE -> stringResource(R.string.heatmap_severity_moderate)
    StressSeverity.HIGH -> stringResource(R.string.heatmap_severity_high)
}

@Composable
private fun zoneLabel(zone: HeatmapJointZone): String = when (zone) {
    HeatmapJointZone.SHOULDERS_CORE -> stringResource(R.string.heatmap_zone_shoulders)
    HeatmapJointZone.SHOOTING_ELBOW -> stringResource(R.string.heatmap_zone_elbow)
    HeatmapJointZone.WRIST_RELEASE -> stringResource(R.string.heatmap_zone_wrist)
    HeatmapJointZone.KNEES -> stringResource(R.string.heatmap_zone_knees)
    HeatmapJointZone.ANKLES_BASE -> stringResource(R.string.heatmap_zone_ankles)
}

@Composable
private fun zoneAdvice(zone: HeatmapJointZone, severity: StressSeverity): String {
    if (severity == StressSeverity.OPTIMAL) {
        return stringResource(R.string.heatmap_advice_optimal)
    }
    return when (zone) {
        HeatmapJointZone.SHOULDERS_CORE -> stringResource(R.string.heatmap_advice_shoulders)
        HeatmapJointZone.SHOOTING_ELBOW -> stringResource(R.string.heatmap_advice_elbow)
        HeatmapJointZone.WRIST_RELEASE -> stringResource(R.string.heatmap_advice_wrist)
        HeatmapJointZone.KNEES -> stringResource(R.string.heatmap_advice_knees)
        HeatmapJointZone.ANKLES_BASE -> stringResource(R.string.heatmap_advice_ankles)
    }
}
