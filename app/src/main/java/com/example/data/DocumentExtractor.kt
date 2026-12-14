package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.StringReader
import java.util.zip.ZipInputStream

data class ExtractedDocumentPayload(
    val fileName: String,
    val mimeType: String,
    val byteSize: Long,
    val rawPdfBytes: ByteArray?,
    val extractedText: String,
)

data class EncodedDocumentAttachment(
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val base64: String,
)

object DocumentExtractor {
    private const val MAX_FILE_BYTES = 12 * 1024 * 1024
    private const val MAX_CHAT_DOC_BYTES = 350 * 1024
    private const val MAX_EXTRACTED_CHARS = 65_000

    val supportedMimeTypes: Array<String> = arrayOf(
        "application/pdf",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "text/plain",
        "text/csv",
        "text/markdown",
        "application/json",
    )

    fun readDocumentFromUri(context: Context, uri: Uri): Result<ExtractedDocumentPayload> = runCatching {
        val resolver = context.contentResolver
        val fileName = resolveFileName(context, uri)
        val detectedMime = resolver.getType(uri) ?: inferMimeType(fileName)
        val bytes = resolver.openInputStream(uri)?.use { stream ->
            val raw = stream.readBytes()
            require(raw.size <= MAX_FILE_BYTES) {
                "File exceeds 12 MB limit (${raw.size / (1024 * 1024)} MB)."
            }
            raw
        } ?: error("Unable to open selected document.")

        extractFromBytes(fileName = fileName, mimeType = detectedMime, bytes = bytes)
    }

    fun encodeDocumentAttachment(context: Context, uri: Uri): Result<EncodedDocumentAttachment> = runCatching {
        val resolver = context.contentResolver
        val fileName = resolveFileName(context, uri).take(120)
        val detectedMime = (resolver.getType(uri) ?: inferMimeType(fileName)).take(120)
        val bytes = resolver.openInputStream(uri)?.use { stream ->
            val raw = stream.readBytes()
            require(raw.isNotEmpty()) { "Selected document is empty." }
            require(raw.size <= MAX_CHAT_DOC_BYTES) {
                "Document exceeds 350 KB chat attachment limit (${formatFileSize(raw.size.toLong())})."
            }
            raw
        } ?: error("Unable to open selected document.")
        val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        EncodedDocumentAttachment(
            fileName = fileName,
            mimeType = detectedMime,
            sizeBytes = bytes.size.toLong(),
            base64 = base64,
        )
    }

    fun decodeAttachmentBytes(base64: String?): ByteArray? {
        if (base64.isNullOrBlank()) return null
        return runCatching { Base64.decode(base64, Base64.DEFAULT) }.getOrNull()
    }

    fun formatFileSize(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${(bytes / 1024L).coerceAtLeast(1L)} KB"
        else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    }

    fun extractFromBytes(
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
    ): ExtractedDocumentPayload {
        val lowerName = fileName.lowercase()
        val resolvedMime = mimeType.ifBlank { inferMimeType(fileName) }

        if (resolvedMime == "application/pdf" || lowerName.endsWith(".pdf")) {
            return ExtractedDocumentPayload(
                fileName = fileName,
                mimeType = "application/pdf",
                byteSize = bytes.size.toLong(),
                rawPdfBytes = bytes,
                extractedText = "PDF Document: $fileName (${bytes.size / 1024} KB)",
            )
        }

        val text = when {
            lowerName.endsWith(".docx") || resolvedMime.contains("wordprocessingml") ->
                extractDocxText(bytes)
            lowerName.endsWith(".xlsx") || resolvedMime.contains("spreadsheetml") ->
                extractXlsxText(bytes)
            lowerName.endsWith(".pptx") || resolvedMime.contains("presentationml") ->
                extractPptxText(bytes)
            else -> bytes.toString(Charsets.UTF_8)
        }.trim().take(MAX_EXTRACTED_CHARS)

        require(text.isNotBlank()) {
            "No readable text was found inside $fileName."
        }

        return ExtractedDocumentPayload(
            fileName = fileName,
            mimeType = resolvedMime,
            byteSize = bytes.size.toLong(),
            rawPdfBytes = null,
            extractedText = text,
        )
    }

    fun extractDocxText(bytes: ByteArray): String {
        val entries = unzipXmlEntries(bytes)
        val orderedParts = entries.keys
            .filter { it.startsWith("word/") && it.endsWith(".xml") && (it == "word/document.xml" || it.contains("header") || it.contains("footer")) }
            .sortedWith(compareBy<String> { if (it == "word/document.xml") 0 else 1 }.thenBy { it })

        val out = StringBuilder()
        for (part in orderedParts) {
            val xml = entries[part] ?: continue
            val parser = newPullParser(xml)
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val local = localTagName(parser.name)
                        if (local == "t") {
                            out.append(parser.nextText())
                        } else if (local == "tab") {
                            out.append('\t')
                        } else if (local == "br") {
                            out.append('\n')
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val local = localTagName(parser.name)
                        if (local == "p" && out.isNotEmpty() && out.last() != '\n') {
                            out.append('\n')
                        }
                    }
                }
                event = parser.next()
            }
        }
        return out.toString().trim()
    }

    fun extractXlsxText(bytes: ByteArray): String {
        val entries = unzipXmlEntries(bytes)
        val sharedStrings = entries["xl/sharedStrings.xml"]?.let(::parseSharedStrings).orEmpty()
        val sheetPaths = entries.keys
            .filter { it.startsWith("xl/worksheets/sheet") && it.endsWith(".xml") }
            .sortedBy { extractTrailingNumber(it) }

        val out = StringBuilder()
        for (sheetPath in sheetPaths) {
            val xml = entries[sheetPath] ?: continue
            val sheetName = sheetPath.substringAfterLast('/').removeSuffix(".xml")
            out.appendLine("=== $sheetName ===")
            val parser = newPullParser(xml)
            var currentCellType: String? = null
            var inInlineStr = false
            val rowCells = mutableListOf<String>()
            var currentCellValue = StringBuilder()
            var inValueTag = false
            var event = parser.eventType

            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        when (localTagName(parser.name)) {
                            "row" -> rowCells.clear()
                            "c" -> {
                                currentCellType = parser.getAttributeValue(null, "t")
                                currentCellValue.clear()
                            }
                            "v" -> inValueTag = true
                            "is" -> inInlineStr = true
                            "t" -> if (inInlineStr) currentCellValue.append(parser.nextText())
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (inValueTag) {
                            currentCellValue.append(parser.text)
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        when (localTagName(parser.name)) {
                            "v" -> inValueTag = false
                            "is" -> inInlineStr = false
                            "c" -> {
                                val raw = currentCellValue.toString().trim()
                                val resolved = if (currentCellType == "s") {
                                    raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                                } else {
                                    raw
                                }
                                if (resolved.isNotBlank()) rowCells.add(resolved)
                            }
                            "row" -> {
                                if (rowCells.isNotEmpty()) {
                                    out.appendLine(rowCells.joinToString(" | "))
                                }
                            }
                        }
                    }
                }
                event = parser.next()
            }
        }
        return out.toString().trim()
    }

    fun extractPptxText(bytes: ByteArray): String {
        val entries = unzipXmlEntries(bytes)
        val slides = entries.keys
            .filter { it.startsWith("ppt/slides/slide") && it.endsWith(".xml") }
            .sortedBy { extractTrailingNumber(it) }

        val out = StringBuilder()
        slides.forEachIndexed { index, slidePath ->
            val xml = entries[slidePath] ?: return@forEachIndexed
            val parser = newPullParser(xml)
            val slideLines = StringBuilder()
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val local = localTagName(parser.name)
                        if (local == "t") {
                            slideLines.append(parser.nextText())
                        } else if (local == "br") {
                            slideLines.append('\n')
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (localTagName(parser.name) == "p" && slideLines.isNotEmpty() && slideLines.last() != '\n') {
                            slideLines.append('\n')
                        }
                    }
                }
                event = parser.next()
            }
            val cleanSlide = slideLines.toString().trim()
            if (cleanSlide.isNotBlank()) {
                out.appendLine("--- Slide ${index + 1} ---")
                out.appendLine(cleanSlide)
            }
        }
        return out.toString().trim()
    }

    private fun parseSharedStrings(xml: String): List<String> {
        val list = mutableListOf<String>()
        val parser = newPullParser(xml)
        var current = StringBuilder()
        var inSi = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val local = localTagName(parser.name)
                    if (local == "si") {
                        inSi = true
                        current = StringBuilder()
                    } else if (local == "t" && inSi) {
                        current.append(parser.nextText())
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (localTagName(parser.name) == "si") {
                        inSi = false
                        list.add(current.toString())
                    }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun unzipXmlEntries(bytes: ByteArray): Map<String, String> {
        val map = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name.endsWith(".xml", ignoreCase = true)) {
                    map[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return map
    }

    private fun newPullParser(xml: String): XmlPullParser {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = false
        return factory.newPullParser().apply {
            setInput(StringReader(xml))
        }
    }

    private fun localTagName(raw: String?): String =
        raw.orEmpty().substringAfter(':')

    private fun extractTrailingNumber(path: String): Int =
        Regex("(\\d+)\\.xml$").find(path)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: Int.MAX_VALUE

    private fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = cursor.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "document" } ?: "document"
    }

    private fun inferMimeType(fileName: String): String = when {
        fileName.endsWith(".pdf", true) -> "application/pdf"
        fileName.endsWith(".docx", true) -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        fileName.endsWith(".xlsx", true) -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        fileName.endsWith(".pptx", true) -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        fileName.endsWith(".csv", true) -> "text/csv"
        fileName.endsWith(".json", true) -> "application/json"
        else -> "text/plain"
    }
}
