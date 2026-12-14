package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.VoiceNoteAudioManager
import com.example.model.CallSession
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.concurrent.Executors

@Composable
fun CallSessionOverlay(
    call: CallSession,
    currentUserId: String,
    isSpeakerOn: Boolean = false,
    voiceBoostEnabled: Boolean = true,
    activeAudioRouteLabel: String = "Auto Receiver",
    useFrontCamera: Boolean = true,
    localAudioLevel: Float = 0f,
    remoteAudioLevel: Float = 0f,
    txPacketCount: Long = 0L,
    rxPacketCount: Long = 0L,
    remoteVideoBitmap: Bitmap? = null,
    callQualityLabel: String = "HD 720p · 16kHz",
    onAnswer: () -> Unit,
    onEndOrDecline: () -> Unit,
    onToggleVideo: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeakerphone: () -> Unit = {},
    onToggleVoiceBoost: () -> Unit = {},
    onToggleCameraFacing: () -> Unit = {},
    onCameraFrame: (ImageProxy) -> Unit = { it.close() },
    onMicPermissionGranted: () -> Unit = {},
) {
    val context = LocalContext.current
    val isCaller = call.callerId == currentUserId
    val peerName = if (isCaller) call.calleeName else call.callerName
    val peerHandle = if (isCaller) call.calleeHandle else call.callerHandle
    val peerAvatarColor = if (isCaller) call.calleeAvatarColor else call.callerAvatarColor
    val localVideoEnabled = if (isCaller) call.callerVideoEnabled else call.calleeVideoEnabled
    val localMuted = if (isCaller) call.callerMuted else call.calleeMuted
    val remoteVideoEnabled = if (isCaller) call.calleeVideoEnabled else call.callerVideoEnabled
    val remoteMuted = if (isCaller) call.calleeMuted else call.callerMuted
    val isVideoCall = call.callType == "video"

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }

    val mediaPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        if (Manifest.permission.CAMERA in results) {
            hasCameraPermission = results[Manifest.permission.CAMERA] == true
        }
        if (Manifest.permission.RECORD_AUDIO in results) {
            val granted = results[Manifest.permission.RECORD_AUDIO] == true
            hasMicPermission = granted
            if (granted) onMicPermissionGranted()
        }
    }

    LaunchedEffect(isVideoCall, call.status) {
        val needed = buildList {
            if (!hasMicPermission && (call.status == "active" || isCaller)) {
                add(Manifest.permission.RECORD_AUDIO)
            }
            if (isVideoCall && !hasCameraPermission && (call.status == "active" || isCaller)) {
                add(Manifest.permission.CAMERA)
            }
        }
        if (needed.isNotEmpty()) {
            mediaPermissionsLauncher.launch(needed.toTypedArray())
        } else if (hasMicPermission && call.status == "active") {
            onMicPermissionGranted()
        }
    }

    var connectedElapsedMs by remember(call.id, call.status) { mutableLongStateOf(0L) }
    LaunchedEffect(call.id, call.status) {
        if (call.status == "active") {
            val startedAt = System.currentTimeMillis()
            while (isActive) {
                connectedElapsedMs = System.currentTimeMillis() - startedAt
                delay(1000L)
            }
        }
    }

    val showRemoteVideo = isVideoCall && call.status == "active" && remoteVideoEnabled && remoteVideoBitmap != null
    val showLocalCamera = isVideoCall && localVideoEnabled && hasCameraPermission

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0A1F1C),
                            Color(0xFF0F2936),
                            Color(0xFF08141E),
                        )
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("call_session_overlay"),
        ) {
            // 1. Primary Video Background: Remote Peer Video if streaming, otherwise Local Camera preview
            if (showRemoteVideo && remoteVideoBitmap != null) {
                Image(
                    bitmap = remoteVideoBitmap.asImageBitmap(),
                    contentDescription = "$peerName live camera",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 128.dp),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.52f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.72f),
                                )
                            )
                        )
                )
            } else if (showLocalCamera) {
                CameraPreviewWithAnalyzer(
                    useFrontCamera = useFrontCamera,
                    onFrame = onCameraFrame,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 128.dp),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.55f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.72f),
                                )
                            )
                        )
                )
            }

            // 2. Picture-in-Picture Self Camera Preview when Remote Video is displayed full screen
            if (showRemoteVideo && showLocalCamera) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 18.dp, bottom = 138.dp)
                        .size(width = 112.dp, height = 154.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(2.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                        .clickable { onToggleCameraFacing() }
                        .testTag("local_camera_pip"),
                ) {
                    CameraPreviewWithAnalyzer(
                        useFrontCamera = useFrontCamera,
                        onFrame = onCameraFrame,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 6.dp),
                    ) {
                        Text(
                            text = if (useFrontCamera) "Front · Tap flip" else "Back · Tap flip",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            // 3. Top Caller Info, Audio Meters & Real-Time Status
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = 28.dp, start = 24.dp, end = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text(
                        text = if (isVideoCall) "Chatting Bot HD Video" else "Chatting Bot HD Voice",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }

                if (callQualityLabel.isNotBlank()) {
                    Surface(
                        color = Color(0xFF0EA5E9).copy(alpha = 0.24f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("call_quality_badge"),
                    ) {
                        Text(
                            text = callQualityLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFBAE6FD),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                if (!showRemoteVideo && !showLocalCamera) {
                    Spacer(modifier = Modifier.height(14.dp))
                    UserAvatar(
                        displayName = peerName,
                        avatarColorHex = peerAvatarColor,
                        size = 104.dp,
                    )
                }

                Text(
                    text = peerName,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Text(
                    text = "@$peerHandle",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.78f),
                )

                val statusLabel = when {
                    call.status == "ringing" && isCaller -> "Ringing..."
                    call.status == "ringing" && !isCaller ->
                        if (isVideoCall) "Incoming Video Call..." else "Incoming Voice Call..."
                    call.status == "active" ->
                        "Connected · ${VoiceNoteAudioManager.formatDuration(connectedElapsedMs)}"
                    else -> call.status.replaceFirstChar { it.uppercase() }
                }
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (call.status == "active") Color(0xFF4ADE80) else Color(0xFF7DD3FC),
                    fontWeight = FontWeight.SemiBold,
                )

                if (call.status == "active") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AudioActivityPill(
                            label = if (localMuted) "Mic Muted" else "Mic · ${txPacketCount}p",
                            level = if (localMuted) 0f else localAudioLevel,
                            activeColor = Color(0xFF34D399),
                        )
                        AudioActivityPill(
                            label = if (remoteMuted) "$peerName Muted" else "$peerName · ${rxPacketCount}p",
                            level = if (remoteMuted) 0f else remoteAudioLevel,
                            activeColor = Color(0xFF38BDF8),
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.clickable { onToggleSpeakerphone() },
                        ) {
                            Text(
                                text = "Output: $activeAudioRouteLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                        Surface(
                            color = if (voiceBoostEnabled) {
                                Color(0xFF10B981).copy(alpha = 0.28f)
                            } else {
                                Color.White.copy(alpha = 0.14f)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .clickable { onToggleVoiceBoost() }
                                .testTag("toggle_voice_boost_chip"),
                        ) {
                            Text(
                                text = if (voiceBoostEnabled) "Voice Boost ON" else "Voice Boost OFF",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (voiceBoostEnabled) Color(0xFFA7F3D0) else Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    if (isVideoCall && !remoteVideoEnabled) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(
                                text = "$peerName paused camera",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                if (!hasMicPermission && (call.status == "active" || isCaller)) {
                    Button(
                        onClick = {
                            mediaPermissionsLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("enable_call_mic_button"),
                    ) {
                        Icon(Icons.Default.Mic, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Enable Microphone for Call")
                    }
                }

                if (isVideoCall && !hasCameraPermission) {
                    Button(
                        onClick = {
                            mediaPermissionsLauncher.launch(arrayOf(Manifest.permission.CAMERA))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.testTag("enable_call_camera_button"),
                    ) {
                        Icon(Icons.Default.Videocam, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Enable Camera Preview")
                    }
                }
            }

            // 4. Bottom Call Controls
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 30.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (call.status == "ringing" && !isCaller) {
                    FilledIconButton(
                        onClick = onEndOrDecline,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color(0xFFEF4444),
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .size(66.dp)
                            .testTag("decline_call_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CallEnd,
                            contentDescription = "Decline call",
                            modifier = Modifier.size(30.dp),
                        )
                    }

                    FilledIconButton(
                        onClick = onAnswer,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color(0xFF22C55E),
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .size(66.dp)
                            .testTag("accept_call_button"),
                    ) {
                        Icon(
                            imageVector = if (isVideoCall) Icons.Default.Videocam else Icons.Default.Call,
                            contentDescription = "Accept call",
                            modifier = Modifier.size(30.dp),
                        )
                    }
                } else {
                    // Mic Mute
                    FilledIconButton(
                        onClick = onToggleMute,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (localMuted) Color.White else Color.White.copy(alpha = 0.22f),
                            contentColor = if (localMuted) Color.Black else Color.White,
                        ),
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("toggle_mute_button"),
                    ) {
                        Icon(
                            imageVector = if (localMuted) Icons.Default.MicOff else Icons.Default.Mic,
                            contentDescription = if (localMuted) "Unmute microphone" else "Mute microphone",
                        )
                    }

                    // Speakerphone / Earpiece Switch
                    FilledIconButton(
                        onClick = onToggleSpeakerphone,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isSpeakerOn) Color(0xFF34D399) else Color.White.copy(alpha = 0.22f),
                            contentColor = if (isSpeakerOn) Color(0xFF042F2E) else Color.White,
                        ),
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("toggle_speaker_button"),
                    ) {
                        Icon(
                            imageVector = if (isSpeakerOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.Default.Hearing,
                            contentDescription = stringResource(R.string.cd_speakerphone),
                        )
                    }

                    if (isVideoCall) {
                        FilledIconButton(
                            onClick = onToggleVideo,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (!localVideoEnabled) Color.White else Color.White.copy(alpha = 0.22f),
                                contentColor = if (!localVideoEnabled) Color.Black else Color.White,
                            ),
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("toggle_camera_button"),
                        ) {
                            Icon(
                                imageVector = if (localVideoEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                                contentDescription = if (localVideoEnabled) "Turn off camera" else "Turn on camera",
                            )
                        }

                        FilledIconButton(
                            onClick = onToggleCameraFacing,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = Color.White.copy(alpha = 0.22f),
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("flip_camera_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.FlipCameraAndroid,
                                contentDescription = stringResource(R.string.cd_flip_camera),
                            )
                        }
                    }

                    // End Call
                    FilledIconButton(
                        onClick = onEndOrDecline,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color(0xFFEF4444),
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .size(60.dp)
                            .testTag("end_call_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CallEnd,
                            contentDescription = "End call",
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioActivityPill(
    label: String,
    level: Float,
    activeColor: Color,
) {
    val animatedLevel by animateFloatAsState(targetValue = level.coerceIn(0f, 1f), label = "voice_lvl")
    Surface(
        color = Color.Black.copy(alpha = 0.48f),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Default.GraphicEq,
                contentDescription = null,
                tint = if (animatedLevel > 0.05f) activeColor else Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
            )
            Box(
                modifier = Modifier
                    .size(width = 22.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f)),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = (22f * animatedLevel.coerceAtLeast(0.12f)).dp, height = 5.dp)
                        .clip(CircleShape)
                        .background(if (animatedLevel > 0.05f) activeColor else Color.White.copy(alpha = 0.35f)),
                )
            }
        }
    }
}

@Composable
private fun CameraPreviewWithAnalyzer(
    useFrontCamera: Boolean,
    onFrame: (ImageProxy) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val latestOnFrame by rememberUpdatedState(onFrame)

    DisposableEffect(Unit) {
        onDispose { analyzerExecutor.shutdown() }
    }

    DisposableEffect(lifecycleOwner, useFrontCamera) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var provider: ProcessCameraProvider? = null
        providerFuture.addListener(
            {
                runCatching {
                    val cameraProvider = providerFuture.get()
                    provider = cameraProvider
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { analysis ->
                            analysis.setAnalyzer(analyzerExecutor) { imageProxy ->
                                latestOnFrame(imageProxy)
                            }
                        }

                    val desired = if (useFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    val selector = if (cameraProvider.hasCamera(desired)) {
                        desired
                    } else if (cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    } else {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    }
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageAnalysis)
                }
            },
            executor,
        )
        onDispose {
            runCatching { provider?.unbindAll() }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier,
    )
}
