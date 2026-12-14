package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.SimTransportType
import com.example.model.CallSession
import com.example.model.ChatMessage
import com.example.model.UserProfile
import kotlinx.coroutines.launch

@Composable
fun SimSignalBars(
    bars: Int,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        val heights = listOf(5.dp, 8.dp, 12.dp, 16.dp)
        heights.forEachIndexed { index, barHeight ->
            val filled = index < bars.coerceIn(0, 4)
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(if (filled) activeColor else inactiveColor),
            )
        }
    }
}

@Composable
fun SimSignalPill(
    simState: SimNetworkState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgBrush = when {
        !simState.isConnected -> Brush.horizontalGradient(
            listOf(
                MaterialTheme.colorScheme.errorContainer,
                MaterialTheme.colorScheme.errorContainer,
            )
        )
        simState.preferSimInternet || simState.transport == SimTransportType.SIM_CELLULAR -> Brush.horizontalGradient(
            listOf(
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.secondaryContainer,
            )
        )
        else -> Brush.horizontalGradient(
            listOf(
                MaterialTheme.colorScheme.secondaryContainer,
                MaterialTheme.colorScheme.tertiaryContainer,
            )
        )
    }

    val fgColor = if (!simState.isConnected) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bgBrush)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("sim_signal_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = if (simState.transport == SimTransportType.WIFI && !simState.preferSimInternet) {
                Icons.Default.Wifi
            } else {
                Icons.Default.CellTower
            },
            contentDescription = stringResource(R.string.cd_sim_network),
            tint = fgColor,
            modifier = Modifier.size(15.dp),
        )
        SimSignalBars(
            bars = simState.signalBars,
            activeColor = fgColor,
            inactiveColor = fgColor.copy(alpha = 0.28f),
        )
        Text(
            text = buildString {
                append(simState.networkTechLabel)
                if (simState.lastLatencyMs != null) {
                    append(" · ${simState.lastLatencyMs}ms")
                }
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SimNetworkOptimizerDialog(
    simState: SimNetworkState,
    onTogglePreferSim: (Boolean) -> Unit,
    onToggleDataSaver: (Boolean) -> Unit,
    onTestLatency: () -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.CellTower,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text("SIM Signal & Internet Optimizer") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Mint-to-Sky summary banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.secondaryContainer,
                                )
                            )
                        )
                        .padding(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = simState.carrierName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "${simState.networkTechLabel} · ${if (simState.simPresent) "SIM Ready" else "SIM Slot Empty/Inactive"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            if (simState.preferSimInternet) {
                                Text(
                                    text = if (simState.cellularRouteActive) {
                                        "SIM Cellular Route Active for Calls & Chat"
                                    } else {
                                        "Requesting cellular data route..."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            SimSignalBars(
                                bars = simState.signalBars,
                                activeColor = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "${simState.signalBars}/4 bars",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }

                // Live Throughput & Latency metrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MetricChipCard(
                        label = "Download",
                        value = SimNetworkManager.formatSpeed(simState.downstreamKbps),
                        modifier = Modifier.weight(1f),
                    )
                    MetricChipCard(
                        label = "Upload",
                        value = SimNetworkManager.formatSpeed(simState.upstreamKbps),
                        modifier = Modifier.weight(1f),
                    )
                    MetricChipCard(
                        label = "Ping",
                        value = simState.lastLatencyMs?.let { "${it} ms" } ?: "--",
                        modifier = Modifier.weight(1f),
                    )
                }

                // Controls
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Prefer SIM Internet", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Request cellular SIM route for voice/video calls, WebSockets & Instagram sync.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = simState.preferSimInternet,
                                onCheckedChange = onTogglePreferSim,
                                modifier = Modifier.testTag("prefer_sim_switch"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("SIM Data Saver", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Compresses shared photos (~50% less SIM data) while keeping calls & texts fast.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = simState.simDataSaverEnabled,
                                onCheckedChange = onToggleDataSaver,
                                modifier = Modifier.testTag("sim_data_saver_switch"),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = onTestLatency,
                        enabled = !simState.isTestingLatency,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("test_sim_latency_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        if (simState.isTestingLatency) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Testing...")
                        } else {
                            Icon(Icons.Default.Speed, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Ping", maxLines = 1)
                        }
                    }

                    OutlinedButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("refresh_sim_status_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Default.Refresh, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Refresh")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Done")
            }
        },
    )
}

@Composable
private fun MetricChipCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 1.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun AppApkShareDialog(
    myProfile: UserProfile,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val apkInfo = remember(context) { AppShareHelper.getApkInfo(context) }
    var isWorking by remember { mutableStateOf(false) }

    val saveApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive"),
    ) { uri ->
        if (uri != null) {
            isWorking = true
            scope.launch {
                val res = AppShareHelper.saveApkToUri(context, uri)
                isWorking = false
                res.onSuccess {
                    onShowMessage("Saved ${apkInfo.fileName} (${apkInfo.formattedSize})!")
                }.onFailure { err ->
                    onShowMessage(err.localizedMessage ?: "Failed to save APK file.")
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Android,
                contentDescription = stringResource(R.string.cd_share_apk),
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text("Download & Share Chatting Bot APK") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.secondaryContainer,
                                )
                            )
                        )
                        .padding(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = apkInfo.fileName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "Version ${apkInfo.versionName} (Build ${apkInfo.versionCode}) · ${apkInfo.formattedSize}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }

                Text(
                    text = "Save a copy of the Chatting Bot Android installer (.apk) directly to your Downloads folder or send the APK and invite link to friends.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Button(
                    enabled = !isWorking,
                    onClick = { saveApkLauncher.launch(apkInfo.fileName) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("download_apk_button"),
                ) {
                    if (isWorking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Download / Save APK File")
                }

                FilledTonalButton(
                    enabled = !isWorking,
                    onClick = {
                        isWorking = true
                        scope.launch {
                            val res = AppShareHelper.shareApkFile(context)
                            isWorking = false
                            res.onFailure { err ->
                                onShowMessage(err.localizedMessage ?: "Unable to share APK file.")
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("share_apk_file_button"),
                ) {
                    Icon(Icons.Default.Share, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share APK Package (.apk)")
                }

                OutlinedButton(
                    onClick = {
                        val inviteMsg = ShareLinkHelper.buildProfileShareMessage(myProfile)
                        ShareLinkHelper.shareText(
                            context = context,
                            chooserTitle = "Share Chatting Bot Invite Link",
                            text = inviteMsg,
                            subject = "Join me on Chatting Bot",
                        ).onFailure { err ->
                            onShowMessage(err.localizedMessage ?: "Unable to share link.")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("share_app_invite_link_button"),
                ) {
                    Icon(Icons.Default.Share, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share Chatting Bot Invite Link")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

@Composable
fun CallHistoryDialog(
    calls: List<CallSession>,
    currentUserId: String,
    onCallBack: (CallSession, String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.History,
                contentDescription = stringResource(R.string.cd_call_history),
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text("Recent Calls") },
        text = {
            if (calls.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "No recent voice or video calls yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Tap any person in Discover or a chat room header to start a call over SIM or Wi-Fi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(calls.take(25), key = { it.id }) { call ->
                        val isCaller = call.callerId == currentUserId
                        val peerName = if (isCaller) call.calleeName else call.callerName
                        val peerAvatarColor = if (isCaller) call.calleeAvatarColor else call.callerAvatarColor
                        val isVideo = call.callType == "video"

                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                UserAvatar(
                                    displayName = peerName,
                                    avatarColorHex = peerAvatarColor,
                                    size = 40.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = peerName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isCaller) Icons.AutoMirrored.Filled.CallMade else Icons.AutoMirrored.Filled.CallReceived,
                                            contentDescription = null,
                                            tint = if (call.status == "declined") {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                            modifier = Modifier.size(13.dp),
                                        )
                                        val durationSuffix = if (call.status == "ended" && call.durationSeconds > 0L) {
                                            val mins = call.durationSeconds / 60L
                                            val secs = call.durationSeconds % 60L
                                            val durStr = if (mins > 0L) "${mins}m ${secs}s" else "${secs}s"
                                            " ($durStr)"
                                        } else {
                                            ""
                                        }
                                        Text(
                                            text = "${if (isVideo) "Video" else "Voice"} · ${call.status}$durationSuffix · ${formatTimestamp(call.updatedAt ?: call.createdAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        onDismiss()
                                        onCallBack(call, "audio")
                                    },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = "Voice Call", modifier = Modifier.size(18.dp))
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        onDismiss()
                                        onCallBack(call, "video")
                                    },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(Icons.Default.Videocam, contentDescription = "Video Call", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

@Composable
fun CreatePollDialog(
    onCreatePoll: (question: String, options: List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var question by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Poll,
                contentDescription = stringResource(R.string.cd_create_poll),
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text("Create Live Poll") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = question,
                    onValueChange = {
                        if (it.length <= 200) {
                            question = it
                            errorMsg = null
                        }
                    },
                    label = { Text("Poll Question") },
                    placeholder = { Text("e.g. Call at 7 PM on SIM or Wi-Fi?") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("poll_question_input"),
                )

                options.forEachIndexed { index, value ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedTextField(
                            value = value,
                            onValueChange = { next ->
                                if (next.length <= 80) {
                                    options[index] = next
                                    errorMsg = null
                                }
                            },
                            label = { Text("Option ${index + 1}") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("poll_option_input_$index"),
                        )
                        if (options.size > 2) {
                            IconButton(
                                onClick = { options.removeAt(index) },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Remove option")
                            }
                        }
                    }
                }

                if (options.size < 6) {
                    OutlinedButton(
                        onClick = { options.add("") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Option")
                    }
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
                    val cleanQ = question.trim()
                    val cleanOpts = options.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                    when {
                        cleanQ.isEmpty() -> errorMsg = "Enter a poll question."
                        cleanOpts.size < 2 -> errorMsg = "Enter at least 2 unique options."
                        else -> onCreatePoll(cleanQ, cleanOpts)
                    }
                },
                modifier = Modifier.testTag("confirm_create_poll_button"),
            ) {
                Text("Send Poll")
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
fun PollMessageCard(
    message: ChatMessage,
    currentUserId: String,
    isMine: Boolean,
    onVote: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val question = message.pollQuestion?.takeIf { it.isNotBlank() } ?: message.text
    val options = message.pollOptions
    val totalVotes = message.pollVotes.size
    val myVoteIndex = message.pollVotes[currentUserId]

    val titleColor = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val subColor = if (isMine) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .testTag("poll_card_${message.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Poll,
                contentDescription = null,
                tint = titleColor,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "Live Poll",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = subColor,
            )
        }

        Text(
            text = question,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = titleColor,
        )

        options.forEachIndexed { index, optionLabel ->
            val votesForOption = message.pollVotes.values.count { it == index }
            val fraction = if (totalVotes > 0) votesForOption.toFloat() / totalVotes.toFloat() else 0f
            val animatedFraction by animateFloatAsState(
                targetValue = fraction,
                animationSpec = tween(durationMillis = 350),
                label = "poll_progress_$index",
            )
            val isSelected = myVoteIndex == index
            val trackBg = if (isMine) {
                Color.White.copy(alpha = 0.16f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
            }
            val fillBg = if (isMine) {
                Color.White.copy(alpha = if (isSelected) 0.36f else 0.24f)
            } else {
                if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                }
            }
            val borderColor = when {
                isSelected && isMine -> Color.White.copy(alpha = 0.85f)
                isSelected -> MaterialTheme.colorScheme.primary
                else -> Color.Transparent
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(trackBg)
                    .border(
                        width = if (isSelected) 1.5.dp else 0.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable { onVote(index) }
                    .testTag("poll_option_${message.id}_$index"),
            ) {
                if (animatedFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedFraction.coerceIn(0f, 1f))
                            .background(fillBg),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Your vote",
                                tint = titleColor,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Text(
                            text = optionLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    val pct = if (totalVotes > 0) "${(fraction * 100).toInt()}%" else "Vote"
                    Text(
                        text = if (totalVotes > 0) "$votesForOption ($pct)" else pct,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = subColor,
                    )
                }
            }
        }

        Text(
            text = if (totalVotes == 1) "1 vote · Tap an option to vote" else "$totalVotes votes · Tap an option to vote",
            style = MaterialTheme.typography.labelSmall,
            color = subColor,
        )
    }
}
