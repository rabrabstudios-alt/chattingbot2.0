package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChatWallpaperStyle
import com.example.data.DocumentExtractor
import com.example.data.sql.ChatRoomPrefEntity
import com.example.model.ChatMessage
import com.example.model.ChatRoom
import com.example.model.ContactPerson
import com.example.model.PublicUserProfile
import java.util.Locale

@Composable
fun ChatWallpaperBackground(
    style: ChatWallpaperStyle,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val bgBrush = when (style) {
        ChatWallpaperStyle.WHATSAPP_DOODLE -> Brush.verticalGradient(
            listOf(Color(0xFFECFDF5), Color(0xFFE0F2FE)),
        )
        ChatWallpaperStyle.MINT_MIST -> Brush.verticalGradient(
            listOf(Color(0xFFD1FAE5), Color(0xFFA7F3D0)),
        )
        ChatWallpaperStyle.SKY_CALM -> Brush.verticalGradient(
            listOf(Color(0xFFE0F2FE), Color(0xFFBAE6FD)),
        )
        ChatWallpaperStyle.CLASSIC_PAPER -> Brush.verticalGradient(
            listOf(Color(0xFFFEF9E7), Color(0xFFFEF3C7)),
        )
        ChatWallpaperStyle.DEEP_SLATE -> Brush.verticalGradient(
            listOf(Color(0xFF0F172A), Color(0xFF1E293B)),
        )
    }

    val motifColor = when (style) {
        ChatWallpaperStyle.DEEP_SLATE -> Color.White.copy(alpha = 0.06f)
        else -> Color(0xFF0F766E).copy(alpha = 0.07f)
    }

    Box(modifier = modifier.background(bgBrush)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 120f
            var y = 32f
            var row = 0
            while (y < size.height + step) {
                var x = if (row % 2 == 0) 24f else 84f
                while (x < size.width + step) {
                    drawCircle(
                        color = motifColor,
                        radius = 22f,
                        center = Offset(x, y),
                        style = Stroke(width = 2.5f),
                    )
                    drawRect(
                        color = motifColor,
                        topLeft = Offset(x + 42f, y - 14f),
                        size = androidx.compose.ui.geometry.Size(24f, 18f),
                        style = Stroke(width = 2f),
                    )
                    x += step
                }
                y += step
                row++
            }
        }
        content()
    }
}

@Composable
fun DateSeparatorPill(
    label: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            tonalElevation = 2.dp,
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
fun ReadReceiptTicks(
    message: ChatMessage,
    currentUserId: String,
    tintOnDark: Color,
    modifier: Modifier = Modifier,
) {
    val isPending = message.id.isBlank()
    val readByOther = message.readBy.any { (uid, hasRead) -> uid != currentUserId && hasRead }
    val icon = if (isPending) Icons.Default.Check else Icons.Default.DoneAll
    val tint = when {
        readByOther -> Color(0xFF7DD3FC)
        else -> tintOnDark.copy(alpha = 0.85f)
    }
    Icon(
        imageVector = icon,
        contentDescription = when {
            isPending -> "Sent"
            readByOther -> "Read"
            else -> "Delivered"
        },
        tint = tint,
        modifier = modifier.size(15.dp),
    )
}

@Composable
fun LocationMessageCard(
    lat: Double,
    lng: Double,
    label: String,
    note: String,
    isMine: Boolean,
    onOpenMaps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onOpenMaps,
        color = if (isMine) {
            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        },
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Shared location",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label.ifBlank { "Shared Location" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = String.format(Locale.US, "%.4f, %.4f", lat, lng),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMine) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                Icon(
                    imageVector = Icons.Default.Map,
                    contentDescription = "Open map",
                    tint = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (note.isNotBlank()) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = "Tap to open in Maps",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f) else MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
fun ContactMessageCard(
    name: String,
    phone: String,
    isMine: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = if (isMine) {
            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
        } else {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        },
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            UserAvatar(
                displayName = name,
                avatarColorHex = "#0891B2",
                size = 38.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = phone.ifBlank { "Chatting Bot Contact" },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isMine) {
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Default.Phone,
                contentDescription = "Call or copy contact",
                tint = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun DocumentMessageCard(
    fileName: String,
    mimeType: String,
    sizeBytes: Long,
    isMine: Boolean,
    onOpenDocument: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extBadge = remember(fileName, mimeType) {
        val ext = fileName.substringAfterLast('.', "").uppercase(Locale.US)
        when {
            ext.isNotBlank() && ext.length <= 5 -> ext
            mimeType.contains("pdf") -> "PDF"
            mimeType.contains("word") -> "DOCX"
            mimeType.contains("sheet") -> "XLSX"
            else -> "FILE"
        }
    }
    Surface(
        onClick = onOpenDocument,
        color = if (isMine) {
            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        },
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = "Document",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = fileName.ifBlank { "Document" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$extBadge · ${DocumentExtractor.formatFileSize(sizeBytes.coerceAtLeast(0L))} · Tap to open",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMine) {
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Default.Download,
                contentDescription = "Open document",
                tint = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun WhatsAppAttachmentGridDialog(
    onTakePhoto: () -> Unit,
    onPickPhoto: () -> Unit,
    onRecordVideo: () -> Unit,
    onPickVideo: () -> Unit,
    onPickDocument: () -> Unit = {},
    onShareLocation: () -> Unit,
    onShareContact: () -> Unit,
    onCreatePoll: () -> Unit,
    onDictateVoice: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share in Chat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AttachmentGridTile(
                        icon = Icons.Default.PhotoCamera,
                        label = "Camera",
                        tint = Color(0xFFEC4899),
                        onClick = { onDismiss(); onTakePhoto() },
                        modifier = Modifier.weight(1f).testTag("attach_camera_tile"),
                    )
                    AttachmentGridTile(
                        icon = Icons.Default.PhotoLibrary,
                        label = "Gallery",
                        tint = Color(0xFF8B5CF6),
                        onClick = { onDismiss(); onPickPhoto() },
                        modifier = Modifier.weight(1f).testTag("attach_gallery_tile"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AttachmentGridTile(
                        icon = Icons.Default.Videocam,
                        label = "Record Video",
                        tint = Color(0xFFF97316),
                        onClick = { onDismiss(); onRecordVideo() },
                        modifier = Modifier.weight(1f).testTag("attach_record_video_tile"),
                    )
                    AttachmentGridTile(
                        icon = Icons.Default.VideoLibrary,
                        label = "Video Clip",
                        tint = Color(0xFF0EA5E9),
                        onClick = { onDismiss(); onPickVideo() },
                        modifier = Modifier.weight(1f).testTag("attach_pick_video_tile"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AttachmentGridTile(
                        icon = Icons.Default.Description,
                        label = "Document",
                        tint = Color(0xFF6D28D9),
                        onClick = { onDismiss(); onPickDocument() },
                        modifier = Modifier.weight(1f).testTag("attach_document_tile"),
                    )
                    AttachmentGridTile(
                        icon = Icons.Default.LocationOn,
                        label = "Location",
                        tint = Color(0xFF10B981),
                        onClick = { onDismiss(); onShareLocation() },
                        modifier = Modifier.weight(1f).testTag("attach_location_tile"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AttachmentGridTile(
                        icon = Icons.Default.Contacts,
                        label = "Contact",
                        tint = Color(0xFF3B82F6),
                        onClick = { onDismiss(); onShareContact() },
                        modifier = Modifier.weight(1f).testTag("attach_contact_tile"),
                    )
                    AttachmentGridTile(
                        icon = Icons.Default.Poll,
                        label = "Live Poll",
                        tint = Color(0xFF14B8A6),
                        onClick = { onDismiss(); onCreatePoll() },
                        modifier = Modifier.weight(1f).testTag("attach_poll_tile"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AttachmentGridTile(
                        icon = Icons.Default.RecordVoiceOver,
                        label = "Dictate Voice",
                        tint = Color(0xFF6366F1),
                        onClick = { onDismiss(); onDictateVoice() },
                        modifier = Modifier.weight(1f).testTag("attach_dictate_tile"),
                    )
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
private fun AttachmentGridTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = tint.copy(alpha = 0.12f),
        modifier = modifier.height(64.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                color = tint,
                shape = CircleShape,
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class PresetLocationPin(
    val label: String,
    val lat: Double,
    val lng: Double,
)

@Composable
fun ShareLocationDialog(
    onShareLocation: (lat: Double, lng: Double, label: String, note: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val presets = remember {
        listOf(
            PresetLocationPin("City Center Hub", 37.7749, -122.4194),
            PresetLocationPin("Central Station", 40.7527, -73.9772),
            PresetLocationPin("Coffee Meetup Spot", 51.5072, -0.1276),
            PresetLocationPin("Tech Campus", 37.4220, -122.0841),
        )
    }
    var label by remember { mutableStateOf("City Center Hub") }
    var latText by remember { mutableStateOf("37.7749") }
    var lngText by remember { mutableStateOf("-122.4194") }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share Location Pin") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Quick presets or enter any coordinates to share a tappable Maps card.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    presets.forEach { preset ->
                        OutlinedButton(
                            onClick = {
                                label = preset.label
                                latText = preset.lat.toString()
                                lngText = preset.lng.toString()
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(preset.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { if (it.length <= 100) label = it },
                    label = { Text("Place Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("location_label_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Latitude") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = { lngText = it },
                        label = { Text("Longitude") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 160) note = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("Meet by the main entrance") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val lat = latText.trim().toDoubleOrNull()
                    val lng = lngText.trim().toDoubleOrNull()
                    val cleanLabel = label.trim()
                    when {
                        cleanLabel.isEmpty() -> errorMsg = "Enter a place name."
                        lat == null || lat < -90.0 || lat > 90.0 -> errorMsg = "Enter a valid latitude (-90 to 90)."
                        lng == null || lng < -180.0 || lng > 180.0 -> errorMsg = "Enter a valid longitude (-180 to 180)."
                        else -> onShareLocation(lat, lng, cleanLabel, note.trim())
                    }
                },
                modifier = Modifier.testTag("confirm_send_location_button"),
            ) {
                Text("Send Pin")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun ShareContactPickerDialog(
    discoverableUsers: List<PublicUserProfile>,
    savedContacts: List<ContactPerson>,
    onShareContact: (name: String, phone: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var customName by remember { mutableStateOf("") }
    var customPhone by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share Contact Card") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (savedContacts.isNotEmpty()) {
                    Text(
                        text = "Saved Contacts",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    savedContacts.forEach { contact ->
                        Surface(
                            onClick = { onShareContact(contact.name, contact.phoneNumber) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                UserAvatar(displayName = contact.name, avatarColorHex = contact.avatarColorHex, size = 34.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(contact.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        contact.phoneNumber.ifBlank { "No phone number" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
                if (discoverableUsers.isNotEmpty()) {
                    Text(
                        text = "Chatting Bot People",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    discoverableUsers.forEach { user ->
                        Surface(
                            onClick = { onShareContact(user.displayName, "@${user.handle}") },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                UserAvatar(
                                    displayName = user.displayName,
                                    avatarColorHex = user.avatarColorHex,
                                    size = 34.dp,
                                    photoUrl = user.photoUrl,
                                    avatarBase64 = user.avatarBase64,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "@${user.handle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider()
                Text(
                    text = "Or enter contact manually",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                OutlinedTextField(
                    value = customName,
                    onValueChange = { if (it.length <= 60) customName = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("share_contact_name_input"),
                )
                OutlinedTextField(
                    value = customPhone,
                    onValueChange = { if (it.length <= 40) customPhone = it },
                    label = { Text("Phone or @handle") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = customName.isNotBlank(),
                onClick = { onShareContact(customName.trim(), customPhone.trim()) },
                modifier = Modifier.testTag("confirm_share_contact_button"),
            ) {
                Text("Share")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun ForwardMessageDialog(
    rooms: List<ChatRoom>,
    previewText: String,
    onSelectRoom: (ChatRoom) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(rooms, query) {
        if (query.isBlank()) rooms
        else rooms.filter { it.title.contains(query, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.Forward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Forward Message")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Forward to...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { "fwd_${it.id}" }) { room ->
                        Surface(
                            onClick = { onSelectRoom(room) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Group,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(room.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${room.memberUids.size} members",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun MessageInfoDialog(
    message: ChatMessage,
    discoverableUsers: List<PublicUserProfile>,
    onDismiss: () -> Unit,
) {
    val readers = remember(message.readBy, discoverableUsers, message.senderId) {
        message.readBy.entries
            .filter { (uid, read) -> read && uid != message.senderId }
            .map { (uid, _) ->
                discoverableUsers.firstOrNull { it.userId == uid }?.displayName ?: "Member (${uid.take(6)})"
            }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Message Info") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Sender: ${message.senderName}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Sent: ${formatTimestamp(message.createdAt)}" + if (message.edited) " (edited)" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Transport: ${if (message.transport == "websocket") "WebSocket + Cloud" else "Cloud Sync"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider()
                Text(
                    text = "Read By (${readers.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                if (readers.isEmpty()) {
                    Text(
                        text = "Delivered — waiting for other members to open the chat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    readers.forEach { readerName ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.DoneAll,
                                contentDescription = null,
                                tint = Color(0xFF0EA5E9),
                                modifier = Modifier.size(16.dp),
                            )
                            Text(readerName, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun ChatInfoDialog(
    room: ChatRoom,
    currentUserId: String,
    pref: ChatRoomPrefEntity,
    messages: List<ChatMessage>,
    discoverableUsers: List<PublicUserProfile>,
    defaultWallpaperId: String = ChatWallpaperStyle.WHATSAPP_DOODLE.id,
    blockedUids: List<String> = emptyList(),
    onAudioCall: () -> Unit,
    onVideoCall: () -> Unit,
    onShareRoom: () -> Unit,
    onToggleMute: () -> Unit,
    onTogglePin: () -> Unit,
    onSelectWallpaper: (ChatWallpaperStyle) -> Unit,
    onAddMembers: (List<String>) -> Unit,
    onPickGroupAvatar: () -> Unit = {},
    onUpdateGroupInfo: (title: String, description: String, adminsOnly: Boolean) -> Unit = { _, _, _ -> },
    onRemoveMember: (String) -> Unit = {},
    onToggleGroupAdmin: (uid: String, makeAdmin: Boolean) -> Unit = { _, _ -> },
    onToggleBlockUser: (uid: String, block: Boolean) -> Unit = { _, _ -> },
    onLeaveRoom: () -> Unit,
    onDismiss: () -> Unit,
) {
    val photoCount = remember(messages) { messages.count { !it.imageBase64.isNullOrBlank() } }
    val videoCount = remember(messages) { messages.count { !it.videoBase64.isNullOrBlank() } }
    val voiceCount = remember(messages) { messages.count { !it.audioBase64.isNullOrBlank() } }
    val docCount = remember(messages) { messages.count { it.messageType == "document" || !it.documentBase64.isNullOrBlank() } }
    val selectedStyle = ChatWallpaperStyle.fromId(pref.wallpaperId.ifBlank { defaultWallpaperId })
    val isOwner = room.ownerId == currentUserId
    val isAdmin = isOwner || currentUserId in room.adminUids
    val dmPeerProfile = remember(room, discoverableUsers, currentUserId) {
        if (room.roomType == "direct") {
            val peerUid = room.memberUids.firstOrNull { it != currentUserId }
            discoverableUsers.firstOrNull { it.userId == peerUid }
        } else null
    }
    val dmPeerUid = remember(room, currentUserId) {
        if (room.roomType == "direct") room.memberUids.firstOrNull { it != currentUserId } else null
    }
    val isPeerBlocked = dmPeerUid != null && dmPeerUid in blockedUids
    val addableUsers = remember(discoverableUsers, room.memberUids) {
        discoverableUsers.filter { it.userId !in room.memberUids }
    }
    var showAddMemberPicker by remember { mutableStateOf(false) }
    var showEditGroupControls by remember { mutableStateOf(false) }
    var editedTitle by remember(room.title) { mutableStateOf(room.title) }
    var editedDesc by remember(room.description) { mutableStateOf(room.description) }
    var editedAdminsOnly by remember(room.adminsOnly) { mutableStateOf(room.adminsOnly) }
    val pickedNewMembers = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                UserAvatar(
                    displayName = dmPeerProfile?.displayName ?: room.title,
                    avatarColorHex = dmPeerProfile?.avatarColorHex
                        ?: if (room.roomType == "direct") "#0891B2" else "#0FA968",
                    size = 46.dp,
                    status = dmPeerProfile?.status,
                    photoUrl = dmPeerProfile?.photoUrl,
                    avatarBase64 = if (room.roomType == "direct") dmPeerProfile?.avatarBase64 else room.avatarBase64,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${if (room.roomType == "direct") "Direct Chat" else "${room.visibility.replaceFirstChar { it.uppercase() }} Group"} · ${room.memberUids.size} participants",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (room.description.isNotBlank()) {
                    Text(
                        text = room.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Quick Actions Row (Call, Video, Share)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = { onDismiss(); onAudioCall() },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp),
                    ) {
                        Icon(Icons.Default.Call, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Audio", style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(
                        onClick = { onDismiss(); onVideoCall() },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp),
                    ) {
                        Icon(Icons.Default.Videocam, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Video", style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(
                        onClick = { onDismiss(); onShareRoom() },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp),
                    ) {
                        Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Link", style = MaterialTheme.typography.labelMedium)
                    }
                }

                // Group Admin Controls
                if (isAdmin && room.roomType != "direct") {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text("Group Admin Controls", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                }
                                TextButton(
                                    onClick = { showEditGroupControls = !showEditGroupControls },
                                    modifier = Modifier.testTag("edit_group_info_button"),
                                ) {
                                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (showEditGroupControls) "Done" else "Edit")
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onPickGroupAvatar,
                                    modifier = Modifier.weight(1f).testTag("change_group_photo_button"),
                                ) {
                                    Icon(Icons.Default.PhotoCamera, null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Group Photo", maxLines = 1)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Only admins can send", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "Restrict messaging to group admins",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = editedAdminsOnly,
                                    onCheckedChange = { next ->
                                        editedAdminsOnly = next
                                        onUpdateGroupInfo(editedTitle.trim().ifBlank { room.title }, editedDesc.trim(), next)
                                    },
                                    modifier = Modifier.testTag("admins_only_switch"),
                                )
                            }
                            if (showEditGroupControls) {
                                OutlinedTextField(
                                    value = editedTitle,
                                    onValueChange = { if (it.length <= 60) editedTitle = it },
                                    label = { Text("Group Title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = editedDesc,
                                    onValueChange = { if (it.length <= 160) editedDesc = it },
                                    label = { Text("Group Description") },
                                    maxLines = 2,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Button(
                                    onClick = {
                                        if (editedTitle.isNotBlank()) {
                                            onUpdateGroupInfo(editedTitle.trim(), editedDesc.trim(), editedAdminsOnly)
                                            showEditGroupControls = false
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("save_group_info_button"),
                                ) {
                                    Text("Save Group Details")
                                }
                            }
                        }
                    }
                }

                // Shared Media Summary
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Shared Media & Docs",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Photos: $photoCount", style = MaterialTheme.typography.bodySmall)
                            Text("Videos: $videoCount", style = MaterialTheme.typography.bodySmall)
                            Text("Voice: $voiceCount", style = MaterialTheme.typography.bodySmall)
                            Text("Docs: $docCount", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Wallpaper Theme Picker
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Wallpaper, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("Chat Wallpaper: ${selectedStyle.label}", style = MaterialTheme.typography.labelLarge)
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ChatWallpaperStyle.entries.forEach { style ->
                            val isSelected = style == selectedStyle
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(style.swatchHex))
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape,
                                    )
                                    .clickable { onSelectWallpaper(style) }
                                    .testTag("wallpaper_swatch_${style.id}"),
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

                // Mute & Pin Toggles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.NotificationsOff, null, modifier = Modifier.size(18.dp))
                        Text("Mute Notifications", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = pref.muted, onCheckedChange = { onToggleMute() })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.PushPin, null, modifier = Modifier.size(18.dp))
                        Text("Pin Chat to Top", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = pref.pinned, onCheckedChange = { onTogglePin() })
                }

                // DM Block/Unblock Action
                if (dmPeerUid != null) {
                    OutlinedButton(
                        onClick = { onToggleBlockUser(dmPeerUid, !isPeerBlocked) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (isPeerBlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("block_dm_peer_button"),
                    ) {
                        Icon(Icons.Default.Block, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isPeerBlocked) "Unblock Contact" else "Block Contact")
                    }
                }

                // Participants + Add Members
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${room.memberUids.size} Participants",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (isAdmin && room.roomType != "direct" && addableUsers.isNotEmpty()) {
                        TextButton(onClick = { showAddMemberPicker = !showAddMemberPicker }) {
                            Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (showAddMemberPicker) "Hide" else "Add")
                        }
                    }
                }

                if (showAddMemberPicker) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        addableUsers.forEach { user ->
                            val picked = user.userId in pickedNewMembers
                            Surface(
                                onClick = {
                                    if (picked) pickedNewMembers.remove(user.userId)
                                    else pickedNewMembers.add(user.userId)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(user.displayName, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                    Icon(
                                        imageVector = if (picked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        if (pickedNewMembers.isNotEmpty()) {
                            Button(
                                onClick = {
                                    val toAdd = pickedNewMembers.toList()
                                    pickedNewMembers.clear()
                                    showAddMemberPicker = false
                                    onAddMembers(toAdd)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Add ${pickedNewMembers.size} Member(s)")
                            }
                        }
                    }
                }

                room.memberUids.forEach { uid ->
                    val matched = discoverableUsers.firstOrNull { it.userId == uid }
                    val displayName = when {
                        uid == currentUserId -> "You"
                        matched != null -> matched.displayName
                        else -> "Member (${uid.take(6)})"
                    }
                    val isMemberOwner = uid == room.ownerId
                    val isMemberAdmin = isMemberOwner || uid in room.adminUids
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UserAvatar(
                            displayName = displayName,
                            avatarColorHex = matched?.avatarColorHex ?: "#0FA968",
                            size = 32.dp,
                            status = matched?.status,
                            photoUrl = matched?.photoUrl,
                            avatarBase64 = matched?.avatarBase64,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(displayName, style = MaterialTheme.typography.bodyMedium)
                            if (matched != null) {
                                Text(
                                    "@${matched.handle} · ${matched.status}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (isMemberAdmin) {
                            Text(
                                if (isMemberOwner) "Owner" else "Admin",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (isAdmin && room.roomType != "direct" && !isMemberOwner && uid != currentUserId) {
                            TextButton(
                                onClick = { onToggleGroupAdmin(uid, !isMemberAdmin) },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("toggle_admin_$uid"),
                            ) {
                                Text(
                                    text = if (isMemberAdmin) "Demote" else "Make Admin",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                            androidx.compose.material3.IconButton(
                                onClick = { onRemoveMember(uid) },
                                modifier = Modifier.size(34.dp).testTag("remove_member_$uid"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PersonRemove,
                                    contentDescription = "Remove member",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                if (!isOwner && room.roomType != "direct") {
                    OutlinedButton(
                        onClick = { onDismiss(); onLeaveRoom() },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Exit Group")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}
