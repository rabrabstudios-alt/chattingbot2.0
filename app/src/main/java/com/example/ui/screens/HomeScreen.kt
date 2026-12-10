package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RingVolume
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppShareHelper
import com.example.data.ShareLinkHelper
import com.example.data.SimNetworkManager
import com.example.data.SimNetworkState
import com.example.data.TonePreferences
import com.example.data.TonePreset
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
import com.example.ui.components.AppApkShareDialog
import com.example.ui.components.CallHistoryDialog
import com.example.ui.components.CommunicatePersonDialog
import com.example.ui.components.CreateStatusDialog
import com.example.ui.components.OpenSharedLinkDialog
import com.example.ui.components.ShareLinkDialog
import com.example.ui.components.SimNetworkOptimizerDialog
import com.example.ui.components.SimSignalPill
import com.example.ui.components.StatusStoriesStrip
import com.example.ui.components.StatusViewerDialog
import com.example.ui.components.ToneSettingsDialog
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatTimestamp
import com.example.ui.components.parseHexColor
import com.example.ui.components.statusColor
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AvatarPalette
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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Chats, 1 = Reels, 2 = Contacts, 3 = Discover, 4 = Profile
    var showCreateChannelDialog by remember { mutableStateOf(false) }
    var showCreateStatusDialog by remember { mutableStateOf(false) }
    var viewingStatus by remember { mutableStateOf<StatusStory?>(null) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showShareMyLinkDialog by remember { mutableStateOf(false) }
    var showOpenLinkDialog by remember { mutableStateOf(false) }
    var showSimOptimizerDialog by remember { mutableStateOf(false) }
    var showApkShareDialog by remember { mutableStateOf(false) }
    var showCallHistoryDialog by remember { mutableStateOf(false) }
    var showToneSettingsDialog by remember { mutableStateOf(false) }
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

        Scaffold(
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = when (selectedTab) {
                                    0 -> stringResource(R.string.app_name)
                                    1 -> stringResource(R.string.nav_reels)
                                    2 -> stringResource(R.string.nav_contacts)
                                    3 -> stringResource(R.string.nav_discover)
                                    else -> stringResource(R.string.nav_profile)
                                },
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                text = "@${myProfile.handle} · ${myProfile.status}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    actions = {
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
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .minimumInteractiveComponentSize()
                                .clickable { selectedTab = 4 }
                                .testTag("header_avatar_button"),
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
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
            },
            floatingActionButton = {
                if (selectedTab == 0 || selectedTab == 3) {
                    FloatingActionButton(
                        onClick = { showCreateChannelDialog = true },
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
                        0 -> ChatsTabContent(
                            myProfile = myProfile,
                            myRoomsState = myRoomsState,
                            statuses = statusesList,
                            simState = simState,
                            searchQuery = searchQuery,
                            onSearchQueryChange = { searchQuery = it },
                            onOpenRoom = onOpenRoom,
                            onCreateChannelClick = { showCreateChannelDialog = true },
                            onExploreClick = { selectedTab = 3 },
                            onAddStatusClick = { showCreateStatusDialog = true },
                            onOpenStatus = { story -> viewingStatus = story },
                            onOpenSimOptimizer = { showSimOptimizerDialog = true },
                            onOpenApkShare = { showApkShareDialog = true },
                        )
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
                            onOpenRoom = onOpenRoom,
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
                                )
                            },
                            onDiscoverableChange = { next ->
                                onUpdateProfile(
                                    myProfile.displayName,
                                    myProfile.handle,
                                    myProfile.bio,
                                    AvailabilityStatus.fromLabel(myProfile.status),
                                    myProfile.avatarColorHex,
                                    next,
                                )
                            },
                            onEditProfileClick = { showEditProfileDialog = true },
                            onShareMyLinkClick = { showShareMyLinkDialog = true },
                            onOpenSimOptimizer = { showSimOptimizerDialog = true },
                            onOpenApkShare = { showApkShareDialog = true },
                            onOpenCallHistory = { showCallHistoryDialog = true },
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

    if (showCreateChannelDialog) {
        CreateChannelDialog(
            onDismiss = { showCreateChannelDialog = false },
            onCreate = { title, desc, visibility, wsUrl ->
                showCreateChannelDialog = false
                onCreateChannel(title, desc, visibility, wsUrl)
            },
        )
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            profile = myProfile,
            isSaving = isSavingProfile,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, handle, bio, status, color, discoverable ->
                showEditProfileDialog = false
                onUpdateProfile(name, handle, bio, status, color, discoverable)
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
            subtitle = "Share this link with another person so they can open Chatbot to chat, call, or message @${myProfile.handle}.",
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
                    onUpdateProfile(
                        myProfile.displayName,
                        myProfile.handle,
                        myProfile.bio,
                        AvailabilityStatus.fromLabel(myProfile.status),
                        myProfile.avatarColorHex,
                        true,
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
            onShowMessage = onShowMessage,
            onDismiss = { showToneSettingsDialog = false },
        )
    }
}

@Composable
private fun ChatsTabContent(
    myProfile: UserProfile,
    myRoomsState: UiState<List<ChatRoom>>,
    statuses: List<StatusStory>,
    simState: SimNetworkState,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onOpenRoom: (String) -> Unit,
    onCreateChannelClick: () -> Unit,
    onExploreClick: () -> Unit,
    onAddStatusClick: () -> Unit,
    onOpenStatus: (StatusStory) -> Unit,
    onOpenSimOptimizer: () -> Unit,
    onOpenApkShare: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(horizontal = 16.dp),
    ) {
        // Light Green + Light Blue SIM Connection & APK Quick Strip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                FilledTonalButton(
                    onClick = onOpenApkShare,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("chats_banner_apk_button"),
                ) {
                    Icon(Icons.Default.Download, null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("APK", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search channels & DMs...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .testTag("search_rooms_input"),
        )

        StatusStoriesStrip(
            myProfile = myProfile,
            statuses = statuses,
            currentUserId = myProfile.userId,
            onAddStatusClick = onAddStatusClick,
            onOpenStatus = onOpenStatus,
            modifier = Modifier.padding(bottom = 8.dp),
        )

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
                val filtered = remember(myRoomsState.data, searchQuery) {
                    if (searchQuery.isBlank()) myRoomsState.data
                    else myRoomsState.data.filter {
                        it.title.contains(searchQuery, ignoreCase = true) ||
                            it.lastMessageText.contains(searchQuery, ignoreCase = true)
                    }
                }
                if (filtered.isEmpty()) {
                    EmptyChatsCard(
                        hasSearch = searchQuery.isNotBlank(),
                        onCreateChannelClick = onCreateChannelClick,
                        onExploreClick = onExploreClick,
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 6.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(filtered, key = { it.id }) { room ->
                            RoomRowCard(
                                room = room,
                                onClick = { onOpenRoom(room.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomRowCard(
    room: ChatRoom,
    onClick: () -> Unit,
) {
    val hasWebSocket = !room.wsEndpoint.isNullOrBlank()
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("room_card_${room.id}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                color = if (room.roomType == "direct") {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when {
                            room.roomType == "direct" -> Icons.Default.Person
                            room.visibility == "public" -> Icons.Default.Public
                            else -> Icons.Default.Lock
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

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        color = if (hasWebSocket) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = if (hasWebSocket) Icons.Default.Bolt else Icons.Default.CloudQueue,
                                contentDescription = null,
                                modifier = Modifier.size(11.dp),
                                tint = if (hasWebSocket) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            Text(
                                text = if (hasWebSocket) "WS" else "Live",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }

                val preview = if (room.lastMessageText.isNotBlank()) {
                    if (room.lastMessageSenderName.isNotBlank()) {
                        "${room.lastMessageSenderName}: ${room.lastMessageText}"
                    } else {
                        room.lastMessageText
                    }
                } else {
                    room.description.ifBlank { "No messages yet — say hello!" }
                }
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = formatTimestamp(room.lastMessageAt ?: room.updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "${room.memberUids.size} members",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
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
                    text = "People on Chatbot",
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

@Composable
private fun ProfileTabContent(
    profile: UserProfile,
    isSaving: Boolean,
    simState: SimNetworkState,
    themeMode: AppThemeMode,
    tonePreferences: TonePreferences,
    onStatusChange: (AvailabilityStatus) -> Unit,
    onDiscoverableChange: (Boolean) -> Unit,
    onEditProfileClick: () -> Unit,
    onShareMyLinkClick: () -> Unit,
    onOpenSimOptimizer: () -> Unit,
    onOpenApkShare: () -> Unit,
    onOpenCallHistory: () -> Unit,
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
                    Text("Download & Share Chatbot APK", style = MaterialTheme.typography.titleMedium)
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

        // Directory Visibility Toggle
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Directory Visibility", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Show your @handle and status in Discover so others can start a DM.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = profile.discoverable,
                    enabled = !isSaving,
                    onCheckedChange = onDiscoverableChange,
                    modifier = Modifier.testTag("profile_discoverable_switch"),
                )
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
private fun CreateChannelDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, description: String, visibility: String, wsEndpoint: String?) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isPublic by remember { mutableStateOf(true) }
    var wsEndpoint by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Chat Channel") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 60) title = it },
                    label = { Text("Channel Name") },
                    placeholder = { Text("e.g. Design Lounge") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_channel_title"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 160) description = it },
                    label = { Text("Topic / Description") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Public Channel", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (isPublic) "Anyone on Chatbot can discover & join" else "Private invite-only room",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = isPublic, onCheckedChange = { isPublic = it })
                }
                OutlinedTextField(
                    value = wsEndpoint,
                    onValueChange = { if (it.length <= 250) wsEndpoint = it },
                    label = { Text("WebSocket Relay URL (optional)") },
                    placeholder = { Text("wss://echo.websocket.org") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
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
                onClick = {
                    val trimmedTitle = title.trim()
                    val trimmedWs = wsEndpoint.trim()
                    when {
                        trimmedTitle.isEmpty() -> errorText = "Enter a channel name."
                        trimmedWs.isNotEmpty() && !trimmedWs.startsWith("ws://") && !trimmedWs.startsWith("wss://") -> {
                            errorText = "WebSocket URL must start with ws:// or wss://"
                        }
                        else -> {
                            onCreate(
                                trimmedTitle,
                                description.trim(),
                                if (isPublic) "public" else "private",
                                trimmedWs.ifBlank { null },
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("confirm_create_channel_button"),
            ) {
                Text("Create")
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
private fun EditProfileDialog(
    profile: UserProfile,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        displayName: String,
        handle: String,
        bio: String,
        status: AvailabilityStatus,
        avatarColorHex: String,
        discoverable: Boolean,
    ) -> Unit,
) {
    var displayName by remember { mutableStateOf(profile.displayName) }
    var handle by remember { mutableStateOf(profile.handle) }
    var bio by remember { mutableStateOf(profile.bio) }
    var status by remember { mutableStateOf(AvailabilityStatus.fromLabel(profile.status)) }
    var colorHex by remember { mutableStateOf(profile.avatarColorHex) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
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
                    when {
                        cleanName.isEmpty() -> errorText = "Display name is required."
                        cleanHandle.length < 3 -> errorText = "Handle must be at least 3 characters."
                        else -> onSave(cleanName, cleanHandle, bio.trim(), status, colorHex, profile.discoverable)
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
