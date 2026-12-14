package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RingVolume
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.foundation.shape.CircleShape
import com.example.R
import com.example.data.ChatWallpaperStyle
import com.example.data.TonePreferences
import com.example.data.TonePreset

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToneSettingsDialog(
    preferences: TonePreferences,
    onSelectCallPreset: (TonePreset) -> Unit,
    onPickCallUri: (Uri?) -> Unit,
    onPreviewCallTone: () -> Unit,
    onSelectMessagePreset: (TonePreset) -> Unit,
    onPickMessageUri: (Uri?) -> Unit,
    onPreviewMessageTone: () -> Unit,
    onToggleVibrateOnCall: (Boolean) -> Unit,
    onToggleVibrateOnMessage: (Boolean) -> Unit,
    onToggleNotifyMessages: (Boolean) -> Unit = {},
    onToggleNotifyGroups: (Boolean) -> Unit = {},
    onToggleShowPreview: (Boolean) -> Unit = {},
    onSelectDefaultWallpaper: (String) -> Unit = {},
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

    val callPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri = extractPickedRingtoneUri(result.data)
            onPickCallUri(pickedUri)
            onShowMessage(context.getString(R.string.ringtone_set_toast))
        }
    }

    val messagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri = extractPickedRingtoneUri(result.data)
            onPickMessageUri(pickedUri)
            onShowMessage(context.getString(R.string.message_tone_set_toast))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.RingVolume,
                contentDescription = stringResource(R.string.cd_tone_settings),
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text(stringResource(R.string.ringtone_settings_title)) },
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
                            text = "Call Ringtone: ${preferences.callRingtoneTitle}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "Message Tone: ${preferences.messageToneTitle}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }

                // Incoming Call Ringtone Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.RingVolume,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text("Call Ringtone", style = MaterialTheme.typography.titleSmall)
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            TonePreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = preferences.callRingtonePreset == preset,
                                    onClick = { onSelectCallPreset(preset) },
                                    label = { Text(preset.label) },
                                    modifier = Modifier.testTag("call_tone_preset_${preset.id}"),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    val intent = buildRingtonePickerIntent(
                                        type = RingtoneManager.TYPE_RINGTONE,
                                        title = "Select Call Ringtone",
                                        existingUri = preferences.callRingtoneUri?.let(Uri::parse),
                                    )
                                    runCatching { callPickerLauncher.launch(intent) }
                                        .onFailure { onShowMessage("System ringtone picker is unavailable.") }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("pick_device_ringtone_button"),
                            ) {
                                Icon(Icons.Default.LibraryMusic, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Choose Sound", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onPreviewCallTone,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("preview_ringtone_button"),
                            ) {
                                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Test")
                            }
                        }
                    }
                }

                // Message Notification Tone Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text("Message Tone", style = MaterialTheme.typography.titleSmall)
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            TonePreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = preferences.messageTonePreset == preset,
                                    onClick = { onSelectMessagePreset(preset) },
                                    label = { Text(preset.label) },
                                    modifier = Modifier.testTag("message_tone_preset_${preset.id}"),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    val intent = buildRingtonePickerIntent(
                                        type = RingtoneManager.TYPE_NOTIFICATION,
                                        title = "Select Message Tone",
                                        existingUri = preferences.messageToneUri?.let(Uri::parse),
                                    )
                                    runCatching { messagePickerLauncher.launch(intent) }
                                        .onFailure { onShowMessage("Notification tone picker is unavailable.") }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("pick_device_message_tone_button"),
                            ) {
                                Icon(Icons.Default.LibraryMusic, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Choose Sound", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onPreviewMessageTone,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("preview_message_tone_button"),
                            ) {
                                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Test")
                            }
                        }
                    }
                }

                // Vibration Preferences
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Vibrate on incoming call", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = preferences.vibrateOnCall,
                                onCheckedChange = onToggleVibrateOnCall,
                                modifier = Modifier.testTag("vibrate_call_switch"),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Vibrate on new message", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = preferences.vibrateOnMessage,
                                onCheckedChange = onToggleVibrateOnMessage,
                                modifier = Modifier.testTag("vibrate_message_switch"),
                            )
                        }
                    }
                }

                // Notification Preferences Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Notifications", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Direct message alerts", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = preferences.notifyMessages,
                                onCheckedChange = onToggleNotifyMessages,
                                modifier = Modifier.testTag("notify_messages_switch"),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Group message alerts", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = preferences.notifyGroups,
                                onCheckedChange = onToggleNotifyGroups,
                                modifier = Modifier.testTag("notify_groups_switch"),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Show message preview", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = preferences.showNotificationPreview,
                                onCheckedChange = onToggleShowPreview,
                                modifier = Modifier.testTag("notify_preview_switch"),
                            )
                        }
                    }
                }

                // Default Chat Wallpaper Picker
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val activeStyle = ChatWallpaperStyle.fromId(preferences.defaultWallpaperId)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Wallpaper,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text("Default Chat Wallpaper: ${activeStyle.label}", style = MaterialTheme.typography.titleSmall)
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ChatWallpaperStyle.entries.forEach { style ->
                                val isSelected = style == activeStyle
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColor(style.swatchHex))
                                        .border(
                                            width = if (isSelected) 3.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape,
                                        )
                                        .clickable { onSelectDefaultWallpaper(style.id) }
                                        .testTag("default_wallpaper_${style.id}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = style.label,
                                            tint = if (style == ChatWallpaperStyle.DEEP_SLATE) Color.White else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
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

private fun buildRingtonePickerIntent(
    type: Int,
    title: String,
    existingUri: Uri?,
): Intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, type)
    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, title)
    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
    putExtra(
        RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
        existingUri ?: RingtoneManager.getDefaultUri(type),
    )
}

@Suppress("DEPRECATION")
private fun extractPickedRingtoneUri(data: Intent?): Uri? {
    if (data == null) return null
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
    } else {
        data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
    }
}
