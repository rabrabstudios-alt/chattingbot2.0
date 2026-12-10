package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.ImageEncoder
import com.example.data.VideoMediaHelper
import com.example.data.VoiceNoteAudioManager
import java.io.File

@Composable
fun VideoPlayerView(
    cacheKey: String,
    videoBase64: String? = null,
    videoUrl: String? = null,
    thumbnailBase64: String? = null,
    thumbnailUrl: String? = null,
    durationMs: Long = 0L,
    autoPlay: Boolean = false,
    loop: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var resolvedFile by remember(cacheKey, videoBase64) { mutableStateOf<File?>(null) }
    var isResolving by remember(cacheKey, videoBase64) { mutableStateOf(!videoBase64.isNullOrBlank()) }
    var isPlaying by remember(cacheKey) { mutableStateOf(autoPlay) }
    var hasStartedPlayback by remember(cacheKey) { mutableStateOf(autoPlay) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    LaunchedEffect(cacheKey, videoBase64) {
        if (!videoBase64.isNullOrBlank()) {
            isResolving = true
            resolvedFile = VideoMediaHelper.resolvePlayableVideoFile(context, cacheKey, videoBase64)
            isResolving = false
        } else {
            resolvedFile = null
            isResolving = false
        }
    }

    val thumbBitmap: Bitmap? = remember(thumbnailBase64) {
        thumbnailBase64?.takeIf { it.isNotBlank() }?.let(ImageEncoder::decodeBase64ToBitmap)
    }
    val playableUri: Uri? = remember(resolvedFile, videoUrl) {
        when {
            resolvedFile != null -> Uri.fromFile(resolvedFile)
            !videoUrl.isNullOrBlank() -> Uri.parse(videoUrl)
            else -> null
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black)
            .clickable {
                hasStartedPlayback = true
                val vv = videoViewRef
                if (vv != null) {
                    if (vv.isPlaying) {
                        vv.pause()
                        isPlaying = false
                    } else {
                        vv.start()
                        isPlaying = true
                    }
                } else {
                    isPlaying = !isPlaying
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (playableUri != null && hasStartedPlayback) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setOnPreparedListener { mp ->
                            mp.isLooping = loop
                            if (isPlaying) {
                                start()
                            }
                        }
                        setOnCompletionListener {
                            if (!loop) {
                                isPlaying = false
                            }
                        }
                        setVideoURI(playableUri)
                    }.also { videoViewRef = it }
                },
                update = { vv ->
                    videoViewRef = vv
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            if (thumbBitmap != null) {
                Image(
                    bitmap = thumbBitmap.asImageBitmap(),
                    contentDescription = "Video thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (!thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = thumbnailUrl,
                    contentDescription = "Video thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Videocam,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(44.dp),
                )
            }
        }

        if (isResolving) {
            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(32.dp))
        } else if (!isPlaying || !hasStartedPlayback) {
            Surface(
                color = Color.Black.copy(alpha = 0.62f),
                shape = CircleShape,
                modifier = Modifier.size(54.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause video" else "Play video",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }

        if (durationMs > 0L) {
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp),
            ) {
                Text(
                    text = VoiceNoteAudioManager.formatDuration(durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }
        }
    }
}
