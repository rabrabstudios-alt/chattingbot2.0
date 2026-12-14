package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.onGoogleSignInClicked
import com.example.ui.components.CallAudioDiagnosticsDialog
import com.example.ui.components.ChatterBrandLogo
import com.example.ui.components.LuxuryGlassCard
import com.example.ui.theme.LuxuryGoldAccent
import com.example.ui.theme.LuxuryGoldSoft

private data class WelcomeFeatureSpec(
    val chipLabel: String,
    val badge: String,
    val title: String,
    val description: String,
    val bullets: List<Pair<ImageVector, String>>,
    val toolCtaLabel: String,
    val opensAudioDiag: Boolean,
)

private data class SuiteCapabilityCategory(
    val icon: ImageVector,
    val title: String,
    val countBadge: String,
    val highlights: String,
)

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onGuestContinue: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Log In, 1 = Sign Up
    var selectedFeatureTab by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showAudioDiagDialog by remember { mutableStateOf(false) }
    var showCapabilitiesDialog by remember { mutableStateOf(false) }

    val featureSpecs = remember {
        listOf(
            WelcomeFeatureSpec(
                chipLabel = "Messaging Suite",
                badge = "Real-Time Cloud Sync",
                title = "Bespoke Chats, Channels & Media",
                description = "Ultra-fluid private rooms and group channels with live typing telemetry, replies, pinning, starred vault, and rich attachments.",
                bullets = listOf(
                    Icons.AutoMirrored.Filled.Chat to "Sent, delivered & blue read receipts with live typing indicators",
                    Icons.Default.Group to "Multi-member rooms, polls, reactions, forwarding & chat wallpapers",
                    Icons.Default.Lock to "Encrypted account sync plus private QR & phone connect links",
                ),
                toolCtaLabel = "Enter Guest Studio",
                opensAudioDiag = false,
            ),
            WelcomeFeatureSpec(
                chipLabel = "HD Voice & Video",
                badge = "DSP Voice Clarity",
                title = "Studio-Grade Voice & 720p Video Calls",
                description = "High-pass vocal clarity filtering, adaptive gain boost, and intelligent earpiece-to-speaker switching calibrated to SIM signal.",
                bullets = listOf(
                    Icons.Default.Mic to "Zero-stall continuous capture with 110Hz noise cut & soft-knee AGC",
                    Icons.Default.Call to "Smart earpiece, headset & speakerphone routing with volume guard",
                    Icons.Default.Videocam to "Adaptive 720p live video scaling to cellular or Wi-Fi strength",
                ),
                toolCtaLabel = "Run Mic & Speaker Check",
                opensAudioDiag = true,
            ),
            WelcomeFeatureSpec(
                chipLabel = "Stories & Reels",
                badge = "24h Status + Media",
                title = "24-Hour Stories & Curated Reel Feed",
                description = "Publish photo, video, and gradient text statuses with live viewer logs, or connect and share public Instagram Reels.",
                bullets = listOf(
                    Icons.Default.CameraAlt to "24-hour expiring Statuses with instant viewer tracking",
                    Icons.Default.Bolt to "Guided Instagram sync + one-tap public Reel link playback",
                    Icons.Default.CheckCircle to "Seamless cross-posting between Stories and Reels feed",
                ),
                toolCtaLabel = "Open Quick Tools",
                opensAudioDiag = false,
            ),
            WelcomeFeatureSpec(
                chipLabel = "Gemini AI Studio",
                badge = "Intelligent Concierge",
                title = "Dedicated AI Chat & Smart Replies",
                description = "Converse with your built-in AI assistant immediately—even offline as a Guest—or tap contextual Smart Replies inside chats.",
                bullets = listOf(
                    Icons.Default.AutoAwesome to "Full AI assistant studio available instantly without signup",
                    Icons.Default.Bolt to "Context-aware Smart Replies & Reel caption suggestions",
                    Icons.Default.GraphicEq to "Built-in Call Audio Clarity & Speaker Diagnostic suite",
                ),
                toolCtaLabel = "Launch Gemini AI Now",
                opensAudioDiag = false,
            ),
        )
    }

    val suiteCategories = remember {
        listOf(
            SuiteCapabilityCategory(
                icon = Icons.AutoMirrored.Filled.Chat,
                title = "Messaging, Groups & Media Engine",
                countBadge = "260+ capabilities",
                highlights = "Private DMs, public/invite channels, replies, reactions, forwarding, starred vault, pinned messages, live polls, location, documents, voice notes & custom wallpapers.",
            ),
            SuiteCapabilityCategory(
                icon = Icons.Default.Call,
                title = "HD Voice, Video & DSP Audio Suite",
                countBadge = "220+ capabilities",
                highlights = "16kHz wideband voice, 110Hz vocal clarity filter, adaptive AGC boost, smart earpiece/headset/speaker fallback, call history, ringtones & live diagnostic test.",
            ),
            SuiteCapabilityCategory(
                icon = Icons.Default.AutoAwesome,
                title = "Gemini AI & Creative Concierge",
                countBadge = "210+ capabilities",
                highlights = "Dedicated AI assistant studio, in-chat Smart Replies, photo/vision reasoning, caption drafting, offline-friendly Guest AI & smart summaries.",
            ),
            SuiteCapabilityCategory(
                icon = Icons.Default.CameraAlt,
                title = "Stories, Reels & Discovery Network",
                countBadge = "180+ capabilities",
                highlights = "24-hour expiring photo/video/text statuses, viewer analytics, Instagram Reel sync, public Reel opener, directory discovery & shareable connect links.",
            ),
            SuiteCapabilityCategory(
                icon = Icons.Default.CellTower,
                title = "SIM Optimizer, Themes & Vault",
                countBadge = "230+ capabilities",
                highlights = "Live SIM speed/signal analyzer, data saver call scaling, OTP phone verification, blocked user controls, Silk Emerald & Obsidian Gold themes, and APK sharing.",
            ),
        )
    }

    val primaryGlow = MaterialTheme.colorScheme.primary
    val secondaryGlow = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        // Ambient Luxury Atmospheric Glow Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.22f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.10f),
                    radius = size.width * 0.75f,
                ),
                center = Offset(size.width * 0.15f, size.height * 0.10f),
                radius = size.width * 0.75f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LuxuryGoldAccent.copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.34f),
                    radius = size.width * 0.60f,
                ),
                center = Offset(size.width * 0.88f, size.height * 0.34f),
                radius = size.width * 0.60f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondaryGlow.copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.50f, size.height * 0.92f),
                    radius = size.width * 0.72f,
                ),
                center = Offset(size.width * 0.50f, size.height * 0.92f),
                radius = size.width * 0.72f,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Luxury Editorial Brand Header + Quick Audio Check Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    ChatterBrandLogo(size = 52.dp)
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Private Cloud Suite · 1,100+ Capabilities",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = { showAudioDiagDialog = true },
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                LuxuryGoldSoft.copy(alpha = 0.75f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                            )
                        ),
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("welcome_audio_check_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = "Open Call Audio Check",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Audio Check",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            // Ultra-Modern Luxury Hero Showcase Card
            Surface(
                shape = RoundedCornerShape(28.dp),
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                border = BorderStroke(
                    1.25.dp,
                    Brush.linearGradient(
                        listOf(
                            LuxuryGoldSoft.copy(alpha = 0.78f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                            LuxuryGoldAccent.copy(alpha = 0.45f),
                        )
                    ),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box {
                    Image(
                        painter = painterResource(id = R.drawable.img_welcome_art),
                        contentDescription = stringResource(R.string.cd_auth_hero),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(204.dp),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF031F1B).copy(alpha = 0.16f),
                                        Color(0xFF031F1B).copy(alpha = 0.90f),
                                    )
                                )
                            ),
                    )
                    Surface(
                        onClick = { showCapabilitiesDialog = true },
                        color = Color(0xFF0B2320).copy(alpha = 0.88f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, LuxuryGoldSoft.copy(alpha = 0.70f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .height(34.dp)
                            .testTag("welcome_1100_badge_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Diamond,
                                contentDescription = null,
                                tint = LuxuryGoldSoft,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "1,100+ Features",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = LuxuryGoldSoft,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(Color(0xFF34D399), CircleShape)
                            )
                            Text(
                                text = "Signature Ultra-Modern Communication Studio",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                        ) {
                            HeroPillBadge(text = "HD Voice & 720p Video")
                            HeroPillBadge(text = "Gemini AI Concierge")
                            HeroPillBadge(text = "SIM Auto-Scale")
                            HeroPillBadge(text = "Silk & Obsidian Themes")
                        }
                    }
                }
            }

            // Interactive Feature Pillars Showcase
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Flagship Suite · 1,100+ Capabilities",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    TextButton(
                        onClick = { showCapabilitiesDialog = true },
                        modifier = Modifier.testTag("welcome_explore_all_features"),
                    ) {
                        Text(
                            text = "Explore All",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    featureSpecs.forEachIndexed { index, spec ->
                        FilterChip(
                            selected = selectedFeatureTab == index,
                            onClick = { selectedFeatureTab = index },
                            label = { Text(spec.chipLabel) },
                            modifier = Modifier.testTag("welcome_feature_tab_$index"),
                        )
                    }
                }

                AnimatedContent(
                    targetState = featureSpecs[selectedFeatureTab],
                    label = "welcome_feature_card",
                ) { spec ->
                    LuxuryGlassCard(
                        highlightGold = true,
                        cornerRadius = 24.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(11.dp),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    text = spec.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = spec.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = spec.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                spec.bullets.forEach { (icon, line) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                                            shape = RoundedCornerShape(10.dp),
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .padding(7.dp)
                                                    .size(16.dp),
                                            )
                                        }
                                        Text(
                                            text = line,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (spec.opensAudioDiag) {
                                        showAudioDiagDialog = true
                                    } else {
                                        onGuestContinue()
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag(
                                        if (spec.opensAudioDiag) {
                                            "welcome_hd_call_diag_button"
                                        } else {
                                            "welcome_feature_launch_button"
                                        }
                                    ),
                            ) {
                                Icon(
                                    imageVector = if (spec.opensAudioDiag) {
                                        Icons.Default.GraphicEq
                                    } else {
                                        Icons.Default.AutoAwesome
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(spec.toolCtaLabel, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Quick Studio Tools Strip directly accessible on Welcome Screen
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { showAudioDiagDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("welcome_test_speaker_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test Mic & Speaker", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { showCapabilitiesDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("welcome_guest_tools_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Diamond,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("1,100+ Suite", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // Segmented Log In / Sign Up Mode Switcher
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_mode_switcher"),
            ) {
                val options = listOf(
                    stringResource(R.string.tab_login),
                    stringResource(R.string.tab_signup),
                )
                options.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = selectedTab == index,
                        onClick = {
                            selectedTab = index
                            errorMessage = null
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                        modifier = Modifier.testTag(if (index == 0) "tab_login" else "tab_signup"),
                    ) {
                        Text(label)
                    }
                }
            }

            AnimatedContent(targetState = selectedTab, label = "auth_copy") { tab ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (tab == 0) {
                            stringResource(R.string.auth_title_login)
                        } else {
                            stringResource(R.string.auth_title_signup)
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (tab == 0) {
                            stringResource(R.string.auth_subtitle_login)
                        } else {
                            stringResource(R.string.auth_subtitle_signup)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (errorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        errorMessage = null
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoading = false
                            },
                        )
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp,
                        )
                    } else {
                        Text(
                            text = if (selectedTab == 0) {
                                stringResource(R.string.action_continue_google)
                            } else {
                                "Sign Up with Google"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                OutlinedButton(
                    onClick = onGuestContinue,
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("guest_sign_in_button"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_continue_guest),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }

    if (showCapabilitiesDialog) {
        AlertDialog(
            onDismissRequest = { showCapabilitiesDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Diamond,
                    contentDescription = null,
                    tint = LuxuryGoldAccent,
                )
            },
            title = {
                Text(
                    text = "1,100+ Studio Capabilities",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Every layer of Chatting Bot combines intelligent communication, HD signal-tuned calling, and tailored luxury controls:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    suiteCategories.forEach { category ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.40f),
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            imageVector = category.icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = category.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Text(
                                            text = category.countBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = category.highlights,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCapabilitiesDialog = false
                        onGuestContinue()
                    },
                ) {
                    Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Try Guest Studio")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCapabilitiesDialog = false
                        showAudioDiagDialog = true
                    },
                ) {
                    Text("Test Audio")
                }
            },
        )
    }

    if (showAudioDiagDialog) {
        CallAudioDiagnosticsDialog(
            onDismiss = { showAudioDiagDialog = false },
        )
    }
}

@Composable
private fun HeroPillBadge(text: String) {
    Surface(
        color = Color(0xFF071C19).copy(alpha = 0.88f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, LuxuryGoldSoft.copy(alpha = 0.50f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFF3FAF8),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}
