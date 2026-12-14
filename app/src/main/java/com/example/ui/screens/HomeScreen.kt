package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkChatRead
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RingVolume
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppShareHelper
import com.example.data.ContactIntentHelper
import com.example.data.ShareLinkHelper
import com.example.data.SimNetworkManager
import com.example.data.SimNetworkState
import com.example.data.TonePreferences
import com.example.data.TonePreset
import com.example.data.WhatsAppHelpers
import com.example.data.sql.ChatRoomPrefEntity
import com.example.data.sql.StarredMessageEntity
import com.example.model.AvailabilityStatus
import com.example.model.CallSession
import com.example.model.ChatRoom
import com.example.model.ContactPerson
import com.example.model.InstagramAccountInfo
import com.example.model.InstagramMediaPost
import com.example.model.PublicUserProfile
import com.example.model.ReelItem
import com.example.model.StatusStory
import com.example.model.UiState
import com.example.model.UserProfile
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import com.example.ui.components.AppApkShareDialog
import com.example.ui.components.CallHistoryDialog
import com.example.ui.components.ChatterBrandLogo
import com.example.ui.components.CommunicatePersonDialog
import com.example.ui.components.CreateStatusDialog
import com.example.ui.components.LuxuryGlassCard
import com.example.ui.components.NewWhatsAppChatDialog
import com.example.ui.components.OpenSharedLinkDialog
import com.example.ui.components.ShareLinkDialog
import com.example.ui.components.SimNetworkOptimizerDialog
import com.example.ui.components.SimSignalPill
import com.example.ui.components.StarredMessagesDialog
import com.example.ui.components.StatusStoriesStrip
import com.example.ui.components.StatusViewerDialog
import com.example.ui.components.ToneSettingsDialog
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatTimestamp
import com.example.ui.components.parseHexColor
import com.example.ui.components.statusColor
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AvatarPalette
import com.example.ui.theme.LuxuryGoldAccent
import com.example.ui.theme.LuxuryGoldSoft
import com.example.ui.viewmodel.ChatRoomViewModel
import com.example.ui.viewmodel.ResolvedPersonTarget

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    myProfile: UserProfile,
    myRoomsState: UiState<List<ChatRoom>>,
    publicRoomsState: UiState<List<ChatRoom>>,
    discoverableUsersState: UiState<List<PublicUserProfile>>,
    contactsState: UiState<List<ContactPerson>>,
    statusesState: UiState<List<StatusStory>>,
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
    resolvedPersonTarget: ResolvedPersonTarget?,
    isSavingProfile: Boolean,
    actionMessage: String?,
    onClearActionMessage: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenRoom: (String) -> Unit,
    onOpenSharedLink: (String) -> Unit,
    onDismissResolvedPerson: () -> Unit,
    onOpenContactCommunicate: (ContactPerson) -> Unit,
    onOpenUserCommunicate: (PublicUserProfile) -> Unit,
    onSaveContact: (
        contactId: String?,
        name: String,
        phoneNumber: String,
        note: String,
        avatarColorHex: String,
    ) -> Unit,
    onDeleteContact: (String) -> Unit,
    onCreateChannel: (title: String, description: String, visibility: String, wsEndpoint: String?) -> Unit,
    onJoinPublicRoom: (String) -> Unit,
    onStartDirectMessage: (PublicUserProfile) -> Unit,
    onStartUserCall: (PublicUserProfile, String) -> Unit,
    onPostTextStatus: (caption: String, backgroundHex: String) -> Unit,
    onPostPhotoStatus: (uri: Uri, caption: String) -> Unit,
    onPostVideoStatus: (uri: Uri, caption: String) -> Unit,
    onMarkStatusViewed: (StatusStory) -> Unit,
    onDeleteStatus: (String) -> Unit,
    onToggleReelLike: (ReelItem) -> Unit,
    onDeleteReel: (String) -> Unit,
    onUploadVideoReel: (uri: Uri, caption: String, audioLabel: String) -> Unit,
    onPublishUrlReel: (url: String, caption: String, audioLabel: String) -> Unit,
    onConnectInstagram: (token: String, handleHint: String, autoUpdate: Boolean) -> Unit,
    onSyncInstagramNow: () -> Unit,
    onToggleInstagramAutoUpdate: (Boolean) -> Unit,
    onDisconnectInstagram: () -> Unit,
    onCrossPostToReel: (InstagramMediaPost) -> Unit,
    onCrossPostToStatus: (InstagramMediaPost) -> Unit,
    onUpdateProfile: (
        displayName: String,
        handle: String,
        bio: String,
        status: AvailabilityStatus,
        avatarColorHex: String,
        discoverable: Boolean,
        avatarBase64: String?,
        phoneNumber: String?,
        phoneVerified: Boolean?,
    ) -> Unit,
    onSignOutClick: () -> Unit,
    callsHistoryState: UiState<List<CallSession>> = UiState.Success(emptyList()),
    simState: SimNetworkState = SimNetworkState(),
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    onTogglePreferSim: (Boolean) -> Unit = {},
    onToggleSimDataSaver: (Boolean) -> Unit = {},
    onTestSimLatency: () -> Unit = {},
    onRefreshSimState: () -> Unit = {},
    onSetThemeMode: (AppThemeMode) -> Unit = {},
    onCallBackFromHistory: (CallSession, String) -> Unit = { _, _ -> },
    tonePreferences: TonePreferences = TonePreferences(),
    onSelectCallTonePreset: (TonePreset) -> Unit = {},
    onPickCallToneUri: (Uri?) -> Unit = {},
    onPreviewCallTone: () -> Unit = {},
    onSelectMessageTonePreset: (TonePreset) -> Unit = {},
    onPickMessageToneUri: (Uri?) -> Unit = {},
    onPreviewMessageTone: () -> Unit = {},
    onToggleVibrateOnCall: (Boolean) -> Unit = {},
    onToggleVibrateOnMessage: (Boolean) -> Unit = {},
    onToggleNotifyMessages: (Boolean) -> Unit = {},
    onToggleNotifyGroups: (Boolean) -> Unit = {},
    onToggleShowNotificationPreview: (Boolean) -> Unit = {},
    onSelectDefaultWallpaper: (String) -> Unit = {},
    onOpenAiAssistant: () -> Unit = {},
    onSuggestReelCaption: (suspend (String) -> Result<String>)? = null,
    roomPrefsMap: Map<String, ChatRoomPrefEntity> = emptyMap(),
    starredMessages: List<StarredMessageEntity> = emptyList(),
    onCreateGroupOrChannel: (
        title: String,
        description: String,
        visibility: String,
        wsEndpoint: String?,
        memberUids: List<String>,
        avatarBase64: String?,
    ) -> Unit = { title, desc, visibility, wsUrl, _, _ ->
        onCreateChannel(title, desc, visibility, wsUrl)
    },
    onEncodeProfileAvatar: (Uri, (String) -> Unit) -> Unit = { _, _ -> },
    onEncodeGroupAvatar: (Uri, (String) -> Unit) -> Unit = { _, _ -> },
    onVerifyPhone: (String) -> Unit = {},
    onUpdatePrivacySettings: (discoverable: Boolean, showOnlineStatus: Boolean, readReceiptsEnabled: Boolean) -> Unit = { _, _, _ -> },
    onToggleBlockUser: (targetUid: String, block: Boolean) -> Unit = { _, _ -> },
    onToggleRoomPinned: (String) -> Unit = {},
    onToggleRoomMuted: (String) -> Unit = {},
    onToggleRoomArchived: (String) -> Unit = {},
    onMarkRoomRead: (roomId: String, messageCount: Int) -> Unit = { _, _ -> },
    onRemoveStarredMessage: (String) -> Unit = {},
    onStartRoomCall: (ChatRoom, String) -> Unit = { _, _ -> },
    chatRoomViewModelProvider: (@Composable (String) -> ChatRoomViewModel)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Chats, 1 = Reels, 2 = Contacts, 3 = Discover, 4 = Profile
    var selectedRoomId by rememberSaveable { mutableStateOf<String?>(null) }
    var showNewChatWizard by remember { mutableStateOf(false) }
    var newChatInitialTab by remember { mutableIntStateOf(0) }
    var showStarredDialog by remember { mutableStateOf(false) }
    var showCreateStatusDialog by remember { mutableStateOf(false) }
    var viewingStatus by remember { mutableStateOf<StatusStory?>(null) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showPhoneOtpNumber by rememberSaveable { mutableStateOf<String?>(null) }
    var showBlockedUsersDialog by remember { mutableStateOf(false) }
    var showShareMyLinkDialog by remember { mutableStateOf(false) }
    var showOpenLinkDialog by remember { mutableStateOf(false) }
    var showSimOptimizerDialog by remember { mutableStateOf(false) }
    var showApkShareDialog by remember { mutableStateOf(false) }
    var showCallHistoryDialog by remember { mutableStateOf(false) }
    var showToneSettingsDialog by remember { mutableStateOf(false) }
    var showAudioDiagDialog by remember { mutableStateOf(false) }
    var shareOptionalPhone by rememberSaveable { mutableStateOf("") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        if (actionMessage != null) {
            snackbarHostState.showSnackbar(actionMessage)
            onClearActionMessage()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp
        val isTwoColumn = maxWidth >= 840.dp && selectedTab == 0 && chatRoomViewModelProvider != null
        val myRoomsList = (myRoomsState as? UiState.Success)?.data.orEmpty()
        val discoverableUsersList = (discoverableUsersState as? UiState.Success)?.data.orEmpty()
        val openRoomInLayout: (String) -> Unit = { roomId ->
            val count = myRoomsList.firstOrNull { it.id == roomId }?.messageCount ?: 0
            onMarkRoomRead(roomId, count)
            if (maxWidth >= 840.dp && chatRoomViewModelProvider != null) {
                selectedTab = 0
                selectedRoomId = roomId
            } else {
                onOpenRoom(roomId)
            }
        }

        Scaffold(
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ChatterBrandLogo(size = 38.dp)
                            Column {
                                Text(
                                    text = when (selectedTab) {
                                        0 -> stringResource(R.string.app_name)
                                        1 -> stringResource(R.string.nav_reels)
                                        2 -> stringResource(R.string.nav_contacts)
                                        3 -> stringResource(R.string.nav_discover)
                                        else -> stringResource(R.string.nav_profile)
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(statusColor(myProfile.status)),
                                    )
                                    Text(
                                        text = "@${myProfile.handle} · ${myProfile.status} · 1,100+ Tools",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onOpenAiAssistant,
                            modifier = Modifier.testTag("ai_assistant_top_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = stringResource(R.string.cd_gemini_ai),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(
                            onClick = { showCallHistoryDialog = true },
                            modifier = Modifier.testTag("call_history_top_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = stringResource(R.string.cd_call_history),
                            )
                        }
                        IconButton(
                            onClick = { showApkShareDialog = true },
                            modifier = Modifier.testTag("apk_share_top_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = stringResource(R.string.cd_share_apk),
                            )
                        }
                        IconButton(
                            onClick = { showOpenLinkDialog = true },
                            modifier = Modifier.testTag("open_shared_link_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Link,
                                contentDescription = stringResource(R.string.cd_open_link),
                            )
                        }
                        IconButton(
                            onClick = { showShareMyLinkDialog = true },
                            modifier = Modifier.testTag("share_my_link_top_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = stringResource(R.string.cd_share_link),
                            )
                        }
                        UserAvatar(
                            displayName = myProfile.displayName,
                            avatarColorHex = myProfile.avatarColorHex,
                            size = 36.dp,
                            status = myProfile.status,
                            photoUrl = myProfile.photoUrl,
                            avatarBase64 = myProfile.avatarBase64,
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .minimumInteractiveComponentSize()
                                .clickable { selectedTab = 4 }
                                .testTag("header_avatar_button"),
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    ),
                )
            },
            bottomBar = {
                if (!useRail) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                            LuxuryGoldSoft.copy(alpha = 0.55f),
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                        )
                                    )
                                ),
                        )
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                            tonalElevation = 2.dp,
                        ) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 0) Icons.AutoMirrored.Filled.Chat else Icons.AutoMirrored.Outlined.Chat,
                                    contentDescription = stringResource(R.string.nav_chats),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_chats)) },
                            modifier = Modifier.testTag("nav_chats"),
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 1) Icons.Default.VideoLibrary else Icons.Outlined.VideoLibrary,
                                    contentDescription = stringResource(R.string.nav_reels),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_reels)) },
                            modifier = Modifier.testTag("nav_reels"),
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 2) Icons.Default.Contacts else Icons.Outlined.Contacts,
                                    contentDescription = stringResource(R.string.nav_contacts),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_contacts)) },
                            modifier = Modifier.testTag("nav_contacts"),
                        )
                        NavigationBarItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 3) Icons.Default.Explore else Icons.Outlined.Explore,
                                    contentDescription = stringResource(R.string.nav_discover),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_discover)) },
                            modifier = Modifier.testTag("nav_discover"),
                        )
                        NavigationBarItem(
                            selected = selectedTab == 4,
                            onClick = { selectedTab = 4 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 4) Icons.Default.Person else Icons.Outlined.Person,
                                    contentDescription = stringResource(R.string.nav_profile),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_profile)) },
                            modifier = Modifier.testTag("nav_profile"),
                        )
                        }
                    }
                }
            },
            floatingActionButton = {
                if ((selectedTab == 0 && !(isTwoColumn && selectedRoomId != null)) || selectedTab == 3) {
                    FloatingActionButton(
                        onClick = {
                            newChatInitialTab = if (selectedTab == 3) 1 else 0
                            showNewChatWizard = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("create_channel_fab"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.cd_new_chat),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        NavigationRailItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 0) Icons.AutoMirrored.Filled.Chat else Icons.AutoMirrored.Outlined.Chat,
                                    contentDescription = stringResource(R.string.nav_chats),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_chats)) },
                        )
                        NavigationRailItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 1) Icons.Default.VideoLibrary else Icons.Outlined.VideoLibrary,
                                    contentDescription = stringResource(R.string.nav_reels),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_reels)) },
                        )
                        NavigationRailItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 2) Icons.Default.Contacts else Icons.Outlined.Contacts,
                                    contentDescription = stringResource(R.string.nav_contacts),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_contacts)) },
                        )
                        NavigationRailItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 3) Icons.Default.Explore else Icons.Outlined.Explore,
                                    contentDescription = stringResource(R.string.nav_discover),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_discover)) },
                        )
                        NavigationRailItem(
                            selected = selectedTab == 4,
                            onClick = { selectedTab = 4 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 4) Icons.Default.Person else Icons.Outlined.Person,
                                    contentDescription = stringResource(R.string.nav_profile),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_profile)) },
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val statusesList = (statusesState as? UiState.Success)?.data.orEmpty()
                    when (selectedTab) {
                        0 -> {
                            if (isTwoColumn) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("two_column_chat_dashboard"),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(380.dp)
                                            .fillMaxHeight(),
                                    ) {
                                        ChatsTabContent(
                                            myProfile = myProfile,
                                            myRoomsState = myRoomsState,
                                            discoverableUsers = discoverableUsersList,
                                            roomPrefsMap = roomPrefsMap,
                                            starredCount = starredMessages.size,
                                            statuses = statusesList,
                                            simState = simState,
                                            searchQuery = searchQuery,
                                            selectedRoomId = selectedRoomId,
                                            onSearchQueryChange = { searchQuery = it },
                                            onOpenRoom = openRoomInLayout,
                                            onCreateChannelClick = {
                                                newChatInitialTab = 1
                                                showNewChatWizard = true
                                            },
                                            onNewChatClick = {
                                                newChatInitialTab = 0
                                                showNewChatWizard = true
                                            },
                                            onExploreClick = { selectedTab = 3 },
                                            onAddStatusClick = { showCreateStatusDialog = true },
                                            onOpenStatus = { story -> viewingStatus = story },
                                            onOpenSimOptimizer = { showSimOptimizerDialog = true },
                                            onOpenAudioDiagnostics = { showAudioDiagDialog = true },
                                            onOpenApkShare = { showApkShareDialog = true },
                                            onOpenAiAssistant = onOpenAiAssistant,
                                            onOpenStarred = { showStarredDialog = true },
                                            onToggleRoomPinned = onToggleRoomPinned,
                                            onToggleRoomMuted = onToggleRoomMuted,
                                            onToggleRoomArchived = onToggleRoomArchived,
                                            onMarkRoomRead = { roomId ->
                                                val count = myRoomsList.firstOrNull { it.id == roomId }?.messageCount ?: 0
                                                onMarkRoomRead(roomId, count)
                                            },
                                        )
                                    }
                                    VerticalDivider()
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                    ) {
                                        val activeRoomId = selectedRoomId
                                        if (activeRoomId != null) {
                                            BackHandler { selectedRoomId = null }
                                            key(activeRoomId) {
                                                val roomVm = chatRoomViewModelProvider!!.invoke(activeRoomId)
                                                ChatRoomScreen(
                                                    viewModel = roomVm,
                                                    onNavigateBack = { selectedRoomId = null },
                                                    onStartRoomCall = onStartRoomCall,
                                                    simState = simState,
                                                    onOpenSimOptimizer = { showSimOptimizerDialog = true },
                                                    showBackButton = false,
                                                )
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(32.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Card(
                                                    shape = RoundedCornerShape(28.dp),
                                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(32.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                                    ) {
                                                        ChatterBrandLogo(size = 64.dp)
                                                        Text(
                                                            text = "Select a conversation",
                                                            style = MaterialTheme.typography.titleLarge,
                                                        )
                                                        Text(
                                                            text = "Pick any chat, DM, or group from the left panel to message, share documents, or start HD calls.",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                ChatsTabContent(
                                    myProfile = myProfile,
                                    myRoomsState = myRoomsState,
                                    discoverableUsers = discoverableUsersList,
                                    roomPrefsMap = roomPrefsMap,
                                    starredCount = starredMessages.size,
                                    statuses = statusesList,
                                    simState = simState,
                                    searchQuery = searchQuery,
                                    selectedRoomId = null,
                                    onSearchQueryChange = { searchQuery = it },
                                    onOpenRoom = openRoomInLayout,
                                    onCreateChannelClick = {
                                        newChatInitialTab = 1
                                        showNewChatWizard = true
                                    },
                                    onNewChatClick = {
                                        newChatInitialTab = 0
                                        showNewChatWizard = true
                                    },
                                    onExploreClick = { selectedTab = 3 },
                                    onAddStatusClick = { showCreateStatusDialog = true },
                                    onOpenStatus = { story -> viewingStatus = story },
                                    onOpenSimOptimizer = { showSimOptimizerDialog = true },
                                    onOpenAudioDiagnostics = { showAudioDiagDialog = true },
                                    onOpenApkShare = { showApkShareDialog = true },
                                    onOpenAiAssistant = onOpenAiAssistant,
                                    onOpenStarred = { showStarredDialog = true },
                                    onToggleRoomPinned = onToggleRoomPinned,
                                    onToggleRoomMuted = onToggleRoomMuted,
                                    onToggleRoomArchived = onToggleRoomArchived,
                                    onMarkRoomRead = { roomId ->
                                        val count = myRoomsList.firstOrNull { it.id == roomId }?.messageCount ?: 0
                                        onMarkRoomRead(roomId, count)
                                    },
                                )
                            }
                        }
                        1 -> ReelsTabContent(
                            myProfile = myProfile,
                            reelsState = reelsState,
                            isUploadingMedia = isUploadingMedia,
                            igAccount = igAccount,
                            igPosts = igPosts,
                            igHasToken = igHasToken,
                            igSavedHandle = igSavedHandle,
                            igIsSyncing = igIsSyncing,
                            igAutoUpdate = igAutoUpdate,
                            igError = igError,
                            igLastSyncedMillis = igLastSyncedMillis,
                            onToggleLike = onToggleReelLike,
                            onDeleteReel = onDeleteReel,
                            onUploadVideoReel = onUploadVideoReel,
                            onPublishUrlReel = onPublishUrlReel,
                            onConnectInstagram = onConnectInstagram,
                            onSyncInstagramNow = onSyncInstagramNow,
                            onToggleInstagramAutoUpdate = onToggleInstagramAutoUpdate,
                            onDisconnectInstagram = onDisconnectInstagram,
                            onCrossPostToReel = onCrossPostToReel,
                            onCrossPostToStatus = onCrossPostToStatus,
                            onShowMessage = onShowMessage,
                            onSuggestReelCaption = onSuggestReelCaption,
                        )
                        2 -> ContactsTabContent(
                            myProfile = myProfile,
                            contactsState = contactsState,
                            onSaveContact = onSaveContact,
                            onDeleteContact = onDeleteContact,
                            onContactClick = onOpenContactCommunicate,
                            onOpenLinkClick = { showOpenLinkDialog = true },
                            onOpenSharedLink = onOpenSharedLink,
                            onShowMessage = onShowMessage,
                        )
                        3 -> DiscoverTabContent(
                            currentUserId = myProfile.userId,
                            publicRoomsState = publicRoomsState,
                            discoverableUsersState = discoverableUsersState,
                            onJoinRoom = onJoinPublicRoom,
                            onOpenRoom = openRoomInLayout,
                            onStartDirectMessage = onStartDirectMessage,
                            onStartUserCall = onStartUserCall,
                            onOpenUserCommunicate = onOpenUserCommunicate,
                            onShareMyLinkClick = { showShareMyLinkDialog = true },
                            onOpenLinkClick = { showOpenLinkDialog = true },
                        )
                        else -> ProfileTabContent(
                            profile = myProfile,
                            isSaving = isSavingProfile,
                            simState = simState,
                            themeMode = themeMode,
                            tonePreferences = tonePreferences,
                            onStatusChange = { newStatus ->
                                onUpdateProfile(
                                    myProfile.displayName,
                                    myProfile.handle,
                                    myProfile.bio,
                                    newStatus,
                                    myProfile.avatarColorHex,
                                    myProfile.discoverable,
                                    myProfile.avatarBase64,
                                    myProfile.phoneNumber,
                                    myProfile.phoneVerified,
                                )
                            },
                            onVerifyPhoneClick = {
                                val cleanPhone = ContactIntentHelper.sanitizePhoneNumber(myProfile.phoneNumber)
                                if (cleanPhone.length >= 6) {
                                    showPhoneOtpNumber = cleanPhone
                                } else {
                                    showEditProfileDialog = true
                                }
                            },
                            onUpdatePrivacySettings = onUpdatePrivacySettings,
                            onOpenBlockedContacts = { showBlockedUsersDialog = true },
                            onEditProfileClick = { showEditProfileDialog = true },
                            onShareMyLinkClick = { showShareMyLinkDialog = true },
                            onOpenSimOptimizer = { showSimOptimizerDialog = true },
                            onOpenApkShare = { showApkShareDialog = true },
                            onOpenCallHistory = { showCallHistoryDialog = true },
                            onOpenAudioDiagnostics = { showAudioDiagDialog = true },
                            onOpenToneSettings = { showToneSettingsDialog = true },
                            onPreviewCallTone = onPreviewCallTone,
                            onSetThemeMode = onSetThemeMode,
                            onSignOutClick = onSignOutClick,
                        )
                    }
                }
            }
        }
    }

    if (showNewChatWizard) {
        NewWhatsAppChatDialog(
            discoverableUsers = (discoverableUsersState as? UiState.Success)?.data.orEmpty(),
            savedContacts = (contactsState as? UiState.Success)?.data.orEmpty(),
            initialTab = newChatInitialTab,
            onStartDirectMessage = onStartDirectMessage,
            onOpenContact = onOpenContactCommunicate,
            onEncodeGroupAvatar = onEncodeGroupAvatar,
            onCreateGroupOrChannel = { title, desc, visibility, wsUrl, memberUids, avatarBase64 ->
                showNewChatWizard = false
                onCreateGroupOrChannel(title, desc, visibility, wsUrl, memberUids, avatarBase64)
            },
            onOpenLinkClick = { showOpenLinkDialog = true },
            onDismiss = { showNewChatWizard = false },
        )
    }

    if (showStarredDialog) {
        StarredMessagesDialog(
            starredMessages = starredMessages,
            onOpenRoom = { roomId ->
                showStarredDialog = false
                if (chatRoomViewModelProvider != null && selectedTab == 0) {
                    selectedRoomId = roomId
                } else {
                    onOpenRoom(roomId)
                }
            },
            onRemoveStar = onRemoveStarredMessage,
            onDismiss = { showStarredDialog = false },
        )
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            profile = myProfile,
            isSaving = isSavingProfile,
            onEncodeAvatar = onEncodeProfileAvatar,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, handle, bio, status, color, discoverable, avatarBase64, phone, verified ->
                showEditProfileDialog = false
                onUpdateProfile(name, handle, bio, status, color, discoverable, avatarBase64, phone, verified)
            },
        )
    }

    showPhoneOtpNumber?.let { phoneToVerify ->
        OtpVerificationDialog(
            phoneNumber = phoneToVerify,
            onVerified = { verifiedPhone ->
                showPhoneOtpNumber = null
                onVerifyPhone(verifiedPhone)
            },
            onDismiss = { showPhoneOtpNumber = null },
        )
    }

    if (showBlockedUsersDialog) {
        val discoverableUsers = (discoverableUsersState as? UiState.Success)?.data.orEmpty()
        AlertDialog(
            onDismissRequest = { showBlockedUsersDialog = false },
            title = { Text("Blocked Contacts") },
            text = {
                if (myProfile.blockedUids.isEmpty()) {
                    Text(
                        text = "You haven't blocked any contacts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        myProfile.blockedUids.forEach { blockedUid ->
                            val peer = discoverableUsers.firstOrNull { it.userId == blockedUid }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                UserAvatar(
                                    displayName = peer?.displayName ?: "Blocked User",
                                    avatarColorHex = peer?.avatarColorHex ?: "#64748B",
                                    size = 36.dp,
                                    photoUrl = peer?.photoUrl,
                                    avatarBase64 = peer?.avatarBase64,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = peer?.displayName ?: "Member (${blockedUid.take(6)})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    if (peer != null) {
                                        Text(
                                            text = "@${peer.handle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                TextButton(onClick = { onToggleBlockUser(blockedUid, false) }) {
                                    Text("Unblock")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBlockedUsersDialog = false }) {
                    Text("Close")
                }
            },
        )
    }

    if (showShareMyLinkDialog) {
        val linkUrl = ShareLinkHelper.buildProfileLink(
            userId = myProfile.userId,
            handle = myProfile.handle,
            displayName = myProfile.displayName,
            phoneNumber = shareOptionalPhone,
        )
        val shareMessage = ShareLinkHelper.buildProfileShareMessage(myProfile, shareOptionalPhone)
        ShareLinkDialog(
            title = stringResource(R.string.action_share_my_link),
            subtitle = "Share this link with another person so they can open Chatting Bot to chat, call, or message @${myProfile.handle}.",
            linkUrl = linkUrl,
            shareMessage = shareMessage,
            optionalPhoneValue = shareOptionalPhone,
            onOptionalPhoneChange = { shareOptionalPhone = it },
            warningMessage = if (!myProfile.discoverable) {
                "Directory Visibility is currently off. Turn it on so other people opening this link can find and message you."
            } else {
                null
            },
            warningActionLabel = if (!myProfile.discoverable) "Turn On Directory Visibility" else null,
            onWarningAction = if (!myProfile.discoverable) {
                {
                    onUpdatePrivacySettings(
                        true,
                        myProfile.showOnlineStatus,
                        myProfile.readReceiptsEnabled,
                    )
                }
            } else {
                null
            },
            onTestOpenLink = onOpenSharedLink,
            onCopied = { onShowMessage(context.getString(R.string.link_copied_toast)) },
            onShareError = onShowMessage,
            onDismiss = { showShareMyLinkDialog = false },
        )
    }

    if (showOpenLinkDialog) {
        OpenSharedLinkDialog(
            onDismiss = { showOpenLinkDialog = false },
            onOpenLink = onOpenSharedLink,
        )
    }

    resolvedPersonTarget?.let { target ->
        CommunicatePersonDialog(
            target = target,
            onStartChat = {
                target.publicProfile?.let(onStartDirectMessage)
            },
            onStartVoiceCall = {
                target.publicProfile?.let { onStartUserCall(it, "audio") }
            },
            onStartVideoCall = {
                target.publicProfile?.let { onStartUserCall(it, "video") }
            },
            onSaveToContacts = { name, phone ->
                onSaveContact(
                    null,
                    name,
                    phone,
                    target.handle?.let { "@$it" }.orEmpty(),
                    target.publicProfile?.avatarColorHex ?: AvatarPalette.first(),
                )
            },
            onShowMessage = onShowMessage,
            onDismiss = onDismissResolvedPerson,
        )
    }

    if (showCreateStatusDialog) {
        CreateStatusDialog(
            isUploading = isUploadingMedia,
            onPostText = { caption, bgHex ->
                onPostTextStatus(caption, bgHex)
                showCreateStatusDialog = false
            },
            onPostPhoto = { uri, caption ->
                onPostPhotoStatus(uri, caption)
                showCreateStatusDialog = false
            },
            onPostVideo = { uri, caption ->
                onPostVideoStatus(uri, caption)
                showCreateStatusDialog = false
            },
            onShowMessage = onShowMessage,
            onDismiss = { showCreateStatusDialog = false },
        )
    }

    viewingStatus?.let { story ->
        StatusViewerDialog(
            story = story,
            currentUserId = myProfile.userId,
            discoverableUsers = (discoverableUsersState as? UiState.Success)?.data.orEmpty(),
            myProfile = myProfile,
            onMarkViewed = onMarkStatusViewed,
            onDelete = { statusId ->
                onDeleteStatus(statusId)
                viewingStatus = null
            },
            onDismiss = { viewingStatus = null },
        )
    }

    if (showSimOptimizerDialog) {
        SimNetworkOptimizerDialog(
            simState = simState,
            onTogglePreferSim = onTogglePreferSim,
            onToggleDataSaver = onToggleSimDataSaver,
            onTestLatency = onTestSimLatency,
            onRefresh = onRefreshSimState,
            onDismiss = { showSimOptimizerDialog = false },
        )
    }

    if (showApkShareDialog) {
        AppApkShareDialog(
            myProfile = myProfile,
            onShowMessage = onShowMessage,
            onDismiss = { showApkShareDialog = false },
        )
    }

    if (showCallHistoryDialog) {
        val calls = (callsHistoryState as? UiState.Success)?.data.orEmpty()
        CallHistoryDialog(
            calls = calls,
            currentUserId = myProfile.userId,
            onCallBack = onCallBackFromHistory,
            onDismiss = { showCallHistoryDialog = false },
        )
    }

    if (showToneSettingsDialog) {
        ToneSettingsDialog(
            preferences = tonePreferences,
            onSelectCallPreset = onSelectCallTonePreset,
            onPickCallUri = onPickCallToneUri,
            onPreviewCallTone = onPreviewCallTone,
            onSelectMessagePreset = onSelectMessageTonePreset,
            onPickMessageUri = onPickMessageToneUri,
            onPreviewMessageTone = onPreviewMessageTone,
            onToggleVibrateOnCall = onToggleVibrateOnCall,
            onToggleVibrateOnMessage = onToggleVibrateOnMessage,
            onToggleNotifyMessages = onToggleNotifyMessages,
            onToggleNotifyGroups = onToggleNotifyGroups,
            onToggleShowPreview = onToggleShowNotificationPreview,
            onSelectDefaultWallpaper = onSelectDefaultWallpaper,
            onShowMessage = onShowMessage,
            onDismiss = { showToneSettingsDialog = false },
        )
    }

    if (showAudioDiagDialog) {
        com.example.ui.components.CallAudioDiagnosticsDialog(
            onDismiss = { showAudioDiagDialog = false },
        )
    }
}

private enum class ChatFilterChip {
    ALL, UNREAD, GROUPS, DMS, ARCHIVED
}

@Composable
private fun ChatsTabContent(
    myProfile: UserProfile,
    myRoomsState: UiState<List<ChatRoom>>,
    discoverableUsers: List<PublicUserProfile>,
    roomPrefsMap: Map<String, ChatRoomPrefEntity>,
    starredCount: Int,
    statuses: List<StatusStory>,
    simState: SimNetworkState,
    searchQuery: String,
    selectedRoomId: String? = null,
    onSearchQueryChange: (String) -> Unit,
    onOpenRoom: (String) -> Unit,
    onCreateChannelClick: () -> Unit,
    onNewChatClick: () -> Unit,
    onExploreClick: () -> Unit,
    onAddStatusClick: () -> Unit,
    onOpenStatus: (StatusStory) -> Unit,
    onOpenSimOptimizer: () -> Unit,
    onOpenAudioDiagnostics: () -> Unit = {},
    onOpenApkShare: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenStarred: () -> Unit,
    onToggleRoomPinned: (String) -> Unit,
    onToggleRoomMuted: (String) -> Unit,
    onToggleRoomArchived: (String) -> Unit,
    onMarkRoomRead: (String) -> Unit,
) {
    var selectedFilter by rememberSaveable { mutableStateOf(ChatFilterChip.ALL) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(horizontal = 16.dp),
    ) {
        // Luxury Emerald-Gold SIM Connection, Audio Check & APK Quick Strip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        )
                    )
                )
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            LuxuryGoldSoft.copy(alpha = 0.65f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        )
                    ),
                    RoundedCornerShape(22.dp),
                )
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SimSignalPill(
                        simState = simState,
                        onClick = onOpenSimOptimizer,
                    )
                    Text(
                        text = "${simState.carrierName} · ${SimNetworkManager.formatSpeed(simState.downstreamKbps)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(
                        onClick = onOpenAudioDiagnostics,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("chats_banner_audio_button"),
                    ) {
                        Icon(Icons.Default.GraphicEq, null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Audio", style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(
                        onClick = onOpenApkShare,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("chats_banner_apk_button"),
                    ) {
                        Icon(Icons.Default.Download, null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("APK", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Chatting Bot Gemini AI Concierge Launcher
        LuxuryGlassCard(
            highlightGold = true,
            cornerRadius = 22.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onOpenAiAssistant)
                .testTag("chats_tab_ai_card"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.gemini_ai_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = "Studio AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Text(
                        text = "Ask Gemini AI, draft replies, or analyze photos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = "Ask AI",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Ask AI or search chats...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(26.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp)
                .testTag("search_rooms_input"),
        )

        StatusStoriesStrip(
            myProfile = myProfile,
            statuses = statuses,
            currentUserId = myProfile.userId,
            onAddStatusClick = onAddStatusClick,
            onOpenStatus = onOpenStatus,
            modifier = Modifier.padding(bottom = 4.dp),
        )

        val allRooms = (myRoomsState as? UiState.Success)?.data.orEmpty()
        val unreadCount = remember(allRooms, roomPrefsMap, myProfile.userId) {
            allRooms.count { room ->
                val pref = roomPrefsMap[room.id]
                pref?.archived != true && WhatsAppHelpers.isRoomUnread(room, pref, myProfile.userId)
            }
        }
        val archivedCount = remember(allRooms, roomPrefsMap) {
            allRooms.count { roomPrefsMap[it.id]?.archived == true }
        }

        // Smart Inbox Filter Chips + Starred Vault shortcut
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = selectedFilter == ChatFilterChip.ALL,
                onClick = { selectedFilter = ChatFilterChip.ALL },
                label = { Text("All") },
                modifier = Modifier.testTag("filter_chip_all"),
            )
            FilterChip(
                selected = selectedFilter == ChatFilterChip.UNREAD,
                onClick = { selectedFilter = ChatFilterChip.UNREAD },
                label = {
                    Text(if (unreadCount > 0) "Unread ($unreadCount)" else "Unread")
                },
                modifier = Modifier.testTag("filter_chip_unread"),
            )
            FilterChip(
                selected = selectedFilter == ChatFilterChip.GROUPS,
                onClick = { selectedFilter = ChatFilterChip.GROUPS },
                label = { Text("Groups") },
                modifier = Modifier.testTag("filter_chip_groups"),
            )
            FilterChip(
                selected = selectedFilter == ChatFilterChip.DMS,
                onClick = { selectedFilter = ChatFilterChip.DMS },
                label = { Text("DMs") },
                modifier = Modifier.testTag("filter_chip_dms"),
            )
            if (archivedCount > 0 || selectedFilter == ChatFilterChip.ARCHIVED) {
                FilterChip(
                    selected = selectedFilter == ChatFilterChip.ARCHIVED,
                    onClick = { selectedFilter = ChatFilterChip.ARCHIVED },
                    label = { Text("Archived ($archivedCount)") },
                    modifier = Modifier.testTag("filter_chip_archived"),
                )
            }
            AssistChip(
                onClick = onOpenStarred,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = stringResource(R.string.cd_starred_messages),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = {
                    Text(if (starredCount > 0) "Starred ($starredCount)" else "Starred")
                },
                modifier = Modifier.testTag("open_starred_messages_chip"),
            )
        }

        when (myRoomsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                ErrorStateBanner(message = myRoomsState.message)
            }
            is UiState.Success -> {
                val filtered = remember(myRoomsState.data, roomPrefsMap, searchQuery, selectedFilter, myProfile.userId) {
                    val byQuery = if (searchQuery.isBlank()) myRoomsState.data
                    else myRoomsState.data.filter {
                        it.title.contains(searchQuery, ignoreCase = true) ||
                            it.lastMessageText.contains(searchQuery, ignoreCase = true) ||
                            it.lastMessageSenderName.contains(searchQuery, ignoreCase = true)
                    }
                    val byChip = byQuery.filter { room ->
                        val pref = roomPrefsMap[room.id]
                        val isArchived = pref?.archived == true
                        when (selectedFilter) {
                            ChatFilterChip.ALL -> !isArchived
                            ChatFilterChip.UNREAD -> !isArchived && WhatsAppHelpers.isRoomUnread(room, pref, myProfile.userId)
                            ChatFilterChip.GROUPS -> !isArchived && room.roomType != "direct"
                            ChatFilterChip.DMS -> !isArchived && room.roomType == "direct"
                            ChatFilterChip.ARCHIVED -> isArchived
                        }
                    }
                    WhatsAppHelpers.sortRoomsWhatsAppStyle(byChip, roomPrefsMap)
                }
                if (filtered.isEmpty()) {
                    EmptyChatsCard(
                        hasSearch = searchQuery.isNotBlank() || selectedFilter != ChatFilterChip.ALL,
                        onCreateChannelClick = onNewChatClick,
                        onExploreClick = {
                            if (selectedFilter != ChatFilterChip.ALL) {
                                selectedFilter = ChatFilterChip.ALL
                            } else {
                                onExploreClick()
                            }
                        },
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filtered, key = { it.id }) { room ->
                            val pref = roomPrefsMap[room.id]
                            val peerProfile = remember(room.memberUids, discoverableUsers, myProfile.userId) {
                                if (room.roomType == "direct") {
                                    val peerUid = room.memberUids.firstOrNull { it != myProfile.userId }
                                    discoverableUsers.firstOrNull { it.userId == peerUid }
                                } else null
                            }
                            RoomRowCard(
                                room = room,
                                currentUserId = myProfile.userId,
                                peerProfile = peerProfile,
                                pref = pref,
                                isSelected = room.id == selectedRoomId,
                                onClick = { onOpenRoom(room.id) },
                                onTogglePin = { onToggleRoomPinned(room.id) },
                                onToggleMute = { onToggleRoomMuted(room.id) },
                                onToggleArchive = { onToggleRoomArchived(room.id) },
                                onMarkRead = { onMarkRoomRead(room.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RoomRowCard(
    room: ChatRoom,
    currentUserId: String,
    peerProfile: PublicUserProfile?,
    pref: ChatRoomPrefEntity?,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleArchive: () -> Unit,
    onMarkRead: () -> Unit,
) {
    var showContextMenu by remember { mutableStateOf(false) }
    val hasWebSocket = !room.wsEndpoint.isNullOrBlank()
    val isPinned = pref?.pinned == true
    val isMuted = pref?.muted == true
    val isArchived = pref?.archived == true
    val unreadCount = WhatsAppHelpers.getUnreadCount(room, pref, currentUserId)
    val isUnread = unreadCount > 0
    val sentByMe = room.lastMessageSenderId.isNotBlank() && room.lastMessageSenderId == currentUserId

    Box {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = BorderStroke(
                width = if (isSelected || isPinned) 1.25.dp else 1.dp,
                brush = if (isSelected || isPinned) {
                    Brush.linearGradient(
                        listOf(
                            LuxuryGoldSoft.copy(alpha = 0.68f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.50f),
                        )
                    )
                } else {
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        )
                    )
                },
            ),
            tonalElevation = if (isPinned || isSelected) 2.dp else 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { showContextMenu = true },
                )
                .testTag("room_card_${room.id}"),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (room.roomType == "direct" && peerProfile != null) {
                    UserAvatar(
                        displayName = peerProfile.displayName,
                        avatarColorHex = peerProfile.avatarColorHex,
                        size = 50.dp,
                        status = peerProfile.status,
                        photoUrl = peerProfile.photoUrl,
                        avatarBase64 = peerProfile.avatarBase64,
                    )
                } else if (room.roomType != "direct" && !room.avatarBase64.isNullOrBlank()) {
                    UserAvatar(
                        displayName = room.title,
                        avatarColorHex = "#0FA968",
                        size = 50.dp,
                        avatarBase64 = room.avatarBase64,
                    )
                } else {
                    Surface(
                        color = if (room.roomType == "direct") {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        shape = CircleShape,
                        modifier = Modifier.size(50.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when {
                                    room.roomType == "direct" -> Icons.Default.Person
                                    room.visibility == "public" -> Icons.Default.Public
                                    else -> Icons.Default.Group
                                },
                                contentDescription = null,
                                tint = if (room.roomType == "direct") {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = room.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (hasWebSocket) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = null,
                                        modifier = Modifier.size(10.dp),
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                    Text(
                                        text = "WS",
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                        if (isPinned) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = stringResource(R.string.cd_pin_chat),
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (isMuted) {
                            Icon(
                                imageVector = Icons.Default.NotificationsOff,
                                contentDescription = stringResource(R.string.cd_mute_chat),
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (sentByMe && room.lastMessageText.isNotBlank()) {
                            Icon(
                                imageVector = Icons.Default.DoneAll,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        val preview = if (room.lastMessageText.isNotBlank()) {
                            when {
                                sentByMe -> room.lastMessageText
                                room.roomType == "direct" -> room.lastMessageText
                                room.lastMessageSenderName.isNotBlank() -> "${room.lastMessageSenderName}: ${room.lastMessageText}"
                                else -> room.lastMessageText
                            }
                        } else {
                            room.description.ifBlank { "Tap to start chatting" }
                        }
                        Text(
                            text = preview,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isUnread) FontWeight.Medium else FontWeight.Normal,
                            color = if (isUnread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = formatTimestamp(room.lastMessageAt ?: room.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Normal,
                        color = if (isUnread) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isUnread) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                        ) {
                            Text(
                                text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    } else if (isArchived) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = "Archived",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    } else {
                        Text(
                            text = if (room.roomType == "direct") "DM" else "${room.memberUids.size} members",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        DropdownMenu(
            expanded = showContextMenu,
            onDismissRequest = { showContextMenu = false },
        ) {
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                text = { Text(if (isPinned) "Unpin Chat" else "Pin Chat") },
                onClick = {
                    showContextMenu = false
                    onTogglePin()
                },
            )
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        imageVector = if (isMuted) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                        contentDescription = null,
                    )
                },
                text = { Text(if (isMuted) "Unmute Notifications" else "Mute Notifications") },
                onClick = {
                    showContextMenu = false
                    onToggleMute()
                },
            )
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        imageVector = if (isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                        contentDescription = null,
                    )
                },
                text = { Text(if (isArchived) "Unarchive Chat" else "Archive Chat") },
                onClick = {
                    showContextMenu = false
                    onToggleArchive()
                },
            )
            if (isUnread) {
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Default.MarkChatRead, contentDescription = null) },
                    text = { Text("Mark as Read") },
                    onClick = {
                        showContextMenu = false
                        onMarkRead()
                    },
                )
            }
        }
    }
}

@Composable
private fun EmptyChatsCard(
    hasSearch: Boolean,
    onCreateChannelClick: () -> Unit,
    onExploreClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(60.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Forum,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Text(
                text = if (hasSearch) "No matching conversations" else "Start your first conversation",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = if (hasSearch) {
                    "Try a different channel name or clear your search filter."
                } else {
                    "Create a real-time channel (with optional WebSocket relay) or discover public rooms and people."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!hasSearch) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onCreateChannelClick) {
                        Text("New Channel")
                    }
                    OutlinedButton(onClick = onExploreClick) {
                        Text("Discover")
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoverTabContent(
    currentUserId: String,
    publicRoomsState: UiState<List<ChatRoom>>,
    discoverableUsersState: UiState<List<PublicUserProfile>>,
    onJoinRoom: (String) -> Unit,
    onOpenRoom: (String) -> Unit,
    onStartDirectMessage: (PublicUserProfile) -> Unit,
    onStartUserCall: (PublicUserProfile, String) -> Unit,
    onOpenUserCommunicate: (PublicUserProfile) -> Unit,
    onShareMyLinkClick: () -> Unit,
    onOpenLinkClick: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Public Channels",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }

        when (publicRoomsState) {
            is UiState.Loading -> item {
                CircularProgressIndicator(modifier = Modifier.padding(16.dp))
            }
            is UiState.Error -> item {
                ErrorStateBanner(message = publicRoomsState.message)
            }
            is UiState.Success -> {
                if (publicRoomsState.data.isEmpty()) {
                    item {
                        Text(
                            text = "No public channels yet. Tap + to launch the first one!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(publicRoomsState.data, key = { "pub_${it.id}" }) { room ->
                        val isMember = currentUserId in room.memberUids
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Public,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(room.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = room.description.ifBlank { "${room.memberUids.size} members" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (isMember) {
                                    OutlinedButton(onClick = { onOpenRoom(room.id) }) {
                                        Text("Open")
                                    }
                                } else {
                                    Button(onClick = { onJoinRoom(room.id) }) {
                                        Text("Join")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "People on Chatting Bot",
                    style = MaterialTheme.typography.titleLarge,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenLinkClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("discover_open_link_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_open_link))
                    }
                    FilledTonalButton(
                        onClick = onShareMyLinkClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("discover_share_link_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Invite")
                    }
                }
            }
        }

        when (discoverableUsersState) {
            is UiState.Loading -> item {
                CircularProgressIndicator(modifier = Modifier.padding(16.dp))
            }
            is UiState.Error -> item {
                ErrorStateBanner(message = discoverableUsersState.message)
            }
            is UiState.Success -> {
                if (discoverableUsersState.data.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "No other discoverable members yet. Share your link to invite a friend!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(onClick = onShareMyLinkClick) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.action_share_my_link))
                                }
                            }
                        }
                    }
                } else {
                    items(discoverableUsersState.data, key = { "usr_${it.userId}" }) { user ->
                        Card(
                            onClick = { onOpenUserCommunicate(user) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                UserAvatar(
                                    displayName = user.displayName,
                                    avatarColorHex = user.avatarColorHex,
                                    size = 46.dp,
                                    status = user.status,
                                    photoUrl = user.photoUrl,
                                    avatarBase64 = user.avatarBase64,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "@${user.handle} · ${user.status}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    if (user.bio.isNotBlank()) {
                                        Text(
                                            text = user.bio,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    FilledTonalIconButton(
                                        onClick = { onStartUserCall(user, "video") },
                                        modifier = Modifier.testTag("video_call_user_${user.userId}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Videocam,
                                            contentDescription = stringResource(R.string.cd_video_call),
                                        )
                                    }
                                    FilledTonalIconButton(
                                        onClick = { onStartUserCall(user, "audio") },
                                        modifier = Modifier.testTag("voice_call_user_${user.userId}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Call,
                                            contentDescription = stringResource(R.string.cd_voice_call),
                                        )
                                    }
                                    Button(
                                        onClick = { onStartDirectMessage(user) },
                                        modifier = Modifier.testTag("dm_user_${user.userId}"),
                                    ) {
                                        Text("Message")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileTabContent(
    profile: UserProfile,
    isSaving: Boolean,
    simState: SimNetworkState,
    themeMode: AppThemeMode,
    tonePreferences: TonePreferences,
    onStatusChange: (AvailabilityStatus) -> Unit,
    onVerifyPhoneClick: () -> Unit,
    onUpdatePrivacySettings: (discoverable: Boolean, showOnlineStatus: Boolean, readReceiptsEnabled: Boolean) -> Unit,
    onOpenBlockedContacts: () -> Unit,
    onEditProfileClick: () -> Unit,
    onShareMyLinkClick: () -> Unit,
    onOpenSimOptimizer: () -> Unit,
    onOpenApkShare: () -> Unit,
    onOpenCallHistory: () -> Unit,
    onOpenAudioDiagnostics: () -> Unit,
    onOpenToneSettings: () -> Unit,
    onPreviewCallTone: () -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSignOutClick: () -> Unit,
) {
    val context = LocalContext.current
    val apkInfo = remember(context) { AppShareHelper.getApkInfo(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Profile Header Card with Mint-Sky gradient strip
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary,
                                )
                            )
                        ),
                )
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        UserAvatar(
                            displayName = profile.displayName,
                            avatarColorHex = profile.avatarColorHex,
                            size = 72.dp,
                            status = profile.status,
                            photoUrl = profile.photoUrl,
                            avatarBase64 = profile.avatarBase64,
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                text = "@${profile.handle}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(statusColor(profile.status)),
                                )
                                Text(
                                    text = profile.status,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (profile.bio.isNotBlank()) {
                        Text(
                            text = profile.bio,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    if (profile.email.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "Private account email: ${profile.email}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = if (profile.phoneVerified) Icons.Default.CheckCircle else Icons.Default.Phone,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (profile.phoneVerified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = if (profile.phoneNumber.isNotBlank()) {
                                        "${profile.phoneNumber} · ${if (profile.phoneVerified) "OTP Verified" else "Unverified"}"
                                    } else {
                                        "No phone number linked"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!profile.phoneVerified) {
                                TextButton(
                                    onClick = onVerifyPhoneClick,
                                    modifier = Modifier.testTag("profile_verify_phone_button"),
                                ) {
                                    Text(if (profile.phoneNumber.isBlank()) "Add Phone" else "Verify OTP")
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onEditProfileClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("edit_profile_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.cd_edit_profile),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Profile", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        FilledTonalButton(
                            onClick = onShareMyLinkClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_share_link_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = stringResource(R.string.cd_share_link),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Link", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // SIM Mobile Internet Optimizer Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CellTower,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text("SIM Internet & Calls", style = MaterialTheme.typography.titleMedium)
                    }
                    SimSignalPill(simState = simState, onClick = onOpenSimOptimizer)
                }
                Text(
                    text = "${simState.carrierName} · Download ${SimNetworkManager.formatSpeed(simState.downstreamKbps)} · ${
                        if (simState.preferSimInternet) "SIM route preferred" else "Auto network"
                    }",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = onOpenSimOptimizer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_sim_optimizer_button"),
                    ) {
                        Text("Optimize SIM Signal")
                    }
                    OutlinedButton(
                        onClick = onOpenCallHistory,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("profile_call_history_button"),
                    ) {
                        Icon(Icons.Default.History, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Calls")
                    }
                }
                OutlinedButton(
                    onClick = onOpenAudioDiagnostics,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_audio_diag_button"),
                ) {
                    Icon(Icons.Default.GraphicEq, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Test Mic Clarity, Receiver & Speaker")
                }
            }
        }

        // APK Download & Share Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Android,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Text("Download & Share Chatting Bot APK", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "${apkInfo.fileName} (${apkInfo.formattedSize}) — Save the app installer or share it directly with friends.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onOpenApkShare,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_apk_share_button"),
                ) {
                    Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Download or Share APK")
                }
            }
        }

        // Call Ringtone & Message Tone Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.RingVolume,
                        contentDescription = stringResource(R.string.cd_tone_settings),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text("Call Ringtone & Message Tone", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "Call: ${tonePreferences.callRingtoneTitle} · Message: ${tonePreferences.messageToneTitle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = onOpenToneSettings,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_tone_settings_button"),
                    ) {
                        Text("Set Ringtone & Tone")
                    }
                    OutlinedButton(
                        onClick = onPreviewCallTone,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("profile_tone_test_button"),
                    ) {
                        Text("Test")
                    }
                }
            }
        }

        // App Theme Picker
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text("App Theme", style = MaterialTheme.typography.titleMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        // Quick Availability Status Selector
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Quick Availability", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AvailabilityStatus.entries.forEach { option ->
                        FilterChip(
                            selected = profile.status == option.label,
                            enabled = !isSaving,
                            onClick = { onStatusChange(option) },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("profile_status_${option.label.lowercase()}"),
                        )
                    }
                }
            }
        }

        // Privacy & Security Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(stringResource(R.string.privacy_settings_title), style = MaterialTheme.typography.titleMedium)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Directory Visibility", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Show your @handle and status in Discover so others can start a DM.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = profile.discoverable,
                        enabled = !isSaving,
                        onCheckedChange = { next ->
                            onUpdatePrivacySettings(next, profile.showOnlineStatus, profile.readReceiptsEnabled)
                        },
                        modifier = Modifier.testTag("profile_discoverable_switch"),
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show Online Status", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Share live online presence dot with contacts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = profile.showOnlineStatus,
                        enabled = !isSaving,
                        onCheckedChange = { next ->
                            onUpdatePrivacySettings(profile.discoverable, next, profile.readReceiptsEnabled)
                        },
                        modifier = Modifier.testTag("privacy_show_online_switch"),
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Read Receipts", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Send blue ticks when you read messages.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = profile.readReceiptsEnabled,
                        enabled = !isSaving,
                        onCheckedChange = { next ->
                            onUpdatePrivacySettings(profile.discoverable, profile.showOnlineStatus, next)
                        },
                        modifier = Modifier.testTag("privacy_read_receipts_switch"),
                    )
                }

                OutlinedButton(
                    onClick = onOpenBlockedContacts,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_blocked_contacts_button"),
                ) {
                    Icon(Icons.Default.Block, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Blocked Contacts (${profile.blockedUids.size})")
                }
            }
        }

        OutlinedButton(
            onClick = onSignOutClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("sign_out_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error,
            ),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.action_sign_out))
        }
    }
}

@Composable
private fun ErrorStateBanner(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    isSaving: Boolean,
    onEncodeAvatar: (Uri, (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        displayName: String,
        handle: String,
        bio: String,
        status: AvailabilityStatus,
        avatarColorHex: String,
        discoverable: Boolean,
        avatarBase64: String?,
        phoneNumber: String?,
        phoneVerified: Boolean?,
    ) -> Unit,
) {
    var displayName by remember { mutableStateOf(profile.displayName) }
    var handle by remember { mutableStateOf(profile.handle) }
    var phoneNumber by remember { mutableStateOf(profile.phoneNumber) }
    var bio by remember { mutableStateOf(profile.bio) }
    var status by remember { mutableStateOf(AvailabilityStatus.fromLabel(profile.status)) }
    var colorHex by remember { mutableStateOf(profile.avatarColorHex) }
    var avatarBase64 by remember { mutableStateOf(profile.avatarBase64) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val pickAvatarLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onEncodeAvatar(uri) { encoded ->
                avatarBase64 = encoded
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    UserAvatar(
                        displayName = displayName.ifBlank { "?" },
                        avatarColorHex = colorHex,
                        size = 56.dp,
                        status = status.label,
                        photoUrl = profile.photoUrl,
                        avatarBase64 = avatarBase64,
                    )
                    OutlinedButton(
                        onClick = {
                            pickAvatarLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("edit_profile_photo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = stringResource(R.string.cd_change_profile_photo),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (avatarBase64 == null) "Upload Photo" else "Change Photo")
                    }
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 50) displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_name_input"),
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { input ->
                        val cleaned = input.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }
                        if (cleaned.length <= 24) handle = cleaned
                    },
                    label = { Text("Username Handle") },
                    prefix = { Text("@") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { if (it.length <= 24) phoneNumber = it },
                    label = { Text("Phone Number (private)") },
                    placeholder = { Text("+1 555 234 5678") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_phone_input"),
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 160) bio = it },
                    label = { Text("Bio") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AvatarPalette.forEach { hex ->
                        val isSelected = colorHex == hex
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else Modifier
                                )
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    val cleanName = displayName.trim()
                    val cleanHandle = handle.trim().lowercase()
                    val cleanPhone = ContactIntentHelper.sanitizePhoneNumber(phoneNumber)
                    val stillVerified = profile.phoneVerified && cleanPhone == ContactIntentHelper.sanitizePhoneNumber(profile.phoneNumber) && cleanPhone.isNotBlank()
                    when {
                        cleanName.isEmpty() -> errorText = "Display name is required."
                        cleanHandle.length < 3 -> errorText = "Handle must be at least 3 characters."
                        else -> onSave(
                            cleanName,
                            cleanHandle,
                            bio.trim(),
                            status,
                            colorHex,
                            profile.discoverable,
                            avatarBase64,
                            cleanPhone,
                            stillVerified,
                        )
                    }
                },
                modifier = Modifier.testTag("save_profile_dialog_button"),
            ) {
                Text(stringResource(R.string.action_save_profile))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
