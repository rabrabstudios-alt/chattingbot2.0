package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.CallMediaStreamManager
import com.example.data.ChatRepository
import com.example.data.GeminiAiService
import com.example.data.InstagramApiClient
import com.example.data.SimNetworkManager
import com.example.data.SoundAndToneManager
import com.example.data.WebSocketChatClient
import com.example.data.sql.StudioDatabase
import com.example.data.sql.StudioSqlRepository
import com.example.data.attemptAutoSignIn
import com.example.data.configureAppCheck
import com.example.data.onGoogleSignInClicked
import com.example.data.signOutUser
import com.example.model.PublicUserProfile
import com.example.model.UiState
import com.example.ui.components.CallSessionOverlay
import com.example.ui.components.SimNetworkOptimizerDialog
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.GuestHomeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileOnboardingScreen
import com.example.ui.theme.ChatterTheme
import com.example.ui.viewmodel.AiAssistantViewModel
import com.example.ui.viewmodel.ChatRoomViewModel
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val _pendingDeepLinkUri = MutableStateFlow<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        if (intent?.data != null) {
            _pendingDeepLinkUri.value = intent?.data
        }
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val simNetworkManager = remember(context) { SimNetworkManager(context) }
            DisposableEffect(simNetworkManager) {
                onDispose { simNetworkManager.release() }
            }
            val themeMode by simNetworkManager.themeMode.collectAsStateWithLifecycle()

            ChatterTheme(themeMode = themeMode) {
                ChatterApp(
                    simNetworkManager = simNetworkManager,
                    pendingDeepLinkUri = _pendingDeepLinkUri.asStateFlow(),
                    onConsumeDeepLink = { _pendingDeepLinkUri.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.data != null) {
            _pendingDeepLinkUri.value = intent.data
        }
    }
}

private const val ROUTE_HOME = "home"
private const val ROUTE_CHAT = "chat/{roomId}"
private const val ROUTE_AI_CHAT = "ai_chat"
private const val ROUTE_GUEST_HOME = "guest_home"
private const val ROUTE_GUEST_AI_CHAT = "guest_ai_chat"

@Composable
fun ChatterApp(
    simNetworkManager: SimNetworkManager? = null,
    pendingDeepLinkUri: StateFlow<Uri?> = MutableStateFlow(null),
    onConsumeDeepLink: () -> Unit = {},
) {
    val context = LocalContext.current
    val resolvedSimManager = simNetworkManager ?: remember(context) { SimNetworkManager(context) }
    val geminiAiService = remember { GeminiAiService() }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var isCheckingAutoSignIn by remember { mutableStateOf(Firebase.auth.currentUser == null) }
    var isGuestMode by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    isGuestMode = false
                    isCheckingAutoSignIn = false
                },
                onUnauthenticated = {
                    isCheckingAutoSignIn = false
                },
                scope = scope,
            )
        } else {
            isCheckingAutoSignIn = false
        }
    }

    val user = currentUser
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        when {
            isCheckingAutoSignIn -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            user == null && isGuestMode -> {
                GuestChatterFlow(
                    simNetworkManager = resolvedSimManager,
                    geminiAiService = geminiAiService,
                    credentialManager = credentialManager,
                    onGoogleUpgradeSuccess = {
                        currentUser = Firebase.auth.currentUser
                        isGuestMode = false
                    },
                    onExitGuestMode = { isGuestMode = false },
                )
            }
            user == null -> {
                AuthScreen(
                    onAuthSuccess = {
                        currentUser = Firebase.auth.currentUser
                        isGuestMode = false
                    },
                    onGuestContinue = { isGuestMode = true },
                )
            }
            else -> {
                val uid = user.uid
                key(uid) {
                    AuthenticatedChatterFlow(
                        currentUserId = uid,
                        defaultDisplayName = user.displayName.orEmpty(),
                        defaultEmail = user.email.orEmpty(),
                        defaultPhotoUrl = user.photoUrl?.toString(),
                        simNetworkManager = resolvedSimManager,
                        geminiAiService = geminiAiService,
                        pendingDeepLinkUri = pendingDeepLinkUri,
                        onConsumeDeepLink = onConsumeDeepLink,
                        onSignOut = {
                            signOutUser(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = {
                                    currentUser = null
                                    isGuestMode = false
                                },
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun GuestChatterFlow(
    simNetworkManager: SimNetworkManager,
    geminiAiService: GeminiAiService,
    credentialManager: CredentialManager,
    onGoogleUpgradeSuccess: () -> Unit,
    onExitGuestMode: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val soundAndToneManager = remember(context) { SoundAndToneManager(context) }
    DisposableEffect(soundAndToneManager) {
        onDispose { soundAndToneManager.release() }
    }

    val simState by simNetworkManager.state.collectAsStateWithLifecycle()
    val themeMode by simNetworkManager.themeMode.collectAsStateWithLifecycle()
    val tonePreferences by soundAndToneManager.preferences.collectAsStateWithLifecycle()
    var showGuestSimOptimizer by remember { mutableStateOf(false) }

    val sqlRepository = remember(context) {
        StudioSqlRepository(StudioDatabase.getInstance(context).studioDao())
    }
    val aiViewModel: AiAssistantViewModel = viewModel(
        key = "guest_ai",
        factory = viewModelFactory {
            initializer {
                AiAssistantViewModel(
                    geminiAiService = geminiAiService,
                    sqlRepository = sqlRepository,
                    sessionScope = "guest",
                )
            }
        },
    )

    NavHost(
        navController = navController,
        startDestination = ROUTE_GUEST_HOME,
    ) {
        composable(ROUTE_GUEST_HOME) {
            GuestHomeScreen(
                simState = simState,
                themeMode = themeMode,
                tonePreferences = tonePreferences,
                onOpenAiAssistant = { navController.navigate(ROUTE_GUEST_AI_CHAT) },
                onTogglePreferSim = simNetworkManager::setPreferSimInternet,
                onToggleSimDataSaver = simNetworkManager::setSimDataSaver,
                onTestSimLatency = {
                    scope.launch { simNetworkManager.runLatencyProbe() }
                },
                onRefreshSimState = simNetworkManager::refreshNetworkState,
                onSetThemeMode = simNetworkManager::setThemeMode,
                onSelectCallTonePreset = soundAndToneManager::setCallRingtonePreset,
                onPickCallToneUri = soundAndToneManager::setCustomCallRingtoneUri,
                onPreviewCallTone = soundAndToneManager::previewCallRingtone,
                onSelectMessageTonePreset = soundAndToneManager::setMessageTonePreset,
                onPickMessageToneUri = soundAndToneManager::setCustomMessageToneUri,
                onPreviewMessageTone = { soundAndToneManager.playMessageTone(forcePreview = true) },
                onToggleVibrateOnCall = soundAndToneManager::setVibrateOnCall,
                onToggleVibrateOnMessage = soundAndToneManager::setVibrateOnMessage,
                onToggleNotifyMessages = soundAndToneManager::setNotifyMessages,
                onToggleNotifyGroups = soundAndToneManager::setNotifyGroups,
                onToggleShowPreview = soundAndToneManager::setShowNotificationPreview,
                onSelectDefaultWallpaper = soundAndToneManager::setDefaultWallpaperId,
                onGoogleUpgradeSuccess = onGoogleUpgradeSuccess,
                onExitGuestMode = onExitGuestMode,
            )
        }
        composable(ROUTE_GUEST_AI_CHAT) {
            AiAssistantScreen(
                viewModel = aiViewModel,
                isGuestSession = true,
                simState = simState,
                onNavigateBack = { navController.popBackStack() },
                onOpenSimOptimizer = { showGuestSimOptimizer = true },
                onUpgradeFromGuest = {
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = onGoogleUpgradeSuccess,
                        onAuthError = { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        },
                        scope = scope,
                    )
                },
            )
        }
    }

    if (showGuestSimOptimizer) {
        SimNetworkOptimizerDialog(
            simState = simState,
            onTogglePreferSim = simNetworkManager::setPreferSimInternet,
            onToggleDataSaver = simNetworkManager::setSimDataSaver,
            onTestLatency = {
                scope.launch { simNetworkManager.runLatencyProbe() }
            },
            onRefresh = simNetworkManager::refreshNetworkState,
            onDismiss = { showGuestSimOptimizer = false },
        )
    }
}

@Composable
private fun AuthenticatedChatterFlow(
    currentUserId: String,
    defaultDisplayName: String,
    defaultEmail: String,
    defaultPhotoUrl: String?,
    simNetworkManager: SimNetworkManager,
    geminiAiService: GeminiAiService,
    pendingDeepLinkUri: StateFlow<Uri?>,
    onConsumeDeepLink: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember(context, currentUserId) {
        val databaseId = context.getString(R.string.firestore_database_id)
        ChatRepository(FirebaseFirestore.getInstance(databaseId))
    }
    val soundAndToneManager = remember(context) { SoundAndToneManager(context) }
    val sqlRepository = remember(context) {
        StudioSqlRepository(StudioDatabase.getInstance(context).studioDao())
    }
    val callMediaStreamManager = remember(context, currentUserId, repository, simNetworkManager) {
        CallMediaStreamManager(
            context = context,
            repository = repository,
            currentUserId = currentUserId,
            simNetworkManager = simNetworkManager,
        )
    }
    DisposableEffect(soundAndToneManager, callMediaStreamManager) {
        onDispose {
            soundAndToneManager.release()
            callMediaStreamManager.release()
        }
    }

    val mainViewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                MainViewModel(
                    repository = repository,
                    instagramClient = InstagramApiClient(app) { simNetworkManager.preferredSocketFactory() },
                    currentUserId = currentUserId,
                    simNetworkManager = simNetworkManager,
                    soundAndToneManager = soundAndToneManager,
                    callMediaStreamManager = callMediaStreamManager,
                    geminiAiService = geminiAiService,
                    sqlRepository = sqlRepository,
                )
            }
        },
    )

    val profileState by mainViewModel.myProfileState.collectAsStateWithLifecycle()
    val myRoomsState by mainViewModel.myRoomsState.collectAsStateWithLifecycle()
    val publicRoomsState by mainViewModel.publicRoomsState.collectAsStateWithLifecycle()
    val discoverableUsersState by mainViewModel.discoverableUsersState.collectAsStateWithLifecycle()
    val contactsState by mainViewModel.contactsState.collectAsStateWithLifecycle()
    val statusesState by mainViewModel.statusesState.collectAsStateWithLifecycle()
    val reelsState by mainViewModel.reelsState.collectAsStateWithLifecycle()
    val callsHistoryState by mainViewModel.callsHistoryState.collectAsStateWithLifecycle()
    val activeCall by mainViewModel.activeCall.collectAsStateWithLifecycle()
    val roomPrefsMap by mainViewModel.roomPrefsMap.collectAsStateWithLifecycle()
    val starredMessages by mainViewModel.starredMessages.collectAsStateWithLifecycle()
    val simState by simNetworkManager.state.collectAsStateWithLifecycle()
    val themeMode by simNetworkManager.themeMode.collectAsStateWithLifecycle()
    var showChatSimOptimizer by remember { mutableStateOf(false) }
    val isUploadingMedia by mainViewModel.isUploadingMedia.collectAsStateWithLifecycle()
    val igAccount by mainViewModel.igAccount.collectAsStateWithLifecycle()
    val igPosts by mainViewModel.igPosts.collectAsStateWithLifecycle()
    val igHasToken by mainViewModel.igHasToken.collectAsStateWithLifecycle()
    val igSavedHandle by mainViewModel.igSavedHandle.collectAsStateWithLifecycle()
    val igIsSyncing by mainViewModel.igIsSyncing.collectAsStateWithLifecycle()
    val igAutoUpdate by mainViewModel.igAutoUpdate.collectAsStateWithLifecycle()
    val igError by mainViewModel.igError.collectAsStateWithLifecycle()
    val igLastSyncedMillis by mainViewModel.igLastSyncedMillis.collectAsStateWithLifecycle()
    val resolvedPersonTarget by mainViewModel.resolvedPersonTarget.collectAsStateWithLifecycle()
    val isSavingProfile by mainViewModel.isSavingProfile.collectAsStateWithLifecycle()
    val actionMessage by mainViewModel.actionMessage.collectAsStateWithLifecycle()
    val tonePreferences by mainViewModel.tonePreferences.collectAsStateWithLifecycle()
    val isSpeakerOn by mainViewModel.isSpeakerOn.collectAsStateWithLifecycle()
    val voiceBoostEnabled by mainViewModel.voiceBoostEnabled.collectAsStateWithLifecycle()
    val activeAudioRouteLabel by mainViewModel.activeAudioRouteLabel.collectAsStateWithLifecycle()
    val useFrontCamera by mainViewModel.useFrontCamera.collectAsStateWithLifecycle()
    val localAudioLevel by mainViewModel.localAudioLevel.collectAsStateWithLifecycle()
    val remoteAudioLevel by mainViewModel.remoteAudioLevel.collectAsStateWithLifecycle()
    val txPacketCount by mainViewModel.txPacketCount.collectAsStateWithLifecycle()
    val rxPacketCount by mainViewModel.rxPacketCount.collectAsStateWithLifecycle()
    val remoteVideoBitmap by mainViewModel.remoteVideoBitmap.collectAsStateWithLifecycle()
    val callQualitySummary by mainViewModel.callQualitySummary.collectAsStateWithLifecycle()

    when (val state = profileState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = state.message, color = MaterialTheme.colorScheme.error)
            }
        }
        is UiState.Success -> {
            val profile = state.data
            if (profile == null || !profile.onboardingCompleted) {
                ProfileOnboardingScreen(
                    defaultDisplayName = defaultDisplayName,
                    defaultEmail = defaultEmail,
                    defaultPhotoUrl = defaultPhotoUrl,
                    isSaving = isSavingProfile,
                    errorMessage = actionMessage,
                    onCompleteOnboarding = { displayName, handle, bio, status, colorHex, discoverable, avatarBase64, phoneNumber, phoneVerified ->
                        mainViewModel.saveProfile(
                            displayName = displayName,
                            handle = handle,
                            bio = bio,
                            status = status,
                            avatarColorHex = colorHex,
                            discoverable = discoverable,
                            photoUrl = defaultPhotoUrl,
                            avatarBase64 = avatarBase64,
                            phoneNumber = phoneNumber,
                            phoneVerified = phoneVerified,
                        )
                    },
                    onSignOutClick = onSignOut,
                )
            } else {
                val navController = rememberNavController()
                val deepLinkUri by pendingDeepLinkUri.collectAsStateWithLifecycle()

                LaunchedEffect(deepLinkUri, profile.userId) {
                    val uri = deepLinkUri ?: return@LaunchedEffect
                    onConsumeDeepLink()
                    mainViewModel.openSharedLink(uri.toString(), profile) { roomId ->
                        navController.navigate("chat/$roomId")
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                ) {
                    composable(ROUTE_HOME) {
                        HomeScreen(
                            myProfile = profile,
                            myRoomsState = myRoomsState,
                            publicRoomsState = publicRoomsState,
                            discoverableUsersState = discoverableUsersState,
                            contactsState = contactsState,
                            statusesState = statusesState,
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
                            resolvedPersonTarget = resolvedPersonTarget,
                            isSavingProfile = isSavingProfile,
                            actionMessage = actionMessage,
                            onClearActionMessage = mainViewModel::clearActionMessage,
                            onShowMessage = mainViewModel::showActionMessage,
                            onOpenRoom = { roomId ->
                                navController.navigate("chat/$roomId")
                            },
                            onOpenSharedLink = { rawLink ->
                                mainViewModel.openSharedLink(rawLink, profile) { roomId ->
                                    navController.navigate("chat/$roomId")
                                }
                            },
                            onDismissResolvedPerson = mainViewModel::clearResolvedPersonTarget,
                            onOpenContactCommunicate = mainViewModel::openCommunicateForContact,
                            onOpenUserCommunicate = mainViewModel::openCommunicateForUser,
                            onSaveContact = mainViewModel::saveContact,
                            onDeleteContact = mainViewModel::deleteContact,
                            onCreateChannel = { title, desc, visibility, wsUrl ->
                                mainViewModel.createChannel(title, desc, visibility, wsUrl) { roomId ->
                                    navController.navigate("chat/$roomId")
                                }
                            },
                            onJoinPublicRoom = { roomId ->
                                mainViewModel.joinPublicRoom(roomId) {
                                    navController.navigate("chat/$roomId")
                                }
                            },
                            onStartDirectMessage = { peer ->
                                mainViewModel.openDirectMessage(profile, peer) { roomId ->
                                    navController.navigate("chat/$roomId")
                                }
                            },
                            onStartUserCall = { peer, callType ->
                                mainViewModel.startCall(profile, peer, callType)
                            },
                            onPostTextStatus = { caption, bgHex ->
                                mainViewModel.postTextStatus(profile, caption, bgHex)
                            },
                            onPostPhotoStatus = { uri, caption ->
                                mainViewModel.postPhotoStatus(context, profile, uri, caption)
                            },
                            onPostVideoStatus = { uri, caption ->
                                mainViewModel.postVideoStatus(context, profile, uri, caption)
                            },
                            onMarkStatusViewed = mainViewModel::markStatusViewed,
                            onDeleteStatus = mainViewModel::deleteStatus,
                            onToggleReelLike = mainViewModel::toggleReelLike,
                            onDeleteReel = mainViewModel::deleteReel,
                            onUploadVideoReel = { uri, caption, audioLabel ->
                                mainViewModel.publishVideoReel(context, profile, uri, caption, audioLabel)
                            },
                            onPublishUrlReel = { url, caption, audioLabel ->
                                mainViewModel.publishUrlReel(profile, url, caption, audioLabel)
                            },
                            onConnectInstagram = { token, handle, autoUpdate ->
                                mainViewModel.connectInstagram(token, handle, autoUpdate)
                            },
                            onSyncInstagramNow = { mainViewModel.syncInstagramNow() },
                            onToggleInstagramAutoUpdate = mainViewModel::setInstagramAutoUpdate,
                            onDisconnectInstagram = mainViewModel::disconnectInstagram,
                            onCrossPostToReel = { post ->
                                mainViewModel.crossPostInstagramToReel(profile, post)
                            },
                            onCrossPostToStatus = { post ->
                                mainViewModel.crossPostInstagramToStatus(profile, post)
                            },
                            onUpdateProfile = { name, handle, bio, status, colorHex, discoverable, avatarBase64, phoneNumber, phoneVerified ->
                                mainViewModel.saveProfile(
                                    displayName = name,
                                    handle = handle,
                                    bio = bio,
                                    status = status,
                                    avatarColorHex = colorHex,
                                    discoverable = discoverable,
                                    photoUrl = profile.photoUrl,
                                    avatarBase64 = avatarBase64,
                                    phoneNumber = phoneNumber,
                                    phoneVerified = phoneVerified,
                                )
                            },
                            onSignOutClick = onSignOut,
                            callsHistoryState = callsHistoryState,
                            simState = simState,
                            themeMode = themeMode,
                            onTogglePreferSim = simNetworkManager::setPreferSimInternet,
                            onToggleSimDataSaver = simNetworkManager::setSimDataSaver,
                            onTestSimLatency = {
                                scope.launch {
                                    simNetworkManager.runLatencyProbe()
                                }
                            },
                            onRefreshSimState = simNetworkManager::refreshNetworkState,
                            onSetThemeMode = simNetworkManager::setThemeMode,
                            onCallBackFromHistory = { session, callType ->
                                val isCaller = session.callerId == currentUserId
                                val peer = PublicUserProfile(
                                    userId = if (isCaller) session.calleeId else session.callerId,
                                    displayName = if (isCaller) session.calleeName else session.callerName,
                                    handle = if (isCaller) session.calleeHandle else session.callerHandle,
                                    avatarColorHex = if (isCaller) session.calleeAvatarColor else session.callerAvatarColor,
                                )
                                mainViewModel.startCall(profile, peer, callType, session.roomId)
                            },
                            tonePreferences = tonePreferences,
                            onSelectCallTonePreset = soundAndToneManager::setCallRingtonePreset,
                            onPickCallToneUri = soundAndToneManager::setCustomCallRingtoneUri,
                            onPreviewCallTone = soundAndToneManager::previewCallRingtone,
                            onSelectMessageTonePreset = soundAndToneManager::setMessageTonePreset,
                            onPickMessageToneUri = soundAndToneManager::setCustomMessageToneUri,
                            onPreviewMessageTone = { soundAndToneManager.playMessageTone(forcePreview = true) },
                            onToggleVibrateOnCall = soundAndToneManager::setVibrateOnCall,
                            onToggleVibrateOnMessage = soundAndToneManager::setVibrateOnMessage,
                            onToggleNotifyMessages = soundAndToneManager::setNotifyMessages,
                            onToggleNotifyGroups = soundAndToneManager::setNotifyGroups,
                            onToggleShowNotificationPreview = soundAndToneManager::setShowNotificationPreview,
                            onSelectDefaultWallpaper = mainViewModel::setDefaultWallpaper,
                            onOpenAiAssistant = { navController.navigate(ROUTE_AI_CHAT) },
                            onSuggestReelCaption = mainViewModel::suggestReelCaption,
                            roomPrefsMap = roomPrefsMap,
                            starredMessages = starredMessages,
                            onCreateGroupOrChannel = { title, desc, visibility, wsUrl, memberUids, avatarBase64 ->
                                mainViewModel.createChannel(
                                    title = title,
                                    description = desc,
                                    visibility = visibility,
                                    wsEndpoint = wsUrl,
                                    memberUids = memberUids,
                                    avatarBase64 = avatarBase64,
                                ) { roomId ->
                                    navController.navigate("chat/$roomId")
                                }
                            },
                            onEncodeProfileAvatar = { uri, onEncoded ->
                                mainViewModel.encodeProfileAvatar(context, uri, onEncoded)
                            },
                            onEncodeGroupAvatar = { uri, onEncoded ->
                                mainViewModel.encodeProfileAvatar(context, uri, onEncoded)
                            },
                            onVerifyPhone = { phone -> mainViewModel.verifyPhoneNumber(phone) },
                            onUpdatePrivacySettings = { discoverable, showOnline, readReceipts ->
                                mainViewModel.updatePrivacySettings(
                                    currentProfile = profile,
                                    discoverable = discoverable,
                                    showOnlineStatus = showOnline,
                                    readReceiptsEnabled = readReceipts,
                                )
                            },
                            onToggleBlockUser = mainViewModel::toggleBlockUser,
                            onToggleRoomPinned = mainViewModel::toggleRoomPinned,
                            onToggleRoomMuted = mainViewModel::toggleRoomMuted,
                            onToggleRoomArchived = mainViewModel::toggleRoomArchived,
                            onMarkRoomRead = mainViewModel::markRoomRead,
                            onRemoveStarredMessage = mainViewModel::removeStarredMessage,
                            onStartRoomCall = { room, callType ->
                                mainViewModel.startCallInRoom(profile, room, callType)
                            },
                            chatRoomViewModelProvider = { roomId ->
                                viewModel(
                                    key = "${currentUserId}_$roomId",
                                    factory = viewModelFactory {
                                        initializer {
                                            ChatRoomViewModel(
                                                repository = repository,
                                                webSocketClient = WebSocketChatClient {
                                                    simNetworkManager.preferredSocketFactory()
                                                },
                                                currentUserId = currentUserId,
                                                roomId = roomId,
                                                simNetworkManager = simNetworkManager,
                                                soundAndToneManager = soundAndToneManager,
                                                geminiAiService = geminiAiService,
                                                sqlRepository = sqlRepository,
                                            )
                                        }
                                    },
                                )
                            },
                        )
                    }

                    composable(ROUTE_AI_CHAT) {
                        val aiViewModel: AiAssistantViewModel = viewModel(
                            key = "${currentUserId}_ai",
                            factory = viewModelFactory {
                                initializer {
                                    AiAssistantViewModel(
                                        geminiAiService = geminiAiService,
                                        sqlRepository = sqlRepository,
                                        sessionScope = currentUserId,
                                    )
                                }
                            },
                        )
                        AiAssistantScreen(
                            viewModel = aiViewModel,
                            isGuestSession = false,
                            simState = simState,
                            onNavigateBack = { navController.popBackStack() },
                            onOpenSimOptimizer = { showChatSimOptimizer = true },
                        )
                    }

                    composable(
                        route = ROUTE_CHAT,
                        arguments = listOf(navArgument("roomId") { type = NavType.StringType }),
                    ) { backStackEntry ->
                        val roomId = backStackEntry.arguments?.getString("roomId").orEmpty()
                        val chatRoomViewModel: ChatRoomViewModel = viewModel(
                            key = "${currentUserId}_$roomId",
                            factory = viewModelFactory {
                                initializer {
                                    ChatRoomViewModel(
                                        repository = repository,
                                        webSocketClient = WebSocketChatClient {
                                            simNetworkManager.preferredSocketFactory()
                                        },
                                        currentUserId = currentUserId,
                                        roomId = roomId,
                                        simNetworkManager = simNetworkManager,
                                        soundAndToneManager = soundAndToneManager,
                                        geminiAiService = geminiAiService,
                                        sqlRepository = sqlRepository,
                                    )
                                }
                            },
                        )
                        ChatRoomScreen(
                            viewModel = chatRoomViewModel,
                            onNavigateBack = { navController.popBackStack() },
                            onStartRoomCall = { room, callType ->
                                mainViewModel.startCallInRoom(profile, room, callType)
                            },
                            simState = simState,
                            onOpenSimOptimizer = { showChatSimOptimizer = true },
                        )
                    }
                }

                if (showChatSimOptimizer) {
                    SimNetworkOptimizerDialog(
                        simState = simState,
                        onTogglePreferSim = simNetworkManager::setPreferSimInternet,
                        onToggleDataSaver = simNetworkManager::setSimDataSaver,
                        onTestLatency = {
                            scope.launch {
                                simNetworkManager.runLatencyProbe()
                            }
                        },
                        onRefresh = simNetworkManager::refreshNetworkState,
                        onDismiss = { showChatSimOptimizer = false },
                    )
                }

                activeCall?.let { call ->
                    CallSessionOverlay(
                        call = call,
                        currentUserId = currentUserId,
                        isSpeakerOn = isSpeakerOn,
                        voiceBoostEnabled = voiceBoostEnabled,
                        activeAudioRouteLabel = activeAudioRouteLabel,
                        useFrontCamera = useFrontCamera,
                        localAudioLevel = localAudioLevel,
                        remoteAudioLevel = remoteAudioLevel,
                        txPacketCount = txPacketCount,
                        rxPacketCount = rxPacketCount,
                        remoteVideoBitmap = remoteVideoBitmap,
                        callQualityLabel = callQualitySummary,
                        onAnswer = { mainViewModel.answerCall(call) },
                        onEndOrDecline = { mainViewModel.endCall(call) },
                        onToggleVideo = { mainViewModel.toggleCallVideo(call) },
                        onToggleMute = { mainViewModel.toggleCallMute(call) },
                        onToggleSpeakerphone = mainViewModel::toggleSpeakerphone,
                        onToggleVoiceBoost = mainViewModel::toggleVoiceBoost,
                        onToggleCameraFacing = mainViewModel::toggleCameraFacing,
                        onCameraFrame = mainViewModel::onLocalCameraFrame,
                        onMicPermissionGranted = mainViewModel::onCallMicPermissionGranted,
                    )
                }
            }
        }
    }
}
