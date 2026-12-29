package com.example.core.camera

import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.ai.BodyJoint
import com.example.core.ai.NormalizedJoint
import com.example.core.ai.PoseFrame
import com.example.core.ai.PoseGeometry
import com.example.core.designsystem.CourtGold
import com.example.core.designsystem.ElectricCyan
import com.example.core.designsystem.EmeraldSuccess
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "CameraPoseView"

@OptIn(ExperimentalGetImage::class)
@Composable
fun CameraPoseView(
    useFrontCamera: Boolean,
    showSkeletonOverlay: Boolean,
    latestPoseFrame: PoseFrame?,
    onPoseDetected: (PoseFrame) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val isProcessing = remember { AtomicBoolean(false) }

    val poseDetector = remember {
        val options = PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build()
        PoseDetection.getClient(options)
    }

    val controller = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
            imageAnalysisBackpressureStrategy = ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
        }
    }

    DisposableEffect(useFrontCamera) {
        controller.cameraSelector = if (useFrontCamera) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }
        controller.setImageAnalysisAnalyzer(executor) { imageProxy ->
            val mediaImage = imageProxy.image
            if (mediaImage == null || !isProcessing.compareAndSet(false, true)) {
                imageProxy.close()
                return@setImageAnalysisAnalyzer
            }
            val rotation = imageProxy.imageInfo.rotationDegrees
            val uprightW = if (rotation == 90 || rotation == 270) imageProxy.height else imageProxy.width
            val uprightH = if (rotation == 90 || rotation == 270) imageProxy.width else imageProxy.height
            val inputImage = InputImage.fromMediaImage(mediaImage, rotation)

            poseDetector.process(inputImage)
                .addOnSuccessListener { pose ->
                    val frame = pose.toNormalizedFrame(
                        width = uprightW.coerceAtLeast(1),
                        height = uprightH.coerceAtLeast(1),
                        mirrorX = useFrontCamera
                    )
                    onPoseDetected(frame)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Pose detection frame skipped: ${e.message}")
                }
                .addOnCompleteListener {
                    isProcessing.set(false)
                    imageProxy.close()
                }
        }
        controller.bindToLifecycle(lifecycleOwner)
        onDispose {
            controller.clearImageAnalysisAnalyzer()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { controller.unbind() }
            runCatching { poseDetector.close() }
            runCatching { executor.shutdown() }
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    this.controller = controller
                }
            },
            update = { previewView ->
                if (previewView.controller !== controller) {
                    previewView.controller = controller
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (showSkeletonOverlay && latestPoseFrame != null && latestPoseFrame.joints.isNotEmpty()) {
            PoseSkeletonOverlay(
                frame = latestPoseFrame,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun PoseSkeletonOverlay(
    frame: PoseFrame,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        for ((startJoint, endJoint) in PoseGeometry.skeletonConnections) {
            val a = frame.joint(startJoint, 0.4f) ?: continue
            val b = frame.joint(endJoint, 0.4f) ?: continue
            val isUpperBody = startJoint in setOf(
                BodyJoint.LEFT_SHOULDER, BodyJoint.RIGHT_SHOULDER,
                BodyJoint.LEFT_ELBOW, BodyJoint.RIGHT_ELBOW,
                BodyJoint.LEFT_WRIST, BodyJoint.RIGHT_WRIST, BodyJoint.NOSE
            )
            drawLine(
                color = if (isUpperBody) CourtGold else ElectricCyan,
                start = Offset(a.x * w, a.y * h),
                end = Offset(b.x * w, b.y * h),
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )
        }

        frame.joints.forEach { (_, joint) ->
            if (joint.confidence >= 0.4f) {
                val pt = Offset(joint.x * w, joint.y * h)
                drawCircle(
                    color = Color.Black.copy(alpha = 0.65f),
                    radius = 11f,
                    center = pt
                )
                drawCircle(
                    color = if (joint.confidence >= 0.75f) EmeraldSuccess else CourtGold,
                    radius = 7f,
                    center = pt
                )
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
fun QrScannerPreview(
    onCodeScanned: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember { BarcodeScanning.getClient() }
    val detected = remember { AtomicBoolean(false) }

    val controller = remember {
        LifecycleCameraController(context).apply {
            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
            imageAnalysisBackpressureStrategy = ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
        }
    }

    DisposableEffect(Unit) {
        controller.setImageAnalysisAnalyzer(executor) { imageProxy ->
            val mediaImage = imageProxy.image
            if (mediaImage == null || detected.get()) {
                imageProxy.close()
                return@setImageAnalysisAnalyzer
            }
            val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            scanner.process(inputImage)
                .addOnSuccessListener { barcodes ->
                    val raw = barcodes.firstOrNull()?.rawValue?.trim()
                    if (!raw.isNullOrBlank() && detected.compareAndSet(false, true)) {
                        onCodeScanned(raw)
                    }
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        }
        controller.bindToLifecycle(lifecycleOwner)
        onDispose {
            controller.clearImageAnalysisAnalyzer()
            runCatching { controller.unbind() }
            runCatching { scanner.close() }
            runCatching { executor.shutdown() }
        }
    }

    AndroidView(
        factory = { ctx ->
            PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                this.controller = controller
            }
        },
        modifier = modifier
    )
}

private fun Pose.toNormalizedFrame(
    width: Int,
    height: Int,
    mirrorX: Boolean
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
        for ((jointKey, mlKitType) in mapping) {
            val landmark = getPoseLandmark(mlKitType) ?: continue
            val normX = (landmark.position.x / width.toFloat()).coerceIn(0f, 1f)
            val normY = (landmark.position.y / height.toFloat()).coerceIn(0f, 1f)
            val finalX = if (mirrorX) 1f - normX else normX
            put(
                jointKey,
                NormalizedJoint(
                    x = finalX,
                    y = normY,
                    z = landmark.position3D.z / width.toFloat(),
                    confidence = landmark.inFrameLikelihood
                )
            )
        }
    }

    return PoseFrame(
        timestampMs = System.currentTimeMillis(),
        joints = joints
    )
}
