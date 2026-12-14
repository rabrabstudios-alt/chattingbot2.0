package com.example

import com.example.data.CallMediaStreamManager
import com.example.data.ChatStreamItem
import com.example.data.ShareLinkHelper
import com.example.data.SharedLinkTarget
import com.example.data.SimNetworkManager
import com.example.data.SoundAndToneManager
import com.example.data.TonePreset
import com.example.data.WhatsAppHelpers
import com.example.data.sql.ChatRoomPrefEntity
import com.example.model.ChatMessage
import com.example.model.ChatRoom
import com.example.model.ContactPerson
import com.example.model.UserProfile
import com.example.ui.theme.AppThemeMode
import com.google.firebase.Timestamp
import org.junit.Assert.*
import org.junit.Test
import java.util.Date
import kotlin.math.PI
import kotlin.math.sin

class ExampleUnitTest {
  @Test
  fun profileShareLink_roundTripsWithPhone() {
    val profile = UserProfile(
      userId = "user_123",
      displayName = "Maya Patel",
      handle = "maya_patel",
    )
    val message = ShareLinkHelper.buildProfileShareMessage(profile, "+1 555 014 8920")
    assertTrue(message.contains("https://chatbot.app/connect"))
    val parsed = ShareLinkHelper.parseSharedLink(message)
    assertTrue(parsed is SharedLinkTarget.ConnectUser)
    val user = parsed as SharedLinkTarget.ConnectUser
    assertEquals("user_123", user.userId)
    assertEquals("maya_patel", user.handle)
    assertEquals("Maya Patel", user.displayName)
    assertEquals("+1 555 014 8920", user.phoneNumber)
  }

  @Test
  fun contactShareLink_roundTripsCleanly() {
    val contact = ContactPerson(
      id = "c1",
      name = "Liam Chen",
      phoneNumber = "+1 555 019 1122",
    )
    val message = ShareLinkHelper.buildContactShareMessage(contact)
    val parsed = ShareLinkHelper.parseSharedLink(message)
    assertTrue(parsed is SharedLinkTarget.ConnectUser)
    val user = parsed as SharedLinkTarget.ConnectUser
    assertEquals("Liam Chen", user.displayName)
    assertEquals("+1 555 019 1122", user.phoneNumber)
  }

  @Test
  fun roomShareLink_roundTripsCleanly() {
    val room = ChatRoom(
      id = "room_abc-1",
      title = "Design Lounge",
    )
    val message = ShareLinkHelper.buildRoomShareMessage(room)
    assertTrue(message.contains("https://chatbot.app/room/"))
    val parsed = ShareLinkHelper.parseSharedLink(message)
    assertTrue(parsed is SharedLinkTarget.JoinRoom)
    val join = parsed as SharedLinkTarget.JoinRoom
    assertEquals("room_abc-1", join.roomId)
    assertEquals("Design Lounge", join.title)
  }

  @Test
  fun legacySchemeAndPhoneAndHandle_allParse() {
    val legacy = ShareLinkHelper.parseSharedLink("chatter://room/room_99?title=Legacy")
    assertTrue(legacy is SharedLinkTarget.JoinRoom)
    assertEquals("room_99", (legacy as SharedLinkTarget.JoinRoom).roomId)

    val custom = ShareLinkHelper.parseSharedLink("chatbot://connect?uid=u7&handle=sam")
    assertTrue(custom is SharedLinkTarget.ConnectUser)
    assertEquals("u7", (custom as SharedLinkTarget.ConnectUser).userId)

    val phoneOnly = ShareLinkHelper.parseSharedLink("+1 555 010 2233")
    assertTrue(phoneOnly is SharedLinkTarget.ConnectUser)
    assertEquals("+1 555 010 2233", (phoneOnly as SharedLinkTarget.ConnectUser).phoneNumber)

    val handleOnly = ShareLinkHelper.parseSharedLink("  @Alex_99  ")
    assertTrue(handleOnly is SharedLinkTarget.ConnectUser)
    assertEquals("alex_99", (handleOnly as SharedLinkTarget.ConnectUser).handle)
  }

  @Test
  fun invalidInput_returnsNull() {
    assertNull(ShareLinkHelper.parseSharedLink(""))
    assertNull(ShareLinkHelper.parseSharedLink("https://example.com/unknown"))
  }

  @Test
  fun simSpeedFormatting_andThemeDefaults_workCorrectly() {
    assertEquals("Auto", SimNetworkManager.formatSpeed(0))
    assertEquals("650 Kbps", SimNetworkManager.formatSpeed(650))
    assertEquals("12.5 Mbps", SimNetworkManager.formatSpeed(12500))
    assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromStored(null))
    assertEquals(AppThemeMode.DARK, AppThemeMode.fromStored("dark"))
    assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromStored("SYSTEM"))
  }

  @Test
  fun callAudioRms_distinguishesSilenceFromVoiceSine() {
    val silence = ByteArray(640)
    assertEquals(0f, CallMediaStreamManager.computeRmsLevel(silence), 0.0001f)

    val pcm = ByteArray(640)
    for (i in 0 until pcm.size / 2) {
      val sample = (sin(2.0 * PI * 440.0 * i / 8000.0) * 14000.0).toInt().toShort()
      pcm[i * 2] = (sample.toInt() and 0xFF).toByte()
      pcm[i * 2 + 1] = ((sample.toInt() shr 8) and 0xFF).toByte()
    }
    val level = CallMediaStreamManager.computeRmsLevel(pcm)
    assertTrue("Expected audible RMS level > 0.25, got $level", level > 0.25f)
    assertTrue(level <= 1f)
  }

  @Test
  fun tonePresetsAndSynthPcmGeneration_workProperly() {
    assertEquals(TonePreset.CHIME, TonePreset.fromId("chime"))
    assertEquals(TonePreset.PULSE, TonePreset.fromId("PULSE"))
    assertEquals(TonePreset.SILENT, TonePreset.fromId("silent"))
    assertEquals(TonePreset.SYSTEM, TonePreset.fromId("unknown_preset"))

    val notes = listOf(587.33 to 120, 0.0 to 40, 880.0 to 160)
    val pcm = SoundAndToneManager.buildSequencePcm(notes)
    assertTrue(pcm.isNotEmpty())
    assertTrue(pcm.any { it.toInt() != 0 })
  }

  @Test
  fun callAudioGzip_roundTripsCleanly() {
    val original = ByteArray(1024) { i -> ((i * 37) and 0xFF).toByte() }
    val compressed = CallMediaStreamManager.compressGzipBytes(original)
    assertTrue(compressed.isNotEmpty())
    val restored = CallMediaStreamManager.decompressGzipBytes(compressed)
    assertArrayEquals(original, restored)
  }

  @Test
  fun callQualityProfile_scalesBySignalAndDataSaver() {
    val strongWifi = com.example.data.SimNetworkState(
      transport = com.example.data.SimTransportType.WIFI,
      isConnected = true,
      signalBars = 4,
      networkTechLabel = "Wi-Fi",
      simDataSaverEnabled = false,
    )
    val hdProfile = CallMediaStreamManager.resolveQualityProfile(strongWifi)
    assertEquals(com.example.data.CallQualityTier.HD_720P, hdProfile.tier)
    assertEquals(16000, hdProfile.audioSampleRate)
    assertEquals(720f, hdProfile.videoMaxSidePx, 0.01f)

    val mediumSim = com.example.data.SimNetworkState(
      transport = com.example.data.SimTransportType.SIM_CELLULAR,
      isConnected = true,
      signalBars = 2,
      networkTechLabel = "SIM · 4G LTE",
      simDataSaverEnabled = false,
    )
    val balancedProfile = CallMediaStreamManager.resolveQualityProfile(mediumSim)
    assertEquals(com.example.data.CallQualityTier.BALANCED_480P, balancedProfile.tier)
    assertEquals(16000, balancedProfile.audioSampleRate)
    assertEquals(480f, balancedProfile.videoMaxSidePx, 0.01f)

    val saverProfile = CallMediaStreamManager.resolveQualityProfile(strongWifi.copy(simDataSaverEnabled = true))
    assertEquals(com.example.data.CallQualityTier.VOICE_PRIORITY, saverProfile.tier)
    assertEquals(12000, saverProfile.audioSampleRate)
    assertEquals(320f, saverProfile.videoMaxSidePx, 0.01f)
  }

  @Test
  fun callVoiceNormalization_boostsQuietVoiceAndPreservesSilence() {
    assertEquals(4480, CallMediaStreamManager.chunkBytesForSampleRate(16000))
    val silence = ByteArray(640)
    assertEquals(0f, CallMediaStreamManager.normalizeVoicePcmInPlace(silence), 0.0001f)

    val quietVoice = ByteArray(1280)
    for (i in 0 until quietVoice.size / 2) {
      val sample = (sin(2.0 * PI * 440.0 * i / 16000.0) * 600.0).toInt().toShort()
      quietVoice[i * 2] = (sample.toInt() and 0xFF).toByte()
      quietVoice[i * 2 + 1] = ((sample.toInt() shr 8) and 0xFF).toByte()
    }
    val beforeRms = CallMediaStreamManager.computeRmsLevel(quietVoice)
    val afterRms = CallMediaStreamManager.normalizeVoicePcmInPlace(quietVoice)
    assertTrue("Expected boosted RMS ($afterRms) > initial RMS ($beforeRms)", afterRms > beforeRms)
  }

  @Test
  fun whatsAppHelpers_formatsDateHeadersAndBuildsStreamItems() {
    val nowMillis = 1_765_000_000_000L
    val yesterdayMillis = nowMillis - 86_400_000L
    assertEquals("Today", WhatsAppHelpers.formatChatDateHeader(nowMillis, nowMillis))
    assertEquals("Yesterday", WhatsAppHelpers.formatChatDateHeader(yesterdayMillis, nowMillis))

    val m1 = ChatMessage(
      id = "m1",
      senderId = "u1",
      text = "Morning",
      createdAt = Timestamp(Date(yesterdayMillis)),
    )
    val m2 = ChatMessage(
      id = "m2",
      senderId = "u2",
      messageType = "location",
      locationLabel = "Central Park",
      locationLat = 40.785091,
      locationLng = -73.968285,
      createdAt = Timestamp(Date(nowMillis)),
    )
    val m3 = ChatMessage(
      id = "m3",
      senderId = "u1",
      messageType = "contact",
      contactName = "Maya Patel",
      createdAt = Timestamp(Date(nowMillis + 5000L)),
    )

    val stream = WhatsAppHelpers.buildChatStreamItems(listOf(m1, m2, m3), nowMillis)
    assertEquals(5, stream.size)
    assertTrue(stream[0] is ChatStreamItem.DateDivider)
    assertEquals("Yesterday", (stream[0] as ChatStreamItem.DateDivider).label)
    assertTrue(stream[1] is ChatStreamItem.MessageItem)
    assertTrue(stream[2] is ChatStreamItem.DateDivider)
    assertEquals("Today", (stream[2] as ChatStreamItem.DateDivider).label)
    assertEquals("Location: Central Park", WhatsAppHelpers.buildForwardPreview(m2))
    assertEquals("Contact: Maya Patel", WhatsAppHelpers.buildForwardPreview(m3))
  }

  @Test
  fun whatsAppHelpers_unreadAndSortingLogic() {
    val tOld = Timestamp(Date(1_700_000_000_000L))
    val tNew = Timestamp(Date(1_700_000_500_000L))
    val roomPinnedOld = ChatRoom(
      id = "r1",
      title = "Pinned Team",
      lastMessageText = "Update",
      lastMessageSenderId = "peer",
      lastMessageAt = tOld,
    )
    val roomUnreadNew = ChatRoom(
      id = "r2",
      title = "Friend DM",
      lastMessageText = "Hey!",
      lastMessageSenderId = "peer",
      lastMessageAt = tNew,
    )
    val roomOwnNew = ChatRoom(
      id = "r3",
      title = "Own Sent",
      lastMessageText = "Sent by me",
      lastMessageSenderId = "me",
      lastMessageAt = tNew,
    )

    val prefs = mapOf(
      "r1" to ChatRoomPrefEntity(roomId = "r1", pinned = true, lastReadAtMillis = tOld.toDate().time + 1000L),
      "r2" to ChatRoomPrefEntity(roomId = "r2", pinned = false, lastReadAtMillis = tOld.toDate().time),
    )

    assertFalse(WhatsAppHelpers.isRoomUnread(roomPinnedOld, prefs["r1"], "me"))
    assertTrue(WhatsAppHelpers.isRoomUnread(roomUnreadNew, prefs["r2"], "me"))
    assertFalse(WhatsAppHelpers.isRoomUnread(roomOwnNew, null, "me"))

    val sorted = WhatsAppHelpers.sortRoomsWhatsAppStyle(listOf(roomUnreadNew, roomPinnedOld), prefs)
    assertEquals(listOf("r1", "r2"), sorted.map { it.id })
  }

  @Test
  fun whatsAppHelpers_numericUnreadCountAndDocumentForwardPreview() {
    val tNew = Timestamp(Date(1_700_000_500_000L))
    val room = ChatRoom(
      id = "r_group",
      title = "Engineering",
      lastMessageText = "Spec PDF",
      lastMessageSenderId = "peer_1",
      lastMessageAt = tNew,
      messageCount = 12,
    )
    val prefWithCount = ChatRoomPrefEntity(
      roomId = "r_group",
      lastReadAtMillis = 1_700_000_000_000L,
      lastReadMessageCount = 9,
    )
    assertEquals(3, WhatsAppHelpers.getUnreadCount(room, prefWithCount, "me"))
    assertEquals(0, WhatsAppHelpers.getUnreadCount(room.copy(lastMessageSenderId = "me"), prefWithCount, "me"))
    assertEquals(1, WhatsAppHelpers.getUnreadCount(room.copy(messageCount = 0), prefWithCount.copy(lastReadMessageCount = 0), "me"))

    val docMsg = ChatMessage(
      id = "m_doc",
      senderId = "peer_1",
      messageType = "document",
      documentName = "Q4_Roadmap.pdf",
    )
    assertEquals("Document: Q4_Roadmap.pdf", WhatsAppHelpers.buildForwardPreview(docMsg))

    assertEquals(
      com.example.model.AvailabilityStatus.OFFLINE,
      com.example.model.AvailabilityStatus.fromLabel("offline"),
    )
    val call = com.example.model.CallSession(
      id = "c_1",
      durationSeconds = 95L,
    )
    assertEquals(95L, call.durationSeconds)
    assertEquals("512 B", com.example.data.DocumentExtractor.formatFileSize(512))
    assertEquals("2 KB", com.example.data.DocumentExtractor.formatFileSize(2048))
    assertEquals("1.5 MB", com.example.data.DocumentExtractor.formatFileSize(1_572_864))
  }

  @Test
  fun callVoiceClarityFilter_attenuatesDcRumbleAndPreservesVoice() {
    val pcmWithDcOffset = ByteArray(1280)
    for (i in 0 until pcmWithDcOffset.size / 2) {
      val voiceSample = sin(2.0 * PI * 440.0 * i / 16000.0) * 3200.0
      val dcRumble = 4000.0
      val sample = (voiceSample + dcRumble).toInt().coerceIn(-32768, 32767).toShort()
      pcmWithDcOffset[i * 2] = (sample.toInt() and 0xFF).toByte()
      pcmWithDcOffset[i * 2 + 1] = ((sample.toInt() shr 8) and 0xFF).toByte()
    }
    CallMediaStreamManager.applyVoiceClarityFilterInPlace(pcmWithDcOffset)
    // Measure average sample offset in the second half after IIR settling
    var tailSum = 0L
    val totalSamples = pcmWithDcOffset.size / 2
    for (i in totalSamples / 2 until totalSamples) {
      val s = ((pcmWithDcOffset[i * 2 + 1].toInt() shl 8) or (pcmWithDcOffset[i * 2].toInt() and 0xFF)).toShort()
      tailSum += s.toLong()
    }
    val tailMean = kotlin.math.abs(tailSum.toDouble() / (totalSamples / 2))
    assertTrue("Expected DC bias (< 600) after clarity filter, got $tailMean", tailMean < 600.0)
    assertTrue("Expected speech signal energy preserved", CallMediaStreamManager.computeRmsLevel(pcmWithDcOffset) > 0.05f)
  }

  @Test
  fun diagnosticChimePcm_generatesAudibleSignal() {
    val chime = CallMediaStreamManager.buildTestChimePcm(16000)
    assertTrue(chime.size > 1000)
    assertTrue(chime.size % 2 == 0)
    assertTrue("Expected audible chime RMS", CallMediaStreamManager.computeRmsLevel(chime) > 0.05f)
  }
}

