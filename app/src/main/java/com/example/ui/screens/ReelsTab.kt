package com.example.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.InstagramApiClient
import com.example.data.ShareLinkHelper
import com.example.data.VideoMediaHelper
import com.example.model.InstagramAccountInfo
import com.example.model.InstagramMediaPost
import com.example.model.ReelItem
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.UserAvatar
import com.example.ui.components.VideoPlayerView
import com.example.ui.components.formatTimestamp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReelsTabContent(
    myProfile: UserProfile,
    reelsState: UiState<List<ReelItem>>,
    isUploadingMedia: Boolean,
    igAccount: InstagramAccountInfo?,
    igPosts: List<InstagramMediaPost>,
    igHasToken: Boolean,
    igSavedHandle: String,
    igIsSyncing: Boolean,
    igAutoUpdate: Boolean,
    igError: String?,
    igLastSyncedMillis: Long?,
    onToggleLike: (ReelItem) -> Unit,
    onDeleteReel: (String) -> Unit,
    onUploadVideoReel: (uri: Uri, caption: String, audioLabel: String) -> Unit,
    onPublishUrlReel: (url: String, caption: String, audioLabel: String) -> Unit,
    onConnectInstagram: (token: String, handleHint: String, autoUpdate: Boolean) -> Unit,
    onSyncInstagramNow: () -> Unit,
    onToggleInstagramAutoUpdate: (Boolean) -> Unit,
    onDisconnectInstagram: () -> Unit,
    onCrossPostToReel: (InstagramMediaPost) -> Unit,
    onCrossPostToStatus: (InstagramMediaPost) -> Unit,
    onShowMessage: (String) -> Unit,
    onSuggestReelCaption: (suspend (String) -> Result<String>)? = null,
) {
    val context = LocalContext.current
    var subTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Reels Feed, 1 = My Instagram
    var showUploadDialog by remember { mutableStateOf(false) }
    var showConnectIgDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                leadingIcon = { Icon(Icons.Default.VideoLibrary, null, modifier = Modifier.size(16.dp)) },
                label = { Text("Reels Feed") },
                modifier = Modifier.testTag("reels_subtab_feed"),
            )
            FilterChip(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                leadingIcon = { Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(16.dp)) },
                label = {
                    Text(
                        if (igAccount != null) "@${igAccount.username}" else "My Instagram",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                modifier = Modifier.testTag("reels_subtab_instagram"),
            )
            Spacer(modifier = Modifier.weight(1f))
            FilledTonalButton(
                onClick = { showUploadDialog = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("open_upload_reel_button"),
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Upload Reel")
            }
        }

        if (subTab == 0) {
            when (reelsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = reelsState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
                is UiState.Success -> {
                    val reels = reelsState.data
                    if (reels.isEmpty()) {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Videocam,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp),
                                )
                                Text("No Reels Yet", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "Upload a short video reel or sync your Instagram account posts to share reels in real time.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(onClick = { showUploadDialog = true }) {
                                        Text("Upload Reel")
                                    }
                                    OutlinedButton(onClick = { subTab = 1 }) {
                                        Text("Instagram Sync")
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(reels, key = { it.id }) { reel ->
                                ReelFeedCard(
                                    reel = reel,
                                    currentUserId = myProfile.userId,
                                    onLike = { onToggleLike(reel) },
                                    onShare = {
                                        val shareBody = buildString {
                                            append("${reel.authorName} (@${reel.authorHandle}) shared a Reel on Chatting Bot")
                                            if (reel.caption.isNotBlank()) append(": \"${reel.caption}\"")
                                            if (!reel.videoUrl.isNullOrBlank()) append("\n${reel.videoUrl}")
                                        }
                                        ShareLinkHelper.shareText(
                                            context = context,
                                            chooserTitle = "Share Reel",
                                            text = shareBody,
                                        ).onFailure {
                                            onShowMessage(it.message ?: "Unable to share reel")
                                        }
                                    },
                                    onOpenInstagramUrl = { url ->
                                        InstagramApiClient.openInstagramUrl(context, url)
                                            .onFailure { onShowMessage(it.message ?: "Unable to open Instagram Reel") }
                                    },
                                    onDelete = { onDeleteReel(reel.id) },
                                )
                            }
                        }
                    }
                }
            }
        } else {
            InstagramAccountTabContent(
                igAccount = igAccount,
                igPosts = igPosts,
                igHasToken = igHasToken,
                igSavedHandle = igSavedHandle,
                igIsSyncing = igIsSyncing,
                igAutoUpdate = igAutoUpdate,
                igError = igError,
                igLastSyncedMillis = igLastSyncedMillis,
                onOpenConnectDialog = { showConnectIgDialog = true },
                onSyncNow = onSyncInstagramNow,
                onToggleAutoUpdate = onToggleInstagramAutoUpdate,
                onDisconnect = onDisconnectInstagram,
                onOpenProfile = {
                    val handle = igAccount?.username?.ifBlank { igSavedHandle } ?: igSavedHandle
                    InstagramApiClient.openInstagramProfile(context, handle)
                        .onFailure { onShowMessage(it.message ?: "Could not open Instagram profile") }
                },
                onOpenPermalink = { url ->
                    InstagramApiClient.openInstagramUrl(context, url)
                        .onFailure { onShowMessage(it.message ?: "Could not open post") }
                },
                onCrossPostToReel = onCrossPostToReel,
                onCrossPostToStatus = onCrossPostToStatus,
            )
        }
    }

    if (showUploadDialog) {
        UploadReelDialog(
            isUploading = isUploadingMedia,
            onUploadVideo = { uri, caption, audio ->
                onUploadVideoReel(uri, caption, audio)
            },
            onPublishUrl = { url, caption, audio ->
                onPublishUrlReel(url, caption, audio)
            },
            onSuggestReelCaption = onSuggestReelCaption,
            onShowMessage = onShowMessage,
            onDismiss = { showUploadDialog = false },
        )
    }

    if (showConnectIgDialog) {
        ConnectInstagramDialog(
            initialHandle = igSavedHandle,
            initialAutoUpdate = igAutoUpdate,
            isSyncing = igIsSyncing,
            onConnect = { token, handle, auto ->
                onConnectInstagram(token, handle, auto)
                showConnectIgDialog = false
            },
            onPublishPublicReelUrl = { url, caption, audioLabel ->
                onPublishUrlReel(url, caption, audioLabel)
                showConnectIgDialog = false
                subTab = 0
            },
            onSuggestReelCaption = onSuggestReelCaption,
            onShowMessage = onShowMessage,
            onDismiss = { showConnectIgDialog = false },
        )
    }
}

@Composable
private fun ReelFeedCard(
    reel: ReelItem,
    currentUserId: String,
    onLike: () -> Unit,
    onShare: () -> Unit,
    onOpenInstagramUrl: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val isLiked = reel.likedBy[currentUserId] == true
    val likeCount = reel.likedBy.count { it.value }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reel_card_${reel.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                UserAvatar(
                    displayName = reel.authorName,
                    avatarColorHex = reel.authorAvatarColor,
                    size = 40.dp,
                    photoUrl = reel.authorPhotoUrl,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(reel.authorName, style = MaterialTheme.typography.titleMedium)
                        if (reel.sourceType == "instagram") {
                            Surface(
                                color = Color(0xFFE1306C).copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = "Instagram",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFE1306C),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = "@${reel.authorHandle} · ${formatTimestamp(reel.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (reel.authorId == currentUserId) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete reel",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            val remoteUrl = reel.videoUrl.orEmpty()
            val isInstagramWebLink = reel.videoBase64.isNullOrBlank() &&
                remoteUrl.contains("instagram.com", ignoreCase = true) &&
                !remoteUrl.contains(".mp4", ignoreCase = true) &&
                !remoteUrl.contains("cdninstagram", ignoreCase = true) &&
                !remoteUrl.contains("fbcdn", ignoreCase = true)

            if (isInstagramWebLink) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFFF58529),
                                    Color(0xFFDD2A7B),
                                    Color(0xFF8134AF),
                                )
                            )
                        )
                        .padding(18.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color.White)
                            Text(
                                text = "Public Instagram Reel",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                        Text(
                            text = remoteUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Button(
                            onClick = { onOpenInstagramUrl(remoteUrl) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Watch Reel on Instagram")
                        }
                    }
                }
            } else {
                VideoPlayerView(
                    cacheKey = "reel_${reel.id}",
                    videoBase64 = reel.videoBase64,
                    videoUrl = reel.videoUrl,
                    thumbnailBase64 = reel.thumbnailBase64,
                    thumbnailUrl = reel.thumbnailUrl,
                    durationMs = reel.durationMs,
                    autoPlay = false,
                    loop = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                )
            }

            if (reel.caption.isNotBlank()) {
                Text(
                    text = reel.caption,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = reel.audioLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onLike) {
                        Icon(
                            imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Like reel",
                            tint = if (isLiked) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = likeCount.toString(),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share reel",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InstagramAccountTabContent(
    igAccount: InstagramAccountInfo?,
    igPosts: List<InstagramMediaPost>,
    igHasToken: Boolean,
    igSavedHandle: String,
    igIsSyncing: Boolean,
    igAutoUpdate: Boolean,
    igError: String?,
    igLastSyncedMillis: Long?,
    onOpenConnectDialog: () -> Unit,
    onSyncNow: () -> Unit,
    onToggleAutoUpdate: (Boolean) -> Unit,
    onDisconnect: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenPermalink: (String) -> Unit,
    onCrossPostToReel: (InstagramMediaPost) -> Unit,
    onCrossPostToStatus: (InstagramMediaPost) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFF58529), Color(0xFFDD2A7B), Color(0xFF8134AF))
                                    )
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    igAccount != null && igAccount.username.isNotBlank() -> "@${igAccount.username}"
                                    igSavedHandle.isNotBlank() -> "@$igSavedHandle"
                                    else -> "Instagram Account Sync"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (igAccount != null) {
                                    "${igAccount.accountType} · ${igAccount.mediaCount} posts"
                                } else if (igHasToken) {
                                    "Connected · tap Sync Now to refresh posts"
                                } else {
                                    "Connect via Guided Graph API Token Sync or share public Instagram Reel links."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (igIsSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        }
                    }

                    if (igHasToken) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-Update Posts (60s)", style = MaterialTheme.typography.labelLarge)
                                val lastSyncedText = igLastSyncedMillis?.let {
                                    "Last synced ${SimpleDateFormat("h:mm:ss a", Locale.getDefault()).format(Date(it))}"
                                } ?: "Automatically pulls new posts & reels"
                                Text(
                                    text = lastSyncedText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = igAutoUpdate,
                                onCheckedChange = onToggleAutoUpdate,
                                modifier = Modifier.testTag("instagram_autoupdate_switch"),
                            )
                        }
                    }

                    if (!igError.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = igError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = if (igHasToken) onSyncNow else onOpenConnectDialog,
                            enabled = !igIsSyncing,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("instagram_primary_button"),
                        ) {
                            Icon(
                                imageVector = if (igHasToken) Icons.Default.Sync else Icons.Default.Link,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (igHasToken) "Sync Now" else "Connect / Add Reel Link")
                        }
                        if (igHasToken || igSavedHandle.isNotBlank()) {
                            OutlinedButton(onClick = onOpenConnectDialog) {
                                Text("Setup")
                            }
                        }
                    }

                    if (igHasToken || igSavedHandle.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            if (igAccount != null || igSavedHandle.isNotBlank()) {
                                TextButton(onClick = onOpenProfile) {
                                    Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Open Instagram")
                                }
                            }
                            if (igHasToken) {
                                TextButton(onClick = onDisconnect) {
                                    Text("Disconnect", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (igPosts.isEmpty() && igHasToken && !igIsSyncing) {
            item {
                Text(
                    text = "No Instagram posts loaded yet. Tap Sync Now or verify your token has instagram_graph_user_media permission.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(8.dp),
                )
            }
        } else {
            items(igPosts, key = { it.id }) { post ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (post.mediaType == "VIDEO") {
                            VideoPlayerView(
                                cacheKey = "ig_${post.id}",
                                videoUrl = post.mediaUrl,
                                thumbnailUrl = post.thumbnailUrl,
                                autoPlay = false,
                                loop = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp),
                            )
                        } else {
                            AsyncImage(
                                model = post.mediaUrl,
                                contentDescription = "Instagram post",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(240.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        }

                        if (post.caption.isNotBlank()) {
                            Text(
                                text = post.caption,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (post.mediaType == "VIDEO") {
                                Button(
                                    onClick = { onCrossPostToReel(post) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("To Reels")
                                }
                            }
                            FilledTonalButton(
                                onClick = { onCrossPostToStatus(post) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("To Status")
                            }
                            if (post.permalink.startsWith("https://")) {
                                IconButton(onClick = { onOpenPermalink(post.permalink) }) {
                                    Icon(Icons.Default.OpenInNew, contentDescription = "Open on Instagram")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UploadReelDialog(
    isUploading: Boolean,
    onUploadVideo: (uri: Uri, caption: String, audioLabel: String) -> Unit,
    onPublishUrl: (url: String, caption: String, audioLabel: String) -> Unit,
    onSuggestReelCaption: (suspend (String) -> Result<String>)?,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var caption by rememberSaveable { mutableStateOf("") }
    var audioLabel by rememberSaveable { mutableStateOf("Original Audio") }
    var videoUrl by rememberSaveable { mutableStateOf("") }
    var useUrlMode by rememberSaveable { mutableStateOf(false) }
    var pendingCaptureUri by rememberSaveable { mutableStateOf<String?>(null) }
    var isGeneratingCaption by remember { mutableStateOf(false) }

    val recordVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val uriStr = pendingCaptureUri
        pendingCaptureUri = null
        val resolved = result.data?.data ?: uriStr?.let(Uri::parse)
        if (result.resultCode == android.app.Activity.RESULT_OK && resolved != null) {
            onUploadVideo(resolved, caption, audioLabel)
            onDismiss()
        }
    }

    val pickVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onUploadVideo(uri, caption, audioLabel)
            onDismiss()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            runCatching {
                val uri = VideoMediaHelper.createCameraVideoUri(context)
                pendingCaptureUri = uri.toString()
                recordVideoLauncher.launch(VideoMediaHelper.buildCaptureVideoIntent(uri))
            }.onFailure {
                pendingCaptureUri = null
                onShowMessage(context.getString(R.string.video_app_unavailable))
            }
        } else {
            onShowMessage(context.getString(R.string.camera_permission_denied))
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isUploading) onDismiss() },
        title = { Text("Upload Reel") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !useUrlMode,
                        onClick = { useUrlMode = false },
                        label = { Text("Camera / Clip") },
                    )
                    FilterChip(
                        selected = useUrlMode,
                        onClick = { useUrlMode = true },
                        label = { Text("Reel / HTTPS URL") },
                    )
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { if (it.length <= 500) caption = it },
                    label = { Text("Reel Caption") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_reel_caption_input"),
                )

                if (onSuggestReelCaption != null) {
                    FilledTonalButton(
                        enabled = !isGeneratingCaption && !isUploading,
                        onClick = {
                            isGeneratingCaption = true
                            scope.launch {
                                val res = onSuggestReelCaption(caption)
                                isGeneratingCaption = false
                                res.onSuccess { generated ->
                                    if (generated.isNotBlank()) caption = generated.take(500)
                                }.onFailure { err ->
                                    onShowMessage(err.localizedMessage ?: "AI caption helper unavailable")
                                }
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("ai_polish_reel_caption_button"),
                    ) {
                        if (isGeneratingCaption) {
                            CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Writing AI caption...")
                        } else {
                            Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Polish Caption with Gemini AI")
                        }
                    }
                }

                OutlinedTextField(
                    value = audioLabel,
                    onValueChange = { if (it.length <= 80) audioLabel = it },
                    label = { Text("Audio Track Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (useUrlMode) {
                    OutlinedTextField(
                        value = videoUrl,
                        onValueChange = { if (it.length <= 1000) videoUrl = it },
                        label = { Text("Instagram Reel or Video URL") },
                        placeholder = { Text("https://www.instagram.com/reel/... or .mp4") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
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
                            Text("Pick Video")
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (useUrlMode) {
                Button(
                    enabled = videoUrl.trim().startsWith("https://") && !isUploading,
                    onClick = {
                        onPublishUrl(videoUrl.trim(), caption, audioLabel)
                        onDismiss()
                    },
                ) {
                    Text("Publish Reel")
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isUploading, onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun ConnectInstagramDialog(
    initialHandle: String,
    initialAutoUpdate: Boolean,
    isSyncing: Boolean,
    onConnect: (token: String, handleHint: String, autoUpdate: Boolean) -> Unit,
    onPublishPublicReelUrl: (url: String, caption: String, audioLabel: String) -> Unit,
    onSuggestReelCaption: (suspend (String) -> Result<String>)?,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var usePublicLinkMode by rememberSaveable { mutableStateOf(false) }
    var token by remember { mutableStateOf("") }
    var handleHint by remember { mutableStateOf(initialHandle) }
    var autoUpdate by remember { mutableStateOf(initialAutoUpdate) }

    var publicReelUrl by rememberSaveable { mutableStateOf("") }
    var publicCaption by rememberSaveable { mutableStateOf("") }
    var isGeneratingCaption by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Connect Instagram Reels") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !usePublicLinkMode,
                        onClick = { usePublicLinkMode = false },
                        label = { Text("Guided Token Sync") },
                        modifier = Modifier.testTag("ig_mode_guided_token"),
                    )
                    FilterChip(
                        selected = usePublicLinkMode,
                        onClick = { usePublicLinkMode = true },
                        label = { Text("Public Reel Link") },
                        modifier = Modifier.testTag("ig_mode_public_link"),
                    )
                }

                if (!usePublicLinkMode) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "3-Step Creator / Business Sync Guide",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = "1. Switch Instagram to a Creator or Business account.\n" +
                                    "2. Generate a User Access Token in Meta Graph API Explorer with user_profile & user_media.\n" +
                                    "3. Paste your token below (stored locally on this phone only) for 60s auto-sync.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }

                    OutlinedTextField(
                        value = handleHint,
                        onValueChange = { if (it.length <= 40) handleHint = it },
                        label = { Text("Instagram Username (optional)") },
                        prefix = { Text("@") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it },
                        label = { Text("Instagram Graph API Token") },
                        visualTransformation = PasswordVisualTransformation(),
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("instagram_token_input"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Auto-update every 60s", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = autoUpdate, onCheckedChange = { autoUpdate = it })
                    }
                } else {
                    Text(
                        text = "No token needed! Paste any public Instagram Reel URL to share it into the Chatting Bot Reels feed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = publicReelUrl,
                        onValueChange = { if (it.length <= 1000) publicReelUrl = it },
                        label = { Text("Public Instagram Reel URL") },
                        placeholder = { Text("https://www.instagram.com/reel/...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("instagram_public_reel_input"),
                    )
                    OutlinedTextField(
                        value = publicCaption,
                        onValueChange = { if (it.length <= 500) publicCaption = it },
                        label = { Text("Caption (optional)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (onSuggestReelCaption != null) {
                        FilledTonalButton(
                            enabled = !isGeneratingCaption,
                            onClick = {
                                isGeneratingCaption = true
                                scope.launch {
                                    val res = onSuggestReelCaption(publicCaption)
                                    isGeneratingCaption = false
                                    res.onSuccess { generated ->
                                        if (generated.isNotBlank()) publicCaption = generated.take(500)
                                    }.onFailure { err ->
                                        onShowMessage(err.localizedMessage ?: "AI caption helper unavailable")
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isGeneratingCaption) "Writing AI caption..." else "Write Caption with AI")
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!usePublicLinkMode) {
                Button(
                    enabled = token.isNotBlank() && !isSyncing,
                    onClick = { onConnect(token, handleHint, autoUpdate) },
                    modifier = Modifier.testTag("confirm_connect_instagram_button"),
                ) {
                    Text("Connect & Sync")
                }
            } else {
                Button(
                    enabled = publicReelUrl.trim().startsWith("https://"),
                    onClick = {
                        onPublishPublicReelUrl(
                            publicReelUrl.trim(),
                            publicCaption.trim().ifBlank { "Shared from Instagram Reels" },
                            "Instagram Reel",
                        )
                    },
                    modifier = Modifier.testTag("confirm_public_reel_link_button"),
                ) {
                    Text("Import Public Reel")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
