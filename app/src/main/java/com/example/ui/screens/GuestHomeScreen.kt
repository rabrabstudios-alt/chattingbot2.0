package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RingVolume
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.InstagramApiClient
import com.example.data.SimNetworkManager
import com.example.data.SimNetworkState
import com.example.data.TonePreferences
import com.example.data.TonePreset
import com.example.data.onGoogleSignInClicked
import com.example.model.UserProfile
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import com.example.ui.components.AppApkShareDialog
import com.example.ui.components.CallAudioDiagnosticsDialog
import com.example.ui.components.ChatterBrandLogo
import com.example.ui.components.SimNetworkOptimizerDialog
import com.example.ui.components.SimSignalPill
import com.example.ui.components.ToneSettingsDialog
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LuxuryGoldSoft
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuestHomeScreen(
    simState: SimNetworkState,
    themeMode: AppThemeMode,
    tonePreferences: TonePreferences,
    onOpenAiAssistant: () -> Unit,
    onTogglePreferSim: (Boolean) -> Unit,
    onToggleSimDataSaver: (Boolean) -> Unit,
    onTestSimLatency: () -> Unit,
    onRefreshSimState: () -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSelectCallTonePreset: (TonePreset) -> Unit,
    onPickCallToneUri: (Uri?) -> Unit,
    onPreviewCallTone: () -> Unit,
    onSelectMessageTonePreset: (TonePreset) -> Unit,
    onPickMessageToneUri: (Uri?) -> Unit,
    onPreviewMessageTone: () -> Unit,
    onToggleVibrateOnCall: (Boolean) -> Unit,
    onToggleVibrateOnMessage: (Boolean) -> Unit,
    onToggleNotifyMessages: (Boolean) -> Unit = {},
    onToggleNotifyGroups: (Boolean) -> Unit = {},
    onToggleShowPreview: (Boolean) -> Unit = {},
    onSelectDefaultWallpaper: (String) -> Unit = {},
    onGoogleUpgradeSuccess: () -> Unit,
    onExitGuestMode: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    var isUpgrading by remember { mutableStateOf(false) }
    var showSimDialog by remember { mutableStateOf(false) }
    var showToneDialog by remember { mutableStateOf(false) }
    var showApkShareDialog by remember { mutableStateOf(false) }
    var showPublicReelDialog by remember { mutableStateOf(false) }
    var showAudioDiagDialog by remember { mutableStateOf(false) }

    val guestProfile = remember {
        UserProfile(
            userId = "guest_local",
            displayName = "Guest User",
            handle = "guest",
            bio = "Offline Guest Session",
            status = "Online",
            avatarColorHex = "#0FA968",
        )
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
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${stringResource(R.string.guest_mode_label)} · Instant AI Access",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onExitGuestMode,
                        modifier = Modifier.testTag("guest_exit_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Back to Welcome Screen",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Luxury Silk Emerald & Champagne Gold Gemini AI Hero Card
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                                    MaterialTheme.colorScheme.secondaryContainer,
                                )
                            )
                        )
                        .border(
                            1.2.dp,
                            Brush.linearGradient(
                                listOf(
                                    LuxuryGoldSoft.copy(alpha = 0.78f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                )
                            ),
                            RoundedCornerShape(26.dp),
                        )
                        .clickable(onClick = onOpenAiAssistant)
                        .testTag("guest_open_ai_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "Guest AI Studio",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Text(
                                            text = "1,100+ Tools",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "No signup required. Ask Gemini AI anything, analyze photos, or test call clarity.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                        Button(
                            onClick = onOpenAiAssistant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("guest_open_ai_button"),
                        ) {
                            Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Chatting Bot AI")
                        }
                    }
                }

                // 1-Tap Google Upgrade Banner
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Unlock Live Multi-Phone Voice & Video Calls",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Connect your Google account in 1 tap to call contacts in HD, send Statuses, and sync group chats across devices.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            enabled = !isUpgrading,
                            onClick = {
                                isUpgrading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isUpgrading = false
                                        onGoogleUpgradeSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isUpgrading = false
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    scope = scope,
                                    onAuthCancelled = { isUpgrading = false },
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("guest_upgrade_google_button"),
                        ) {
                            Text(if (isUpgrading) "Connecting Google..." else "Connect Google Account")
                        }
                    }
                }

                // SIM Signal & HD Call Optimizer Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                                Icon(Icons.Default.CellTower, null, tint = MaterialTheme.colorScheme.primary)
                                Text("SIM Signal & Call Quality", style = MaterialTheme.typography.titleMedium)
                            }
                            SimSignalPill(simState = simState, onClick = { showSimDialog = true })
                        }
                        Text(
                            text = "${simState.carrierName} · ${SimNetworkManager.formatSpeed(simState.downstreamKbps)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilledTonalButton(
                            onClick = { showSimDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Text("Configure SIM Data & Ping Test")
                        }
                    }
                }

                // Instagram Public Reel Opener & Local Tools
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Quick Guest Tools", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(
                                onClick = { showPublicReelDialog = true },
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("guest_instagram_reel_button"),
                            ) {
                                Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Reel Link", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = { showToneDialog = true },
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("guest_tones_button"),
                            ) {
                                Icon(Icons.Default.RingVolume, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ringtones", maxLines = 1)
                            }
                        }
                        FilledTonalButton(
                            onClick = { showAudioDiagDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("guest_audio_diag_button"),
                        ) {
                            Icon(Icons.Default.GraphicEq, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Mic, Receiver & Speaker Check")
                        }
                        OutlinedButton(
                            onClick = { showApkShareDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("guest_apk_share_button"),
                        ) {
                            Icon(Icons.Default.Android, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Download & Share Public APK")
                        }
                    }
                }

                // Theme Switcher
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.Palette, null, tint = MaterialTheme.colorScheme.secondary)
                            Text("App Theme", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showSimDialog) {
        SimNetworkOptimizerDialog(
            simState = simState,
            onTogglePreferSim = onTogglePreferSim,
            onToggleDataSaver = onToggleSimDataSaver,
            onTestLatency = onTestSimLatency,
            onRefresh = onRefreshSimState,
            onDismiss = { showSimDialog = false },
        )
    }

    if (showToneDialog) {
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
            onToggleShowPreview = onToggleShowPreview,
            onSelectDefaultWallpaper = onSelectDefaultWallpaper,
            onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            onDismiss = { showToneDialog = false },
        )
    }

    if (showApkShareDialog) {
        AppApkShareDialog(
            myProfile = guestProfile,
            onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            onDismiss = { showApkShareDialog = false },
        )
    }

    if (showAudioDiagDialog) {
        CallAudioDiagnosticsDialog(
            onDismiss = { showAudioDiagDialog = false },
        )
    }

    if (showPublicReelDialog) {
        var reelUrl by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPublicReelDialog = false },
            icon = { Icon(Icons.Default.Link, null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Open Public Instagram Reel") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Paste any public Instagram Reel URL or username to open it right away, or connect Google to import Reels into the shared feed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = reelUrl,
                        onValueChange = { reelUrl = it },
                        label = { Text("Instagram Reel Link or @username") },
                        placeholder = { Text("https://www.instagram.com/reel/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = reelUrl.isNotBlank(),
                    onClick = {
                        val trimmed = reelUrl.trim()
                        val res = if (trimmed.startsWith("https://")) {
                            InstagramApiClient.openInstagramUrl(context, trimmed)
                        } else {
                            InstagramApiClient.openInstagramProfile(context, trimmed)
                        }
                        res.onSuccess { showPublicReelDialog = false }
                            .onFailure { err ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Unable to open Instagram link.")
                                }
                            }
                    },
                ) {
                    Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPublicReelDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}
