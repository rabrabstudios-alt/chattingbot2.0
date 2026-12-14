package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiChatTurn
import com.example.data.AiStreamState
import com.example.data.DocumentExtractor
import com.example.data.ExtractedDocumentPayload
import com.example.data.GeminiAiService
import com.example.data.GeminiChatModel
import com.example.data.GeminiLiveAudioManager
import com.example.data.GeminiPersona
import com.example.data.ImageEncoder
import com.example.data.LiveAudioState
import com.example.data.LiveSessionMode
import com.example.data.LiveTranscriptLine
import com.example.data.MapSourcePlace
import com.example.data.SemanticMatchHit
import com.example.data.SvgLayerDocument
import com.example.data.SvgLayerEngine
import com.example.data.SvgShapeElement
import com.example.data.sql.AiMessageEntity
import com.example.data.sql.AnalyzedDocEntity
import com.example.data.sql.KnowledgeItemEntity
import com.example.data.sql.SavedPlaceEntity
import com.example.data.sql.SqlVaultSummary
import com.example.data.sql.StudioSqlRepository
import com.example.data.sql.SvgLayerProjectEntity
import com.google.firebase.ai.type.AspectRatio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

sealed interface ImageStudioState {
    data object Idle : ImageStudioState
    data object Loading : ImageStudioState
    data class Success(val bitmap: Bitmap, val prompt: String) : ImageStudioState
    data class Error(val message: String) : ImageStudioState
}

data class MapLocationPreset(
    val label: String,
    val latitude: Double,
    val longitude: Double,
)

class AiAssistantViewModel(
    private val geminiAiService: GeminiAiService = GeminiAiService(),
    private val sqlRepository: StudioSqlRepository? = null,
    private val sessionScope: String = "default",
) : ViewModel() {

    private val _turns = MutableStateFlow<List<AiChatTurn>>(emptyList())
    val turns: StateFlow<List<AiChatTurn>> = _turns.asStateFlow()

    private val _streamState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val streamState: StateFlow<AiStreamState> = _streamState.asStateFlow()

    private val _attachedBitmap = MutableStateFlow<Bitmap?>(null)
    val attachedBitmap: StateFlow<Bitmap?> = _attachedBitmap.asStateFlow()

    private val _selectedModel = MutableStateFlow(GeminiChatModel.HYDROGEN)
    val selectedModel: StateFlow<GeminiChatModel> = _selectedModel.asStateFlow()

    private val _selectedPersona = MutableStateFlow(GeminiPersona.ASSISTANT)
    val selectedPersona: StateFlow<GeminiPersona> = _selectedPersona.asStateFlow()

    private val _enableGoogleSearch = MutableStateFlow(false)
    val enableGoogleSearch: StateFlow<Boolean> = _enableGoogleSearch.asStateFlow()

    private val _enableGoogleMaps = MutableStateFlow(false)
    val enableGoogleMaps: StateFlow<Boolean> = _enableGoogleMaps.asStateFlow()

    // Live Voice & Translation
    private val liveAudioManager = GeminiLiveAudioManager()
    val liveState: StateFlow<LiveAudioState> = liveAudioManager.state
    val liveTranscripts: StateFlow<List<LiveTranscriptLine>> = liveAudioManager.transcripts

    private val _liveMode = MutableStateFlow(LiveSessionMode.VOICE_CONVERSATION)
    val liveMode: StateFlow<LiveSessionMode> = _liveMode.asStateFlow()

    private val _liveVoice = MutableStateFlow(GeminiLiveAudioManager.AVAILABLE_VOICES.first())
    val liveVoice: StateFlow<String> = _liveVoice.asStateFlow()

    private val _sourceLanguage = MutableStateFlow("English")
    val sourceLanguage: StateFlow<String> = _sourceLanguage.asStateFlow()

    private val _targetLanguage = MutableStateFlow("Spanish")
    val targetLanguage: StateFlow<String> = _targetLanguage.asStateFlow()

    private val _quickTranslation = MutableStateFlow("")
    val quickTranslation: StateFlow<String> = _quickTranslation.asStateFlow()

    private val _isQuickTranslating = MutableStateFlow(false)
    val isQuickTranslating: StateFlow<Boolean> = _isQuickTranslating.asStateFlow()

    // Docs & Smart Search
    private val _selectedDoc = MutableStateFlow<ExtractedDocumentPayload?>(null)
    val selectedDoc: StateFlow<ExtractedDocumentPayload?> = _selectedDoc.asStateFlow()

    private val _docSummary = MutableStateFlow("")
    val docSummary: StateFlow<String> = _docSummary.asStateFlow()

    private val _docStructuredJson = MutableStateFlow("")
    val docStructuredJson: StateFlow<String> = _docStructuredJson.asStateFlow()

    private val _isAnalyzingDoc = MutableStateFlow(false)
    val isAnalyzingDoc: StateFlow<Boolean> = _isAnalyzingDoc.asStateFlow()

    private val _docError = MutableStateFlow<String?>(null)
    val docError: StateFlow<String?> = _docError.asStateFlow()

    private val _semanticHits = MutableStateFlow<List<SemanticMatchHit>>(emptyList())
    val semanticHits: StateFlow<List<SemanticMatchHit>> = _semanticHits.asStateFlow()

    private val _isSearchingKnowledge = MutableStateFlow(false)
    val isSearchingKnowledge: StateFlow<Boolean> = _isSearchingKnowledge.asStateFlow()

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError.asStateFlow()

    // Google Maps Explorer
    private val _selectedLocation = MutableStateFlow(DEFAULT_LOCATIONS.first())
    val selectedLocation: StateFlow<MapLocationPreset> = _selectedLocation.asStateFlow()

    private val _mapsResponseText = MutableStateFlow("")
    val mapsResponseText: StateFlow<String> = _mapsResponseText.asStateFlow()

    private val _mapsPlaces = MutableStateFlow<List<MapSourcePlace>>(emptyList())
    val mapsPlaces: StateFlow<List<MapSourcePlace>> = _mapsPlaces.asStateFlow()

    private val _isQueryingMaps = MutableStateFlow(false)
    val isQueryingMaps: StateFlow<Boolean> = _isQueryingMaps.asStateFlow()

    private val _mapsError = MutableStateFlow<String?>(null)
    val mapsError: StateFlow<String?> = _mapsError.asStateFlow()

    // Editable SVG Layers & Image Studio
    private val _svgDocument = MutableStateFlow<SvgLayerDocument?>(null)
    val svgDocument: StateFlow<SvgLayerDocument?> = _svgDocument.asStateFlow()

    private val _svgTitle = MutableStateFlow("Vector Layer Artwork")
    val svgTitle: StateFlow<String> = _svgTitle.asStateFlow()

    private val _isGeneratingSvg = MutableStateFlow(false)
    val isGeneratingSvg: StateFlow<Boolean> = _isGeneratingSvg.asStateFlow()

    private val _svgError = MutableStateFlow<String?>(null)
    val svgError: StateFlow<String?> = _svgError.asStateFlow()

    private val _imageStudioState = MutableStateFlow<ImageStudioState>(ImageStudioState.Idle)
    val imageStudioState: StateFlow<ImageStudioState> = _imageStudioState.asStateFlow()

    private val _imageReferenceBitmap = MutableStateFlow<Bitmap?>(null)
    val imageReferenceBitmap: StateFlow<Bitmap?> = _imageReferenceBitmap.asStateFlow()

    // SQL Vault Streams
    val savedDocs: StateFlow<List<AnalyzedDocEntity>> = sqlRepository?.documents
        ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        ?: MutableStateFlow(emptyList())

    val knowledgeItems: StateFlow<List<KnowledgeItemEntity>> = sqlRepository?.knowledgeItems
        ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        ?: MutableStateFlow(emptyList())

    val savedPlaces: StateFlow<List<SavedPlaceEntity>> = sqlRepository?.savedPlaces
        ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        ?: MutableStateFlow(emptyList())

    val savedSvgProjects: StateFlow<List<SvgLayerProjectEntity>> = sqlRepository?.svgProjects
        ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        ?: MutableStateFlow(emptyList())

    val vaultSummary: StateFlow<SqlVaultSummary> = sqlRepository?.observeVaultSummary(sessionScope)
        ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SqlVaultSummary())
        ?: MutableStateFlow(SqlVaultSummary())

    private var activeJob: Job? = null
    private var lastPromptForRetry: String? = null
    private var lastBitmapForRetry: Bitmap? = null

    init {
        if (sqlRepository != null) {
            viewModelScope.launch {
                sqlRepository.ensureSeedKnowledge()
                sqlRepository.observeMessages(sessionScope).collect { rows ->
                    if (_turns.value.isEmpty() && rows.isNotEmpty()) {
                        _turns.value = rows.map { entity ->
                            AiChatTurn(
                                id = entity.id,
                                isUser = entity.isUser,
                                text = entity.text,
                                modelId = entity.modelId,
                                personaId = entity.personaId,
                                webSources = GeminiAiService.deserializeWebSources(entity.searchSourcesJson),
                                mapSources = GeminiAiService.deserializeMapSources(entity.mapSourcesJson),
                                searchEntryHtml = entity.searchEntryHtml,
                                timestampMillis = entity.timestampMillis,
                            )
                        }
                    }
                }
            }
        }
    }

    fun selectModel(model: GeminiChatModel) {
        _selectedModel.value = model
    }

    fun selectPersona(persona: GeminiPersona) {
        _selectedPersona.value = persona
    }

    fun toggleGoogleSearch(enabled: Boolean) {
        _enableGoogleSearch.value = enabled
    }

    fun toggleGoogleMaps(enabled: Boolean) {
        _enableGoogleMaps.value = enabled
    }

    fun attachImageFromUri(context: Context, uri: Uri, onError: (String) -> Unit) {
        viewModelScope.launch {
            val bitmap: Bitmap? = withContext(Dispatchers.IO) {
                ImageEncoder.compressAndEncodePhoto(context, uri, dataSaver = false)
                    .getOrNull()
                    ?.let(ImageEncoder::decodeBase64ToBitmap)
            }
            if (bitmap != null) {
                _attachedBitmap.value = bitmap
            } else {
                onError("Unable to load the selected photo for AI analysis.")
            }
        }
    }

    fun attachImageReferenceForStudio(context: Context, uri: Uri, onError: (String) -> Unit) {
        viewModelScope.launch {
            val bitmap: Bitmap? = withContext(Dispatchers.IO) {
                ImageEncoder.compressAndEncodePhoto(context, uri, dataSaver = false)
                    .getOrNull()
                    ?.let(ImageEncoder::decodeBase64ToBitmap)
            }
            if (bitmap != null) {
                _imageReferenceBitmap.value = bitmap
            } else {
                onError("Unable to load reference image.")
            }
        }
    }

    fun clearStudioReferenceImage() {
        _imageReferenceBitmap.value = null
    }

    fun clearAttachment() {
        _attachedBitmap.value = null
    }

    fun clearConversation() {
        activeJob?.cancel()
        _turns.value = emptyList()
        _streamState.value = AiStreamState.Idle
        _attachedBitmap.value = null
        lastPromptForRetry = null
        lastBitmapForRetry = null
        viewModelScope.launch { sqlRepository?.clearMessages(sessionScope) }
    }

    fun sendPrompt(rawPrompt: String) {
        val cleanPrompt = rawPrompt.trim()
        val image = _attachedBitmap.value
        if (cleanPrompt.isBlank() && image == null) return
        if (_streamState.value is AiStreamState.Loading || _streamState.value is AiStreamState.Streaming) {
            return
        }

        val priorTurns = _turns.value
        val displayPrompt = cleanPrompt.ifBlank { "Analyze this photo" }
        val userTurn = AiChatTurn(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = displayPrompt,
            imageBitmap = image,
            modelId = _selectedModel.value.modelId,
            personaId = _selectedPersona.value.id,
        )
        _turns.value = priorTurns + userTurn
        _attachedBitmap.value = null
        lastPromptForRetry = displayPrompt
        lastBitmapForRetry = image
        persistTurn(userTurn)
        executeStream(priorTurns, displayPrompt, image)
    }

    fun retryLastTurn() {
        val prompt = lastPromptForRetry ?: return
        val existing = _turns.value
        val historyWithoutFailedUserTurn = if (existing.lastOrNull()?.isUser == true) {
            existing.dropLast(1)
        } else {
            existing
        }
        val retryTurn = AiChatTurn(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = prompt,
            imageBitmap = lastBitmapForRetry,
            modelId = _selectedModel.value.modelId,
            personaId = _selectedPersona.value.id,
        )
        _turns.value = historyWithoutFailedUserTurn + retryTurn
        executeStream(historyWithoutFailedUserTurn, prompt, lastBitmapForRetry)
    }

    private fun executeStream(
        priorTurns: List<AiChatTurn>,
        prompt: String,
        attachedBitmap: Bitmap?,
    ) {
        activeJob?.cancel()
        val model = _selectedModel.value
        val persona = _selectedPersona.value
        val useSearch = _enableGoogleSearch.value
        val useMaps = _enableGoogleMaps.value
        val loc = _selectedLocation.value

        activeJob = viewModelScope.launch {
            _streamState.value = AiStreamState.Loading
            try {
                val reply = geminiAiService.streamAssistantReply(
                    priorTurns = priorTurns,
                    promptText = prompt,
                    attachedBitmap = attachedBitmap,
                    selectedModel = model,
                    persona = persona,
                    enableGoogleSearch = useSearch,
                    enableGoogleMaps = useMaps,
                    latitude = if (useMaps) loc.latitude else null,
                    longitude = if (useMaps) loc.longitude else null,
                    onChunk = { partial ->
                        _streamState.value = AiStreamState.Streaming(partial)
                    },
                )
                if (reply.text.isNotBlank()) {
                    val modelTurn = AiChatTurn(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = reply.text,
                        modelId = model.modelId,
                        personaId = persona.id,
                        webSources = reply.webSources,
                        mapSources = reply.mapSources,
                        searchQueries = reply.searchQueries,
                        searchEntryHtml = reply.searchEntryHtml,
                    )
                    _turns.value = _turns.value + modelTurn
                    _streamState.value = AiStreamState.Idle
                    persistTurn(modelTurn)
                } else {
                    _streamState.value = AiStreamState.Error("Gemini returned an empty response. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini AI streaming timed out", e)
                _streamState.value = AiStreamState.Error("AI response timed out. Check your SIM/Wi-Fi signal and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini AI streaming failed", e)
                _streamState.value = AiStreamState.Error(
                    e.localizedMessage ?: "Failed to connect to Gemini AI.",
                )
            }
        }
    }

    private fun persistTurn(turn: AiChatTurn) {
        val repo = sqlRepository ?: return
        viewModelScope.launch {
            repo.saveMessage(
                AiMessageEntity(
                    id = turn.id,
                    sessionScope = sessionScope,
                    isUser = turn.isUser,
                    text = turn.text,
                    modelId = turn.modelId,
                    personaId = turn.personaId,
                    searchSourcesJson = GeminiAiService.serializeWebSources(turn.webSources),
                    mapSourcesJson = GeminiAiService.serializeMapSources(turn.mapSources),
                    searchEntryHtml = turn.searchEntryHtml,
                    timestampMillis = turn.timestampMillis,
                )
            )
        }
    }

    // ---- Live Voice & Translation ----

    fun setLiveMode(mode: LiveSessionMode) {
        _liveMode.value = mode
    }

    fun setLiveVoice(voice: String) {
        _liveVoice.value = voice
    }

    fun setSourceLanguage(lang: String) {
        _sourceLanguage.value = lang
    }

    fun setTargetLanguage(lang: String) {
        _targetLanguage.value = lang
    }

    fun startLiveAudioSession() {
        liveAudioManager.startSession(
            scope = viewModelScope,
            mode = _liveMode.value,
            voiceName = _liveVoice.value,
            sourceLanguage = _sourceLanguage.value,
            targetLanguage = _targetLanguage.value,
        )
    }

    fun stopLiveAudioSession() {
        liveAudioManager.stopSession(viewModelScope)
    }

    fun sendLiveTextNudge(text: String) {
        liveAudioManager.sendTextNudge(viewModelScope, text)
    }

    fun clearLiveTranscripts() {
        liveAudioManager.clearTranscripts()
    }

    fun runQuickTextTranslation(text: String) {
        val clean = text.trim()
        if (clean.isBlank() || _isQuickTranslating.value) return
        viewModelScope.launch {
            _isQuickTranslating.value = true
            try {
                _quickTranslation.value = geminiAiService.translateText(
                    sourceText = clean,
                    sourceLang = _sourceLanguage.value,
                    targetLang = _targetLanguage.value,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _quickTranslation.value = "Translation failed: ${e.localizedMessage ?: "Unknown error"}"
            } finally {
                _isQuickTranslating.value = false
            }
        }
    }

    // ---- Docs & Smart Search ----

    fun loadDocumentUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _docError.value = null
            _docSummary.value = ""
            _docStructuredJson.value = ""
            val result = withContext(Dispatchers.IO) {
                DocumentExtractor.readDocumentFromUri(context, uri)
            }
            result.onSuccess { payload ->
                _selectedDoc.value = payload
            }.onFailure { err ->
                _docError.value = err.localizedMessage ?: "Unable to read document."
            }
        }
    }

    fun analyzeSelectedDocument(question: String, extractStructuredJson: Boolean) {
        val doc = _selectedDoc.value ?: return
        if (_isAnalyzingDoc.value) return
        viewModelScope.launch {
            _isAnalyzingDoc.value = true
            _docError.value = null
            try {
                val result = geminiAiService.analyzeDocument(
                    payload = doc,
                    questionOrMode = question.ifBlank {
                        "Summarize this document clearly and highlight key insights."
                    },
                    extractStructuredJson = extractStructuredJson,
                )
                _docSummary.value = result.summary
                _docStructuredJson.value = result.structuredJson
                sqlRepository?.saveDocument(
                    AnalyzedDocEntity(
                        id = UUID.randomUUID().toString(),
                        fileName = doc.fileName,
                        mimeType = doc.mimeType,
                        byteSize = doc.byteSize,
                        extractedSummary = result.summary,
                        extractedJson = result.structuredJson,
                        previewSnippet = doc.extractedText.take(400),
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _docError.value = e.localizedMessage ?: "Document analysis failed."
            } finally {
                _isAnalyzingDoc.value = false
            }
        }
    }

    fun deleteSavedDocument(id: String) {
        viewModelScope.launch { sqlRepository?.deleteDocument(id) }
    }

    fun addKnowledgeEntry(title: String, category: String, body: String, tags: String) {
        if (title.isBlank() || body.isBlank()) return
        viewModelScope.launch {
            sqlRepository?.addKnowledgeItem(title, category, body, tags)
        }
    }

    fun deleteKnowledgeEntry(id: String) {
        viewModelScope.launch { sqlRepository?.deleteKnowledgeItem(id) }
    }

    fun runSemanticSearch(query: String) {
        val clean = query.trim()
        if (clean.isBlank() || _isSearchingKnowledge.value) return
        viewModelScope.launch {
            _isSearchingKnowledge.value = true
            _searchError.value = null
            try {
                val allItems = sqlRepository?.getAllKnowledge().orEmpty()
                if (allItems.isEmpty()) {
                    _semanticHits.value = emptyList()
                    _searchError.value = "Add a note or analyze a document first to search the SQL index."
                    return@launch
                }
                val hits = geminiAiService.semanticSearchAndMatch(clean, allItems)
                _semanticHits.value = hits
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _searchError.value = e.localizedMessage ?: "Smart search failed."
            } finally {
                _isSearchingKnowledge.value = false
            }
        }
    }

    // ---- Google Maps Grounding ----

    fun selectMapLocation(preset: MapLocationPreset) {
        _selectedLocation.value = preset
    }

    fun queryGoogleMaps(query: String) {
        val clean = query.trim()
        if (clean.isBlank() || _isQueryingMaps.value) return
        val loc = _selectedLocation.value
        viewModelScope.launch {
            _isQueryingMaps.value = true
            _mapsError.value = null
            _mapsResponseText.value = ""
            _mapsPlaces.value = emptyList()
            try {
                val reply = geminiAiService.queryGoogleMapsGrounded(
                    query = clean,
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    onChunk = { partial -> _mapsResponseText.value = partial },
                )
                _mapsResponseText.value = reply.text
                _mapsPlaces.value = reply.mapSources
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _mapsError.value = e.localizedMessage ?: "Google Maps query failed."
            } finally {
                _isQueryingMaps.value = false
            }
        }
    }

    fun savePlaceToSql(place: MapSourcePlace, queryUsed: String) {
        val loc = _selectedLocation.value
        viewModelScope.launch {
            sqlRepository?.savePlace(
                SavedPlaceEntity(
                    id = place.placeId.ifBlank { UUID.randomUUID().toString() },
                    title = place.title,
                    placeId = place.placeId,
                    uri = place.uri,
                    queryText = queryUsed,
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                )
            )
        }
    }

    fun deleteSavedPlace(id: String) {
        viewModelScope.launch { sqlRepository?.deleteSavedPlace(id) }
    }

    // ---- Editable SVG Layers & Image Studio ----

    fun generateSvgLayers(prompt: String) {
        val clean = prompt.trim()
        if (clean.isBlank() || _isGeneratingSvg.value) return
        viewModelScope.launch {
            _isGeneratingSvg.value = true
            _svgError.value = null
            try {
                val doc = geminiAiService.generateEditableSvg(clean)
                _svgDocument.value = doc
                _svgTitle.value = clean.take(40)
                sqlRepository?.saveSvgProject(
                    SvgLayerProjectEntity(
                        id = UUID.randomUUID().toString(),
                        title = clean.take(48),
                        prompt = clean,
                        svgXml = SvgLayerEngine.serializeSvg(doc),
                        layerCount = doc.layers.size,
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _svgError.value = e.localizedMessage ?: "Failed to generate editable SVG layers."
            } finally {
                _isGeneratingSvg.value = false
            }
        }
    }

    fun loadSavedSvgProject(project: SvgLayerProjectEntity) {
        runCatching { SvgLayerEngine.parseSvg(project.svgXml) }
            .onSuccess {
                _svgDocument.value = it
                _svgTitle.value = project.title
                _svgError.value = null
            }
            .onFailure { _svgError.value = it.localizedMessage }
    }

    fun deleteSavedSvgProject(id: String) {
        viewModelScope.launch { sqlRepository?.deleteSvgProject(id) }
    }

    fun toggleSvgLayerVisibility(layerId: String) {
        val doc = _svgDocument.value ?: return
        _svgDocument.value = doc.copy(
            layers = doc.layers.map {
                if (it.id == layerId) it.copy(visible = !it.visible) else it
            }
        )
    }

    fun updateSvgLayerTint(layerId: String, hexColor: String?) {
        val doc = _svgDocument.value ?: return
        _svgDocument.value = doc.copy(
            layers = doc.layers.map {
                if (it.id == layerId) it.copy(tintOverrideHex = hexColor) else it
            }
        )
    }

    fun updateSvgLayerOpacity(layerId: String, opacity: Float) {
        val doc = _svgDocument.value ?: return
        _svgDocument.value = doc.copy(
            layers = doc.layers.map {
                if (it.id == layerId) it.copy(opacity = opacity.coerceIn(0.1f, 1f)) else it
            }
        )
    }

    fun moveSvgLayer(layerId: String, delta: Int) {
        val doc = _svgDocument.value ?: return
        val list = doc.layers.toMutableList()
        val idx = list.indexOfFirst { it.id == layerId }
        val target = idx + delta
        if (idx < 0 || target !in list.indices) return
        val item = list.removeAt(idx)
        list.add(target, item)
        _svgDocument.value = doc.copy(layers = list)
    }

    fun updateSvgLayerText(layerId: String, newText: String) {
        val doc = _svgDocument.value ?: return
        _svgDocument.value = doc.copy(
            layers = doc.layers.map { layer ->
                if (layer.id != layerId) layer
                else layer.copy(
                    shapes = layer.shapes.map { shape ->
                        if (shape is SvgShapeElement.TextShape) shape.copy(text = newText) else shape
                    }
                )
            }
        )
    }

    fun generateOrEditStudioImage(prompt: String, aspectRatio: AspectRatio) {
        val clean = prompt.trim()
        if (clean.isBlank() || _imageStudioState.value is ImageStudioState.Loading) return
        val ref = _imageReferenceBitmap.value
        viewModelScope.launch {
            _imageStudioState.value = ImageStudioState.Loading
            try {
                val bmp = geminiAiService.generateOrEditImage(
                    prompt = clean,
                    inputBitmap = ref,
                    aspectRatio = aspectRatio,
                )
                _imageStudioState.value = ImageStudioState.Success(bitmap = bmp, prompt = clean)
            } catch (e: TimeoutCancellationException) {
                _imageStudioState.value = ImageStudioState.Error("Image generation timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _imageStudioState.value = ImageStudioState.Error(
                    e.localizedMessage ?: "Image generation failed (ensure Firebase Blaze is active if required)."
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        liveAudioManager.stopSession(viewModelScope)
    }

    companion object {
        private const val TAG = "AiAssistantVM"
        val DEFAULT_LOCATIONS = listOf(
            MapLocationPreset("New York", 40.7128, -74.0060),
            MapLocationPreset("San Francisco", 37.7749, -122.4194),
            MapLocationPreset("London", 51.5072, -0.1276),
            MapLocationPreset("Mumbai", 19.0760, 72.8777),
            MapLocationPreset("Tokyo", 35.6762, 139.6503),
        )
    }
}
