package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.data.sql.KnowledgeItemEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.LatLng
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.RetrievalConfig
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.ToolConfig
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

enum class GeminiChatModel(
    val modelId: String,
    val displayName: String,
    val badge: String,
    val defaultThinking: ThinkingLevel,
    val requiresBilling: Boolean = false,
) {
    HYDROGEN("gemini-4-hydrogen", "Gemini 4 Hydrogen", "Flagship Fast", ThinkingLevel.LOW),
    FLASH_38("gemini-3.8-flash", "Gemini 3.8 Flash", "Balanced", ThinkingLevel.LOW),
    FLASH_LITE("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite", "Ultra Fast", ThinkingLevel.MINIMAL),
    NEON("gemini-4-neon", "Gemini 4 Neon", "Analytical · Blaze", ThinkingLevel.MEDIUM, requiresBilling = true),
    CARBON("gemini-4-carbon", "Gemini 4 Carbon", "Deepest · Blaze", ThinkingLevel.HIGH, requiresBilling = true);

    companion object {
        fun fromId(id: String?): GeminiChatModel =
            entries.firstOrNull { it.modelId == id } ?: HYDROGEN
    }
}

enum class GeminiPersona(
    val id: String,
    val label: String,
    val instruction: String,
) {
    ASSISTANT(
        id = "assistant",
        label = "Chatting Bot",
        instruction = "You are Chatting Bot AI, a helpful, concise, friendly assistant inside the Chatting Bot Android messenger. Help users draft messages, answer questions, summarize conversations, and troubleshoot calls clearly.",
    ),
    RESEARCHER(
        id = "researcher",
        label = "Research Brief",
        instruction = "You are a thorough Research Analyst. Synthesize structured, well-cited findings with clear sections, key takeaways, and factual precision. When Search or Maps tools are enabled, cite verifiable sources.",
    ),
    CODER(
        id = "coder",
        label = "Code Mentor",
        instruction = "You are a senior Android & Kotlin software engineer. Provide clean, idiomatic code examples, explain trade-offs clearly, and highlight edge cases.",
    ),
    CREATOR(
        id = "creator",
        label = "Reels & Social",
        instruction = "You are a social media and Instagram Reels strategist. Craft punchy hooks, engaging captions, trending hashtags, and crisp video ideas.",
    ),
    TRANSLATOR(
        id = "translator",
        label = "Translator",
        instruction = "You are a bilingual translator. Provide natural, culturally accurate translations along with pronunciation notes when helpful.",
    );

    companion object {
        fun fromId(id: String?): GeminiPersona =
            entries.firstOrNull { it.id == id } ?: ASSISTANT
    }
}

data class WebSourceCitation(
    val title: String,
    val uri: String,
    val domain: String = "",
)

data class MapSourcePlace(
    val title: String,
    val uri: String,
    val placeId: String = "",
)

data class AiChatTurn(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val imageBitmap: Bitmap? = null,
    val modelId: String = GeminiChatModel.HYDROGEN.modelId,
    val personaId: String = GeminiPersona.ASSISTANT.id,
    val webSources: List<WebSourceCitation> = emptyList(),
    val mapSources: List<MapSourcePlace> = emptyList(),
    val searchQueries: List<String> = emptyList(),
    val searchEntryHtml: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
)

data class GroundedAiReply(
    val text: String,
    val webSources: List<WebSourceCitation> = emptyList(),
    val mapSources: List<MapSourcePlace> = emptyList(),
    val searchQueries: List<String> = emptyList(),
    val searchEntryHtml: String = "",
)

data class StructuredDocAnalysis(
    val summary: String,
    val structuredJson: String,
)

data class SemanticMatchHit(
    val item: KnowledgeItemEntity,
    val score: Int,
    val reason: String,
)

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val partialText: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

class GeminiAiService {
    private fun createChatModel(
        model: GeminiChatModel,
        persona: GeminiPersona,
        enableGoogleSearch: Boolean = false,
        enableGoogleMaps: Boolean = false,
        latitude: Double? = null,
        longitude: Double? = null,
    ): GenerativeModel {
        val tools = buildList {
            if (enableGoogleSearch) add(Tool.googleSearch())
            if (enableGoogleMaps) add(Tool.googleMaps())
        }.ifEmpty { null }

        val toolConfig = if (enableGoogleMaps && latitude != null && longitude != null) {
            ToolConfig(
                retrievalConfig = RetrievalConfig.builder()
                    .setLatLng(LatLng(latitude, longitude))
                    .setLanguageCode("en-US")
                    .build()
            )
        } else {
            null
        }

        return Firebase.ai.generativeModel(
            modelName = model.modelId,
            generationConfig = generationConfig {
                maxOutputTokens = 3072
                thinkingConfig = thinkingConfig {
                    thinkingLevel = model.defaultThinking
                }
            },
            tools = tools,
            toolConfig = toolConfig,
            systemInstruction = content {
                text(persona.instruction)
            },
        )
    }

    private val smartReplySchema = Schema.obj(
        properties = mapOf(
            "suggestions" to Schema.array(
                items = Schema.string(description = "A short natural conversational reply under 12 words"),
                description = "3 helpful context-aware reply options",
            )
        )
    )

    private val docExtractionSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Concise executive summary of the document"),
            "key_points" to Schema.array(
                items = Schema.string(description = "Important fact, metric, or decision"),
                description = "Up to 6 key takeaways",
            ),
            "action_items" to Schema.array(
                items = Schema.string(description = "Recommended next step or follow-up"),
                description = "Actionable tasks found or implied in the file",
            ),
            "entities" to Schema.array(
                items = Schema.string(description = "Named organization, person, date, or topic"),
                description = "Key named entities",
            ),
        )
    )

    private val semanticRankSchema = Schema.obj(
        properties = mapOf(
            "matches" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string(description = "Exact ID of the matching knowledge item"),
                        "score" to Schema.integer(description = "Relevance score from 0 to 100"),
                        "reason" to Schema.string(description = "Short explanation why this item matches the query"),
                    )
                ),
                description = "Top relevant items ranked highest to lowest",
            )
        )
    )

    private fun createSmartReplyModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = smartReplySchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text("Generate 3 short, natural chat reply suggestions (2 to 10 words each) matching the conversation tone.")
            },
        )

    private val primaryChatModel by lazy {
        createChatModel(GeminiChatModel.HYDROGEN, GeminiPersona.ASSISTANT)
    }

    private val fallbackChatModel by lazy {
        createChatModel(GeminiChatModel.FLASH_LITE, GeminiPersona.ASSISTANT)
    }

    private val primarySmartReplyModel by lazy {
        createSmartReplyModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackSmartReplyModel by lazy {
        createSmartReplyModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model timed out after ${PRIMARY_TIMEOUT_MS}ms; switching to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary Gemini model hit transient error; switching to fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamAssistantReply(
        priorTurns: List<AiChatTurn>,
        promptText: String,
        attachedBitmap: Bitmap? = null,
        selectedModel: GeminiChatModel = GeminiChatModel.HYDROGEN,
        persona: GeminiPersona = GeminiPersona.ASSISTANT,
        enableGoogleSearch: Boolean = false,
        enableGoogleMaps: Boolean = false,
        latitude: Double? = null,
        longitude: Double? = null,
        onChunk: (String) -> Unit,
    ): GroundedAiReply {
        val cleanPrompt = promptText.trim()
        require(cleanPrompt.isNotBlank() || attachedBitmap != null) {
            "Enter a message or attach a photo for Chatting Bot AI."
        }

        val historyContent: List<Content> = priorTurns
            .takeLast(16)
            .filter { it.text.isNotBlank() }
            .map { turn ->
                content(role = if (turn.isUser) "user" else "model") {
                    text(turn.text)
                }
            }

        val userMessageContent = content("user") {
            if (attachedBitmap != null) {
                image(attachedBitmap)
            }
            text(
                cleanPrompt.ifBlank { "Describe this image and suggest helpful talking points." }
            )
        }

        val primary = createChatModel(
            model = selectedModel,
            persona = persona,
            enableGoogleSearch = enableGoogleSearch,
            enableGoogleMaps = enableGoogleMaps,
            latitude = latitude,
            longitude = longitude,
        )
        val fallback = createChatModel(
            model = GeminiChatModel.FLASH_LITE,
            persona = persona,
            enableGoogleSearch = enableGoogleSearch,
            enableGoogleMaps = enableGoogleMaps,
            latitude = latitude,
            longitude = longitude,
        )

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = historyContent)
            val accumulated = StringBuilder()
            val webCitations = linkedMapOf<String, WebSourceCitation>()
            val mapCitations = linkedMapOf<String, MapSourcePlace>()
            val queries = linkedSetOf<String>()
            var entryHtml = ""

            chat.sendMessageStream(userMessageContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
                val meta = chunk.candidates.firstOrNull()?.groundingMetadata
                if (meta != null) {
                    meta.webSearchQueries.forEach { if (it.isNotBlank()) queries.add(it) }
                    val html = meta.searchEntryPoint?.renderedContent.orEmpty()
                    if (html.isNotBlank()) entryHtml = html
                    meta.groundingChunks.forEach { gc ->
                        gc.web?.let { w ->
                            val uri = w.uri.orEmpty()
                            if (uri.isNotBlank()) {
                                webCitations[uri] = WebSourceCitation(
                                    title = w.title?.ifBlank { w.domain.orEmpty() }.orEmpty().ifBlank { uri },
                                    uri = uri,
                                    domain = w.domain.orEmpty(),
                                )
                            }
                        }
                        gc.maps?.let { m ->
                            val key = m.placeId?.ifBlank { m.uri.orEmpty() }.orEmpty().ifBlank { m.title.orEmpty() }
                            if (key.isNotBlank()) {
                                mapCitations[key] = MapSourcePlace(
                                    title = m.title.orEmpty().ifBlank { "Google Maps Place" },
                                    uri = m.uri.orEmpty(),
                                    placeId = m.placeId.orEmpty(),
                                )
                            }
                        }
                    }
                }
            }
            GroundedAiReply(
                text = accumulated.toString().trim(),
                webSources = webCitations.values.toList(),
                mapSources = mapCitations.values.toList(),
                searchQueries = queries.toList(),
                searchEntryHtml = entryHtml,
            )
        }
    }

    suspend fun queryGoogleMapsGrounded(
        query: String,
        latitude: Double,
        longitude: Double,
        onChunk: (String) -> Unit,
    ): GroundedAiReply {
        return streamAssistantReply(
            priorTurns = emptyList(),
            promptText = query,
            selectedModel = GeminiChatModel.HYDROGEN,
            persona = GeminiPersona.RESEARCHER,
            enableGoogleSearch = false,
            enableGoogleMaps = true,
            latitude = latitude,
            longitude = longitude,
            onChunk = onChunk,
        )
    }

    suspend fun analyzeDocument(
        payload: ExtractedDocumentPayload,
        questionOrMode: String,
        extractStructuredJson: Boolean,
    ): StructuredDocAnalysis {
        val promptContent = content("user") {
            if (payload.rawPdfBytes != null) {
                inlineData(bytes = payload.rawPdfBytes, mimeType = "application/pdf")
            } else {
                text("File Name: ${payload.fileName}\nMIME Type: ${payload.mimeType}\n\nDocument Content:\n${payload.extractedText}")
            }
            text(questionOrMode)
        }

        if (extractStructuredJson) {
            val primaryJson = Firebase.ai.generativeModel(
                modelName = GeminiChatModel.HYDROGEN.modelId,
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = docExtractionSchema
                    maxOutputTokens = 3072
                    thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
                },
            )
            val fallbackJson = Firebase.ai.generativeModel(
                modelName = GeminiChatModel.FLASH_LITE.modelId,
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = docExtractionSchema
                    maxOutputTokens = 3072
                    thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
                },
            )
            val rawJson = runWithFallback(primaryJson, fallbackJson) { model ->
                model.generateContent(promptContent).text.orEmpty().trim()
            }
            val obj = runCatching { JSONObject(rawJson) }.getOrNull()
            val formattedSummary = if (obj != null) {
                buildString {
                    appendLine(obj.optString("summary"))
                    val points = obj.optJSONArray("key_points")
                    if (points != null && points.length() > 0) {
                        appendLine("\nKey Points:")
                        for (i in 0 until points.length()) appendLine("• ${points.optString(i)}")
                    }
                    val actions = obj.optJSONArray("action_items")
                    if (actions != null && actions.length() > 0) {
                        appendLine("\nAction Items:")
                        for (i in 0 until actions.length()) appendLine("• ${actions.optString(i)}")
                    }
                }.trim()
            } else rawJson

            return StructuredDocAnalysis(
                summary = formattedSummary,
                structuredJson = obj?.toString(2) ?: rawJson,
            )
        } else {
            val textAnswer = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
                model.generateContent(promptContent).text.orEmpty().trim()
            }
            return StructuredDocAnalysis(summary = textAnswer, structuredJson = "")
        }
    }

    suspend fun semanticSearchAndMatch(
        query: String,
        items: List<KnowledgeItemEntity>,
    ): List<SemanticMatchHit> {
        if (items.isEmpty() || query.isBlank()) return emptyList()
        val catalogText = items.take(40).joinToString("\n") { item ->
            "ID=${item.id} | Category=${item.category} | Title=${item.title} | Tags=${item.tags} | Body=${item.body.take(260)}"
        }
        val prompt = """
            User search query: "$query"

            Rank the most semantically relevant items from the SQLite catalog below (match synonyms, intent, and concepts, not only exact words).
            Only include items with score >= 25. Return at most 6 matches.

            Catalog:
            $catalogText
        """.trimIndent()

        val primary = Firebase.ai.generativeModel(
            modelName = GeminiChatModel.HYDROGEN.modelId,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = semanticRankSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = GeminiChatModel.FLASH_LITE.modelId,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = semanticRankSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
        )

        val raw = runWithFallback(primary, fallback) { model ->
            model.generateContent(prompt).text.orEmpty()
        }
        val itemMap = items.associateBy { it.id }
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyList()
        val arr = json.optJSONArray("matches") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val entry = arr.optJSONObject(i) ?: continue
                val item = itemMap[entry.optString("id")] ?: continue
                val score = entry.optInt("score", 0).coerceIn(0, 100)
                val reason = entry.optString("reason", "Semantic match")
                add(SemanticMatchHit(item = item, score = score, reason = reason))
            }
        }.sortedByDescending { it.score }
    }

    suspend fun generateEditableSvg(prompt: String): SvgLayerDocument {
        val svgPrompt = """
            Create a clean, vibrant vector illustration as SVG XML for: "$prompt"
            Requirements:
            - Output ONLY valid SVG XML starting with <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 400"> and ending with </svg>.
            - Organize the artwork into 3 to 5 distinct <g id="..." data-layer="..."> layer groups (for example: background, subject, accents, label).
            - Inside each <g>, use ONLY standard primitives with explicit hex fill/stroke attributes: <rect>, <circle>, <ellipse>, <line>, <polygon>, <path>, and <text>.
            - Keep coordinates strictly inside 0..400. No <defs>, no <linearGradient>, no CSS classes, no markdown fences.
        """.trimIndent()

        val rawSvg = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            model.generateContent(svgPrompt).text.orEmpty()
        }
        return SvgLayerEngine.parseSvg(rawSvg)
    }

    suspend fun generateOrEditImage(
        prompt: String,
        inputBitmap: Bitmap? = null,
        aspectRatio: AspectRatio = AspectRatio.SQUARE_1x1,
    ): Bitmap {
        val model = Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(aspectRatio)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            },
        )
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = if (inputBitmap != null) {
                model.generateContent(
                    content {
                        image(inputBitmap)
                        text(prompt)
                    }
                )
            } else {
                model.generateContent(prompt)
            }
            response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
                ?.image
                ?: error("No image was returned by Gemini Nano Banana 2.1.")
        }
    }

    suspend fun translateText(
        sourceText: String,
        sourceLang: String,
        targetLang: String,
    ): String {
        val prompt = "Translate the following from $sourceLang to $targetLang naturally. Return only the translation:\n$sourceText"
        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            model.generateContent(prompt).text.orEmpty().trim()
        }
    }

    suspend fun generateSmartReplies(
        roomTitle: String,
        recentMessagesSummary: List<String>,
    ): List<String> {
        val prompt = buildString {
            appendLine("Chat room: $roomTitle")
            if (recentMessagesSummary.isEmpty()) {
                appendLine("No messages yet. Suggest 3 friendly conversation starters.")
            } else {
                appendLine("Recent messages:")
                recentMessagesSummary.takeLast(8).forEach { appendLine("- $it") }
            }
        }

        val rawJson = runWithFallback(primarySmartReplyModel, fallbackSmartReplyModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) return emptyList()
        val parsed = JSONObject(rawJson)
        val array = parsed.optJSONArray("suggestions") ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optString(i).trim()
                if (item.isNotBlank()) add(item)
            }
        }.take(3)
    }

    suspend fun suggestReelCaption(
        topicOrDraft: String,
        onChunk: (String) -> Unit,
    ): String {
        val clean = topicOrDraft.trim()
        val prompt = if (clean.isBlank()) {
            "Write 1 catchy, short Instagram Reel caption with 3 relevant hashtags."
        } else {
            "Polish this Instagram Reel caption to be punchy and engaging with 3 relevant hashtags. Return only the final caption text:\n$clean"
        }
        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString().trim()
        }
    }

    companion object {
        private const val TAG = "GeminiAiService"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private const val IMAGE_TIMEOUT_MS = 60_000L
        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded",
        )

        fun serializeWebSources(list: List<WebSourceCitation>): String = JSONArray().apply {
            list.forEach {
                put(JSONObject().apply {
                    put("title", it.title)
                    put("uri", it.uri)
                    put("domain", it.domain)
                })
            }
        }.toString()

        fun deserializeWebSources(raw: String): List<WebSourceCitation> = runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        WebSourceCitation(
                            title = o.optString("title"),
                            uri = o.optString("uri"),
                            domain = o.optString("domain"),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())

        fun serializeMapSources(list: List<MapSourcePlace>): String = JSONArray().apply {
            list.forEach {
                put(JSONObject().apply {
                    put("title", it.title)
                    put("uri", it.uri)
                    put("placeId", it.placeId)
                })
            }
        }.toString()

        fun deserializeMapSources(raw: String): List<MapSourcePlace> = runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        MapSourcePlace(
                            title = o.optString("title"),
                            uri = o.optString("uri"),
                            placeId = o.optString("placeId"),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
