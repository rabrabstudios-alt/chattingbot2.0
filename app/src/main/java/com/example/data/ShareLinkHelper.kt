package com.example.data

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.model.ChatRoom
import com.example.model.ContactPerson
import com.example.model.UserProfile
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder

sealed interface SharedLinkTarget {
    data class ConnectUser(
        val userId: String?,
        val handle: String?,
        val displayName: String?,
        val phoneNumber: String? = null,
    ) : SharedLinkTarget

    data class JoinRoom(
        val roomId: String,
        val title: String?,
    ) : SharedLinkTarget
}

object ShareLinkHelper {
    const val SCHEME_CHATBOT = "chatbot"
    const val SCHEME_LEGACY = "chatter"
    const val WEB_HOST = "chatbot.app"
    const val WEB_BASE = "https://chatbot.app"
    const val HOST_CONNECT = "connect"
    const val HOST_INVITE = "invite"
    const val HOST_ROOM = "room"

    private val LINK_REGEX = Regex(
        pattern = """(?:https?://chatbot\.app|chatbot://|chatter://)[A-Za-z0-9\-._~:/?#\[\]@!$&'()*+,;=%]+""",
        option = RegexOption.IGNORE_CASE,
    )

    fun buildProfileLink(
        userId: String,
        handle: String,
        displayName: String,
        phoneNumber: String? = null,
    ): String {
        val cleanId = userId.trim()
        val cleanHandle = sanitizeHandle(handle)
        val cleanName = displayName.trim().take(50)
        val cleanPhone = phoneNumber?.let(::sanitizePhone)?.takeIf { it.length >= 3 }
        val base = "$WEB_BASE/$HOST_CONNECT?uid=${encode(cleanId)}&handle=${encode(cleanHandle)}&name=${encode(cleanName)}"
        return if (cleanPhone != null) {
            "$base&phone=${encode(cleanPhone)}"
        } else {
            base
        }
    }

    fun buildProfileShareMessage(
        profile: UserProfile,
        phoneNumber: String? = null,
    ): String {
        val link = buildProfileLink(profile.userId, profile.handle, profile.displayName, phoneNumber)
        return "Connect with me on Chatting Bot (@${profile.handle}) to chat, call, or message:\n$link"
    }

    fun buildContactShareLink(contact: ContactPerson): String {
        val cleanName = contact.name.trim().take(50)
        val cleanPhone = sanitizePhone(contact.phoneNumber)
        return "$WEB_BASE/$HOST_CONNECT?name=${encode(cleanName)}&phone=${encode(cleanPhone)}"
    }

    fun buildContactShareMessage(contact: ContactPerson): String {
        val link = buildContactShareLink(contact)
        return "Reach ${contact.name} (${contact.phoneNumber}) on Chatting Bot:\n$link"
    }

    fun buildRoomLink(roomId: String, title: String): String {
        val cleanRoomId = roomId.trim()
        val cleanTitle = title.trim().take(60)
        return "$WEB_BASE/$HOST_ROOM/${encode(cleanRoomId)}?title=${encode(cleanTitle)}"
    }

    fun buildRoomShareMessage(room: ChatRoom): String {
        val link = buildRoomLink(room.id, room.title)
        return "Join \"${room.title}\" on Chatting Bot:\n$link"
    }

    fun buildContactInviteMessage(
        myProfile: UserProfile,
        contactName: String,
        phoneNumber: String? = null,
    ): String {
        val greeting = contactName.trim().take(40).ifBlank { "there" }
        val link = buildProfileLink(myProfile.userId, myProfile.handle, myProfile.displayName, phoneNumber)
        return "Hey $greeting, let's connect on Chatting Bot! Open this link to chat, call, or message:\n$link"
    }

    fun parseSharedLink(rawInput: String): SharedLinkTarget? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        val matchedUri = LINK_REGEX.find(trimmed)?.value
        if (matchedUri != null) {
            return parseSupportedUri(matchedUri)
        }

        if (trimmed.startsWith("tel:", ignoreCase = true)) {
            val phone = sanitizePhone(trimmed.substringAfter(':'))
            if (phone.count { it.isDigit() } >= 3) {
                return SharedLinkTarget.ConnectUser(
                    userId = null,
                    handle = null,
                    displayName = phone,
                    phoneNumber = phone,
                )
            }
        }

        if (trimmed.startsWith("@")) {
            val handle = sanitizeHandle(trimmed.removePrefix("@"))
            if (handle.length in 3..24) {
                return SharedLinkTarget.ConnectUser(userId = null, handle = handle, displayName = null)
            }
        }

        val maybePhone = sanitizePhone(trimmed)
        if (maybePhone.count { it.isDigit() } >= 7 &&
            trimmed.all { it.isDigit() || it in "+- ()" }
        ) {
            return SharedLinkTarget.ConnectUser(
                userId = null,
                handle = null,
                displayName = maybePhone,
                phoneNumber = maybePhone,
            )
        }

        return null
    }

    private fun parseSupportedUri(rawUri: String): SharedLinkTarget? = runCatching {
        val uri = URI(rawUri)
        val scheme = uri.scheme?.lowercase().orEmpty()
        val host = uri.host?.lowercase().orEmpty()
        val segments = uri.rawPath.orEmpty().trim('/').split('/').filter { it.isNotEmpty() }
        val params = parseQueryParams(uri.rawQuery)

        val route: String
        val pathTail: String?
        if (scheme == "https" || scheme == "http") {
            if (host != WEB_HOST && host != "www.$WEB_HOST") return null
            route = segments.firstOrNull()?.lowercase().orEmpty()
            pathTail = segments.getOrNull(1)?.let(::decode)?.trim()
        } else if (scheme == SCHEME_CHATBOT || scheme == SCHEME_LEGACY) {
            route = host
            pathTail = segments.firstOrNull()?.let(::decode)?.trim()
        } else {
            return null
        }

        when (route) {
            HOST_ROOM -> {
                val roomId = pathTail.orEmpty().ifBlank { params["room"].orEmpty().trim() }
                if (roomId.isEmpty() || !ID_REGEX.matches(roomId)) return null
                val title = params["title"]?.trim()?.takeIf { it.isNotEmpty() }
                SharedLinkTarget.JoinRoom(roomId = roomId, title = title)
            }
            HOST_CONNECT, HOST_INVITE -> {
                val uid = params["uid"]?.trim()?.takeIf { it.isNotEmpty() && ID_REGEX.matches(it) }
                val handle = params["handle"]?.let(::sanitizeHandle)?.takeIf { it.length in 3..24 }
                val name = params["name"]?.trim()?.takeIf { it.isNotEmpty() }
                val phone = params["phone"]?.let(::sanitizePhone)?.takeIf { it.count { c -> c.isDigit() } >= 3 }
                if (uid == null && handle == null && phone == null && name == null) return null
                SharedLinkTarget.ConnectUser(
                    userId = uid,
                    handle = handle,
                    displayName = name,
                    phoneNumber = phone,
                )
            }
            else -> null
        }
    }.getOrNull()

    fun shareText(
        context: Context,
        chooserTitle: String,
        text: String,
        subject: String? = null,
    ): Result<Unit> {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            if (!subject.isNullOrBlank()) {
                putExtra(Intent.EXTRA_SUBJECT, subject)
            }
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            Result.success(Unit)
        } catch (_: ActivityNotFoundException) {
            Result.failure(IllegalStateException("No sharing app is available on this device."))
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String): Boolean {
        val clipboard = ContextCompat.getSystemService(context, ClipboardManager::class.java)
            ?: return false
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        return true
    }

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        return rawQuery.split('&')
            .mapNotNull { pair ->
                if (pair.isBlank()) return@mapNotNull null
                val idx = pair.indexOf('=')
                if (idx <= 0) return@mapNotNull null
                val key = decode(pair.substring(0, idx))
                val value = decode(pair.substring(idx + 1))
                key to value
            }
            .toMap()
    }

    private fun sanitizeHandle(raw: String): String =
        raw.trim().lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }.take(24)

    private fun sanitizePhone(raw: String): String =
        raw.trim().filterIndexed { idx, ch ->
            ch.isDigit() || (ch == '+' && idx == 0) || ch == '-' || ch == ' ' || ch == '(' || ch == ')'
        }.trim().take(32)

    private fun encode(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")

    private fun decode(value: String): String =
        URLDecoder.decode(value, Charsets.UTF_8.name())

    private val ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
}
