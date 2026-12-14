package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.core.content.FileProvider
import java.io.File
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
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ChatStreamItem
import com.example.data.ChatWallpaperStyle
import com.example.data.DocumentExtractor
import com.example.data.ImageEncoder
import com.example.data.ShareLinkHelper
import com.example.data.SimNetworkState
import com.example.data.SocketConnectionState
import com.example.data.VideoMediaHelper
import com.example.data.VoiceNoteAudioManager
import com.example.data.VoicePlaybackState
import com.example.data.WhatsAppHelpers
import com.example.model.ChatMessage
import com.example.model.ChatRoom
import com.example.model.UiState
import com.example.ui.components.ChatInfoDialog
import com.example.ui.components.ChatSearchBar
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.ContactMessageCard
import com.example.ui.components.CreatePollDialog
import com.example.ui.components.DateSeparatorPill
import com.example.ui.components.DocumentMessageCard
import com.example.ui.components.EmojiPickerPanel
import com.example.ui.components.ForwardMessageDialog
import com.example.ui.components.LocationMessageCard
import com.example.ui.components.MessageInfoDialog
import com.example.ui.components.MessageReactionBar
import com.example.ui.components.PinnedMessageBanner
import com.example.ui.components.PollMessageCard
import com.example.ui.components.QuickEmojiReactionPicker
import com.example.ui.components.QuotedReplyBlock
import com.example.ui.components.ReadReceiptTicks
import com.example.ui.components.ReplyComposerPreview
import com.example.ui.components.ShareContactPickerDialog
import com.example.ui.components.ShareLinkDialog
import com.example.ui.components.ShareLocationDialog
import com.example.ui.components.SimSignalPill
import com.example.ui.components.TypingDots
import com.example.ui.components.UserAvatar
import com.example.ui.components.VideoPlayerView
import com.example.ui.components.WhatsAppAttachmentGridDialog
import com.example.ui.components.formatTimestamp
import com.example.ui.viewmodel.ChatRoomViewModel
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomScreen(
    viewModel: ChatRoomViewModel,
    onNavigateBack: () -> Unit,
    onStartRoomCall: (ChatRoom, String) -> Unit = { _, _ -> },
    simState: SimNetworkState = SimNetworkState(),
    onOpenSimOptimizer: () -> Unit = {},
    showBackButton: Boolean = true,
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
    val pendingDocument by viewModel.pendingDocument.collectAsStateWithLifecycle()
    val isPreparingDocument by viewModel.isPreparingDocument.collectAsStateWithLifecycle()
    val isRecordingAudio by viewModel.isRecordingAudio.collectAsStateWithLifecycle()
    val recordingDurationMs by viewModel.recordingDurationMs.collectAsStateWithLifecycle()
    val recordingLevel by viewModel.recordingLevel.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val pendingAudioBase64 by viewModel.pendingAudioBase64.collectAsStateWithLifecycle()
    val pendingAudioDurationMs by viewModel.pendingAudioDurationMs.collectAsStateWithLifecycle()
    val isPreparingAudio by viewModel.isPreparingAudio.collectAsStateWithLifecycle()
    val replyingTo by viewModel.replyingTo.collectAsStateWithLifecycle()
    val smartReplies by viewModel.smartReplies.collectAsStateWithLifecycle()
    val isLoadingSmartReplies by viewModel.isLoadingSmartReplies.collectAsStateWithLifecycle()
    val myRooms by viewModel.myRooms.collectAsStateWithLifecycle()
    val discoverableUsers by viewModel.discoverableUsers.collectAsStateWithLifecycle()
    val savedContacts by viewModel.savedContacts.collectAsStateWithLifecycle()
    val roomPref by viewModel.roomPref.collectAsStateWithLifecycle()
    val starredIds by viewModel.starredMessageIds.collectAsStateWithLifecycle()
    val currentUserProfile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val tonePreferences by viewModel.tonePreferences.collectAsStateWithLifecycle()

    var composerText by rememberSaveable { mutableStateOf("") }
    var showEmojiPicker by rememberSaveable { mutableStateOf(false) }
    var pendingCaptureUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCaptureKind by rememberSaveable { mutableStateOf("photo") }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showSocketDialog by remember { mutableStateOf(false) }
    var showShareRoomDialog by remember { mutableStateOf(false) }
    var showCreatePollDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showShareLocationDialog by remember { mutableStateOf(false) }
    var showShareContactDialog by remember { mutableStateOf(false) }
    var showChatInfoDialog by remember { mutableStateOf(false) }
    var forwardingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var infoMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var fullscreenPhotoBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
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

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.onDocumentSelected(context, uri)
        }
    }

    val pickGroupPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val currentRoom = (roomState as? UiState.Success)?.data
        if (uri != null && currentRoom != null) {
            viewModel.encodeAndSetGroupIcon(context, uri, currentRoom)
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

    val launchTakePhoto: () -> Unit = {
        pendingCaptureKind = "photo"
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            try {
                val uri = ImageEncoder.createCameraPhotoUri(context)
                pendingCaptureUriString = uri.toString()
                takePictureLauncher.launch(uri)
            } catch (_: ActivityNotFoundException) {
                pendingCaptureUriString = null
                coroutineScope.launch { snackbarHostState.showSnackbar(context.getString(R.string.camera_app_unavailable)) }
            }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val launchPickGallery: () -> Unit = {
        try {
            pickGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: ActivityNotFoundException) {
            coroutineScope.launch { snackbarHostState.showSnackbar(context.getString(R.string.gallery_app_unavailable)) }
        }
    }

    val launchRecordVideo: () -> Unit = {
        pendingCaptureKind = "video"
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            try {
                val uri = VideoMediaHelper.createCameraVideoUri(context)
                pendingCaptureUriString = uri.toString()
                recordVideoLauncher.launch(VideoMediaHelper.buildCaptureVideoIntent(uri))
            } catch (_: ActivityNotFoundException) {
                pendingCaptureUriString = null
                coroutineScope.launch { snackbarHostState.showSnackbar(context.getString(R.string.video_app_unavailable)) }
            }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val launchPickVideo: () -> Unit = {
        try {
            pickVideoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
        } catch (_: ActivityNotFoundException) {
            coroutineScope.launch { snackbarHostState.showSnackbar(context.getString(R.string.video_app_unavailable)) }
        }
    }

    val launchPickDocument: () -> Unit = {
        try {
            openDocumentLauncher.launch(DocumentExtractor.supportedMimeTypes)
        } catch (_: ActivityNotFoundException) {
            coroutineScope.launch { snackbarHostState.showSnackbar("No document picker available on this device.") }
        }
    }

    val launchStartAudio: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.startAudioRecording(context)
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val launchDictation: () -> Unit = {
        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your message...")
        }
        try {
            speechDictationLauncher.launch(speechIntent)
        } catch (_: ActivityNotFoundException) {
            coroutineScope.launch { snackbarHostState.showSnackbar(context.getString(R.string.speech_unavailable)) }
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
    val peerProfile = remember(room?.memberUids, discoverableUsers, viewModel.currentUserId) {
        if (room?.roomType == "direct") {
            val peerUid = room.memberUids.firstOrNull { it != viewModel.currentUserId }
            discoverableUsers.firstOrNull { it.userId == peerUid }
        } else null
    }
    val displayedMessages = remember(messages, showSearchBar, searchQuery) {
        if (!showSearchBar || searchQuery.isBlank()) {
            messages
        } else {
            val q = searchQuery.trim()
            messages.filter { msg ->
                msg.text.contains(q, ignoreCase = true) ||
                    msg.senderName.contains(q, ignoreCase = true) ||
                    (msg.locationLabel?.contains(q, ignoreCase = true) == true) ||
                    (msg.contactName?.contains(q, ignoreCase = true) == true) ||
                    (msg.documentName?.contains(q, ignoreCase = true) == true) ||
                    (msg.replyToPreview?.contains(q, ignoreCase = true) == true)
            }
        }
    }
    val streamItems = remember(displayedMessages) {
        WhatsAppHelpers.buildChatStreamItems(displayedMessages)
    }

    LaunchedEffect(streamItems.size) {
        if (streamItems.isNotEmpty() && !showSearchBar) {
            listState.animateScrollToItem(streamItems.lastIndex)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    navigationIcon = {
                    if (showBackButton) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("chat_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                            )
                        }
                    }
                },
                title = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = room != null) { showChatInfoDialog = true }
                            .padding(vertical = 4.dp)
                            .testTag("chat_header_info_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        UserAvatar(
                            displayName = peerProfile?.displayName ?: (room?.title ?: "Chat"),
                            avatarColorHex = peerProfile?.avatarColorHex
                                ?: if (room?.roomType == "direct") "#0891B2" else "#0FA968",
                            size = 38.dp,
                            status = peerProfile?.status,
                            photoUrl = peerProfile?.photoUrl,
                            avatarBase64 = if (room?.roomType == "direct") peerProfile?.avatarBase64 else room?.avatarBase64,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = room?.title ?: "Chat",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (roomPref.muted) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            val subtitleText = when {
                                activeTypers.isNotEmpty() -> {
                                    if (activeTypers.size == 1) "${activeTypers.first()} is typing..."
                                    else "${activeTypers.size} people typing..."
                                }
                                peerProfile != null -> "${peerProfile.status} · tap for info"
                                room != null -> "${room.memberUids.size} participants · tap for info"
                                else -> "Connecting..."
                            }
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (activeTypers.isNotEmpty()) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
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
                            if (room != null) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                    text = { Text("Chat / Group Info") },
                                    onClick = {
                                        showOverflowMenu = false
                                        showChatInfoDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Wallpaper, contentDescription = null) },
                                    text = { Text("Wallpaper & Mute") },
                                    onClick = {
                                        showOverflowMenu = false
                                        showChatInfoDialog = true
                                    },
                                )
                            }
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
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    ),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            }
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

                // Message Stream on Selectable Studio Wallpaper
                ChatWallpaperBackground(
                    style = ChatWallpaperStyle.fromId(roomPref.wallpaperId.ifBlank { tonePreferences.defaultWallpaperId }),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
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
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                        shape = RoundedCornerShape(18.dp),
                                        tonalElevation = 2.dp,
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(20.dp),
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
                                                    "Messages are synced end-to-end across your SIM or Wi-Fi connection. Swipe right on any bubble to reply."
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    items(
                                        items = streamItems,
                                        key = { item ->
                                            when (item) {
                                                is ChatStreamItem.DateDivider -> item.key
                                                is ChatStreamItem.MessageItem -> item.message.id.ifBlank { "ws_${item.message.hashCode()}" }
                                            }
                                        },
                                    ) { item ->
                                        when (item) {
                                            is ChatStreamItem.DateDivider -> {
                                                DateSeparatorPill(label = item.label)
                                            }
                                            is ChatStreamItem.MessageItem -> {
                                                val msg = item.message
                                                val isMine = msg.senderId == viewModel.currentUserId
                                                val isStarred = msg.id in starredIds
                                                val senderAvatarBase64 = remember(msg.senderId, discoverableUsers) {
                                                    discoverableUsers.firstOrNull { it.userId == msg.senderId }?.avatarBase64
                                                }
                                                MessageBubbleRow(
                                                    message = msg,
                                                    isMine = isMine,
                                                    currentUserId = viewModel.currentUserId,
                                                    senderAvatarBase64 = senderAvatarBase64,
                                                    isPinned = room?.pinnedMessageId == msg.id,
                                                    isStarred = isStarred,
                                                    playbackState = playbackState,
                                                    onPhotoClick = { bitmap -> fullscreenPhotoBitmap = bitmap },
                                                    onToggleAudio = { key, base64, durationMs ->
                                                        viewModel.togglePlayVoiceNote(context, key, base64, durationMs)
                                                    },
                                                    onVotePoll = { optionIdx ->
                                                        viewModel.votePoll(msg, optionIdx)
                                                    },
                                                    onOpenLocation = { lat, lng, label ->
                                                        val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
                                                        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
                                                        try {
                                                            context.startActivity(mapIntent)
                                                        } catch (_: ActivityNotFoundException) {
                                                            coroutineScope.launch {
                                                                snackbarHostState.showSnackbar("Location: $label ($lat, $lng)")
                                                            }
                                                        }
                                                    },
                                                    onOpenContactCard = { name, phone ->
                                                        val summary = if (phone.isNotBlank()) "$name ($phone)" else name
                                                        clipboardManager.setText(AnnotatedString(summary))
                                                        if (phone.any { it.isDigit() }) {
                                                            try {
                                                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                                                            } catch (_: ActivityNotFoundException) {
                                                                coroutineScope.launch {
                                                                    snackbarHostState.showSnackbar("Copied contact: $summary")
                                                                }
                                                            }
                                                        } else {
                                                            coroutineScope.launch {
                                                                snackbarHostState.showSnackbar("Copied contact: $summary")
                                                            }
                                                        }
                                                    },
                                                    onOpenDocument = { fileName, mimeType, base64 ->
                                                        val bytes = DocumentExtractor.decodeAttachmentBytes(base64)
                                                        if (bytes == null) {
                                                            coroutineScope.launch {
                                                                snackbarHostState.showSnackbar("Unable to decode document attachment.")
                                                            }
                                                        } else {
                                                            try {
                                                                val dir = File(context.cacheDir, "shared_docs").apply { mkdirs() }
                                                                val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                                                                    .ifBlank { "document.bin" }
                                                                val outFile = File(dir, safeName)
                                                                outFile.writeBytes(bytes)
                                                                val uri = FileProvider.getUriForFile(
                                                                    context,
                                                                    "${context.packageName}.fileprovider",
                                                                    outFile,
                                                                )
                                                                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                                                    setDataAndType(uri, mimeType.ifBlank { "*/*" })
                                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                                }
                                                                context.startActivity(Intent.createChooser(viewIntent, fileName))
                                                            } catch (_: ActivityNotFoundException) {
                                                                coroutineScope.launch {
                                                                    snackbarHostState.showSnackbar("Saved $fileName; no viewer app installed for $mimeType.")
                                                                }
                                                            } catch (e: Exception) {
                                                                coroutineScope.launch {
                                                                    snackbarHostState.showSnackbar(e.localizedMessage ?: "Unable to open document.")
                                                                }
                                                            }
                                                        }
                                                    },
                                                    onReplyClick = { viewModel.startReply(msg) },
                                                    onForwardClick = { forwardingMessage = msg },
                                                    onToggleStarClick = {
                                                        viewModel.toggleStarMessage(msg) { nowStarred ->
                                                            coroutineScope.launch {
                                                                snackbarHostState.showSnackbar(
                                                                    if (nowStarred) "Message starred" else "Star removed",
                                                                )
                                                            }
                                                        }
                                                    },
                                                    onCopyClick = {
                                                        val copyVal = viewModel.messagePreviewSummary(msg)
                                                        clipboardManager.setText(AnnotatedString(copyVal))
                                                        coroutineScope.launch {
                                                            snackbarHostState.showSnackbar("Copied to clipboard")
                                                        }
                                                    },
                                                    onInfoClick = { infoMessage = msg },
                                                    onQuotedReplyClick = { targetId ->
                                                        val idx = streamItems.indexOfFirst {
                                                            it is ChatStreamItem.MessageItem && it.message.id == targetId
                                                        }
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

                val dmPeerUid = remember(room?.roomType, room?.memberUids, viewModel.currentUserId) {
                    if (room?.roomType == "direct") room.memberUids.firstOrNull { it != viewModel.currentUserId } else null
                }
                val isPeerBlocked = dmPeerUid != null && dmPeerUid in currentUserProfile?.blockedUids.orEmpty()
                val isAdminsOnlyRestricted = room?.adminsOnly == true &&
                    room.ownerId != viewModel.currentUserId &&
                    viewModel.currentUserId !in room.adminUids

                // Message Composer + Optional Camera Photo / Document Preview
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                            com.example.ui.theme.LuxuryGoldSoft.copy(alpha = 0.50f),
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                        )
                                    )
                                ),
                        )
                    if (isPeerBlocked && dmPeerUid != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("blocked_peer_banner"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Block,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                                Text(
                                    text = "You blocked this contact. Unblock to send messages.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(
                                onClick = { viewModel.toggleBlockUser(dmPeerUid, false) },
                                modifier = Modifier.testTag("unblock_peer_banner_button"),
                            ) {
                                Text("Unblock")
                            }
                        }
                    } else if (isAdminsOnlyRestricted) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("admins_only_banner"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Only group admins can send messages in this group.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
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
                            visible = isPreparingDocument || pendingDocument != null,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, top = 10.dp)
                                    .testTag("pending_document_preview"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    if (isPreparingDocument) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(32.dp),
                                            strokeWidth = 3.dp,
                                        )
                                        Text(
                                            text = "Preparing document...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        val doc = pendingDocument
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.size(48.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Description,
                                                    contentDescription = stringResource(R.string.cd_attach_document),
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = doc?.fileName ?: "Document ready",
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${DocumentExtractor.formatFileSize(doc?.sizeBytes ?: 0L)} · optional caption below",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.clearPendingDocument() },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("clear_document_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove document",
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
                            // Gemini Smart Replies Strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AssistChip(
                                    onClick = { viewModel.generateSmartReplies() },
                                    enabled = !isLoadingSmartReplies && !isSending,
                                    leadingIcon = {
                                        if (isLoadingSmartReplies) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = stringResource(R.string.cd_smart_replies),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            if (isLoadingSmartReplies) "Thinking..."
                                            else if (smartReplies.isEmpty()) "AI Smart Replies"
                                            else "Refresh AI",
                                        )
                                    },
                                    modifier = Modifier.testTag("smart_replies_trigger_chip"),
                                )
                                smartReplies.forEachIndexed { idx, suggestion ->
                                    AssistChip(
                                        onClick = {
                                            composerText = suggestion.take(2000)
                                            viewModel.onComposerChanged(composerText)
                                            viewModel.dismissSmartReplies()
                                        },
                                        label = { Text(suggestion, maxLines = 1) },
                                        modifier = Modifier.testTag("smart_reply_option_$idx"),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                val canAttachMedia = !isSending && !isPreparingPhoto && !isPreparingAudio && !isPreparingVideo && !isPreparingDocument && pendingAudioBase64 == null
                                val hasOutgoingContent = composerText.isNotBlank() || pendingPhotoBase64 != null || pendingAudioBase64 != null || pendingVideo != null || pendingDocument != null

                                IconButton(
                                    onClick = { showEmojiPicker = !showEmojiPicker },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("emoji_picker_toggle_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEmotions,
                                        contentDescription = stringResource(R.string.cd_emoji_picker),
                                        tint = if (showEmojiPicker) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                IconButton(
                                    onClick = { showAttachmentSheet = true },
                                    enabled = canAttachMedia && room != null,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("attach_menu_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AttachFile,
                                        contentDescription = stringResource(R.string.cd_attach_menu),
                                        tint = MaterialTheme.colorScheme.primary,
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
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = launchTakePhoto,
                                                enabled = canAttachMedia,
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .testTag("camera_capture_button"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PhotoCamera,
                                                    contentDescription = stringResource(R.string.cd_take_photo),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                            IconButton(
                                                onClick = launchDictation,
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .testTag("voice_dictation_button"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.RecordVoiceOver,
                                                    contentDescription = stringResource(R.string.cd_dictate_voice),
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                )
                                            }
                                        }
                                    },
                                    placeholder = {
                                        Text(
                                            if (pendingPhotoBase64 != null || pendingAudioBase64 != null || pendingVideo != null || pendingDocument != null) {
                                                "Add a caption..."
                                            } else {
                                                "Message"
                                            },
                                        )
                                    },
                                    maxLines = 4,
                                    shape = RoundedCornerShape(26.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("message_input"),
                                )

                                if (hasOutgoingContent) {
                                    FilledIconButton(
                                        onClick = {
                                            val textToSend = composerText
                                            composerText = ""
                                            showEmojiPicker = false
                                            viewModel.sendMessage(textToSend)
                                        },
                                        enabled = !isSending && !isPreparingPhoto && !isPreparingAudio && !isPreparingVideo && !isPreparingDocument,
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
                                } else {
                                    FilledIconButton(
                                        onClick = launchStartAudio,
                                        enabled = !isSending && !isPreparingPhoto && !isPreparingAudio && !isPreparingVideo && !isPreparingDocument,
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                        ),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("record_audio_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Mic,
                                            contentDescription = stringResource(R.string.cd_record_audio),
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = showEmojiPicker,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically(),
                            ) {
                                EmojiPickerPanel(
                                    onSelectEmoji = { emoji ->
                                        val next = (composerText + emoji).take(2000)
                                        composerText = next
                                        viewModel.onComposerChanged(next)
                                    },
                                    onClose = { showEmojiPicker = false },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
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
            subtitle = "Send this link to another person so they can open \"${room.title}\" in Chatting Bot.",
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

    if (showAttachmentSheet) {
        WhatsAppAttachmentGridDialog(
            onTakePhoto = launchTakePhoto,
            onPickPhoto = launchPickGallery,
            onRecordVideo = launchRecordVideo,
            onPickVideo = launchPickVideo,
            onPickDocument = launchPickDocument,
            onShareLocation = { showShareLocationDialog = true },
            onShareContact = { showShareContactDialog = true },
            onCreatePoll = { showCreatePollDialog = true },
            onDictateVoice = launchDictation,
            onDismiss = { showAttachmentSheet = false },
        )
    }

    if (showShareLocationDialog) {
        ShareLocationDialog(
            onShareLocation = { lat, lng, label, note ->
                showShareLocationDialog = false
                viewModel.sendLocationMessage(lat, lng, label, note)
            },
            onDismiss = { showShareLocationDialog = false },
        )
    }

    if (showShareContactDialog) {
        ShareContactPickerDialog(
            discoverableUsers = discoverableUsers,
            savedContacts = savedContacts,
            onShareContact = { name, phone ->
                showShareContactDialog = false
                viewModel.sendContactCardMessage(name, phone)
            },
            onDismiss = { showShareContactDialog = false },
        )
    }

    forwardingMessage?.let { src ->
        ForwardMessageDialog(
            rooms = myRooms,
            previewText = viewModel.messagePreviewSummary(src),
            onSelectRoom = { targetRoom ->
                forwardingMessage = null
                viewModel.forwardMessage(src, targetRoom) {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Forwarded to ${targetRoom.title}")
                    }
                }
            },
            onDismiss = { forwardingMessage = null },
        )
    }

    infoMessage?.let { msg ->
        MessageInfoDialog(
            message = msg,
            discoverableUsers = discoverableUsers,
            onDismiss = { infoMessage = null },
        )
    }

    if (showChatInfoDialog && room != null) {
        ChatInfoDialog(
            room = room,
            currentUserId = viewModel.currentUserId,
            pref = roomPref,
            messages = messages,
            discoverableUsers = discoverableUsers,
            defaultWallpaperId = tonePreferences.defaultWallpaperId,
            blockedUids = currentUserProfile?.blockedUids.orEmpty(),
            onAudioCall = { onStartRoomCall(room, "audio") },
            onVideoCall = { onStartRoomCall(room, "video") },
            onShareRoom = { showShareRoomDialog = true },
            onToggleMute = viewModel::toggleRoomMuted,
            onTogglePin = viewModel::toggleRoomPinned,
            onSelectWallpaper = viewModel::setWallpaper,
            onAddMembers = { newUids ->
                viewModel.addMembersToRoom(newUids) {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Added ${newUids.size} member(s)")
                    }
                }
            },
            onPickGroupAvatar = {
                try {
                    pickGroupPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                } catch (_: ActivityNotFoundException) {
                    coroutineScope.launch { snackbarHostState.showSnackbar(context.getString(R.string.gallery_app_unavailable)) }
                }
            },
            onUpdateGroupInfo = { title, description, adminsOnly ->
                viewModel.updateGroupInfo(
                    title = title,
                    description = description,
                    adminsOnly = adminsOnly,
                    avatarBase64 = room.avatarBase64,
                )
            },
            onRemoveMember = viewModel::removeMember,
            onToggleGroupAdmin = viewModel::toggleGroupAdmin,
            onToggleBlockUser = viewModel::toggleBlockUser,
            onLeaveRoom = { viewModel.leaveRoom(onNavigateBack) },
            onDismiss = { showChatInfoDialog = false },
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
    senderAvatarBase64: String? = null,
    isPinned: Boolean,
    isStarred: Boolean,
    playbackState: VoicePlaybackState,
    onPhotoClick: (Bitmap) -> Unit,
    onToggleAudio: (String, String, Long) -> Unit,
    onVotePoll: (Int) -> Unit,
    onOpenLocation: (Double, Double, String) -> Unit,
    onOpenContactCard: (String, String) -> Unit,
    onOpenDocument: (fileName: String, mimeType: String, base64: String) -> Unit,
    onReplyClick: () -> Unit,
    onForwardClick: () -> Unit,
    onToggleStarClick: () -> Unit,
    onCopyClick: () -> Unit,
    onInfoClick: () -> Unit,
    onQuotedReplyClick: (String) -> Unit,
    onToggleReaction: (String) -> Unit,
    onPinToggleClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    var swipeOffsetPx by remember { mutableFloatStateOf(0f) }

    Box(modifier = Modifier.fillMaxWidth()) {
        if (swipeOffsetPx > 14f) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Reply,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(if (isMine) Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(horizontal = 8.dp)
                    .alpha((swipeOffsetPx / 64f).coerceIn(0f, 1f)),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(swipeOffsetPx.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        swipeOffsetPx = (swipeOffsetPx + delta).coerceIn(0f, 108f)
                    },
                    onDragStopped = {
                        if (swipeOffsetPx >= 60f) {
                            onReplyClick()
                        }
                        swipeOffsetPx = 0f
                    },
                ),
            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Bottom,
        ) {
            if (!isMine) {
                UserAvatar(
                    displayName = message.senderName,
                    avatarColorHex = message.senderAvatarColor,
                    size = 34.dp,
                    avatarBase64 = senderAvatarBase64,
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
                            if (message.forwarded) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Forward,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = if (isMine) {
                                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                    Text(
                                        text = "Forwarded",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isMine) {
                                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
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
                            when {
                                message.messageType == "poll" && message.pollOptions.isNotEmpty() -> {
                                    PollMessageCard(
                                        message = message,
                                        currentUserId = currentUserId,
                                        isMine = isMine,
                                        onVote = onVotePoll,
                                    )
                                }
                                message.messageType == "location" && message.locationLat != null && message.locationLng != null -> {
                                    LocationMessageCard(
                                        lat = message.locationLat,
                                        lng = message.locationLng,
                                        label = message.locationLabel ?: "Shared Pin",
                                        note = message.text,
                                        isMine = isMine,
                                        onOpenMaps = {
                                            onOpenLocation(
                                                message.locationLat,
                                                message.locationLng,
                                                message.locationLabel ?: "Shared Pin",
                                            )
                                        },
                                    )
                                }
                                message.messageType == "contact" && !message.contactName.isNullOrBlank() -> {
                                    ContactMessageCard(
                                        name = message.contactName,
                                        phone = message.contactPhone.orEmpty(),
                                        isMine = isMine,
                                        onClick = { onOpenContactCard(message.contactName, message.contactPhone.orEmpty()) },
                                    )
                                }
                                message.messageType == "document" && !message.documentName.isNullOrBlank() -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        DocumentMessageCard(
                                            fileName = message.documentName,
                                            mimeType = message.documentMimeType ?: "application/octet-stream",
                                            sizeBytes = message.documentSizeBytes ?: 0L,
                                            isMine = isMine,
                                            onOpenDocument = {
                                                onOpenDocument(
                                                    message.documentName,
                                                    message.documentMimeType ?: "application/octet-stream",
                                                    message.documentBase64.orEmpty(),
                                                )
                                            },
                                        )
                                        if (message.text.isNotBlank()) {
                                            Text(
                                                text = message.text,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                                message.text.isNotBlank() -> {
                                    Text(
                                        text = message.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                if (isStarred) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = "Starred",
                                        modifier = Modifier.size(12.dp),
                                        tint = if (isMine) {
                                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                    )
                                }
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
                                if (isMine) {
                                    ReadReceiptTicks(
                                        message = message,
                                        currentUserId = currentUserId,
                                        tintOnDark = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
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
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Forward, contentDescription = null) },
                            text = { Text("Forward") },
                            onClick = {
                                showMenu = false
                                onForwardClick()
                            },
                        )
                        if (message.id.isNotBlank()) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = null,
                                    )
                                },
                                text = { Text(if (isStarred) "Unstar Message" else "Star Message") },
                                onClick = {
                                    showMenu = false
                                    onToggleStarClick()
                                },
                            )
                        }
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            text = { Text("Copy") },
                            onClick = {
                                showMenu = false
                                onCopyClick()
                            },
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                            text = { Text("Message Info") },
                            onClick = {
                                showMenu = false
                                onInfoClick()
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

