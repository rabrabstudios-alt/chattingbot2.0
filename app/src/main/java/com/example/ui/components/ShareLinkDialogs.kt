package com.example.ui.components

import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.ContactIntentHelper
import com.example.data.ShareLinkHelper
import com.example.ui.theme.AvatarPalette
import com.example.ui.viewmodel.ResolvedPersonTarget

@Composable
fun ShareLinkDialog(
    title: String,
    subtitle: String,
    linkUrl: String,
    shareMessage: String,
    optionalPhoneValue: String? = null,
    onOptionalPhoneChange: ((String) -> Unit)? = null,
    warningMessage: String? = null,
    warningActionLabel: String? = null,
    onWarningAction: (() -> Unit)? = null,
    smsActionLabel: String? = null,
    onSendSms: (() -> Unit)? = null,
    onTestOpenLink: ((String) -> Unit)? = null,
    onCopied: () -> Unit,
    onShareError: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (onOptionalPhoneChange != null) {
                    OutlinedTextField(
                        value = optionalPhoneValue.orEmpty(),
                        onValueChange = { if (it.length <= 32) onOptionalPhoneChange(it) },
                        label = { Text("Include your phone (optional)") },
                        placeholder = { Text("+1 555 014 8920 — lets them Call or SMS") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_link_phone_input"),
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = linkUrl,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                if (ShareLinkHelper.copyToClipboard(context, title, linkUrl)) {
                                    onCopied()
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("copy_share_link_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_link),
                            )
                        }
                    }
                }

                if (!warningMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = warningMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            if (!warningActionLabel.isNullOrBlank() && onWarningAction != null) {
                                TextButton(
                                    onClick = onWarningAction,
                                    modifier = Modifier.testTag("share_warning_action_button"),
                                ) {
                                    Text(warningActionLabel)
                                }
                            }
                        }
                    }
                }

                if (!smsActionLabel.isNullOrBlank() && onSendSms != null) {
                    FilledTonalButton(
                        onClick = {
                            onDismiss()
                            onSendSms()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("share_link_sms_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sms,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(smsActionLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                OutlinedButton(
                    onClick = {
                        if (ShareLinkHelper.copyToClipboard(context, title, shareMessage)) {
                            onCopied()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("copy_invite_message_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Copy Full Invite Message")
                }

                if (onTestOpenLink != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onTestOpenLink(linkUrl)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("preview_open_link_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Preview How Link Opens")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    ShareLinkHelper.shareText(
                        context = context,
                        chooserTitle = title,
                        text = shareMessage,
                        subject = title,
                    ).onFailure { err ->
                        onShareError(err.message ?: "Unable to open share sheet.")
                    }
                    onDismiss()
                },
                modifier = Modifier.testTag("share_via_system_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share Link")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
    )
}

@Composable
fun OpenSharedLinkDialog(
    onDismiss: () -> Unit,
    onOpenLink: (String) -> Unit,
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Link,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text("Open Shared Link") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Paste a Chatbot invite link (https://chatbot.app/...), room link, phone number, or @handle to chat, call, or message.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        if (it.length <= 500) {
                            input = it
                            errorText = null
                        }
                    },
                    label = { Text("Link, phone, or @handle") },
                    placeholder = { Text("https://chatbot.app/connect?... or @handle") },
                    maxLines = 3,
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                val clipboard = ContextCompat.getSystemService(context, ClipboardManager::class.java)
                                val clipText = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                if (clipText.isNotBlank()) {
                                    input = clipText.take(500)
                                    errorText = null
                                } else {
                                    errorText = "Clipboard is empty."
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("paste_shared_link_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = "Paste link from clipboard",
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_shared_link_input"),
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
                    val parsed = ShareLinkHelper.parseSharedLink(input)
                    if (parsed == null) {
                        errorText = "Enter a valid Chatbot link, phone number, or @handle."
                    } else {
                        onDismiss()
                        onOpenLink(input)
                    }
                },
                modifier = Modifier.testTag("confirm_open_shared_link_button"),
            ) {
                Text("Open & Connect")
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
fun CommunicatePersonDialog(
    target: ResolvedPersonTarget,
    onStartChat: () -> Unit,
    onStartVoiceCall: (() -> Unit)? = null,
    onStartVideoCall: (() -> Unit)? = null,
    onSaveToContacts: (name: String, phoneNumber: String) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var phoneInput by remember(target) { mutableStateOf(target.phoneNumber.orEmpty()) }
    var smsDraft by remember(target) { mutableStateOf("Hey ${target.displayName}, let's connect on Chatbot!") }
    val cleanPhone = remember(phoneInput) { ContactIntentHelper.sanitizePhoneNumber(phoneInput) }
    val hasValidPhone = cleanPhone.count { it.isDigit() } >= 3

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                UserAvatar(
                    displayName = target.displayName,
                    avatarColorHex = target.publicProfile?.avatarColorHex
                        ?: target.savedContact?.avatarColorHex
                        ?: AvatarPalette.first(),
                    size = 46.dp,
                    status = target.publicProfile?.status,
                    photoUrl = target.publicProfile?.photoUrl,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = target.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitleText = buildString {
                        if (!target.handle.isNullOrBlank()) append("@${target.handle}")
                        if (hasValidPhone) {
                            if (isNotEmpty()) append(" · ")
                            append(cleanPhone)
                        }
                    }.ifBlank { "Shared Chatbot Contact" }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (target.isSelf) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Link preview: this is what another person sees when they open your link to call, SMS, or chat with you.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                if (target.publicProfile != null && !target.isSelf) {
                    Button(
                        onClick = {
                            onDismiss()
                            onStartChat()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("communicate_chat_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_chat_in_app))
                    }
                    if (onStartVideoCall != null && onStartVoiceCall != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    onDismiss()
                                    onStartVideoCall()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("communicate_inapp_video_call_button"),
                            ) {
                                Icon(Icons.Default.Videocam, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Video Call", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = {
                                    onDismiss()
                                    onStartVoiceCall()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("communicate_inapp_voice_call_button"),
                            ) {
                                Icon(Icons.Default.Call, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Voice Call", maxLines = 1)
                            }
                        }
                    }
                } else if (!target.isSelf) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "You can call, send an SMS, or save this person to Contacts right away.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { if (it.length <= 32) phoneInput = it },
                    label = { Text("Phone Number (for Call & SMS)") },
                    placeholder = { Text("+1 555 014 8920") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("communicate_phone_input"),
                )

                OutlinedTextField(
                    value = smsDraft,
                    onValueChange = { if (it.length <= 500) smsDraft = it },
                    label = { Text("Quick SMS Message") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("communicate_sms_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        enabled = hasValidPhone,
                        onClick = {
                            ContactIntentHelper.dialContactNumber(context, cleanPhone)
                                .onFailure { err ->
                                    onShowMessage(err.message ?: "Unable to start phone call.")
                                }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("communicate_call_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Call", fontWeight = FontWeight.SemiBold)
                    }

                    FilledTonalButton(
                        enabled = hasValidPhone,
                        onClick = {
                            ContactIntentHelper.openSmsComposer(context, cleanPhone, smsDraft)
                                .onFailure { err ->
                                    onShowMessage(err.message ?: "Unable to open messaging app.")
                                }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("communicate_sms_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sms,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SMS", fontWeight = FontWeight.SemiBold)
                    }
                }

                if (target.savedContact == null && !target.isSelf && hasValidPhone) {
                    OutlinedButton(
                        onClick = {
                            onSaveToContacts(target.displayName, cleanPhone)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("communicate_save_contact_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save to Contacts")
                    }
                }

                val shareText = if (!target.handle.isNullOrBlank() && target.publicProfile != null) {
                    val link = ShareLinkHelper.buildProfileLink(
                        userId = target.publicProfile.userId,
                        handle = target.publicProfile.handle,
                        displayName = target.displayName,
                        phoneNumber = cleanPhone.takeIf { hasValidPhone },
                    )
                    "Connect with ${target.displayName} on Chatbot:\n$link"
                } else if (hasValidPhone) {
                    val link = "${ShareLinkHelper.WEB_BASE}/${ShareLinkHelper.HOST_CONNECT}?name=${
                        java.net.URLEncoder.encode(target.displayName, "UTF-8").replace("+", "%20")
                    }&phone=${
                        java.net.URLEncoder.encode(cleanPhone, "UTF-8").replace("+", "%20")
                    }"
                    "Reach ${target.displayName} ($cleanPhone) on Chatbot:\n$link"
                } else {
                    null
                }

                if (shareText != null) {
                    OutlinedButton(
                        onClick = {
                            ShareLinkHelper.shareText(
                                context = context,
                                chooserTitle = "Share ${target.displayName}",
                                text = shareText,
                                subject = "Connect with ${target.displayName}",
                            ).onFailure { err ->
                                onShowMessage(err.message ?: "Unable to open share sheet.")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("communicate_share_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share Person Link")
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
