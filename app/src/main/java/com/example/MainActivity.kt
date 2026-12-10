package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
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
import com.example.data.InstagramApiClient
import com.example.data.SimNetworkManager
import com.example.data.SoundAndToneManager
import com.example.data.WebSocketChatClient
import com.example.data.attemptAutoSignIn
import com.example.data.signOutUser
import com.example.model.PublicUserProfile
import com.example.model.UiState
import com.example.ui.components.CallSessionOverlay
import com.example.ui.components.SimNetworkOptimizerDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileOnboardingScreen
import com.example.ui.theme.ChatterTheme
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

@Composable
fun ChatterApp(
    simNetworkManager: SimNetworkManager? = null,
    pendingDeepLinkUri: StateFlow<Uri?> = MutableStateFlow(null),
    onConsumeDeepLink: () -> Unit = {},
) {
    val context = LocalContext.current
    val resolvedSimManager = simNetworkManager ?: remember(context) { SimNetworkManager(context) }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var isCheckingAutoSignIn by remember { mutableStateOf(Firebase.auth.currentUser == null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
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
            user == null -> {
                AuthScreen(
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser },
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
                        pendingDeepLinkUri = pendingDeepLinkUri,
                        onConsumeDeepLink = onConsumeDeepLink,
                        onSignOut = {
                            signOutUser(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = { currentUser = null },
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedChatterFlow(
    currentUserId: String,
    defaultDisplayName: String,
    defaultEmail: String,
    defaultPhotoUrl: String?,
    simNetworkManager: SimNetworkManager,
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
    val useFrontCamera by mainViewModel.useFrontCamera.collectAsStateWithLifecycle()
    val localAudioLevel by mainViewModel.localAudioLevel.collectAsStateWithLifecycle()
    val remoteAudioLevel by mainViewModel.remoteAudioLevel.collectAsStateWithLifecycle()
    val remoteVideoBitmap by mainViewModel.remoteVideoBitmap.collectAsStateWithLifecycle()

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
                    onCompleteOnboarding = { displayName, handle, bio, status, colorHex, discoverable ->
                        mainViewModel.saveProfile(
                            displayName = displayName,
                            handle = handle,
                            bio = bio,
                            status = status,
                            avatarColorHex = colorHex,
                            discoverable = discoverable,
                            photoUrl = defaultPhotoUrl,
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
                            onUpdateProfile = { name, handle, bio, status, colorHex, discoverable ->
                                mainViewModel.saveProfile(
                                    displayName = name,
                                    handle = handle,
                                    bio = bio,
                                    status = status,
                                    avatarColorHex = colorHex,
                                    discoverable = discoverable,
                                    photoUrl = profile.photoUrl,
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
                        useFrontCamera = useFrontCamera,
                        localAudioLevel = localAudioLevel,
                        remoteAudioLevel = remoteAudioLevel,
                        remoteVideoBitmap = remoteVideoBitmap,
                        onAnswer = { mainViewModel.answerCall(call) },
                        onEndOrDecline = { mainViewModel.endCall(call) },
                        onToggleVideo = { mainViewModel.toggleCallVideo(call) },
                        onToggleMute = { mainViewModel.toggleCallMute(call) },
                        onToggleSpeakerphone = mainViewModel::toggleSpeakerphone,
                        onToggleCameraFacing = mainViewModel::toggleCameraFacing,
                        onCameraFrame = mainViewModel::onLocalCameraFrame,
                        onMicPermissionGranted = mainViewModel::onCallMicPermissionGranted,
                    )
                }
            }
        }
    }
}
