package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ChatWallpaperStyle
import com.example.data.DocumentExtractor
import com.example.data.GeminiAiService
import com.example.data.MapSourcePlace
import com.example.data.SvgLayerEngine
import com.example.data.WebSourceCitation
import com.example.data.sql.AiMessageEntity
import com.example.data.sql.StudioDatabase
import com.example.data.sql.StudioSqlRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Chatting Bot", appName)
  }

  @Test
  fun documentExtractor_parsesDocxXlsxAndPptxZips() {
    val docxBytes = buildZipBytes(
      "word/document.xml" to "<w:document><w:body><w:p><w:r><w:t>Hello</w:t></w:r><w:r><w:t> World</w:t></w:r></w:p></w:body></w:document>"
    )
    val docx = DocumentExtractor.extractDocxText(docxBytes)
    assertTrue(docx.contains("Hello World"))

    val xlsxBytes = buildZipBytes(
      "xl/sharedStrings.xml" to "<sst><si><t>Product</t></si><si><t>Chatting Bot</t></si></sst>",
      "xl/worksheets/sheet1.xml" to "<worksheet><sheetData><row><c t=\"s\"><v>0</v></c><c t=\"s\"><v>1</v></c><c><v>42</v></c></row></sheetData></worksheet>"
    )
    val xlsx = DocumentExtractor.extractXlsxText(xlsxBytes)
    assertTrue(xlsx.contains("Product | Chatting Bot | 42"))

    val pptxBytes = buildZipBytes(
      "ppt/slides/slide1.xml" to "<p:sld><a:t>Launch Deck</a:t></p:sld>",
      "ppt/slides/slide2.xml" to "<p:sld><a:t>Live Voice AI</a:t></p:sld>"
    )
    val pptx = DocumentExtractor.extractPptxText(pptxBytes)
    assertTrue(pptx.contains("Slide 1"))
    assertTrue(pptx.contains("Launch Deck"))
    assertTrue(pptx.contains("Live Voice AI"))
  }

  @Test
  fun svgLayerEngine_parsesEditsAndSerializesLayers() {
    val rawSvg = """
      ```svg
      <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 400">
        <g id="bg" data-layer="Background">
          <rect x="0" y="0" width="400" height="400" rx="24" fill="#CCFCE6" />
        </g>
        <g id="badge" data-layer="Center Badge">
          <circle cx="200" cy="180" r="80" fill="#0FA968" />
          <text x="200" y="310" font-size="28" text-anchor="middle" fill="#0F242B">Chatting Bot</text>
        </g>
      </svg>
      ```
    """.trimIndent()
    val parsed = SvgLayerEngine.parseSvg(rawSvg)
    assertEquals(400f, parsed.viewBoxWidth, 0.01f)
    assertEquals(2, parsed.layers.size)
    assertEquals("Background", parsed.layers[0].name)
    assertEquals("Center Badge", parsed.layers[1].name)

    val hiddenLayer = parsed.copy(
      layers = parsed.layers.mapIndexed { idx, layer ->
        if (idx == 0) layer.copy(visible = false, tintOverrideHex = "#0EA5E9") else layer
      }
    )
    val serialized = SvgLayerEngine.serializeSvg(hiddenLayer)
    assertTrue(serialized.contains("""display="none""""))
    assertTrue(serialized.contains("""fill="#0EA5E9""""))
    assertTrue(serialized.contains("Chatting Bot"))
  }

  @Test
  fun groundingCitationSerialization_roundTripsCleanly() {
    val web = listOf(WebSourceCitation("Android", "https://developer.android.com", "developer.android.com"))
    val webJson = GeminiAiService.serializeWebSources(web)
    val webBack = GeminiAiService.deserializeWebSources(webJson)
    assertEquals(1, webBack.size)
    assertEquals("https://developer.android.com", webBack.first().uri)

    val maps = listOf(MapSourcePlace("Central Park", "https://maps.google.com/?cid=1", "place_1"))
    val mapsJson = GeminiAiService.serializeMapSources(maps)
    val mapsBack = GeminiAiService.deserializeMapSources(mapsJson)
    assertEquals(1, mapsBack.size)
    assertEquals("Central Park", mapsBack.first().title)
  }

  @Test
  fun roomSqlRepository_storesChatTurnsAndSeedsKnowledge() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, StudioDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = StudioSqlRepository(db.studioDao())
      repo.ensureSeedKnowledge()
      val seeded = repo.knowledgeItems.first()
      assertTrue(seeded.size >= 4)

      repo.saveMessage(
        AiMessageEntity(
          id = "msg_1",
          sessionScope = "test_scope",
          isUser = true,
          text = "Find coffee nearby",
        )
      )
      val messages = repo.observeMessages("test_scope").first()
      assertEquals(1, messages.size)
      assertEquals("Find coffee nearby", messages.first().text)
    } finally {
      db.close()
    }
  }

  @Test
  fun roomSqlRepository_managesWhatsAppRoomPrefsAndStarredMessages() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, StudioDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = StudioSqlRepository(db.studioDao())
      assertTrue(repo.toggleRoomPinned("room_1"))
      assertTrue(repo.toggleRoomMuted("room_1"))
      assertTrue(repo.toggleRoomArchived("room_1"))
      repo.setRoomWallpaper("room_1", ChatWallpaperStyle.DEEP_SLATE.id)
      repo.markRoomRead("room_1", 123456L)

      val pref = repo.roomPrefs.first().first { it.roomId == "room_1" }
      assertTrue(pref.pinned)
      assertTrue(pref.muted)
      assertTrue(pref.archived)
      assertEquals(ChatWallpaperStyle.DEEP_SLATE.id, pref.wallpaperId)
      assertEquals(123456L, pref.lastReadAtMillis)

      repo.markRoomRead("room_1", 234567L, messageCount = 14)
      val updatedPref = repo.roomPrefs.first().first { it.roomId == "room_1" }
      assertEquals(234567L, updatedPref.lastReadAtMillis)
      assertEquals(14, updatedPref.lastReadMessageCount)

      val starredAdded = repo.toggleStarMessage(
        messageId = "msg_star_1",
        roomId = "room_1",
        roomTitle = "Family",
        senderName = "Alex",
        previewText = "Meet at 5pm",
        messageType = "text",
        timestampMillis = 999L,
      )
      assertTrue(starredAdded)
      assertEquals(1, repo.starredMessages.first().size)

      val starredRemoved = repo.toggleStarMessage(
        messageId = "msg_star_1",
        roomId = "room_1",
        roomTitle = "Family",
        senderName = "Alex",
        previewText = "Meet at 5pm",
        messageType = "text",
        timestampMillis = 999L,
      )
      assertFalse(starredRemoved)
      assertTrue(repo.starredMessages.first().isEmpty())
    } finally {
      db.close()
    }
  }

  @Test
  fun documentExtractor_formatsSizesAndDecodesBase64Attachments() {
    assertEquals("512 B", DocumentExtractor.formatFileSize(512))
    assertEquals("2 KB", DocumentExtractor.formatFileSize(2048))
    assertEquals("1.5 MB", DocumentExtractor.formatFileSize(1_572_864))

    val raw = "Hello WhatsApp Doc".toByteArray(Charsets.UTF_8)
    val encoded = android.util.Base64.encodeToString(raw, android.util.Base64.NO_WRAP)
    val decoded = DocumentExtractor.decodeAttachmentBytes(encoded)
    assertEquals("Hello WhatsApp Doc", decoded?.toString(Charsets.UTF_8))
  }

  private fun buildZipBytes(vararg entries: Pair<String, String>): ByteArray {
    val baos = ByteArrayOutputStream()
    ZipOutputStream(baos).use { zos ->
      for ((name, content) in entries) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
      }
    }
    return baos.toByteArray()
  }
}
