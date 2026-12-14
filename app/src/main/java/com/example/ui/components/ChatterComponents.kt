package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ImageEncoder
import com.example.model.AvailabilityStatus
import com.example.ui.theme.MintGreenPrimary
import com.example.ui.theme.StatusAway
import com.example.ui.theme.StatusFocus
import com.example.ui.theme.StatusOffline
import com.example.ui.theme.StatusOnline
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun parseHexColor(hex: String, fallback: Color = MintGreenPrimary): Color =
    try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }

fun statusColor(status: String): Color =
    when (AvailabilityStatus.fromLabel(status)) {
        AvailabilityStatus.ONLINE -> StatusOnline
        AvailabilityStatus.FOCUS -> StatusFocus
        AvailabilityStatus.AWAY -> StatusAway
        AvailabilityStatus.OFFLINE -> StatusOffline
    }

@Composable
fun ChatterBrandLogo(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    showShadow: Boolean = true,
) {
    val cornerRadius = (size.value * 0.28f).dp
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (showShadow) {
                    Modifier.shadow(elevation = 8.dp, shape = shape, clip = false)
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(Color(0xFF032621))
            .border(
                width = 1.4.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        com.example.ui.theme.LuxuryGoldSoft.copy(alpha = 0.85f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        com.example.ui.theme.LuxuryGoldAccent.copy(alpha = 0.65f),
                    )
                ),
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_brand_logo),
            contentDescription = stringResource(R.string.app_name),
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size),
        )
    }
}

@Composable
fun LuxuryGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    highlightGold: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderColors = if (highlightGold) {
        listOf(
            com.example.ui.theme.LuxuryGoldSoft.copy(alpha = 0.65f),
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
            com.example.ui.theme.LuxuryGoldAccent.copy(alpha = 0.30f),
        )
    } else {
        listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
            MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        )
    }
    androidx.compose.material3.Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 2.dp,
        shadowElevation = 3.dp,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(borderColors),
        ),
        modifier = modifier,
    ) {
        androidx.compose.foundation.layout.Column(content = content)
    }
}

@Composable
fun UserAvatar(
    displayName: String,
    avatarColorHex: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    status: String? = null,
    photoUrl: String? = null,
    avatarBase64: String? = null,
) {
    val bgColor = parseHexColor(avatarColorHex)
    val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    val localBitmap = remember(avatarBase64) {
        avatarBase64?.takeIf { it.isNotBlank() }?.let(ImageEncoder::decodeBase64ToBitmap)
    }

    Box(modifier = modifier.size(size)) {
        when {
            localBitmap != null -> {
                Image(
                    bitmap = localBitmap.asImageBitmap(),
                    contentDescription = "$displayName avatar",
                    modifier = Modifier
                        .size(size)
                        .clip(CircleShape)
                        .background(bgColor),
                    contentScale = ContentScale.Crop,
                )
            }
            !photoUrl.isNullOrBlank() -> {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "$displayName avatar",
                    modifier = Modifier
                        .size(size)
                        .clip(CircleShape)
                        .background(bgColor),
                    contentScale = ContentScale.Crop,
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .size(size)
                        .clip(CircleShape)
                        .background(bgColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = initial,
                        color = Color.White,
                        fontSize = (size.value * 0.42f).sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        if (status != null) {
            val dotSize = (size.value * 0.28f).dp.coerceIn(10.dp, 16.dp)
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(statusColor(status))
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
            )
        }
    }
}

@Composable
fun TypingDots(
    modifier: Modifier = Modifier,
    dotColor: Color = MaterialTheme.colorScheme.primary,
) {
    val transition = rememberInfiniteTransition(label = "typing_dots")
    val phase1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dot1",
    )
    val phase2 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, delayMillis = 150, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dot2",
    )
    val phase3 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, delayMillis = 300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dot3",
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(phase1, phase2, phase3).forEach { phase ->
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .offset(y = (-3f * phase).dp)
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = 0.55f + 0.45f * phase)),
            )
        }
    }
}

fun formatTimestamp(timestamp: Timestamp?): String {
    val date: Date = timestamp?.toDate() ?: return "Just now"
    val now = System.currentTimeMillis()
    val diff = now - date.time
    return when {
        diff < 60_000L -> "Just now"
        diff < 86_400_000L -> SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(date)
    }
}
