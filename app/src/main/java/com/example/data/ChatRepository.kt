package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AvailabilityStatus
import com.example.model.CallAudioPacket
import com.example.model.CallSession
import com.example.model.CallVideoFrame
import com.example.model.ChatMessage
import com.example.model.ChatRoom
import com.example.model.ContactPerson
import com.example.model.PublicUserProfile
import com.example.model.ReelItem
import com.example.model.StatusStory
import com.example.model.TypingStatus
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ChatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    // --- 1. Profile Management ---

    fun observeMyProfile(userId: String): Flow<UserProfile?> {
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfAuthenticated(error, userId, OperationType.GET, path)
                throw error
            }
    }

    fun observeDiscoverableUsers(): Flow<List<PublicUserProfile>> = flow {
        val uid = requireUserId()
        val path = "user_profiles"
        emitAll(
            db.collection("user_profiles")
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PublicUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    logIfAuthenticated(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveUserProfile(
        displayName: String,
        handle: String,
        bio: String,
        status: AvailabilityStatus,
        avatarColorHex: String,
        discoverable: Boolean,
        photoUrl: String? = null,
        avatarBase64: String? = null,
        phoneNumber: String? = null,
        phoneVerified: Boolean? = null,
        showOnlineStatus: Boolean? = null,
        readReceiptsEnabled: Boolean? = null,
    ): Result<Unit> {
        val cleanName = displayName.trim()
        val cleanHandle = handle.trim().lowercase().replace(Regex("[^a-z0-9_]"), "")
        val cleanBio = bio.trim()
        val cleanPhone = phoneNumber?.let { ContactIntentHelper.sanitizePhoneNumber(it).take(32) }
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email.orEmpty().take(120)
            require(cleanName.length in 1..50) { "Display name must be 1 to 50 characters." }
            require(cleanHandle.length in 3..24) { "Handle must be 3 to 24 lowercase letters, numbers, or underscores." }
            require(cleanBio.length <= 160) { "Bio must be 160 characters or fewer." }
            require(Regex("^#[0-9a-fA-F]{6}$").matches(avatarColorHex)) { "Invalid avatar color." }
            if (!avatarBase64.isNullOrBlank()) {
                require(avatarBase64.length <= 180_000) { "Profile picture is too large." }
            }

            val privateRef = db.collection("users").document(uid)
            val publicRef = db.collection("user_profiles").document(uid)
            docPath = privateRef.path

            val existingPrivate = privateRef.get().await()
            val existingPublic = publicRef.get().await()
            val existingShowOnline = existingPrivate.getBoolean("showOnlineStatus") ?: true
            val effectiveShowOnline = showOnlineStatus ?: existingShowOnline
            val publicStatus = if (effectiveShowOnline) status.label else AvailabilityStatus.OFFLINE.label

            val batch = db.batch()
            if (existingPrivate.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "bio" to cleanBio,
                    "status" to status.label,
                    "avatarColorHex" to avatarColorHex,
                    "discoverable" to discoverable,
                    "onboardingCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (!photoUrl.isNullOrBlank()) {
                    updates["photoUrl"] = photoUrl.take(500)
                }
                if (avatarBase64 != null) {
                    updates["avatarBase64"] = if (avatarBase64.isBlank()) FieldValue.delete() else avatarBase64
                }
                if (cleanPhone != null) {
                    updates["phoneNumber"] = cleanPhone
                }
                if (phoneVerified != null) {
                    updates["phoneVerified"] = phoneVerified
                }
                if (showOnlineStatus != null) {
                    updates["showOnlineStatus"] = showOnlineStatus
                }
                if (readReceiptsEnabled != null) {
                    updates["readReceiptsEnabled"] = readReceiptsEnabled
                }
                batch.update(privateRef, updates)
            } else {
                val createMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "email" to email,
                    "phoneNumber" to (cleanPhone ?: ""),
                    "phoneVerified" to (phoneVerified ?: false),
                    "bio" to cleanBio,
                    "status" to status.label,
                    "avatarColorHex" to avatarColorHex,
                    "photoUrl" to photoUrl?.takeIf { it.isNotBlank() }?.take(500),
                    "avatarBase64" to avatarBase64?.takeIf { it.isNotBlank() },
                    "discoverable" to discoverable,
                    "showOnlineStatus" to (showOnlineStatus ?: true),
                    "readReceiptsEnabled" to (readReceiptsEnabled ?: true),
                    "blockedUids" to emptyList<String>(),
                    "onboardingCompleted" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                batch.set(privateRef, createMap)
            }

            if (existingPublic.exists()) {
                val publicUpdates = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "bio" to cleanBio,
                    "status" to publicStatus,
                    "avatarColorHex" to avatarColorHex,
                    "discoverable" to discoverable,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (!photoUrl.isNullOrBlank()) {
                    publicUpdates["photoUrl"] = photoUrl.take(500)
                }
                if (avatarBase64 != null) {
                    publicUpdates["avatarBase64"] = if (avatarBase64.isBlank()) FieldValue.delete() else avatarBase64
                }
                batch.update(publicRef, publicUpdates)
            } else {
                val publicCreateMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "bio" to cleanBio,
                    "status" to publicStatus,
                    "avatarColorHex" to avatarColorHex,
                    "photoUrl" to photoUrl?.takeIf { it.isNotBlank() }?.take(500),
                    "avatarBase64" to avatarBase64?.takeIf { it.isNotBlank() },
                    "discoverable" to discoverable,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                batch.set(publicRef, publicCreateMap)
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePrivacySettings(
        currentProfile: UserProfile,
        discoverable: Boolean,
        showOnlineStatus: Boolean,
        readReceiptsEnabled: Boolean,
    ): Result<Unit> {
        var docPath = "users/${currentProfile.userId}"
        return try {
            val uid = requireUserId()
            val privateRef = db.collection("users").document(uid)
            val publicRef = db.collection("user_profiles").document(uid)
            docPath = privateRef.path
            val publicStatus = if (showOnlineStatus) currentProfile.status else AvailabilityStatus.OFFLINE.label
            val batch = db.batch()
            batch.update(
                privateRef,
                mapOf(
                    "discoverable" to discoverable,
                    "showOnlineStatus" to showOnlineStatus,
                    "readReceiptsEnabled" to readReceiptsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                publicRef,
                mapOf(
                    "discoverable" to discoverable,
                    "status" to publicStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleBlockUser(targetUid: String, block: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(targetUid.isNotBlank() && targetUid != uid) { "Invalid user to block." }
            val privateRef = db.collection("users").document(uid)
            docPath = privateRef.path
            val op = if (block) FieldValue.arrayUnion(targetUid) else FieldValue.arrayRemove(targetUid)
            privateRef.update(
                mapOf(
                    "blockedUids" to op,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePhoneVerification(phoneNumber: String, verified: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanPhone = ContactIntentHelper.sanitizePhoneNumber(phoneNumber).take(32)
            require(cleanPhone.length >= 6) { "Enter a valid phone number." }
            val privateRef = db.collection("users").document(uid)
            docPath = privateRef.path
            privateRef.update(
                mapOf(
                    "phoneNumber" to cleanPhone,
                    "phoneVerified" to verified,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- 2. Chat Rooms & Channels ---

    fun observeMyRooms(userId: String): Flow<List<ChatRoom>> {
        val path = "rooms"
        return db.collection("rooms")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { (it.lastMessageAt ?: it.updatedAt ?: it.createdAt)?.seconds ?: 0L }
            }
            .catch { error ->
                logIfAuthenticated(error, userId, OperationType.LIST, path)
                throw error
            }
    }

    fun observePublicRooms(userId: String): Flow<List<ChatRoom>> {
        val path = "rooms"
        return db.collection("rooms")
            .whereEqualTo("visibility", "public")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { (it.updatedAt ?: it.createdAt)?.seconds ?: 0L }
            }
            .catch { error ->
                logIfAuthenticated(error, userId, OperationType.LIST, path)
                throw error
            }
    }

    fun observeRoom(roomId: String, userId: String): Flow<ChatRoom?> {
        val path = "rooms/$roomId"
        return db.collection("rooms").document(roomId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfAuthenticated(error, userId, OperationType.GET, path)
                throw error
            }
    }

    suspend fun createChannel(
        title: String,
        description: String,
        visibility: String,
        wsEndpoint: String?,
        initialMemberUids: List<String> = emptyList(),
        avatarBase64: String? = null,
    ): Result<String> {
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        val cleanWs = wsEndpoint?.trim()?.takeIf { it.isNotBlank() }
        var docPath = "rooms"
        return try {
            val uid = requireUserId()
            require(cleanTitle.length in 1..60) { "Channel title must be 1 to 60 characters." }
            require(cleanDesc.length <= 160) { "Description must be 160 characters or fewer." }
            require(visibility in listOf("public", "private")) { "Invalid visibility." }
            if (cleanWs != null) {
                require(cleanWs.length <= 250 && (cleanWs.startsWith("ws://") || cleanWs.startsWith("wss://"))) {
                    "WebSocket URL must start with ws:// or wss:// and be <= 250 characters."
                }
            }
            if (!avatarBase64.isNullOrBlank()) {
                require(avatarBase64.length <= 180_000) { "Group icon is too large." }
            }
            val memberUids = (listOf(uid) + initialMemberUids.filter { it.isNotBlank() }).distinct().take(100)

            val docRef = db.collection("rooms").document()
            docPath = docRef.path
            val payload = mapOf(
                "title" to cleanTitle,
                "description" to cleanDesc,
                "roomType" to "channel",
                "visibility" to visibility,
                "ownerId" to uid,
                "memberUids" to memberUids,
                "adminUids" to listOf(uid),
                "adminsOnly" to false,
                "avatarBase64" to avatarBase64?.takeIf { it.isNotBlank() },
                "wsEndpoint" to cleanWs,
                "lastMessageText" to "",
                "lastMessageSenderName" to "",
                "lastMessageSenderId" to "",
                "messageCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun openOrCreateDirectMessage(
        currentUser: UserProfile,
        peer: PublicUserProfile,
    ): Result<String> {
        var docPath = "rooms"
        return try {
            val uid = requireUserId()
            require(peer.userId.isNotBlank() && peer.userId != uid) { "Select another user to message." }
            val sorted = listOf(uid, peer.userId).sorted()
            val roomId = "dm_${sorted[0]}_${sorted[1]}"
            val docRef = db.collection("rooms").document(roomId)
            docPath = docRef.path
            val existing = try {
                docRef.get().await()
            } catch (_: Exception) {
                null
            }
            if (existing == null || !existing.exists()) {
                val title = "${currentUser.displayName} & ${peer.displayName}".take(60)
                val payload = mapOf(
                    "title" to title,
                    "description" to "Direct message with @${peer.handle}".take(160),
                    "roomType" to "direct",
                    "visibility" to "private",
                    "ownerId" to uid,
                    "memberUids" to sorted,
                    "adminUids" to listOf(uid),
                    "adminsOnly" to false,
                    "lastMessageText" to "",
                    "lastMessageSenderName" to "",
                    "lastMessageSenderId" to "",
                    "messageCount" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(roomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addMembersToRoom(roomId: String, newUids: List<String>): Result<Unit> {
        val docPath = "rooms/$roomId"
        return try {
            requireUserId()
            val cleanUids = newUids.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            if (cleanUids.isEmpty()) return Result.success(Unit)
            db.collection("rooms").document(roomId)
                .update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(*cleanUids.toTypedArray()),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateGroupInfo(
        roomId: String,
        title: String,
        description: String,
        adminsOnly: Boolean,
        avatarBase64: String? = null,
    ): Result<Unit> {
        val docPath = "rooms/$roomId"
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        return try {
            requireUserId()
            require(cleanTitle.length in 1..60) { "Group name must be 1 to 60 characters." }
            require(cleanDesc.length <= 160) { "Description must be 160 characters or fewer." }
            if (!avatarBase64.isNullOrBlank()) {
                require(avatarBase64.length <= 180_000) { "Group icon is too large." }
            }
            val updates = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "description" to cleanDesc,
                "adminsOnly" to adminsOnly,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (avatarBase64 != null) {
                updates["avatarBase64"] = if (avatarBase64.isBlank()) FieldValue.delete() else avatarBase64
            }
            db.collection("rooms").document(roomId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeMemberFromRoom(roomId: String, targetUid: String): Result<Unit> {
        val docPath = "rooms/$roomId"
        return try {
            requireUserId()
            require(targetUid.isNotBlank()) { "Invalid member." }
            db.collection("rooms").document(roomId)
                .update(
                    mapOf(
                        "memberUids" to FieldValue.arrayRemove(targetUid),
                        "adminUids" to FieldValue.arrayRemove(targetUid),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleGroupAdmin(roomId: String, targetUid: String, makeAdmin: Boolean): Result<Unit> {
        val docPath = "rooms/$roomId"
        return try {
            requireUserId()
            require(targetUid.isNotBlank()) { "Invalid member." }
            val op = if (makeAdmin) FieldValue.arrayUnion(targetUid) else FieldValue.arrayRemove(targetUid)
            db.collection("rooms").document(roomId)
                .update(
                    mapOf(
                        "adminUids" to op,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinPublicRoom(roomId: String): Result<Unit> {
        val docPath = "rooms/$roomId"
        return try {
            val uid = requireUserId()
            db.collection("rooms").document(roomId)
                .update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(roomId: String): Result<Unit> {
        val docPath = "rooms/$roomId"
        return try {
            val uid = requireUserId()
            db.collection("rooms").document(roomId)
                .update(
                    mapOf(
                        "memberUids" to FieldValue.arrayRemove(uid),
                        "adminUids" to FieldValue.arrayRemove(uid),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun openSharedRoom(roomId: String): Result<String> {
        val cleanRoomId = roomId.trim()
        val docPath = "rooms/$cleanRoomId"
        return try {
            val uid = requireUserId()
            require(cleanRoomId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) {
                "Invalid chat room link."
            }
            val snapshot = try {
                db.collection("rooms").document(cleanRoomId).get().await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    return Result.failure(
                        IllegalStateException("This room is private. Ask the room owner to invite you or make it public.")
                    )
                }
                throw e
            }
            if (!snapshot.exists()) {
                return Result.failure(IllegalStateException("That chat room no longer exists."))
            }
            val room = snapshot.toObject(ChatRoom::class.java)
                ?: return Result.failure(IllegalStateException("Could not load chat room details."))
            if (uid in room.memberUids) {
                Result.success(cleanRoomId)
            } else if (room.visibility == "public") {
                joinPublicRoom(cleanRoomId).map { cleanRoomId }
            } else {
                Result.failure(IllegalStateException("This room is private."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun findDiscoverableUser(userId: String?, handle: String?): Result<PublicUserProfile?> {
        val path = "user_profiles"
        return try {
            requireUserId()
            val cleanUid = userId?.trim()?.takeIf { it.isNotEmpty() }
            val cleanHandle = handle?.trim()?.lowercase()?.removePrefix("@")?.takeIf { it.isNotEmpty() }
            if (cleanUid == null && cleanHandle == null) {
                return Result.success(null)
            }
            val snapshot = db.collection("user_profiles")
                .whereEqualTo("discoverable", true)
                .get()
                .await()
            val users = snapshot.toObjects(
                PublicUserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            val match = users.firstOrNull { profile ->
                (cleanUid != null && profile.userId == cleanUid) ||
                    (cleanHandle != null && profile.handle.equals(cleanHandle, ignoreCase = true))
            }
            Result.success(match)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun updateRoomWebSocketEndpoint(roomId: String, wsEndpoint: String?): Result<Unit> {
        val docPath = "rooms/$roomId"
        val cleanWs = wsEndpoint?.trim()?.takeIf { it.isNotBlank() }
        return try {
            requireUserId()
            if (cleanWs != null) {
                require(cleanWs.length <= 250 && (cleanWs.startsWith("ws://") || cleanWs.startsWith("wss://"))) {
                    "WebSocket URL must start with ws:// or wss:// and be <= 250 characters."
                }
            }
            val updates = mapOf<String, Any>(
                "wsEndpoint" to (cleanWs ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("rooms").document(roomId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- 3. Real-Time Messages & Typing Indicators ---

    fun observeMessages(roomId: String, roomVisibility: String, userId: String): Flow<List<ChatMessage>> {
        val path = "rooms/$roomId/messages"
        val baseQuery = db.collection("rooms").document(roomId).collection("messages")
        val alignedQuery = if (roomVisibility == "public") {
            baseQuery.whereEqualTo("roomVisibility", "public")
        } else {
            baseQuery.whereArrayContains("memberUids", userId)
        }
        return alignedQuery.snapshots()
            .map { snapshot ->
                snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<ChatMessage> { it.createdAt?.seconds ?: Long.MAX_VALUE }
                        .thenBy { it.createdAt?.nanoseconds ?: Int.MAX_VALUE })
            }
            .catch { error ->
                logIfAuthenticated(error, userId, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun sendMessage(
        room: ChatRoom,
        sender: UserProfile,
        text: String,
        imageBase64: String? = null,
        audioBase64: String? = null,
        audioDurationMs: Long? = null,
        videoBase64: String? = null,
        videoThumbBase64: String? = null,
        videoDurationMs: Long? = null,
        documentBase64: String? = null,
        documentName: String? = null,
        documentMimeType: String? = null,
        documentSizeBytes: Long? = null,
        locationLat: Double? = null,
        locationLng: Double? = null,
        locationLabel: String? = null,
        contactName: String? = null,
        contactPhone: String? = null,
        forwarded: Boolean = false,
        replyToId: String? = null,
        replyToSenderName: String? = null,
        replyToPreview: String? = null,
        transport: String = "cloud",
    ): Result<Unit> {
        val cleanText = text.trim()
        val isPhoto = !imageBase64.isNullOrBlank()
        val isAudio = !audioBase64.isNullOrBlank()
        val isVideo = !videoBase64.isNullOrBlank()
        val isDocument = !documentBase64.isNullOrBlank() && !documentName.isNullOrBlank()
        val isLocation = locationLat != null && locationLng != null
        val isContact = !contactName.isNullOrBlank()
        var docPath = "rooms/${room.id}/messages"
        return try {
            val uid = requireUserId()
            val mediaKinds = listOf(isPhoto, isAudio, isVideo, isDocument, isLocation, isContact).count { it }
            require(mediaKinds <= 1) { "Attach only one photo, voice note, video, document, location, or contact per message." }
            when {
                isPhoto -> {
                    require(cleanText.length <= 2000) { "Caption must be 2000 characters or fewer." }
                    require(imageBase64.length in 1..260_000) { "Compressed photo exceeds size limit." }
                }
                isAudio -> {
                    val dur = audioDurationMs ?: 0L
                    require(cleanText.length <= 2000) { "Caption must be 2000 characters or fewer." }
                    require(audioBase64.length in 1..260_000) { "Voice note exceeds size limit." }
                    require(dur in 1L..180_000L) { "Voice note duration must be between 1 ms and 3 minutes." }
                }
                isVideo -> {
                    val dur = videoDurationMs ?: 0L
                    require(cleanText.length <= 2000) { "Caption must be 2000 characters or fewer." }
                    require(videoBase64.length in 1..700_000) { "Video clip exceeds size limit (max ~500 KB)." }
                    require(dur in 1L..180_000L) { "Video duration must be between 1 ms and 3 minutes." }
                    if (!videoThumbBase64.isNullOrBlank()) {
                        require(videoThumbBase64.length <= 150_000) { "Video thumbnail exceeds size limit." }
                    }
                }
                isDocument -> {
                    require(cleanText.length <= 2000) { "Caption must be 2000 characters or fewer." }
                    require(documentName!!.trim().length in 1..120) { "Document name invalid." }
                    require(documentBase64!!.length in 1..500_000) { "Document attachment exceeds size limit." }
                }
                isLocation -> {
                    require(cleanText.length <= 2000) { "Caption must be 2000 characters or fewer." }
                }
                isContact -> {
                    require(contactName!!.trim().length in 1..80) { "Contact name must be 1 to 80 characters." }
                }
                else -> {
                    require(cleanText.length in 1..2000) { "Message must be 1 to 2000 characters." }
                }
            }
            require(transport in listOf("cloud", "websocket")) { "Invalid transport." }
            val memberUids = if (uid in room.memberUids) room.memberUids else room.memberUids + uid

            val roomRef = db.collection("rooms").document(room.id)
            val msgRef = roomRef.collection("messages").document()
            docPath = msgRef.path

            val msgType = when {
                isPhoto -> "image"
                isAudio -> "audio"
                isVideo -> "video"
                isDocument -> "document"
                isLocation -> "location"
                isContact -> "contact"
                else -> "text"
            }

            val cleanReplyId = replyToId?.trim()?.takeIf { it.isNotBlank() }?.take(128)
            val cleanReplySender = if (cleanReplyId != null) {
                replyToSenderName?.trim()?.take(50)?.ifBlank { "Member" }
            } else {
                null
            }
            val cleanReplyPreview = if (cleanReplyId != null) {
                replyToPreview?.trim()?.take(160).orEmpty()
            } else {
                null
            }

            val msgPayload = mapOf<String, Any?>(
                "roomId" to room.id,
                "senderId" to uid,
                "senderName" to sender.displayName.take(50).ifBlank { "Member" },
                "senderHandle" to sender.handle.take(24).ifBlank { "member" },
                "senderAvatarColor" to sender.avatarColorHex,
                "text" to cleanText,
                "messageType" to msgType,
                "imageBase64" to imageBase64?.takeIf { it.isNotBlank() },
                "audioBase64" to audioBase64?.takeIf { it.isNotBlank() },
                "audioDurationMs" to audioDurationMs?.takeIf { isAudio && it > 0L },
                "videoBase64" to videoBase64?.takeIf { it.isNotBlank() },
                "videoThumbBase64" to videoThumbBase64?.takeIf { isVideo && it.isNotBlank() },
                "videoDurationMs" to videoDurationMs?.takeIf { isVideo && it > 0L },
                "documentBase64" to documentBase64?.takeIf { isDocument },
                "documentName" to documentName?.trim()?.take(120)?.takeIf { isDocument },
                "documentMimeType" to documentMimeType?.trim()?.take(120)?.takeIf { isDocument },
                "documentSizeBytes" to documentSizeBytes?.takeIf { isDocument && it > 0L },
                "locationLat" to locationLat?.takeIf { isLocation },
                "locationLng" to locationLng?.takeIf { isLocation },
                "locationLabel" to locationLabel?.trim()?.take(120)?.takeIf { isLocation && it.isNotEmpty() },
                "contactName" to contactName?.trim()?.take(80)?.takeIf { isContact && it.isNotEmpty() },
                "contactPhone" to contactPhone?.trim()?.take(40)?.takeIf { isContact && it.isNotEmpty() },
                "forwarded" to forwarded,
                "readBy" to mapOf(uid to true),
                "replyToId" to cleanReplyId,
                "replyToSenderName" to cleanReplySender,
                "replyToPreview" to cleanReplyPreview,
                "reactions" to emptyMap<String, String>(),
                "transport" to transport,
                "edited" to false,
                "roomVisibility" to room.visibility,
                "memberUids" to memberUids,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            val previewText = when {
                isPhoto && cleanText.isNotBlank() -> "Photo: $cleanText"
                isPhoto -> "Sent a photo"
                isAudio && cleanText.isNotBlank() -> "Voice note (${VoiceNoteAudioManager.formatDuration(audioDurationMs ?: 0L)}): $cleanText"
                isAudio -> "Voice note (${VoiceNoteAudioManager.formatDuration(audioDurationMs ?: 0L)})"
                isVideo && cleanText.isNotBlank() -> "Video (${VoiceNoteAudioManager.formatDuration(videoDurationMs ?: 0L)}): $cleanText"
                isVideo -> "Video clip (${VoiceNoteAudioManager.formatDuration(videoDurationMs ?: 0L)})"
                isDocument -> "Document: ${documentName?.take(80)}"
                isLocation -> "Location: ${locationLabel?.take(80) ?: "Shared Pin"}"
                isContact -> "Contact: ${contactName?.take(60)}"
                else -> cleanText
            }
            val roomUpdate = mapOf(
                "lastMessageText" to previewText.take(300),
                "lastMessageSenderName" to sender.displayName.take(50),
                "lastMessageSenderId" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "messageCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(roomRef, roomUpdate)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun forwardMessage(
        targetRoom: ChatRoom,
        sender: UserProfile,
        source: ChatMessage,
    ): Result<Unit> {
        return if (source.messageType == "poll" && source.pollOptions.isNotEmpty()) {
            sendPoll(
                room = targetRoom,
                sender = sender,
                question = source.pollQuestion ?: source.text,
                options = source.pollOptions,
            )
        } else {
            sendMessage(
                room = targetRoom,
                sender = sender,
                text = source.text,
                imageBase64 = source.imageBase64,
                audioBase64 = source.audioBase64,
                audioDurationMs = source.audioDurationMs,
                videoBase64 = source.videoBase64,
                videoThumbBase64 = source.videoThumbBase64,
                videoDurationMs = source.videoDurationMs,
                documentBase64 = source.documentBase64,
                documentName = source.documentName,
                documentMimeType = source.documentMimeType,
                documentSizeBytes = source.documentSizeBytes,
                locationLat = source.locationLat,
                locationLng = source.locationLng,
                locationLabel = source.locationLabel,
                contactName = source.contactName,
                contactPhone = source.contactPhone,
                forwarded = true,
            )
        }
    }

    suspend fun markMessagesAsRead(roomId: String, messageIds: List<String>): Result<Unit> {
        val cleanIds = messageIds.filter { it.isNotBlank() }.distinct().take(25)
        if (cleanIds.isEmpty()) return Result.success(Unit)
        val basePath = "rooms/$roomId/messages"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            cleanIds.forEach { msgId ->
                val ref = db.collection("rooms").document(roomId).collection("messages").document(msgId)
                batch.update(ref, FieldPath.of("readBy", uid), true)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, basePath)
            Result.failure(e)
        }
    }

    suspend fun toggleReaction(
        roomId: String,
        messageId: String,
        currentReaction: String?,
        emoji: String,
    ): Result<Unit> {
        val docPath = "rooms/$roomId/messages/$messageId"
        return try {
            val uid = requireUserId()
            require(emoji in ALLOWED_REACTIONS) { "Unsupported reaction emoji." }
            val nextValue: Any = if (currentReaction == emoji) FieldValue.delete() else emoji
            db.collection("rooms").document(roomId)
                .collection("messages").document(messageId)
                .update(
                    FieldPath.of("reactions", uid), nextValue,
                    FieldPath.of("updatedAt"), FieldValue.serverTimestamp(),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendPoll(
        room: ChatRoom,
        sender: UserProfile,
        question: String,
        options: List<String>,
    ): Result<Unit> {
        val cleanQuestion = question.trim()
        val cleanOptions = options.map { it.trim().take(80) }.filter { it.isNotEmpty() }.distinct()
        var docPath = "rooms/${room.id}/messages"
        return try {
            val uid = requireUserId()
            require(cleanQuestion.length in 1..200) { "Poll question must be 1 to 200 characters." }
            require(cleanOptions.size in 2..6) { "Add 2 to 6 unique poll options." }
            val memberUids = if (uid in room.memberUids) room.memberUids else room.memberUids + uid

            val roomRef = db.collection("rooms").document(room.id)
            val msgRef = roomRef.collection("messages").document()
            docPath = msgRef.path

            val msgPayload = mapOf<String, Any?>(
                "roomId" to room.id,
                "senderId" to uid,
                "senderName" to sender.displayName.take(50).ifBlank { "Member" },
                "senderHandle" to sender.handle.take(24).ifBlank { "member" },
                "senderAvatarColor" to sender.avatarColorHex,
                "text" to cleanQuestion,
                "messageType" to "poll",
                "pollQuestion" to cleanQuestion,
                "pollOptions" to cleanOptions,
                "pollVotes" to emptyMap<String, Int>(),
                "readBy" to mapOf(uid to true),
                "reactions" to emptyMap<String, String>(),
                "transport" to "cloud",
                "edited" to false,
                "roomVisibility" to room.visibility,
                "memberUids" to memberUids,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val roomUpdate = mapOf(
                "lastMessageText" to "Poll: $cleanQuestion".take(300),
                "lastMessageSenderName" to sender.displayName.take(50),
                "lastMessageSenderId" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "messageCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(roomRef, roomUpdate)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun votePoll(
        roomId: String,
        messageId: String,
        optionIndex: Int,
        optionCount: Int,
    ): Result<Unit> {
        val docPath = "rooms/$roomId/messages/$messageId"
        return try {
            val uid = requireUserId()
            require(optionIndex in 0 until optionCount) { "Invalid poll option." }
            db.collection("rooms").document(roomId)
                .collection("messages").document(messageId)
                .update(
                    FieldPath.of("pollVotes", uid), optionIndex,
                    FieldPath.of("updatedAt"), FieldValue.serverTimestamp(),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun pinMessage(
        roomId: String,
        messageId: String?,
        preview: String?,
        pinnedByName: String?,
    ): Result<Unit> {
        val docPath = "rooms/$roomId"
        return try {
            requireUserId()
            val updates = if (messageId.isNullOrBlank()) {
                mapOf<String, Any>(
                    "pinnedMessageId" to FieldValue.delete(),
                    "pinnedMessagePreview" to FieldValue.delete(),
                    "pinnedByName" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            } else {
                mapOf<String, Any>(
                    "pinnedMessageId" to messageId.take(128),
                    "pinnedMessagePreview" to preview.orEmpty().take(200),
                    "pinnedByName" to pinnedByName.orEmpty().take(50).ifBlank { "Member" },
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            }
            db.collection("rooms").document(roomId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun editMessage(roomId: String, messageId: String, newText: String): Result<Unit> {
        val cleanText = newText.trim()
        val docPath = "rooms/$roomId/messages/$messageId"
        return try {
            requireUserId()
            require(cleanText.length in 1..2000) { "Message must be 1 to 2000 characters." }
            db.collection("rooms").document(roomId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "text" to cleanText,
                        "edited" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(roomId: String, messageId: String): Result<Unit> {
        val docPath = "rooms/$roomId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("rooms").document(roomId)
                .collection("messages").document(messageId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeTypingIndicators(roomId: String, roomVisibility: String, userId: String): Flow<List<TypingStatus>> {
        val path = "rooms/$roomId/typing"
        val baseQuery = db.collection("rooms").document(roomId).collection("typing")
        val alignedQuery = if (roomVisibility == "public") {
            baseQuery.whereEqualTo("roomVisibility", "public")
        } else {
            baseQuery.whereArrayContains("memberUids", userId)
        }
        return alignedQuery.snapshots()
            .map { snapshot ->
                snapshot.toObjects(TypingStatus::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfAuthenticated(error, userId, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun setTypingStatus(
        room: ChatRoom,
        user: UserProfile,
        typingNow: Boolean,
    ): Result<Unit> {
        var docPath = "rooms/${room.id}/typing"
        return try {
            val uid = requireUserId()
            if (uid !in room.memberUids) return Result.success(Unit)
            val docRef = db.collection("rooms").document(room.id)
                .collection("typing").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            val displayName = user.displayName.take(50).ifBlank { "Someone" }
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to displayName,
                        "typing" to typingNow,
                        "roomVisibility" to room.visibility,
                        "memberUids" to room.memberUids,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName,
                        "typing" to typingNow,
                        "roomVisibility" to room.visibility,
                        "memberUids" to room.memberUids,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- 4. Saved Contacts (Owner-Isolated) ---

    fun observeContacts(userId: String): Flow<List<ContactPerson>> {
        val path = "users/$userId/contacts"
        return db.collection("users").document(userId).collection("contacts")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ContactPerson::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.name.lowercase() }
            }
            .catch { error ->
                logIfAuthenticated(error, userId, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun saveContact(
        contactId: String? = null,
        name: String,
        phoneNumber: String,
        note: String,
        avatarColorHex: String,
    ): Result<String> {
        val cleanName = name.trim()
        val cleanPhone = ContactIntentHelper.sanitizePhoneNumber(phoneNumber)
        val cleanNote = note.trim()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/contacts"
        return try {
            val uid = requireUserId()
            require(cleanName.length in 1..60) { "Contact name must be 1 to 60 characters." }
            require(cleanPhone.length in 3..32) { "Phone number must be 3 to 32 characters." }
            require(cleanNote.length <= 120) { "Note must be 120 characters or fewer." }
            require(Regex("^#[0-9a-fA-F]{6}$").matches(avatarColorHex)) { "Invalid avatar color." }

            val contactsCol = db.collection("users").document(uid).collection("contacts")
            val docRef = if (!contactId.isNullOrBlank()) contactsCol.document(contactId) else contactsCol.document()
            docPath = docRef.path

            val existing = if (!contactId.isNullOrBlank()) docRef.get().await() else null
            if (existing != null && existing.exists()) {
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "phoneNumber" to cleanPhone,
                        "note" to cleanNote,
                        "avatarColorHex" to avatarColorHex,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "ownerId" to uid,
                        "name" to cleanName,
                        "phoneNumber" to cleanPhone,
                        "note" to cleanNote,
                        "avatarColorHex" to avatarColorHex,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteContact(contactId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/contacts/$contactId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("contacts").document(contactId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 5. Status Stories (Auto-updating across all signed-in users) ---

    fun observeStatuses(userId: String): Flow<List<StatusStory>> {
        val path = "statuses"
        return db.collection("statuses")
            .snapshots()
            .map { snapshot ->
                val nowSeconds = System.currentTimeMillis() / 1000L
                snapshot.toObjects(StatusStory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { story -> (story.expiresAt?.seconds ?: Long.MAX_VALUE) > nowSeconds }
                    .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .catch { error ->
                logIfAuthenticated(error, userId, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun postStatus(
        author: UserProfile,
        mediaType: String,
        caption: String,
        backgroundHex: String,
        imageBase64: String? = null,
        videoBase64: String? = null,
        videoThumbBase64: String? = null,
        videoDurationMs: Long? = null,
    ): Result<String> {
        val cleanCaption = caption.trim().take(400)
        var docPath = "statuses"
        return try {
            val uid = requireUserId()
            require(mediaType in listOf("text", "image", "video")) { "Unsupported status type." }
            when (mediaType) {
                "text" -> require(cleanCaption.isNotEmpty()) { "Enter status text before posting." }
                "image" -> require(!imageBase64.isNullOrBlank() && imageBase64.length <= 260_000) {
                    "Compressed photo exceeds status limit."
                }
                "video" -> {
                    val dur = videoDurationMs ?: 0L
                    require(!videoBase64.isNullOrBlank() && videoBase64.length <= 700_000) {
                        "Video clip exceeds status limit (max ~500 KB)."
                    }
                    require(dur in 1L..180_000L) { "Video duration must be 1 ms to 3 minutes." }
                }
            }
            val docRef = db.collection("statuses").document()
            docPath = docRef.path
            val expiresSeconds = (System.currentTimeMillis() / 1000L) + 86_400L
            val payload = mapOf<String, Any?>(
                "authorId" to uid,
                "authorName" to author.displayName.take(50).ifBlank { "Member" },
                "authorHandle" to author.handle.take(24).ifBlank { "member" },
                "authorAvatarColor" to author.avatarColorHex,
                "authorPhotoUrl" to author.photoUrl?.takeIf { it.isNotBlank() }?.take(500),
                "mediaType" to mediaType,
                "caption" to cleanCaption,
                "backgroundHex" to backgroundHex,
                "imageBase64" to imageBase64?.takeIf { mediaType == "image" && it.isNotBlank() },
                "videoBase64" to videoBase64?.takeIf { mediaType == "video" && it.isNotBlank() },
                "videoThumbBase64" to videoThumbBase64?.takeIf { mediaType == "video" && it.isNotBlank() },
                "videoDurationMs" to videoDurationMs?.takeIf { mediaType == "video" && it > 0L },
                "viewerIds" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "expiresAt" to Timestamp(expiresSeconds, 0),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markStatusViewed(status: StatusStory): Result<Unit> {
        val docPath = "statuses/${status.id}"
        return try {
            val uid = requireUserId()
            if (uid in status.viewerIds || status.id.isBlank()) return Result.success(Unit)
            db.collection("statuses").document(status.id)
                .update("viewerIds", FieldValue.arrayUnion(uid))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStatus(statusId: String): Result<Unit> {
        val docPath = "statuses/$statusId"
        return try {
            requireUserId()
            db.collection("statuses").document(statusId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 6. Reels Feed (User uploads & Instagram cross-posts) ---

    fun observeReels(userId: String): Flow<List<ReelItem>> {
        val path = "reels"
        return db.collection("reels")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ReelItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .catch { error ->
                logIfAuthenticated(error, userId, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun publishReel(
        author: UserProfile,
        caption: String,
        audioLabel: String,
        sourceType: String,
        videoBase64: String? = null,
        videoUrl: String? = null,
        thumbnailBase64: String? = null,
        thumbnailUrl: String? = null,
        durationMs: Long = 0L,
    ): Result<String> {
        val cleanCaption = caption.trim().take(500)
        val cleanAudio = audioLabel.trim().take(80).ifBlank { "Original Audio" }
        val cleanVideoUrl = videoUrl?.trim()?.takeIf { it.isNotBlank() }
        val cleanThumbUrl = thumbnailUrl?.trim()?.takeIf { it.isNotBlank() && it.startsWith("https://") }
        var docPath = "reels"
        return try {
            val uid = requireUserId()
            require(sourceType in listOf("upload", "instagram")) { "Invalid reel source." }
            require(!videoBase64.isNullOrBlank() || (cleanVideoUrl != null && cleanVideoUrl.startsWith("https://"))) {
                "Select a video clip or provide a valid https:// video link."
            }
            if (!videoBase64.isNullOrBlank()) {
                require(videoBase64.length <= 700_000) { "Reel video exceeds 500 KB inline limit. Use a shorter clip or HTTPS URL." }
            }
            val docRef = db.collection("reels").document()
            docPath = docRef.path
            val payload = mapOf<String, Any?>(
                "authorId" to uid,
                "authorName" to author.displayName.take(50).ifBlank { "Creator" },
                "authorHandle" to author.handle.take(24).ifBlank { "creator" },
                "authorAvatarColor" to author.avatarColorHex,
                "authorPhotoUrl" to author.photoUrl?.takeIf { it.isNotBlank() }?.take(500),
                "caption" to cleanCaption,
                "audioLabel" to cleanAudio,
                "sourceType" to sourceType,
                "videoBase64" to videoBase64?.takeIf { it.isNotBlank() },
                "videoUrl" to cleanVideoUrl?.take(1000),
                "thumbnailBase64" to thumbnailBase64?.takeIf { it.isNotBlank() && it.length <= 150_000 },
                "thumbnailUrl" to cleanThumbUrl?.take(1000),
                "durationMs" to durationMs.coerceIn(0L, 600_000L),
                "likedBy" to emptyMap<String, Boolean>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleReelLike(reel: ReelItem): Result<Unit> {
        val docPath = "reels/${reel.id}"
        return try {
            val uid = requireUserId()
            val currentlyLiked = reel.likedBy[uid] == true
            val nextVal: Any = if (currentlyLiked) FieldValue.delete() else true
            db.collection("reels").document(reel.id)
                .update(
                    FieldPath.of("likedBy", uid), nextVal,
                    FieldPath.of("updatedAt"), FieldValue.serverTimestamp(),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteReel(reelId: String): Result<Unit> {
        val docPath = "reels/$reelId"
        return try {
            requireUserId()
            db.collection("reels").document(reelId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 7. Real-Time Audio & Video Call Signaling (Auto-updating for all people) ---

    fun observeCalls(userId: String): Flow<List<CallSession>> {
        val path = "calls"
        return db.collection("calls")
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .catch { error ->
                logIfAuthenticated(error, userId, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun startCall(
        caller: UserProfile,
        callee: PublicUserProfile,
        callType: String,
        roomId: String? = null,
    ): Result<String> {
        var docPath = "calls"
        return try {
            val uid = requireUserId()
            require(callType in listOf("audio", "video")) { "Invalid call type." }
            require(callee.userId.isNotBlank() && callee.userId != uid) { "Select another person to call." }
            val docRef = db.collection("calls").document()
            docPath = docRef.path
            val isVideo = callType == "video"
            val payload = mapOf<String, Any?>(
                "callerId" to uid,
                "callerName" to caller.displayName.take(50).ifBlank { "Member" },
                "callerHandle" to caller.handle.take(24).ifBlank { "member" },
                "callerAvatarColor" to caller.avatarColorHex,
                "calleeId" to callee.userId,
                "calleeName" to callee.displayName.take(50).ifBlank { "Member" },
                "calleeHandle" to callee.handle.take(24).ifBlank { "member" },
                "calleeAvatarColor" to callee.avatarColorHex,
                "participantUids" to listOf(uid, callee.userId).distinct(),
                "callType" to callType,
                "status" to "ringing",
                "callerVideoEnabled" to isVideo,
                "calleeVideoEnabled" to isVideo,
                "callerMuted" to false,
                "calleeMuted" to false,
                "roomId" to roomId?.takeIf { it.isNotBlank() }?.take(128),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun answerCall(callId: String, videoEnabled: Boolean): Result<Unit> {
        val docPath = "calls/$callId"
        return try {
            requireUserId()
            db.collection("calls").document(callId)
                .update(
                    mapOf(
                        "status" to "active",
                        "calleeVideoEnabled" to videoEnabled,
                        "calleeMuted" to false,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCallMedia(
        callId: String,
        isCaller: Boolean,
        videoEnabled: Boolean,
        muted: Boolean,
    ): Result<Unit> {
        val docPath = "calls/$callId"
        return try {
            requireUserId()
            val updates = if (isCaller) {
                mapOf(
                    "callerVideoEnabled" to videoEnabled,
                    "callerMuted" to muted,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            } else {
                mapOf(
                    "calleeVideoEnabled" to videoEnabled,
                    "calleeMuted" to muted,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            }
            db.collection("calls").document(callId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun endCall(
        callId: String,
        status: String = "ended",
        durationSeconds: Long = 0L,
    ): Result<Unit> {
        val docPath = "calls/$callId"
        return try {
            requireUserId()
            require(status in listOf("declined", "ended")) { "Invalid end status." }
            db.collection("calls").document(callId)
                .update(
                    mapOf(
                        "status" to status,
                        "durationSeconds" to durationSeconds.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeCallAudioPackets(callId: String, userId: String): Flow<List<CallAudioPacket>> {
        val path = "calls/$callId/audioPackets"
        return db.collection("calls").document(callId).collection("audioPackets")
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CallAudioPacket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.seq }
            }
            .catch { error ->
                logIfAuthenticated(error, userId, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun sendCallAudioPacket(
        callId: String,
        participantUids: List<String>,
        seq: Long,
        audioBase64: String,
        sampleRate: Int,
    ): Result<String> {
        var docPath = "calls/$callId/audioPackets"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("calls").document(callId).collection("audioPackets").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "senderId" to uid,
                    "participantUids" to participantUids,
                    "seq" to seq,
                    "audioBase64" to audioBase64,
                    "sampleRate" to sampleRate,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCallAudioPacket(callId: String, packetId: String): Result<Unit> {
        val docPath = "calls/$callId/audioPackets/$packetId"
        return try {
            requireUserId()
            db.collection("calls").document(callId)
                .collection("audioPackets").document(packetId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeCallVideoFrames(callId: String, userId: String): Flow<List<CallVideoFrame>> {
        val path = "calls/$callId/videoFrames"
        return db.collection("calls").document(callId).collection("videoFrames")
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CallVideoFrame::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfAuthenticated(error, userId, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun publishCallVideoFrame(
        callId: String,
        participantUids: List<String>,
        frameBase64: String,
    ): Result<Unit> {
        var docPath = "calls/$callId/videoFrames"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("calls").document(callId)
                .collection("videoFrames").document(uid)
            docPath = docRef.path
            try {
                docRef.update(
                    mapOf(
                        "frameBase64" to frameBase64,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    docRef.set(
                        mapOf(
                            "senderId" to uid,
                            "participantUids" to participantUids,
                            "frameBase64" to frameBase64,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                } else {
                    throw e
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearCallVideoFrame(callId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("calls").document(callId)
                .collection("videoFrames").document(uid)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun logIfAuthenticated(
        error: Throwable,
        uid: String,
        operationType: OperationType,
        path: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, operationType, path)
        }
    }

    companion object {
        val ALLOWED_REACTIONS = listOf("👍", "❤️", "😂", "😮", "😢", "🙏", "🔥", "🎉")
    }
}
