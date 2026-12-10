package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ImageEncoder
import com.example.data.ShareLinkHelper
import com.example.data.SimNetworkState
import com.example.data.SocketConnectionState
import com.example.data.VideoMediaHelper
import com.example.data.VoiceNoteAudioManager
import com.example.data.VoicePlaybackState
import com.example.model.ChatMessage
import com.example.model.ChatRoom
import com.example.model.UiState
import com.example.ui.components.ChatSearchBar
import com.example.ui.components.CreatePollDialog
import com.example.ui.components.MessageReactionBar
import com.example.ui.components.PinnedMessageBanner
import com.example.ui.components.PollMessageCard
import com.example.ui.components.QuickEmojiReactionPicker
import com.example.ui.components.QuotedReplyBlock
import com.example.ui.components.ReplyComposerPreview
import com.example.ui.components.ShareLinkDialog
import com.example.ui.components.SimSignalPill
import com.example.ui.components.TypingDots
import com.example.ui.components.UserAvatar
import com.example.ui.components.VideoPlayerView
import com.example.ui.components.formatTimestamp
import com.example.ui.viewmodel.ChatRoomViewModel
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomScreen(
    viewModel: ChatRoomViewModel,
    onNavigateBack: () -> Unit,
    onStartRoomCall: (ChatRoom, String) -> Unit = { _, _ -> },
    simState: SimNetworkState = SimNetworkState(),
    onOpenSimOptimizer: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val roomState by viewModel.roomState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val activeTypers by viewModel.activeTypers.collectAsStateWithLifecycle()
    val socketState by viewModel.socketConnectionState.collectAsStateWithLifecycle()
    val socketStats by viewModel.socketStats.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()
    val isSending by viewModel.isSending.collectAsStateWithLifecycle()
    val pendingPhotoBase64 by viewModel.pendingPhotoBase64.collectAsStateWithLifecycle()
    val isPreparingPhoto by viewModel.isPreparingPhoto.collectAsStateWithLifecycle()
    val pendingVideo by viewModel.pendingVideo.collectAsStateWithLifecycle()
    val isPreparingVideo by viewModel.isPreparingVideo.collectAsStateWithLifecycle()
    val isRecordingAudio by viewModel.isRecordingAudio.collectAsStateWithLifecycle()
    val recordingDurationMs by viewModel.recordingDurationMs.collectAsStateWithLifecycle()
    val recordingLevel by viewModel.recordingLevel.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val pendingAudioBase64 by viewModel.pendingAudioBase64.collectAsStateWithLifecycle()
    val pendingAudioDurationMs by viewModel.pendingAudioDurationMs.collectAsStateWithLifecycle()
    val isPreparingAudio by viewModel.isPreparingAudio.collectAsStateWithLifecycle()
    val replyingTo by viewModel.replyingTo.collectAsStateWithLifecycle()

    var composerText by rememberSaveable { mutableStateOf("") }
    var pendingCaptureUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCaptureKind by rememberSaveable { mutableStateOf("photo") }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showSocketDialog by remember { mutableStateOf(false) }
    var showShareRoomDialog by remember { mutableStateOf(false) }
    var showCreatePollDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showVideoMenu by remember { mutableStateOf(false) }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var fullscreenPhotoBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val uriStr = pendingCaptureUriString
        pendingCaptureUriString = null
        if (success && uriStr != null) {
            viewModel.onPhotoCaptured(context, Uri.parse(uriStr))
        }
    }

    val recordVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val uriStr = pendingCaptureUriString
        pendingCaptureUriString = null
        val resolvedUri = result.data?.data ?: uriStr?.let(Uri::parse)
        if (result.resultCode == Activity.RESULT_OK && resolvedUri != null) {
            viewModel.onVideoSelected(context, resolvedUri)
        }
    }

    val pickGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.onPhotoCaptured(context, uri)
        }
    }

    val pickVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.onVideoSelected(context, uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            try {
                if (pendingCaptureKind == "video") {
                    val uri = VideoMediaHelper.createCameraVideoUri(context)
                    pendingCaptureUriString = uri.toString()
                    recordVideoLauncher.launch(VideoMediaHelper.buildCaptureVideoIntent(uri))
                } else {
                    val uri = ImageEncoder.createCameraPhotoUri(context)
                    pendingCaptureUriString = uri.toString()
                    takePictureLauncher.launch(uri)
                }
            } catch (_: ActivityNotFoundException) {
                pendingCaptureUriString = null
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        context.getString(
                            if (pendingCaptureKind == "video") R.string.video_app_unavailable
                            else R.string.camera_app_unavailable,
                        )
                    )
                }
            }
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.camera_permission_denied))
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.startAudioRecording(context)
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.audio_permission_denied))
            }
        }
    }

    val speechDictationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                val combined = if (composerText.isBlank()) spoken else "${composerText.trimEnd()} $spoken"
                composerText = combined.take(2000)
                viewModel.onComposerChanged(composerText)
            }
        }
    }

    LaunchedEffect(actionError) {
        if (actionError != null) {
            snackbarHostState.showSnackbar(actionError.orEmpty())
            viewModel.clearError()
        }
    }

    val room = (roomState as? UiState.Success)?.data
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val displayedMessages = remember(messages, showSearchBar, searchQuery) {
        if (!showSearchBar || searchQuery.isBlank()) {
            messages
        } else {
            val q = searchQuery.trim()
            messages.filter { msg ->
                msg.text.contains(q, ignoreCase = true) ||
                    msg.senderName.contains(q, ignoreCase = true) ||
                    (msg.replyToPreview?.contains(q, ignoreCase = true) == true)
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty() && !showSearchBar) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("chat_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = room?.title ?: "Chat",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val memberLabel = if (room != null) "${room.memberUids.size} members" else "Connecting..."
                        Text(
                            text = memberLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    if (room != null) {
                        IconButton(
                            onClick = { onStartRoomCall(room, "video") },
                            modifier = Modifier.testTag("chat_video_call_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = stringResource(R.string.cd_video_call),
                            )
                        }
                        IconButton(
                            onClick = { onStartRoomCall(room, "audio") },
                            modifier = Modifier.testTag("chat_voice_call_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = stringResource(R.string.cd_voice_call),
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            if (showSearchBar) {
                                showSearchBar = false
                                searchQuery = ""
                            } else {
                                showSearchBar = true
                            }
                        },
                        modifier = Modifier.testTag("chat_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = stringResource(R.string.cd_search_messages),
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier.testTag("chat_more_options_button"),
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                        ) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (socketState is SocketConnectionState.Connected) {
                                            Icons.Default.Bolt
                                        } else {
                                            Icons.Default.CloudQueue
                                        },
                                        contentDescription = null,
                                    )
                                },
                                text = {
                                    Text(
                                        when (socketState) {
                                            is SocketConnectionState.Connected -> "WebSocket (Live)"
                                            is SocketConnectionState.Connecting -> "WebSocket (Connecting)"
                                            is SocketConnectionState.Error -> "WebSocket (Error)"
                                            SocketConnectionState.Idle -> "WebSocket Relay"
                                        }
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showSocketDialog = true
                                },
                            )
                            if (room != null) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Poll, contentDescription = null) },
                                    text = { Text("Create Live Poll") },
                                    onClick = {
                                        showOverflowMenu = false
                                        showCreatePollDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                    text = { Text("Share Room Link") },
                                    onClick = {
                                        showOverflowMenu = false
                                        showShareRoomDialog = true
                                    },
                                )
                            }
                            if (room != null && room.ownerId != viewModel.currentUserId) {
                                DropdownMenuItem(
                                    text = { Text("Leave Channel") },
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.leaveRoom(onNavigateBack)
                                    },
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SimSignalPill(
                        simState = simState,
                        onClick = onOpenSimOptimizer,
                    )
                    Text(
                        text = if (simState.simDataSaverEnabled) "Data Saver On" else simState.carrierName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                AnimatedVisibility(
                    visible = showSearchBar,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    ChatSearchBar(
                        query = searchQuery,
                        matchCount = displayedMessages.size,
                        onQueryChange = { searchQuery = it },
                        onClose = {
                            showSearchBar = false
                            searchQuery = ""
                        },
                    )
                }

                AnimatedVisibility(
                    visible = !room?.pinnedMessageId.isNullOrBlank(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    PinnedMessageBanner(
                        preview = room?.pinnedMessagePreview.orEmpty().ifBlank { "Pinned message" },
                        pinnedByName = room?.pinnedByName,
                        onJumpToPinned = {
                            val pinnedId = room?.pinnedMessageId
                            val idx = displayedMessages.indexOfFirst { it.id == pinnedId }
                            if (idx >= 0) {
                                coroutineScope.launch { listState.animateScrollToItem(idx) }
                            } else {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Pinned message is outside the current filter.")
                                }
                            }
                        },
                        onUnpin = { viewModel.unpinMessage() },
                    )
                }

                // Message Stream
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (messagesState) {
                        is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        is UiState.Error -> {
                            Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = (messagesState as UiState.Error).message,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        is UiState.Success -> {
                            if (displayedMessages.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = if (showSearchBar && searchQuery.isNotBlank()) {
                                            "No matching messages"
                                        } else {
                                            "No messages yet"
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = if (showSearchBar && searchQuery.isNotBlank()) {
                                            "Try another keyword or clear the search filter."
                                        } else {
                                            "Start chatting in real time—typing indicators, photos, and voice notes appear instantly."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    items(displayedMessages, key = { it.id }) { msg ->
                                        val isMine = msg.senderId == viewModel.currentUserId
                                        MessageBubbleRow(
                                            message = msg,
                                            isMine = isMine,
                                            currentUserId = viewModel.currentUserId,
                                            isPinned = room?.pinnedMessageId == msg.id,
                                            playbackState = playbackState,
                                            onPhotoClick = { bitmap -> fullscreenPhotoBitmap = bitmap },
                                            onToggleAudio = { key, base64, durationMs ->
                                                viewModel.togglePlayVoiceNote(context, key, base64, durationMs)
                                            },
                                            onVotePoll = { optionIdx ->
                                                viewModel.votePoll(msg, optionIdx)
                                            },
                                            onReplyClick = { viewModel.startReply(msg) },
                                            onQuotedReplyClick = { targetId ->
                                                val idx = displayedMessages.indexOfFirst { it.id == targetId }
                                                if (idx >= 0) {
                                                    coroutineScope.launch { listState.animateScrollToItem(idx) }
                                                }
                                            },
                                            onToggleReaction = { emoji -> viewModel.toggleReaction(msg, emoji) },
                                            onPinToggleClick = {
                                                if (room?.pinnedMessageId == msg.id) {
                                                    viewModel.unpinMessage()
                                                } else {
                                                    viewModel.pinMessage(msg)
                                                }
                                            },
                                            onEditClick = { editingMessage = msg },
                                            onDeleteClick = { viewModel.deleteMessage(msg.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Typing Indicator Strip
                AnimatedVisibility(
                    visible = activeTypers.isNotEmpty(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    val typingText = when (activeTypers.size) {
                        1 -> "${activeTypers.first()} is typing"
                        2 -> "${activeTypers[0]} and ${activeTypers[1]} are typing"
                        else -> "${activeTypers[0]} and ${activeTypers.size - 1} others are typing"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                            .testTag("typing_indicator_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TypingDots(dotColor = MaterialTheme.colorScheme.primary)
                        Text(
                            text = typingText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                // Message Composer + Optional Camera Photo Preview
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AnimatedVisibility(
                            visible = isPreparingPhoto || pendingPhotoBase64 != null,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, top = 10.dp)
                                    .testTag("pending_photo_preview"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    if (isPreparingPhoto) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(32.dp),
                                            strokeWidth = 3.dp,
                                        )
                                        Text(
                                            text = "Preparing photo...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        val previewBitmap = remember(pendingPhotoBase64) {
                                            pendingPhotoBase64?.let(ImageEncoder::decodeBase64ToBitmap)
                                        }
                                        if (previewBitmap != null) {
                                            Image(
                                                bitmap = previewBitmap.asImageBitmap(),
                                                contentDescription = stringResource(R.string.cd_chat_photo),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { fullscreenPhotoBitmap = previewBitmap },
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Photo ready to send",
                                                style = MaterialTheme.typography.labelLarge,
                                            )
                                            Text(
                                                text = "Add an optional caption below",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.clearPendingPhoto() },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("clear_photo_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = stringResource(R.string.cd_remove_photo),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = isPreparingAudio || pendingAudioBase64 != null,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, top = 10.dp)
                                    .testTag("pending_audio_preview"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (isPreparingAudio) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(32.dp),
                                            strokeWidth = 3.dp,
                                        )
                                        Text(
                                            text = "Encoding voice note...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        val audioStr = pendingAudioBase64.orEmpty()
                                        val durMs = pendingAudioDurationMs ?: 1000L
                                        val isPreviewActive =
                                            playbackState.activeKey == ChatRoomViewModel.PENDING_AUDIO_PLAYBACK_KEY
                                        val isPreviewPlaying = isPreviewActive && playbackState.isPlaying
                                        val progress = if (isPreviewActive && playbackState.durationMs > 0L) {
                                            (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat())
                                                .coerceIn(0f, 1f)
                                        } else {
                                            0f
                                        }
                                        FilledIconButton(
                                            onClick = {
                                                viewModel.togglePlayVoiceNote(
                                                    context = context,
                                                    key = ChatRoomViewModel.PENDING_AUDIO_PLAYBACK_KEY,
                                                    audioBase64 = audioStr,
                                                    durationMs = durMs,
                                                )
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("play_pending_audio_button"),
                                        ) {
                                            Icon(
                                                imageVector = if (isPreviewPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = stringResource(
                                                    if (isPreviewPlaying) R.string.cd_pause_voice_note else R.string.cd_play_voice_note,
                                                ),
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            VoiceNoteWaveform(
                                                seed = "pending".hashCode(),
                                                progress = progress,
                                                activeColor = MaterialTheme.colorScheme.primary,
                                                inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
                                            )
                                            val timeLabel = if (isPreviewActive) {
                                                "${VoiceNoteAudioManager.formatDuration(playbackState.positionMs)} / ${VoiceNoteAudioManager.formatDuration(durMs)}"
                                            } else {
                                                "Voice note (${VoiceNoteAudioManager.formatDuration(durMs)}) · optional caption below"
                                            }
                                            Text(
                                                text = timeLabel,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.clearPendingAudio() },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("clear_audio_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = stringResource(R.string.cd_remove_audio),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = isPreparingVideo || pendingVideo != null,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, top = 10.dp)
                                    .testTag("pending_video_preview"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    if (isPreparingVideo) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(32.dp),
                                            strokeWidth = 3.dp,
                                        )
                                        Text(
                                            text = "Preparing video clip...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        val vid = pendingVideo
                                        val thumbBmp = remember(vid?.thumbnailBase64) {
                                            vid?.thumbnailBase64?.let(ImageEncoder::decodeBase64ToBitmap)
                                        }
                                        if (thumbBmp != null) {
                                            Image(
                                                bitmap = thumbBmp.asImageBitmap(),
                                                contentDescription = "Pending video thumbnail",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(12.dp)),
                                            )
                                        } else {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.size(56.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Default.Videocam, contentDescription = null)
                                                }
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Video clip ready (${VoiceNoteAudioManager.formatDuration(vid?.durationMs ?: 0L)})",
                                                style = MaterialTheme.typography.labelLarge,
                                            )
                                            Text(
                                                text = "Add an optional caption below",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.clearPendingVideo() },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("clear_video_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove video clip",
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = replyingTo != null,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            replyingTo?.let { replyTarget ->
                                ReplyComposerPreview(
                                    replyTo = replyTarget,
                                    previewText = viewModel.messagePreviewSummary(replyTarget),
                                    onCancel = { viewModel.clearReply() },
                                )
                            }
                        }

                        if (isRecordingAudio) {
                            AudioRecordingBar(
                                durationMs = recordingDurationMs,
                                level = recordingLevel,
                                onCancel = { viewModel.stopAudioRecording(cancel = true) },
                                onStop = { viewModel.stopAudioRecording(cancel = false) },
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(0.dp),
                            ) {
                                val canAttachMedia = !isSending && !isPreparingPhoto && !isPreparingAudio && !isPreparingVideo && pendingAudioBase64 == null

                                IconButton(
                                    onClick = {
                                        pendingCaptureKind = "photo"
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA,
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            try {
                                                val uri = ImageEncoder.createCameraPhotoUri(context)
                                                pendingCaptureUriString = uri.toString()
                                                takePictureLauncher.launch(uri)
                                            } catch (_: ActivityNotFoundException) {
                                                pendingCaptureUriString = null
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        context.getString(R.string.camera_app_unavailable),
                                                    )
                                                }
                                            }
                                        } else {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                    enabled = canAttachMedia,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("camera_capture_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoCamera,
                                        contentDescription = stringResource(R.string.cd_take_photo),
                                        tint = if (pendingAudioBase64 == null) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                        },
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        try {
                                            pickGalleryLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            )
                                        } catch (_: ActivityNotFoundException) {
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar(
                                                    context.getString(R.string.gallery_app_unavailable),
                                                )
                                            }
                                        }
                                    },
                                    enabled = canAttachMedia,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("gallery_pick_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoLibrary,
                                        contentDescription = stringResource(R.string.cd_pick_gallery),
                                        tint = if (pendingAudioBase64 == null) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                        },
                                    )
                                }

                                Box {
                                    IconButton(
                                        onClick = { showVideoMenu = true },
                                        enabled = canAttachMedia,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("video_attach_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.VideoLibrary,
                                            contentDescription = stringResource(R.string.cd_pick_video),
                                            tint = if (pendingAudioBase64 == null) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                            },
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showVideoMenu,
                                        onDismissRequest = { showVideoMenu = false },
                                    ) {
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.Default.Videocam, null) },
                                            text = { Text("Record Video Clip") },
                                            onClick = {
                                                showVideoMenu = false
                                                pendingCaptureKind = "video"
                                                val granted = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.CAMERA,
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (granted) {
                                                    try {
                                                        val uri = VideoMediaHelper.createCameraVideoUri(context)
                                                        pendingCaptureUriString = uri.toString()
                                                        recordVideoLauncher.launch(VideoMediaHelper.buildCaptureVideoIntent(uri))
                                                    } catch (_: ActivityNotFoundException) {
                                                        pendingCaptureUriString = null
                                                        coroutineScope.launch {
                                                            snackbarHostState.showSnackbar(context.getString(R.string.video_app_unavailable))
                                                        }
                                                    }
                                                } else {
                                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                                }
                                            },
                                        )
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.Default.VideoLibrary, null) },
                                            text = { Text("Pick Video from Gallery") },
                                            onClick = {
                                                showVideoMenu = false
                                                try {
                                                    pickVideoLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                                    )
                                                } catch (_: ActivityNotFoundException) {
                                                    coroutineScope.launch {
                                                        snackbarHostState.showSnackbar(context.getString(R.string.video_app_unavailable))
                                                    }
                                                }
                                            },
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO,
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            viewModel.startAudioRecording(context)
                                        } else {
                                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    enabled = !isSending && !isPreparingPhoto && !isPreparingAudio && !isPreparingVideo &&
                                        pendingPhotoBase64 == null && pendingVideo == null,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("record_audio_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = stringResource(R.string.cd_record_audio),
                                        tint = if (pendingPhotoBase64 == null && pendingVideo == null) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                        },
                                    )
                                }

                                IconButton(
                                    onClick = { showCreatePollDialog = true },
                                    enabled = canAttachMedia && room != null,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("create_poll_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Poll,
                                        contentDescription = stringResource(R.string.cd_create_poll),
                                        tint = MaterialTheme.colorScheme.secondary,
                                    )
                                }

                                OutlinedTextField(
                                    value = composerText,
                                    onValueChange = { next ->
                                        if (next.length <= 2000) {
                                            composerText = next
                                            viewModel.onComposerChanged(next)
                                        }
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = {
                                                val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                    putExtra(
                                                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                                                    )
                                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your message...")
                                                }
                                                try {
                                                    speechDictationLauncher.launch(speechIntent)
                                                } catch (_: ActivityNotFoundException) {
                                                    coroutineScope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            context.getString(R.string.speech_unavailable),
                                                        )
                                                    }
                                                }
                                            },
                                            modifier = Modifier
                                                .size(44.dp)
                                                .testTag("voice_dictation_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.RecordVoiceOver,
                                                contentDescription = stringResource(R.string.cd_dictate_voice),
                                                tint = MaterialTheme.colorScheme.secondary,
                                            )
                                        }
                                    },
                                    placeholder = {
                                        Text(
                                            if (pendingPhotoBase64 != null || pendingAudioBase64 != null || pendingVideo != null) {
                                                "Add a caption..."
                                            } else {
                                                "Message ${room?.title ?: "channel"}..."
                                            },
                                        )
                                    },
                                    maxLines = 4,
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("message_input"),
                                )

                                Spacer(modifier = Modifier.width(4.dp))

                                FilledIconButton(
                                    onClick = {
                                        val textToSend = composerText
                                        composerText = ""
                                        viewModel.sendMessage(textToSend)
                                    },
                                    enabled = (composerText.isNotBlank() || pendingPhotoBase64 != null || pendingAudioBase64 != null || pendingVideo != null) &&
                                        !isSending &&
                                        !isPreparingPhoto &&
                                        !isPreparingAudio &&
                                        !isPreparingVideo,
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("send_message_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = stringResource(R.string.cd_send_message),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSocketDialog) {
        WebSocketRelayDialog(
            room = room,
            isOwner = room?.ownerId == viewModel.currentUserId,
            socketState = socketState,
            framesSent = socketStats.framesSent,
            framesReceived = socketStats.framesReceived,
            onDismiss = { showSocketDialog = false },
            onSaveAndConnect = { url ->
                showSocketDialog = false
                viewModel.saveAndConnectWebSocket(url)
            },
        )
    }

    if (showShareRoomDialog && room != null) {
        val roomLink = ShareLinkHelper.buildRoomLink(room.id, room.title)
        val roomShareMessage = ShareLinkHelper.buildRoomShareMessage(room)
        ShareLinkDialog(
            title = "Share Room Link",
            subtitle = "Send this link to another person so they can open \"${room.title}\" in Chatbot.",
            linkUrl = roomLink,
            shareMessage = roomShareMessage,
            warningMessage = if (room.visibility != "public") {
                "This is a private room. Only members already in this room can open its link."
            } else {
                null
            },
            onCopied = {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.link_copied_toast))
                }
            },
            onShareError = { msg ->
                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
            },
            onDismiss = { showShareRoomDialog = false },
        )
    }

    if (showCreatePollDialog) {
        CreatePollDialog(
            onCreatePoll = { question, options ->
                showCreatePollDialog = false
                viewModel.sendPoll(question, options)
            },
            onDismiss = { showCreatePollDialog = false },
        )
    }

    editingMessage?.let { msg ->
        EditMessageDialog(
            initialText = msg.text,
            onDismiss = { editingMessage = null },
            onSave = { updatedText ->
                editingMessage = null
                viewModel.editMessage(msg.id, updatedText)
            },
        )
    }
    fullscreenPhotoBitmap?.let { bitmap ->
        Dialog(
            onDismissRequest = { fullscreenPhotoBitmap = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { fullscreenPhotoBitmap = null }
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.cd_chat_photo),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                IconButton(
                    onClick = { fullscreenPhotoBitmap = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 16.dp)
                        .size(48.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                        .testTag("close_fullscreen_photo"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubbleRow(
    message: ChatMessage,
    isMine: Boolean,
    currentUserId: String,
    isPinned: Boolean,
    playbackState: VoicePlaybackState,
    onPhotoClick: (Bitmap) -> Unit,
    onToggleAudio: (String, String, Long) -> Unit,
    onVotePoll: (Int) -> Unit,
    onReplyClick: () -> Unit,
    onQuotedReplyClick: (String) -> Unit,
    onToggleReaction: (String) -> Unit,
    onPinToggleClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!isMine) {
            UserAvatar(
                displayName = message.senderName,
                avatarColorHex = message.senderAvatarColor,
                size = 34.dp,
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier.widthIn(max = 310.dp),
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
        ) {
            Box {
                val bubbleShape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (isMine) 18.dp else 4.dp,
                    bottomEnd = if (isMine) 4.dp else 18.dp,
                )
                Surface(
                    color = if (isMine) Color.Transparent else MaterialTheme.colorScheme.surface,
                    tonalElevation = if (isMine) 0.dp else 1.dp,
                    shape = bubbleShape,
                    modifier = Modifier
                        .clip(bubbleShape)
                        .then(
                            if (isMine) {
                                Modifier.background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.secondary,
                                        )
                                    )
                                )
                            } else Modifier
                        )
                        .combinedClickable(
                            onClick = {},
                            onLongClick = { showMenu = true },
                        )
                        .testTag("message_bubble_${message.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (!isMine) {
                            Text(
                                text = message.senderName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (!message.replyToId.isNullOrBlank()) {
                            QuotedReplyBlock(
                                senderName = message.replyToSenderName ?: "Member",
                                preview = message.replyToPreview.orEmpty(),
                                isMine = isMine,
                                onClick = { onQuotedReplyClick(message.replyToId) },
                            )
                        }
                    if (!message.imageBase64.isNullOrBlank()) {
                        val photoBitmap = remember(message.imageBase64) {
                            ImageEncoder.decodeBase64ToBitmap(message.imageBase64)
                        }
                        if (photoBitmap != null) {
                            Image(
                                bitmap = photoBitmap.asImageBitmap(),
                                contentDescription = stringResource(R.string.cd_chat_photo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 120.dp, max = 220.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onPhotoClick(photoBitmap) }
                                    .testTag("message_photo_${message.id}"),
                            )
                        }
                    }
                    if (!message.audioBase64.isNullOrBlank()) {
                        val isActive = playbackState.activeKey == message.id
                        val isPlaying = isActive && playbackState.isPlaying
                        val durationMs = (if (isActive && playbackState.durationMs > 0L) {
                            playbackState.durationMs
                        } else {
                            message.audioDurationMs ?: 1000L
                        }).coerceAtLeast(1L)
                        val progress = if (isActive) {
                            (playbackState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .testTag("message_audio_${message.id}"),
                        ) {
                            FilledIconButton(
                                onClick = {
                                    onToggleAudio(
                                        message.id,
                                        message.audioBase64,
                                        message.audioDurationMs ?: 1000L,
                                    )
                                },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = if (isMine) {
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    contentColor = if (isMine) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("play_audio_button_${message.id}"),
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = stringResource(
                                        if (isPlaying) R.string.cd_pause_voice_note else R.string.cd_play_voice_note,
                                    ),
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                VoiceNoteWaveform(
                                    seed = message.id.hashCode(),
                                    progress = progress,
                                    activeColor = if (isMine) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    inactiveColor = if (isMine) {
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.35f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                    },
                                )
                                Text(
                                    text = if (isActive) {
                                        "${VoiceNoteAudioManager.formatDuration(playbackState.positionMs)} / ${VoiceNoteAudioManager.formatDuration(durationMs)}"
                                    } else {
                                        VoiceNoteAudioManager.formatDuration(durationMs)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMine) {
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                    if (!message.videoBase64.isNullOrBlank()) {
                        VideoPlayerView(
                            cacheKey = "msg_${message.id}",
                            videoBase64 = message.videoBase64,
                            thumbnailBase64 = message.videoThumbBase64,
                            durationMs = message.videoDurationMs ?: 0L,
                            autoPlay = false,
                            loop = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .testTag("message_video_${message.id}"),
                        )
                    }
                    if (message.messageType == "poll" && message.pollOptions.isNotEmpty()) {
                        PollMessageCard(
                            message = message,
                            currentUserId = currentUserId,
                            isMine = isMine,
                            onVote = onVotePoll,
                        )
                    } else if (message.text.isNotBlank()) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (isPinned) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = "Pinned message",
                                modifier = Modifier.size(11.dp),
                                tint = if (isMine) {
                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.secondary
                                },
                            )
                        }
                        if (message.transport == "websocket") {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = "Sent via WebSocket",
                                modifier = Modifier.size(11.dp),
                                tint = if (isMine) {
                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.secondary
                                },
                            )
                        }
                        Text(
                            text = formatTimestamp(message.createdAt) + if (message.edited) " · edited" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isMine) {
                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }

            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
            ) {
                QuickEmojiReactionPicker(
                    selectedEmoji = message.reactions[currentUserId],
                    onSelectEmoji = { emoji ->
                        showMenu = false
                        onToggleReaction(emoji)
                    },
                )
                HorizontalDivider()
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null) },
                    text = { Text("Reply") },
                    onClick = {
                        showMenu = false
                        onReplyClick()
                    },
                )
                if (message.id.isNotBlank() && !(message.transport == "websocket" && message.memberUids.isEmpty())) {
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                        text = { Text(if (isPinned) "Unpin Message" else "Pin Message") },
                        onClick = {
                            showMenu = false
                            onPinToggleClick()
                        },
                    )
                }
                if (isMine) {
                    if (message.messageType == "text" || message.text.isNotBlank()) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            text = { Text("Edit Message") },
                            onClick = {
                                showMenu = false
                                onEditClick()
                            },
                        )
                    }
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                        text = { Text("Delete Message") },
                        onClick = {
                            showMenu = false
                            onDeleteClick()
                        },
                    )
                }
            }
            }

            MessageReactionBar(
                reactions = message.reactions,
                currentUserId = currentUserId,
                onToggleReaction = onToggleReaction,
            )
        }
    }
}

@Composable
private fun WebSocketRelayDialog(
    room: ChatRoom?,
    isOwner: Boolean,
    socketState: SocketConnectionState,
    framesSent: Int,
    framesReceived: Int,
    onDismiss: () -> Unit,
    onSaveAndConnect: (String?) -> Unit,
) {
    var endpoint by remember(room?.wsEndpoint) { mutableStateOf(room?.wsEndpoint.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("WebSocket Relay") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Messages sync via Firestore automatically. Attach a ws:// or wss:// endpoint to stream live JSON message and typing frames over an OkHttp WebSocket.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val stateLabel = when (socketState) {
                            SocketConnectionState.Idle -> "Idle (Cloud Sync Active)"
                            SocketConnectionState.Connecting -> "Connecting..."
                            is SocketConnectionState.Connected -> "Connected to ${socketState.endpoint}"
                            is SocketConnectionState.Error -> "Error: ${socketState.message}"
                        }
                        Text(
                            text = stateLabel,
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            text = "Frames sent: $framesSent · Frames received: $framesReceived",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                OutlinedTextField(
                    value = endpoint,
                    onValueChange = { if (it.length <= 250) endpoint = it },
                    label = { Text("WebSocket Server URL") },
                    placeholder = { Text("wss://echo.websocket.org") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("websocket_url_input"),
                )

                if (!isOwner && room != null) {
                    Text(
                        text = "Connecting locally for your session (only the room owner persists the room URL).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = endpoint.trim()
                    if (trimmed.isNotEmpty() && !trimmed.startsWith("ws://") && !trimmed.startsWith("wss://")) {
                        errorMsg = "URL must start with ws:// or wss://"
                    } else {
                        onSaveAndConnect(trimmed.ifBlank { null })
                    }
                },
                modifier = Modifier.testTag("connect_websocket_button"),
            ) {
                Text(if (endpoint.isBlank()) "Disconnect" else "Connect")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (socketState is SocketConnectionState.Connected) {
                    OutlinedButton(onClick = { onSaveAndConnect(null) }) {
                        Text("Disconnect")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        },
    )
}

@Composable
private fun EditMessageDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Message") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 2000) text = it },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { if (text.isNotBlank()) onSave(text.trim()) },
                enabled = text.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun VoiceNoteWaveform(
    seed: Int,
    progress: Float,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
) {
    val barCount = 22
    val heights = remember(seed) {
        List(barCount) { idx ->
            val v = abs((seed * 31 + idx * 17) % 10)
            0.28f + (v / 10f) * 0.72f
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        heights.forEachIndexed { idx, ratio ->
            val barProgress = (idx + 0.5f) / barCount.toFloat()
            val isFilled = progress > 0f && barProgress <= progress
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height((22f * ratio).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (isFilled) activeColor else inactiveColor),
            )
        }
    }
}

@Composable
private fun AudioRecordingBar(
    durationMs: Long,
    level: Float,
    onCancel: () -> Unit,
    onStop: () -> Unit,
) {
    val pulseTransition = rememberInfiniteTransition(label = "rec_pulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "rec_dot_alpha",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("audio_recording_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconButton(
            onClick = onCancel,
            modifier = Modifier
                .size(48.dp)
                .testTag("cancel_recording_button"),
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = stringResource(R.string.cd_cancel_recording),
                tint = MaterialTheme.colorScheme.error,
            )
        }

        Surface(
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.weight(1f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .alpha(dotAlpha)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error),
                )
                Text(
                    text = "${VoiceNoteAudioManager.formatDuration(durationMs)} / 1:00",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(22.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val factors = listOf(0.45f, 0.75f, 1.0f, 0.85f, 0.6f, 0.95f, 0.7f, 0.5f)
                    factors.forEach { factor ->
                        val barH = (20f * (0.2f + level * 0.8f * factor)).coerceIn(4f, 20f)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(barH.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.error),
                        )
                    }
                }
            }
        }

        FilledIconButton(
            onClick = onStop,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            ),
            modifier = Modifier
                .size(50.dp)
                .testTag("stop_recording_button"),
        ) {
            Icon(
                imageVector = Icons.Default.Stop,
                contentDescription = stringResource(R.string.cd_stop_recording),
            )
        }
    }
}

