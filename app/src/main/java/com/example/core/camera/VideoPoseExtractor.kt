package com.example.core.camera

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.core.ai.BodyJoint
import com.example.core.ai.NormalizedJoint
import com.example.core.ai.PoseFrame
import com.example.core.ai.RecordedPoseFrame
import com.example.core.ai.RecordedSessionReplay
import com.example.core.ai.ShootingAnalyzer
import com.example.core.ai.buildRecordedPoseFrame
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

data class ExtractedVideoReplay(
    val replay: RecordedSessionReplay,
    val frameBitmaps: List<Bitmap>
)

/**
 * Extracts evenly-spaced frames from a user-selected drill video URI (via zero-permission
 * Android Photo Picker) and runs ML Kit Pose Detection on each frame for slow-motion
 * frame-by-frame elbow angle and wrist snap scrubbing.
 */
object VideoPoseExtractor {

    suspend fun extractFromUri(
        context: Context,
        videoUri: Uri,
        preferRightHand: Boolean = true,
        maxFrames: Int = 42,
        onProgress: (current: Int, total: Int) -> Unit = { _, _ -> }
    ): Result<ExtractedVideoReplay> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        val options = PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.SINGLE_IMAGE_MODE)
            .build()
        val detector = PoseDetection.getClient(options)
        val bitmaps = mutableListOf<Bitmap>()
        val recordedFrames = mutableListOf<RecordedPoseFrame>()
        val analyzer = ShootingAnalyzer(preferRightHand = preferRightHand)

        try {
            retriever.setDataSource(context.applicationContext, videoUri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(500L)
                ?: 4000L
            // Limit inspection window to first 12 seconds so shot mechanics stay high resolution
            val windowMs = durationMs.coerceAtMost(12_000L)
            val frameCount = maxFrames.coerceIn(12, 60)
            val stepUs = (windowMs * 1000L) / (frameCount - 1).coerceAtLeast(1)

            for (i in 0 until frameCount) {
                val timeUs = i * stepUs
                val rawBmp = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
                    ?: continue
                val scaledBmp = scaleBitmapDown(rawBmp, maxDimension = 720)
                if (scaledBmp !== rawBmp) rawBmp.recycle()

                val inputImage = InputImage.fromBitmap(scaledBmp, 0)
                val pose = runCatching { detector.process(inputImage).await() }.getOrNull()
                val timestampMs = timeUs / 1000L
                val poseFrame = if (pose != null) {
                    pose.toSingleImagePoseFrame(
                        width = scaledBmp.width,
                        height = scaledBmp.height,
                        timestampMs = timestampMs
                    )
                } else {
                    PoseFrame(timestampMs = timestampMs, joints = emptyMap())
                }
                val telemetry = analyzer.processFrame(poseFrame)
                recordedFrames.add(
                    buildRecordedPoseFrame(
                        frame = poseFrame,
                        startTimeMs = 0L,
                        preferRightHand = preferRightHand,
                        phase = telemetry.phase
                    )
                )
                bitmaps.add(scaledBmp)
                withContext(Dispatchers.Main) {
                    onProgress(i + 1, frameCount)
                }
            }

            if (recordedFrames.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Could not extract frames from this video."))
            }

            val replay = RecordedSessionReplay(
                sessionId = "vid_${UUID.randomUUID().toString().replace("-", "").take(12)}",
                moduleType = "SHOOTING",
                moveName = "Imported Drill Video",
                recordedAtMs = System.currentTimeMillis(),
                preferRightHand = preferRightHand,
                totalDurationMs = windowMs,
                frames = recordedFrames
            )
            Result.success(ExtractedVideoReplay(replay = replay, frameBitmaps = bitmaps))
        } catch (e: Exception) {
            bitmaps.forEach { if (!it.isRecycled) it.recycle() }
            Result.failure(e)
        } finally {
            runCatching { retriever.release() }
            runCatching { detector.close() }
        }
    }

    private fun scaleBitmapDown(source: Bitmap, maxDimension: Int): Bitmap {
        val longest = maxOf(source.width, source.height)
        if (longest <= maxDimension) return source
        val scale = maxDimension.toFloat() / longest.toFloat()
        val w = (source.width * scale).toInt().coerceAtLeast(1)
        val h = (source.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, w, h, true)
    }

    private fun Pose.toSingleImagePoseFrame(
        width: Int,
        height: Int,
        timestampMs: Long
    ): PoseFrame {
        val mapping = listOf(
            BodyJoint.NOSE to PoseLandmark.NOSE,
            BodyJoint.LEFT_EYE to PoseLandmark.LEFT_EYE,
            BodyJoint.RIGHT_EYE to PoseLandmark.RIGHT_EYE,
            BodyJoint.LEFT_SHOULDER to PoseLandmark.LEFT_SHOULDER,
            BodyJoint.RIGHT_SHOULDER to PoseLandmark.RIGHT_SHOULDER,
            BodyJoint.LEFT_ELBOW to PoseLandmark.LEFT_ELBOW,
            BodyJoint.RIGHT_ELBOW to PoseLandmark.RIGHT_ELBOW,
            BodyJoint.LEFT_WRIST to PoseLandmark.LEFT_WRIST,
            BodyJoint.RIGHT_WRIST to PoseLandmark.RIGHT_WRIST,
            BodyJoint.LEFT_INDEX to PoseLandmark.LEFT_INDEX,
            BodyJoint.RIGHT_INDEX to PoseLandmark.RIGHT_INDEX,
            BodyJoint.LEFT_HIP to PoseLandmark.LEFT_HIP,
            BodyJoint.RIGHT_HIP to PoseLandmark.RIGHT_HIP,
            BodyJoint.LEFT_KNEE to PoseLandmark.LEFT_KNEE,
            BodyJoint.RIGHT_KNEE to PoseLandmark.RIGHT_KNEE,
            BodyJoint.LEFT_ANKLE to PoseLandmark.LEFT_ANKLE,
            BodyJoint.RIGHT_ANKLE to PoseLandmark.RIGHT_ANKLE
        )
        val joints = buildMap {
            for ((jointKey, mlType) in mapping) {
                val lm = getPoseLandmark(mlType) ?: continue
                put(
                    jointKey,
                    NormalizedJoint(
                        x = (lm.position.x / width.toFloat()).coerceIn(0f, 1f),
                        y = (lm.position.y / height.toFloat()).coerceIn(0f, 1f),
                        z = lm.position3D.z / width.toFloat(),
                        confidence = lm.inFrameLikelihood
                    )
                )
            }
        }
        return PoseFrame(timestampMs = timestampMs, joints = joints)
    }
}
