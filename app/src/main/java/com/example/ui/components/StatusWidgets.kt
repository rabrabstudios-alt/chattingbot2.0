package com.example.ui.components

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.ImageEncoder
import com.example.data.VideoMediaHelper
import com.example.model.PublicUserProfile
import com.example.model.StatusStory
import com.example.model.UserProfile
import com.example.ui.theme.AvatarPalette

@Composable
fun StatusStoriesStrip(
    myProfile: UserProfile,
    statuses: List<StatusStory>,
    currentUserId: String,
    onAddStatusClick: () -> Unit,
    onOpenStatus: (StatusStory) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Status Updates",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (statuses.isEmpty()) "Share with all" else "${statuses.size} live",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            item(key = "add_my_status") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .width(68.dp)
                        .clickable(onClick = onAddStatusClick)
                        .testTag("add_status_button"),
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        UserAvatar(
                            displayName = myProfile.displayName,
                            avatarColorHex = myProfile.avatarColorHex,
                            size = 56.dp,
                            photoUrl = myProfile.photoUrl,
                            avatarBase64 = myProfile.avatarBase64,
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(22.dp)
                                .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = stringResource(R.string.cd_add_status),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = "My Status",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            items(statuses, key = { it.id }) { story ->
                val isViewed = story.authorId == currentUserId || currentUserId in story.viewerIds
                val ringColor = if (isViewed) {
                    MaterialTheme.colorScheme.outlineVariant
                } else {
                    MaterialTheme.colorScheme.primary
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .width(68.dp)
                        .clickable { onOpenStatus(story) }
                        .testTag("status_item_${story.id}"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, ringColor, CircleShape)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        UserAvatar(
                            displayName = story.authorName,
                            avatarColorHex = story.authorAvatarColor,
                            size = 50.dp,
                            photoUrl = story.authorPhotoUrl,
                        )
                    }
                    Text(
                        text = if (story.authorId == currentUserId) "You" else story.authorName,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun CreateStatusDialog(
    isUploading: Boolean,
    onPostText: (caption: String, backgroundHex: String) -> Unit,
    onPostPhoto: (uri: Uri, caption: String) -> Unit,
    onPostVideo: (uri: Uri, caption: String) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var mode by rememberSaveable { mutableStateOf("text") }
    var caption by rememberSaveable { mutableStateOf("") }
    var selectedColor by rememberSaveable { mutableStateOf(AvatarPalette.first()) }
    var pendingCaptureUri by rememberSaveable { mutableStateOf<String?>(null) }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val uriStr = pendingCaptureUri
        pendingCaptureUri = null
        if (success && uriStr != null) {
            onPostPhoto(Uri.parse(uriStr), caption)
        }
    }

    val recordVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val uriStr = pendingCaptureUri
        pendingCaptureUri = null
        val resolvedUri = result.data?.data ?: uriStr?.let(Uri::parse)
        if (result.resultCode == android.app.Activity.RESULT_OK && resolvedUri != null) {
            onPostVideo(resolvedUri, caption)
        }
    }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onPostPhoto(uri, caption)
    }

    val pickVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onPostVideo(uri, caption)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            onShowMessage(context.getString(R.string.camera_permission_denied))
            return@rememberLauncherForActivityResult
        }
        try {
            if (mode == "video") {
                val uri = VideoMediaHelper.createCameraVideoUri(context)
                pendingCaptureUri = uri.toString()
                recordVideoLauncher.launch(VideoMediaHelper.buildCaptureVideoIntent(uri))
            } else {
                val uri = ImageEncoder.createCameraPhotoUri(context)
                pendingCaptureUri = uri.toString()
                takePhotoLauncher.launch(uri)
            }
        } catch (_: ActivityNotFoundException) {
            pendingCaptureUri = null
            onShowMessage(context.getString(R.string.camera_app_unavailable))
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isUploading) onDismiss() },
        title = { Text("Share Status Update") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Visible in real time to everyone on Chatbot for 24 hours.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == "text",
                        onClick = { mode = "text" },
                        leadingIcon = { Icon(Icons.Default.TextFields, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Text") },
                    )
                    FilterChip(
                        selected = mode == "image",
                        onClick = { mode = "image" },
                        leadingIcon = { Icon(Icons.Default.PhotoCamera, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Photo") },
                    )
                    FilterChip(
                        selected = mode == "video",
                        onClick = { mode = "video" },
                        leadingIcon = { Icon(Icons.Default.Videocam, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Video") },
                    )
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { if (it.length <= 400) caption = it },
                    label = { Text(if (mode == "text") "What's on your mind?" else "Caption (optional)") },
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("status_caption_input"),
                )

                if (mode == "text") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AvatarPalette.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .then(
                                        if (selectedColor == hex) {
                                            Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        } else Modifier
                                    )
                                    .clickable { selectedColor = hex },
                            )
                        }
                    }
                } else if (mode == "image") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            enabled = !isUploading,
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    runCatching {
                                        val uri = ImageEncoder.createCameraPhotoUri(context)
                                        pendingCaptureUri = uri.toString()
                                        takePhotoLauncher.launch(uri)
                                    }.onFailure {
                                        onShowMessage(context.getString(R.string.camera_app_unavailable))
                                    }
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.PhotoCamera, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Camera")
                        }
                        Button(
                            enabled = !isUploading,
                            onClick = {
                                pickPhotoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Gallery")
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            enabled = !isUploading,
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    runCatching {
                                        val uri = VideoMediaHelper.createCameraVideoUri(context)
                                        pendingCaptureUri = uri.toString()
                                        recordVideoLauncher.launch(VideoMediaHelper.buildCaptureVideoIntent(uri))
                                    }.onFailure {
                                        onShowMessage(context.getString(R.string.video_app_unavailable))
                                    }
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Videocam, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Record")
                        }
                        Button(
                            enabled = !isUploading,
                            onClick = {
                                pickVideoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Clip")
                        }
                    }
                }

                if (isUploading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                        Text("Uploading status...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            if (mode == "text") {
                Button(
                    enabled = caption.isNotBlank() && !isUploading,
                    onClick = { onPostText(caption, selectedColor) },
                    modifier = Modifier.testTag("post_status_confirm_button"),
                ) {
                    Text("Post Status")
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isUploading, onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

@Composable
fun StatusViewerDialog(
    story: StatusStory,
    currentUserId: String,
    discoverableUsers: List<PublicUserProfile> = emptyList(),
    myProfile: UserProfile? = null,
    onMarkViewed: (StatusStory) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var showViewersList by remember { mutableStateOf(false) }

    LaunchedEffect(story.id) {
        onMarkViewed(story)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val bgColor = parseHexColor(story.backgroundHex)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(bgColor.copy(alpha = 0.92f), Color(0xFF0F172A))
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            when (story.mediaType) {
                "image" -> {
                    val bmp = remember(story.imageBase64) {
                        story.imageBase64?.let(ImageEncoder::decodeBase64ToBitmap)
                    }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Status photo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = 84.dp),
                        )
                    }
                }
                "video" -> {
                    VideoPlayerView(
                        cacheKey = "status_${story.id}",
                        videoBase64 = story.videoBase64,
                        thumbnailBase64 = story.videoThumbBase64,
                        durationMs = story.videoDurationMs ?: 0L,
                        autoPlay = true,
                        loop = true,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 84.dp, horizontal = 12.dp),
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = story.caption,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // Top author bar
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                UserAvatar(
                    displayName = story.authorName,
                    avatarColorHex = story.authorAvatarColor,
                    size = 40.dp,
                    photoUrl = story.authorPhotoUrl,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = story.authorName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Text(
                        text = "@${story.authorHandle} · ${formatTimestamp(story.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }
                if (story.authorId == currentUserId) {
                    IconButton(onClick = { onDelete(story.id) }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete status",
                            tint = Color.White,
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = Color.White,
                    )
                }
            }

            // Bottom caption + view count
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (story.mediaType != "text" && story.caption.isNotBlank()) {
                    Text(
                        text = story.caption,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showViewersList = true }
                        .padding(vertical = 4.dp, horizontal = 6.dp)
                        .testTag("status_viewers_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (story.viewerIds.isEmpty()) "No views yet" else "Seen by ${story.viewerIds.size} · Tap to view",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
            }
        }
    }

    if (showViewersList) {
        val userMap = remember(discoverableUsers, myProfile) {
            buildMap {
                discoverableUsers.forEach { put(it.userId, it) }
                myProfile?.let {
                    put(
                        it.userId,
                        PublicUserProfile(
                            userId = it.userId,
                            displayName = it.displayName,
                            handle = it.handle,
                            avatarColorHex = it.avatarColorHex,
                            photoUrl = it.photoUrl,
                            avatarBase64 = it.avatarBase64,
                        )
                    )
                }
            }
        }
        AlertDialog(
            onDismissRequest = { showViewersList = false },
            title = { Text("Viewed by ${story.viewerIds.size}") },
            text = {
                if (story.viewerIds.isEmpty()) {
                    Text(
                        text = "Nobody has viewed this status update yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        story.viewerIds.forEach { viewerId ->
                            val person = userMap[viewerId]
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                UserAvatar(
                                    displayName = person?.displayName ?: "Member",
                                    avatarColorHex = person?.avatarColorHex ?: "#0FA968",
                                    size = 38.dp,
                                    photoUrl = person?.photoUrl,
                                    avatarBase64 = person?.avatarBase64,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (viewerId == currentUserId) {
                                            "You"
                                        } else {
                                            person?.displayName ?: "Member (${viewerId.take(6)})"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    if (person?.handle?.isNotBlank() == true) {
                                        Text(
                                            text = "@${person.handle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showViewersList = false }) {
                    Text("Close")
                }
            },
        )
    }
}
