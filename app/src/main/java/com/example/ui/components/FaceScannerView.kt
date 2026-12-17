package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.SparkHeaderBlue
import com.example.ui.theme.SparkNavBarBg
import com.example.ui.theme.SparkTealPrimary
import com.example.ui.theme.SparkYellowCard
import java.util.concurrent.Executors

private const val TAG = "FaceScannerView"

/**
 * Reusable live front-camera CameraX face capture widget used both for:
 * - First-time age verification (<16 Child, >=16 Parent)
 * - Parent face scan gate to reveal a child's protected ID
 */
@Composable
fun FaceScannerView(
    title: String,
    subtitle: String,
    scanButtonLabel: String,
    isBusy: Boolean,
    errorMessage: String?,
    onBitmapCaptured: (Bitmap) -> Unit,
    modifier: Modifier = Modifier,
    secondaryButtonLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            cameraError = "Camera access is needed for face age verification."
        } else {
            cameraError = null
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val captureExecutor = remember { Executors.newSingleThreadExecutor() }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var localCapturing by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            captureExecutor.shutdown()
        }
    }

    LaunchedEffect(hasCameraPermission, previewViewRef) {
        val pv = previewViewRef
        if (!hasCameraPermission || pv == null) return@LaunchedEffect
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val cameraProvider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = pv.surfaceProvider
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                val selector = if (cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                imageCapture = capture
                cameraError = null
            } catch (e: Exception) {
                Log.e(TAG, "Failed binding CameraX preview", e)
                cameraError = "Unable to start front camera: ${e.localizedMessage ?: "camera unavailable"}"
            }
        }, ContextCompat.getMainExecutor(context))
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))

        val effectiveBusy = isBusy || localCapturing

        Box(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .aspectRatio(0.85f)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF0E1D2F))
                .border(3.dp, SparkHeaderBlue, RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (hasCameraPermission) {
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        }.also { previewViewRef = it }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                // Soft face guide oval
                Box(
                    modifier = Modifier
                        .fillMaxSize(0.72f)
                        .border(
                            width = 2.5.dp,
                            color = if (effectiveBusy) SparkNavBarBg else Color.White.copy(alpha = 0.85f),
                            shape = CircleShape
                        )
                )
                if (effectiveBusy) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = Color.White)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = if (isBusy) "Verifying age..." else "Capturing frame...",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Face,
                        contentDescription = "Camera permission needed",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Allow Camera permission to run the face scan.",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                    ) {
                        Text("Allow Camera", color = Color.White)
                    }
                }
            }
        }

        val combinedError = errorMessage ?: cameraError
        if (!combinedError.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Surface(
                color = SparkYellowCard,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = combinedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF4A3500)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                if (effectiveBusy) return@Button
                cameraError = null
                val mainExecutor = ContextCompat.getMainExecutor(context)

                // Fast path (~10ms): grab already-rotated frame directly from TextureView PreviewView
                val liveFrame = previewViewRef?.bitmap
                if (liveFrame != null) {
                    localCapturing = true
                    captureExecutor.execute {
                        try {
                            val compact = downscaleFaceBitmap(liveFrame, maxSide = 384)
                            if (compact !== liveFrame && !liveFrame.isRecycled) {
                                liveFrame.recycle()
                            }
                            mainExecutor.execute {
                                localCapturing = false
                                onBitmapCaptured(compact)
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Fast frame capture failed", e)
                            mainExecutor.execute {
                                localCapturing = false
                                cameraError = "Could not read camera frame. Try again."
                            }
                        }
                    }
                    return@Button
                }

                // Fallback path: ImageCapture still frame if preview bitmap isn't ready yet
                val cap = imageCapture
                if (cap == null) {
                    cameraError = "Camera is warming up. Please try again in a moment."
                    return@Button
                }
                localCapturing = true
                cap.takePicture(
                    captureExecutor,
                    object : ImageCapture.OnImageCapturedCallback() {
                        override fun onCaptureSuccess(image: ImageProxy) {
                            try {
                                val rawBitmap = image.toBitmap()
                                val rotation = image.imageInfo.rotationDegrees
                                val rotated = if (rotation != 0) {
                                    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                                    Bitmap.createBitmap(
                                        rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true
                                    ).also {
                                        if (!rawBitmap.isRecycled) rawBitmap.recycle()
                                    }
                                } else {
                                    rawBitmap
                                }
                                val compact = downscaleFaceBitmap(rotated, maxSide = 384)
                                if (compact !== rotated && !rotated.isRecycled) {
                                    rotated.recycle()
                                }
                                mainExecutor.execute {
                                    localCapturing = false
                                    onBitmapCaptured(compact)
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "Failed converting camera frame", e)
                                mainExecutor.execute {
                                    localCapturing = false
                                    cameraError = "Could not read camera frame. Try again."
                                }
                            } finally {
                                image.close()
                            }
                        }

                        override fun onError(exception: ImageCaptureException) {
                            Log.e(TAG, "Capture error", exception)
                            mainExecutor.execute {
                                localCapturing = false
                                cameraError = "Camera capture failed. Please retry."
                            }
                        }
                    }
                )
            },
            enabled = hasCameraPermission && !effectiveBusy,
            colors = ButtonDefaults.buttonColors(containerColor = SparkTealPrimary),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("capture_face_scan_button")
        ) {
            if (effectiveBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(10.dp))
                Text(if (isBusy) "Scanning Face..." else "Capturing...")
            } else {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(scanButtonLabel, fontWeight = FontWeight.SemiBold)
            }
        }

        if (!secondaryButtonLabel.isNullOrBlank() && onSecondaryClick != null) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onSecondaryClick,
                enabled = !isBusy,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(secondaryButtonLabel)
            }
        }

        Spacer(Modifier.height(8.dp))
        Surface(
            color = SparkNavBarBg.copy(alpha = 0.55f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = "Face photos are analyzed live only to verify age (<16 Child, 16+ Parent) and are never saved.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF1D466E),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private fun downscaleFaceBitmap(source: Bitmap, maxSide: Int): Bitmap {
    val width = source.width
    val height = source.height
    if (width <= maxSide && height <= maxSide) return source
    val scale = maxSide.toFloat() / maxOf(width, height).toFloat()
    val newW = (width * scale).toInt().coerceAtLeast(1)
    val newH = (height * scale).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(source, newW, newH, true)
}
