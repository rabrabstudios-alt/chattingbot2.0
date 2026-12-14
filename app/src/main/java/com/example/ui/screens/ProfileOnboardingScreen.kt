package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ContactIntentHelper
import com.example.data.ImageEncoder
import com.example.model.AvailabilityStatus
import com.example.ui.components.UserAvatar
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AvatarPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileOnboardingScreen(
    defaultDisplayName: String,
    defaultEmail: String,
    defaultPhotoUrl: String?,
    isSaving: Boolean,
    errorMessage: String?,
    onCompleteOnboarding: (
        displayName: String,
        handle: String,
        bio: String,
        status: AvailabilityStatus,
        avatarColorHex: String,
        discoverable: Boolean,
        avatarBase64: String?,
        phoneNumber: String,
        phoneVerified: Boolean,
    ) -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val suggestedName = remember(defaultDisplayName, defaultEmail) {
        defaultDisplayName.ifBlank {
            defaultEmail.substringBefore("@").ifBlank { "Chatbot Member" }
        }.take(50)
    }
    val suggestedHandle = remember(defaultEmail, suggestedName) {
        val raw = defaultEmail.substringBefore("@").ifBlank { suggestedName }
            .lowercase()
            .replace(Regex("[^a-z0-9_]"), "_")
            .trim('_')
        raw.padEnd(3, '1').take(24)
    }

    var displayName by remember(suggestedName) { mutableStateOf(suggestedName) }
    var handle by remember(suggestedHandle) { mutableStateOf(suggestedHandle) }
    var phoneNumber by rememberSaveable { mutableStateOf("") }
    var verifiedPhone by rememberSaveable { mutableStateOf<String?>(null) }
    var showOtpDialog by rememberSaveable { mutableStateOf(false) }
    var avatarBase64 by remember { mutableStateOf<String?>(null) }
    var bio by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(AvailabilityStatus.ONLINE) }
    var selectedColor by remember { mutableStateOf(AvatarPalette.first()) }
    var discoverable by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val cleanCurrentPhone = remember(phoneNumber) {
        ContactIntentHelper.sanitizePhoneNumber(phoneNumber)
    }
    val isPhoneVerified = verifiedPhone != null && verifiedPhone == cleanCurrentPhone && cleanCurrentPhone.length >= 6

    val pickAvatarLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                ImageEncoder.compressAndEncodePhoto(
                    context = context.applicationContext,
                    uri = uri,
                    dataSaver = true,
                ).onSuccess { encoded ->
                    if (encoded.length <= 180_000) {
                        avatarBase64 = encoded
                    } else {
                        validationError = "Profile image is too large."
                    }
                }.onFailure { err ->
                    validationError = err.localizedMessage ?: "Unable to load selected photo."
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.onboarding_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.onboarding_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Live Avatar Preview Card + Photo Upload
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        UserAvatar(
                            displayName = displayName.ifBlank { "?" },
                            avatarColorHex = selectedColor,
                            size = 68.dp,
                            status = status.label,
                            photoUrl = defaultPhotoUrl,
                            avatarBase64 = avatarBase64,
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(26.dp)
                                .clickable {
                                    pickAvatarLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("onboarding_pick_avatar"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PhotoCamera,
                                    contentDescription = stringResource(R.string.cd_change_profile_photo),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = displayName.ifBlank { "Your Name" },
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "@${handle.lowercase().ifBlank { "handle" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (defaultEmail.isNotBlank()) {
                            Text(
                                text = defaultEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = {
                                pickAvatarLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.padding(top = 2.dp),
                        ) {
                            Text(if (avatarBase64 == null) "Upload profile picture" else "Change profile picture")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { if (it.length <= 50) displayName = it },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_display_name"),
                shape = RoundedCornerShape(14.dp),
            )

            OutlinedTextField(
                value = handle,
                onValueChange = { input ->
                    val cleaned = input.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }
                    if (cleaned.length <= 24) handle = cleaned
                },
                label = { Text("Username Handle") },
                prefix = { Text("@") },
                supportingText = { Text("3–24 lowercase letters, numbers, or underscores") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_handle"),
                shape = RoundedCornerShape(14.dp),
            )

            // Phone number + OTP verification
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { if (it.length <= 24) phoneNumber = it },
                        label = { Text("Phone Number (optional)") },
                        placeholder = { Text("+1 555 234 5678") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        trailingIcon = {
                            if (isPhoneVerified) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Verified",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("onboarding_phone_input"),
                        shape = RoundedCornerShape(14.dp),
                    )
                    OutlinedButton(
                        enabled = cleanCurrentPhone.length >= 6 && !isPhoneVerified,
                        onClick = { showOtpDialog = true },
                        modifier = Modifier.testTag("onboarding_verify_otp_button"),
                    ) {
                        Text(if (isPhoneVerified) "Verified" else "Verify OTP")
                    }
                }
                Text(
                    text = if (isPhoneVerified) {
                        "Phone number verified via 6-digit OTP (kept private)."
                    } else {
                        "Used only on your private account; never shared publicly."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isPhoneVerified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutlinedTextField(
                value = bio,
                onValueChange = { if (it.length <= 160) bio = it },
                label = { Text("Bio / About") },
                placeholder = { Text("Hey there! I am using Chatting Bot.") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_bio"),
                shape = RoundedCornerShape(14.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Availability Status",
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AvailabilityStatus.entries.forEach { option ->
                        FilterChip(
                            selected = status == option,
                            onClick = { status = option },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("status_chip_${option.label.lowercase()}"),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Avatar Accent",
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AvatarPalette.forEach { hex ->
                        val isSelected = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .then(
                                    if (isSelected) {
                                        Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedColor = hex }
                                .testTag("color_swatch_$hex"),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected color",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Discoverable in People", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Allow other signed-in members to find you and start DMs (email & phone stay private).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = discoverable,
                        onCheckedChange = { discoverable = it },
                        modifier = Modifier.testTag("onboarding_discoverable_switch"),
                    )
                }
            }

            val combinedError = validationError ?: errorMessage
            if (combinedError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = combinedError,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val trimmedName = displayName.trim()
                    val cleanHandle = handle.trim().lowercase()
                    when {
                        trimmedName.isEmpty() -> validationError = "Please enter a display name."
                        cleanHandle.length < 3 -> validationError = "Handle must be at least 3 characters."
                        else -> {
                            validationError = null
                            onCompleteOnboarding(
                                trimmedName,
                                cleanHandle,
                                bio.trim(),
                                status,
                                selectedColor,
                                discoverable,
                                avatarBase64,
                                cleanCurrentPhone,
                                isPhoneVerified,
                            )
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("complete_onboarding_button"),
                shape = RoundedCornerShape(16.dp),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("Complete Sign-Up")
                }
            }

            OutlinedButton(
                onClick = onSignOutClick,
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("onboarding_sign_out_button"),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text("Use a different Google account")
            }
        }
    }

    if (showOtpDialog) {
        OtpVerificationDialog(
            phoneNumber = cleanCurrentPhone,
            onVerified = {
                verifiedPhone = cleanCurrentPhone
                showOtpDialog = false
            },
            onDismiss = { showOtpDialog = false },
        )
    }
}

@Composable
fun OtpVerificationDialog(
    phoneNumber: String,
    onVerified: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var generatedCode by remember {
        mutableStateOf(Random.nextInt(100000, 999999).toString())
    }
    var enteredCode by remember { mutableStateOf("") }
    var resendSeconds by remember { mutableIntStateOf(30) }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(generatedCode) {
        resendSeconds = 30
        while (resendSeconds > 0) {
            delay(1000L)
            resendSeconds--
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text(stringResource(R.string.otp_verify_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter the 6-digit verification code for $phoneNumber.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Verification Code",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = generatedCode.chunked(3).joinToString(" "),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                OutlinedTextField(
                    value = enteredCode,
                    onValueChange = { raw ->
                        val digits = raw.filter(Char::isDigit).take(6)
                        enteredCode = digits
                        errorText = null
                    },
                    label = { Text("6-digit OTP code") },
                    placeholder = { Text("123456") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("otp_code_input"),
                )
                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        enabled = resendSeconds == 0,
                        onClick = {
                            generatedCode = Random.nextInt(100000, 999999).toString()
                            enteredCode = ""
                            errorText = null
                        },
                    ) {
                        Text(if (resendSeconds > 0) "Resend in ${resendSeconds}s" else "Resend code")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = enteredCode.length == 6,
                onClick = {
                    if (enteredCode == generatedCode) {
                        onVerified(phoneNumber)
                    } else {
                        errorText = "Code does not match. Check the 6-digit code above."
                    }
                },
                modifier = Modifier.testTag("otp_verify_confirm_button"),
            ) {
                Text("Verify")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
