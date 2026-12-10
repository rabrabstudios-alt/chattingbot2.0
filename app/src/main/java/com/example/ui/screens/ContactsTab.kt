package com.example.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ContactIntentHelper
import com.example.data.ShareLinkHelper
import com.example.model.ContactPerson
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.ShareLinkDialog
import com.example.ui.components.UserAvatar
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AvatarPalette

@Composable
fun ContactsTabContent(
    myProfile: UserProfile,
    contactsState: UiState<List<ContactPerson>>,
    onSaveContact: (
        contactId: String?,
        name: String,
        phoneNumber: String,
        note: String,
        avatarColorHex: String,
    ) -> Unit,
    onDeleteContact: (String) -> Unit,
    onContactClick: (ContactPerson) -> Unit,
    onOpenLinkClick: () -> Unit,
    onOpenSharedLink: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var editingContact by remember { mutableStateOf<ContactPerson?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var prefillName by remember { mutableStateOf("") }
    var prefillPhone by remember { mutableStateOf("") }
    var messagingContact by remember { mutableStateOf<ContactPerson?>(null) }
    var sharingToContact by remember { mutableStateOf<ContactPerson?>(null) }
    var shareAsContactCard by remember { mutableStateOf(false) }

    val pickPhoneContactLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val picked = ContactIntentHelper.readPickedPhoneContact(context, result.data)
            if (picked != null) {
                editingContact = null
                prefillName = picked.name
                prefillPhone = picked.phoneNumber
                showAddDialog = true
            } else {
                onShowMessage("Selected contact did not include a phone number.")
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(horizontal = 16.dp),
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search saved contacts or numbers...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .testTag("search_contacts_input"),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = {
                    try {
                        pickPhoneContactLauncher.launch(ContactIntentHelper.buildPickPhoneContactIntent())
                    } catch (_: ActivityNotFoundException) {
                        onShowMessage(context.getString(R.string.contacts_app_unavailable))
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("pick_phone_contact_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Contacts,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Phone Contacts", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            FilledTonalButton(
                onClick = {
                    editingContact = null
                    prefillName = ""
                    prefillPhone = ""
                    showAddDialog = true
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("add_contact_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.PersonAdd,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Person", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        OutlinedButton(
            onClick = onOpenLinkClick,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
                .height(48.dp)
                .testTag("contacts_open_link_button"),
        ) {
            Icon(
                imageVector = Icons.Default.Link,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open Shared Link to Call or Message", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        when (contactsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                ) {
                    Text(
                        text = contactsState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            is UiState.Success -> {
                val filtered = remember(contactsState.data, searchQuery) {
                    if (searchQuery.isBlank()) {
                        contactsState.data
                    } else {
                        val q = searchQuery.trim()
                        contactsState.data.filter {
                            it.name.contains(q, ignoreCase = true) ||
                                it.phoneNumber.contains(q, ignoreCase = true) ||
                                it.note.contains(q, ignoreCase = true)
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    EmptyContactsCard(
                        hasSearch = searchQuery.isNotBlank(),
                        onPickFromPhone = {
                            try {
                                pickPhoneContactLauncher.launch(ContactIntentHelper.buildPickPhoneContactIntent())
                            } catch (_: ActivityNotFoundException) {
                                onShowMessage(context.getString(R.string.contacts_app_unavailable))
                            }
                        },
                        onAddManual = {
                            editingContact = null
                            prefillName = ""
                            prefillPhone = ""
                            showAddDialog = true
                        },
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(filtered, key = { it.id }) { contact ->
                            ContactPersonCard(
                                contact = contact,
                                onCardClick = { onContactClick(contact) },
                                onCallClick = {
                                    ContactIntentHelper.dialContactNumber(context, contact.phoneNumber)
                                        .onFailure { err ->
                                            onShowMessage(err.message ?: "Unable to start call.")
                                        }
                                },
                                onMessageClick = { messagingContact = contact },
                                onShareInviteClick = {
                                    shareAsContactCard = false
                                    sharingToContact = contact
                                },
                                onShareContactCardClick = {
                                    shareAsContactCard = true
                                    sharingToContact = contact
                                },
                                onEditClick = {
                                    editingContact = contact
                                    prefillName = contact.name
                                    prefillPhone = contact.phoneNumber
                                    showAddDialog = true
                                },
                                onDeleteClick = { onDeleteContact(contact.id) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddOrEditContactDialog(
            existing = editingContact,
            initialName = prefillName,
            initialPhone = prefillPhone,
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, note, colorHex ->
                showAddDialog = false
                onSaveContact(editingContact?.id, name, phone, note, colorHex)
            },
        )
    }

    messagingContact?.let { person ->
        MessageContactDialog(
            contact = person,
            myProfile = myProfile,
            onDismiss = { messagingContact = null },
            onSendSms = { body ->
                messagingContact = null
                ContactIntentHelper.openSmsComposer(context, person.phoneNumber, body)
                    .onFailure { err ->
                        onShowMessage(err.message ?: "Unable to open messaging app.")
                    }
            },
        )
    }

    sharingToContact?.let { person ->
        if (shareAsContactCard) {
            val contactLink = ShareLinkHelper.buildContactShareLink(person)
            val contactShareMessage = ShareLinkHelper.buildContactShareMessage(person)
            ShareLinkDialog(
                title = "Share ${person.name}'s Link",
                subtitle = "Anyone opening this link can immediately call or SMS ${person.name} (${person.phoneNumber}).",
                linkUrl = contactLink,
                shareMessage = contactShareMessage,
                onTestOpenLink = onOpenSharedLink,
                onCopied = { onShowMessage(context.getString(R.string.link_copied_toast)) },
                onShareError = onShowMessage,
                onDismiss = { sharingToContact = null },
            )
        } else {
            val linkUrl = ShareLinkHelper.buildProfileLink(
                userId = myProfile.userId,
                handle = myProfile.handle,
                displayName = myProfile.displayName,
            )
            val inviteText = ShareLinkHelper.buildContactInviteMessage(myProfile, person.name)
            ShareLinkDialog(
                title = "Share Link with ${person.name}",
                subtitle = "Send your Chatbot invite link to ${person.name} so they can connect with @${myProfile.handle}.",
                linkUrl = linkUrl,
                shareMessage = inviteText,
                warningMessage = if (!myProfile.discoverable) {
                    "Directory Visibility is currently off in your Profile. Turn it on so ${person.name} can find and message you via this link."
                } else {
                    null
                },
                smsActionLabel = "Send Link via SMS to ${person.name}",
                onSendSms = {
                    ContactIntentHelper.openSmsComposer(context, person.phoneNumber, inviteText)
                        .onFailure { err ->
                            onShowMessage(err.message ?: "Unable to open messaging app.")
                        }
                },
                onTestOpenLink = onOpenSharedLink,
                onCopied = { onShowMessage(context.getString(R.string.link_copied_toast)) },
                onShareError = onShowMessage,
                onDismiss = { sharingToContact = null },
            )
        }
    }
}

@Composable
private fun ContactPersonCard(
    contact: ContactPerson,
    onCardClick: () -> Unit,
    onCallClick: () -> Unit,
    onMessageClick: () -> Unit,
    onShareInviteClick: () -> Unit,
    onShareContactCardClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    Card(
        onClick = onCardClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("contact_card_${contact.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            UserAvatar(
                displayName = contact.name,
                avatarColorHex = contact.avatarColorHex,
                size = 46.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = contact.phoneNumber,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (contact.note.isNotBlank()) {
                    Text(
                        text = contact.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            FilledTonalIconButton(
                onClick = onMessageClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("message_contact_${contact.id}"),
            ) {
                Icon(
                    imageVector = Icons.Default.Sms,
                    contentDescription = stringResource(R.string.cd_message_contact),
                )
            }
            FilledIconButton(
                onClick = onCallClick,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("call_contact_${contact.id}"),
            ) {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = stringResource(R.string.cd_call_contact),
                )
            }
            FilledTonalIconButton(
                onClick = onShareContactCardClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("share_link_contact_${contact.id}"),
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = stringResource(R.string.cd_share_link),
                )
            }
            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("contact_more_${contact.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More contact actions",
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Share Contact Link") },
                        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onShareContactCardClick()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Invite to Chatbot") },
                        leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onShareInviteClick()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Edit Contact") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onEditClick()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete Contact", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            showMenu = false
                            onDeleteClick()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyContactsCard(
    hasSearch: Boolean,
    onPickFromPhone: () -> Unit,
    onAddManual: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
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
                        imageVector = Icons.Default.Contacts,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Text(
                text = if (hasSearch) "No matching contacts" else "Message & call your contacts",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = if (hasSearch) {
                    "Try a different name, phone number, or clear the search box."
                } else {
                    "Import people from your phone's Contacts app or add them manually to send messages and start calls in one tap."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!hasSearch) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onPickFromPhone) {
                        Text("Import Contact")
                    }
                    OutlinedButton(onClick = onAddManual) {
                        Text("Add Manually")
                    }
                }
            }
        }
    }
}

@Composable
private fun AddOrEditContactDialog(
    existing: ContactPerson?,
    initialName: String,
    initialPhone: String,
    onDismiss: () -> Unit,
    onSave: (name: String, phoneNumber: String, note: String, avatarColorHex: String) -> Unit,
) {
    var name by remember(existing, initialName) { mutableStateOf(existing?.name ?: initialName) }
    var phone by remember(existing, initialPhone) { mutableStateOf(existing?.phoneNumber ?: initialPhone) }
    var note by remember(existing) { mutableStateOf(existing?.note.orEmpty()) }
    var colorHex by remember(existing) {
        mutableStateOf(existing?.avatarColorHex ?: AvatarPalette.first())
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Save Contact" else "Edit Contact") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) name = it },
                    label = { Text("Full Name") },
                    placeholder = { Text("e.g. Maya Patel") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_name_input"),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 32) phone = it },
                    label = { Text("Phone Number") },
                    placeholder = { Text("+1 555 014 8920") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_phone_input"),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 120) note = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("Work, Family, Mobile...") },
                    singleLine = true,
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
                                    } else {
                                        Modifier
                                    },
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
                onClick = {
                    val cleanName = name.trim()
                    val cleanPhone = ContactIntentHelper.sanitizePhoneNumber(phone)
                    when {
                        cleanName.isEmpty() -> errorText = "Contact name is required."
                        cleanPhone.length < 3 -> errorText = "Enter a valid phone number."
                        else -> onSave(cleanName, cleanPhone, note.trim(), colorHex)
                    }
                },
                modifier = Modifier.testTag("save_contact_button"),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MessageContactDialog(
    contact: ContactPerson,
    myProfile: UserProfile,
    onDismiss: () -> Unit,
    onSendSms: (String) -> Unit,
) {
    var messageBody by remember(contact.id) { mutableStateOf("") }
    val inviteText = remember(myProfile.userId, myProfile.handle, contact.name) {
        ShareLinkHelper.buildContactInviteMessage(myProfile, contact.name)
    }
    val templates = remember(inviteText) {
        listOf(
            "Share Chatbot Invite Link" to inviteText,
            "Let's chat on Chatbot" to "Hey! Let's chat on Chatbot (@${myProfile.handle}).",
            "Quick call?" to "Can we hop on a quick call?",
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Message ${contact.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = contact.phoneNumber,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    templates.forEach { (label, body) ->
                        SuggestionChip(
                            onClick = { messageBody = body },
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
                OutlinedTextField(
                    value = messageBody,
                    onValueChange = { if (it.length <= 500) messageBody = it },
                    label = { Text("Message text") },
                    placeholder = { Text("Write a message to send via SMS...") },
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_sms_body_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSendSms(messageBody) },
                modifier = Modifier.testTag("send_contact_sms_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open Messages")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
