package com.example

import com.example.data.CallMediaStreamManager
import com.example.data.ShareLinkHelper
import com.example.data.SharedLinkTarget
import com.example.data.SimNetworkManager
import com.example.data.SoundAndToneManager
import com.example.data.TonePreset
import com.example.model.ChatRoom
import com.example.model.ContactPerson
import com.example.model.UserProfile
import com.example.ui.theme.AppThemeMode
import org.junit.Assert.*
import org.junit.Test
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
}
