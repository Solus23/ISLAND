package com.example.dynamicisland.ui.settings

import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.YuvImage
import androidx.activity.compose.BackHandler
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.dynamicisland.ai.GeminiLiveUiState
import com.example.dynamicisland.ai.LiveConnectionState
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CoralCall
import com.example.ui.theme.CrystalWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.OriginViolet
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors

/**
 * Full-screen strict opaque AMOLED Live Talking & foreground CameraX Live Vision screen.
 * Zero blur or glassmorphism; releases camera and mic immediately when dismissed.
 */
@Composable
fun GeminiLiveScreen(
    liveState: GeminiLiveUiState,
    onToggleMute: () -> Unit,
    onToggleVision: () -> Unit,
    onToggleVisionPaused: () -> Unit,
    onVisionFrame: (ByteArray) -> Unit,
    onEndSession: () -> Unit
) {
    BackHandler(onBack = onEndSession)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var useFrontCamera by remember { mutableStateOf(false) }

    val smoothLevel by animateFloatAsState(
        targetValue = liveState.micLevel.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 360f),
        label = "live_orb_level"
    )

    val statusText = when (liveState.connectionState) {
        LiveConnectionState.CONNECTING -> "Connecting to Gemini Live…"
        LiveConnectionState.LISTENING -> if (liveState.isVisionEnabled && !liveState.isVisionPaused) "Live Vision • Listening" else "Live Talking • Listening"
        LiveConnectionState.SPEAKING -> "Gemini Speaking"
        LiveConnectionState.ERROR -> liveState.lastError ?: "Connection Error"
        LiveConnectionState.IDLE -> "Idle"
    }

    val accent = when (liveState.connectionState) {
        LiveConnectionState.SPEAKING -> OriginViolet
        LiveConnectionState.ERROR -> CoralCall
        else -> ElectricCyan
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .testTag("gemini_live_screen")
    ) {
        if (liveState.isVisionEnabled) {
            val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
            DisposableEffect(Unit) {
                onDispose { analysisExecutor.shutdown() }
            }
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                },
                update = { previewView ->
                    val providerFuture = ProcessCameraProvider.getInstance(context)
                    providerFuture.addListener({
                        runCatching {
                            val provider = providerFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build().also { imageAnalysis ->
                                    imageAnalysis.setAnalyzer(analysisExecutor) { image ->
                                        try {
                                            if (!liveState.isVisionPaused) {
                                                yuvToJpeg(image)?.let(onVisionFrame)
                                            }
                                        } finally {
                                            image.close()
                                        }
                                    }
                                }
                            val selector = if (useFrontCamera) {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            } else {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            }
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                        }
                    }, ContextCompat.getMainExecutor(context))
                },
                modifier = Modifier.fillMaxSize()
            )
            // High-contrast scrim for text clarity (strictly gradient tint, zero blur)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.65f),
                                Color.Black.copy(alpha = 0.25f),
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
            )
        } else {
            // Audio-only RMS vector orb (zero blur)
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(220.dp)) {
                    val baseR = size.minDimension * 0.28f
                    val ring1 = baseR + smoothLevel * 44f
                    val ring2 = baseR + smoothLevel * 76f
                    drawCircle(
                        color = accent.copy(alpha = 0.18f),
                        radius = ring2,
                        style = Stroke(width = 3.dp.toPx())
                    )
                    drawCircle(
                        color = accent.copy(alpha = 0.40f),
                        radius = ring1,
                        style = Stroke(width = 4.dp.toPx())
                    )
                    drawCircle(
                        color = accent.copy(alpha = 0.88f),
                        radius = baseR
                    )
                }
            }
        }

        // Top status pill
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 24.dp, start = 20.dp, end = 20.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFF141821))
                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(50))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = statusText,
                color = CrystalWhite,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Bottom caption, tool log & controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (liveState.toolLog.isNotEmpty()) {
                Text(
                    text = liveState.toolLog.first(),
                    color = accent,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF141821))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
            if (liveState.liveCaption.isNotBlank()) {
                Text(
                    text = liveState.liveCaption,
                    color = CrystalWhite,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = onToggleMute,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (liveState.isMuted) CoralCall else Color(0xFF1D2230),
                        contentColor = CrystalWhite
                    ),
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("live_mute_btn")
                ) {
                    Icon(
                        imageVector = if (liveState.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = if (liveState.isMuted) "Unmute microphone" else "Mute microphone"
                    )
                }

                FilledTonalIconButton(
                    onClick = onToggleVision,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (liveState.isVisionEnabled) accent else Color(0xFF1D2230),
                        contentColor = if (liveState.isVisionEnabled) AmoledBlack else CrystalWhite
                    ),
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("live_vision_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (liveState.isVisionEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                        contentDescription = if (liveState.isVisionEnabled) "Turn off Live Vision" else "Turn on Live Vision"
                    )
                }

                if (liveState.isVisionEnabled) {
                    FilledTonalIconButton(
                        onClick = { useFrontCamera = !useFrontCamera },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color(0xFF1D2230),
                            contentColor = CrystalWhite
                        ),
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("live_flip_camera_btn")
                    ) {
                        Icon(Icons.Rounded.Cameraswitch, contentDescription = "Switch camera")
                    }
                    FilledTonalIconButton(
                        onClick = onToggleVisionPaused,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color(0xFF1D2230),
                            contentColor = CrystalWhite
                        ),
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("live_vision_pause_btn")
                    ) {
                        Icon(
                            imageVector = if (liveState.isVisionPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (liveState.isVisionPaused) "Resume video frames" else "Pause video frames"
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = onEndSession,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = CoralCall,
                        contentColor = CrystalWhite
                    ),
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .testTag("live_end_session_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "End Live session")
                }
            }
        }
    }
}

private fun yuvToJpeg(image: ImageProxy): ByteArray? {
    return runCatching {
        val yBuffer = image.planes[0].buffer
        val uBuffer = image.planes[1].buffer
        val vBuffer = image.planes[2].buffer
        val ySize = yBuffer.remaining()
        val uSize = uBuffer.remaining()
        val vSize = vBuffer.remaining()
        val nv21 = ByteArray(ySize + uSize + vSize)
        yBuffer.get(nv21, 0, ySize)
        vBuffer.get(nv21, ySize, vSize)
        uBuffer.get(nv21, ySize + vSize, uSize)
        val yuv = YuvImage(nv21, ImageFormat.NV21, image.width, image.height, null)
        val out = ByteArrayOutputStream()
        yuv.compressToJpeg(Rect(0, 0, image.width, image.height), 55, out)
        out.toByteArray()
    }.getOrNull()
}
