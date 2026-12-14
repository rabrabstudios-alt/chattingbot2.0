package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.sql.StarredMessageEntity
import com.example.model.ContactPerson
import com.example.model.PublicUserProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewWhatsAppChatDialog(
    discoverableUsers: List<PublicUserProfile>,
    savedContacts: List<ContactPerson>,
    initialTab: Int = 0, // 0 = New Chat, 1 = New Group / Channel
    onStartDirectMessage: (PublicUserProfile) -> Unit,
    onOpenContact: (ContactPerson) -> Unit,
    onEncodeGroupAvatar: (Uri, (String) -> Unit) -> Unit = { _, _ -> },
    onCreateGroupOrChannel: (
        title: String,
        description: String,
        visibility: String,
        wsEndpoint: String?,
        memberUids: List<String>,
        avatarBase64: String?,
    ) -> Unit,
    onOpenLinkClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    var activeTab by remember { mutableIntStateOf(initialTab) }
    var peopleQuery by remember { mutableStateOf("") }

    // Group creation state
    var groupTitle by remember { mutableStateOf("") }
    var groupDescription by remember { mutableStateOf("") }
    var groupAvatarBase64 by remember { mutableStateOf<String?>(null) }
    var isPublic by remember { mutableStateOf(false) }
    var wsEndpoint by remember { mutableStateOf("") }
    val selectedMemberUids = remember { mutableStateListOf<String>() }
    var errorText by remember { mutableStateOf<String?>(null) }

    val pickGroupIconLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onEncodeGroupAvatar(uri) { encoded ->
                groupAvatarBase64 = encoded
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (activeTab == 0) "New Chat" else stringResource(R.string.action_new_group),
                    style = MaterialTheme.typography.titleLarge,
                )
                PrimaryTabRow(selectedTabIndex = activeTab) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("New Chat") },
                        modifier = Modifier.testTag("new_chat_tab_dm"),
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("New Group") },
                        modifier = Modifier.testTag("new_chat_tab_group"),
                    )
                }
            }
        },
        text = {
            if (activeTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { activeTab = 1 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shortcut_new_group_button"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Group", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenLinkClick()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shortcut_open_link_button"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Link", maxLines = 1)
                        }
                    }

                    OutlinedTextField(
                        value = peopleQuery,
                        onValueChange = { peopleQuery = it },
                        placeholder = { Text("Search people or contacts...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_chat_search_input"),
                    )

                    val filteredUsers = remember(discoverableUsers, peopleQuery) {
                        if (peopleQuery.isBlank()) discoverableUsers
                        else discoverableUsers.filter {
                            it.displayName.contains(peopleQuery, ignoreCase = true) ||
                                it.handle.contains(peopleQuery, ignoreCase = true)
                        }
                    }
                    val filteredContacts = remember(savedContacts, peopleQuery) {
                        if (peopleQuery.isBlank()) savedContacts
                        else savedContacts.filter {
                            it.name.contains(peopleQuery, ignoreCase = true) ||
                                it.phoneNumber.contains(peopleQuery, ignoreCase = true)
                        }
                    }

                    if (filteredUsers.isEmpty() && filteredContacts.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "No matching contacts yet. Invite friends with Share My Link or create a New Group.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (filteredUsers.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "People on Chatting Bot",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                items(filteredUsers, key = { "dm_${it.userId}" }) { user ->
                                    Surface(
                                        onClick = {
                                            onDismiss()
                                            onStartDirectMessage(user)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("start_dm_${user.userId}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            UserAvatar(
                                                displayName = user.displayName,
                                                avatarColorHex = user.avatarColorHex,
                                                size = 40.dp,
                                                status = user.status,
                                                photoUrl = user.photoUrl,
                                                avatarBase64 = user.avatarBase64,
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = user.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "@${user.handle} · ${user.status}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Default.ChatBubbleOutline,
                                                contentDescription = "Start chat",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            if (filteredContacts.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Saved Contacts",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                items(filteredContacts, key = { "contact_${it.id}" }) { contact ->
                                    Surface(
                                        onClick = {
                                            onDismiss()
                                            onOpenContact(contact)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            UserAvatar(
                                                displayName = contact.name,
                                                avatarColorHex = contact.avatarColorHex,
                                                size = 40.dp,
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = contact.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = contact.phoneNumber.ifBlank { contact.note.ifBlank { "Saved contact" } },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        UserAvatar(
                            displayName = groupTitle.ifBlank { "G" },
                            avatarColorHex = "#0FA968",
                            size = 50.dp,
                            avatarBase64 = groupAvatarBase64,
                            modifier = Modifier.clickable {
                                runCatching {
                                    pickGroupIconLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            },
                        )
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    pickGroupIconLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (groupAvatarBase64 == null) "Group Icon (Optional)" else "Change Group Icon")
                        }
                    }
                    OutlinedTextField(
                        value = groupTitle,
                        onValueChange = { if (it.length <= 60) groupTitle = it },
                        label = { Text("Group / Channel Name") },
                        placeholder = { Text("e.g. Weekend Trip or Family") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_channel_title"),
                    )
                    OutlinedTextField(
                        value = groupDescription,
                        onValueChange = { if (it.length <= 160) groupDescription = it },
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
                            Text("Public Channel", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (isPublic) "Anyone on Chatting Bot can discover & join" else "Private invite-only room",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = isPublic, onCheckedChange = { isPublic = it })
                    }

                    if (discoverableUsers.isNotEmpty()) {
                        Text(
                            text = "Add Participants (${selectedMemberUids.size} selected)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        discoverableUsers.forEach { user ->
                            val isSelected = user.userId in selectedMemberUids
                            Surface(
                                onClick = {
                                    if (isSelected) selectedMemberUids.remove(user.userId)
                                    else selectedMemberUids.add(user.userId)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("select_group_member_${user.userId}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    UserAvatar(
                                        displayName = user.displayName,
                                        avatarColorHex = user.avatarColorHex,
                                        size = 34.dp,
                                        status = user.status,
                                        photoUrl = user.photoUrl,
                                        avatarBase64 = user.avatarBase64,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(user.displayName, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                        Text(
                                            "@${user.handle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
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
            }
        },
        confirmButton = {
            if (activeTab == 1) {
                Button(
                    onClick = {
                        val trimmedTitle = groupTitle.trim()
                        val trimmedWs = wsEndpoint.trim()
                        when {
                            trimmedTitle.isEmpty() -> errorText = "Enter a group or channel name."
                            trimmedWs.isNotEmpty() && !trimmedWs.startsWith("ws://") && !trimmedWs.startsWith("wss://") -> {
                                errorText = "WebSocket URL must start with ws:// or wss://"
                            }
                            else -> {
                                onCreateGroupOrChannel(
                                    trimmedTitle,
                                    groupDescription.trim(),
                                    if (isPublic) "public" else "private",
                                    trimmedWs.ifBlank { null },
                                    selectedMemberUids.toList(),
                                    groupAvatarBase64,
                                )
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_create_channel_button"),
                ) {
                    Text(if (selectedMemberUids.isEmpty()) "Create" else "Create (${selectedMemberUids.size + 1})")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (activeTab == 0) "Close" else "Cancel")
            }
        },
    )
}

@Composable
fun StarredMessagesDialog(
    starredMessages: List<StarredMessageEntity>,
    onOpenRoom: (String) -> Unit,
    onRemoveStar: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val dateFormat = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(stringResource(R.string.action_starred_messages))
            }
        },
        text = {
            if (starredMessages.isEmpty()) {
                Text(
                    text = "Long-press any message in a chat and choose Star to save important messages here for quick access.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(starredMessages, key = { it.messageId }) { item ->
                        Surface(
                            onClick = {
                                onDismiss()
                                onOpenRoom(item.roomId)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("starred_item_${item.messageId}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${item.senderName} • ${item.roomTitle}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = item.previewText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = dateFormat.format(Date(item.timestampMillis)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveStar(item.messageId) },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BookmarkRemove,
                                        contentDescription = "Remove star",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
    )
}
