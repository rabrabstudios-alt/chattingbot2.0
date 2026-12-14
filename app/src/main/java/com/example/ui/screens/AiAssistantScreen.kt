package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AiChatTurn
import com.example.data.AiStreamState
import com.example.data.GeminiChatModel
import com.example.data.GeminiPersona
import com.example.data.SimNetworkState
import com.example.ui.components.SimSignalPill
import com.example.ui.screens.ai.AiStudioDocsSearchTab
import com.example.ui.screens.ai.AiStudioLiveTab
import com.example.ui.screens.ai.AiStudioMapsLayersTab
import com.example.ui.viewmodel.AiAssistantViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiAssistantScreen(
    viewModel: AiAssistantViewModel,
    isGuestSession: Boolean,
    simState: SimNetworkState,
    onNavigateBack: () -> Unit,
    onOpenSimOptimizer: () -> Unit,
    onUpgradeFromGuest: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0=Chat, 1=Live, 2=Docs&Search, 3=Maps&Studio
    var searchEntryDialogHtml by remember { mutableStateOf<String?>(null) }

    val turns by viewModel.turns.collectAsStateWithLifecycle()
    val streamState by viewModel.streamState.collectAsStateWithLifecycle()
    val attachedBitmap by viewModel.attachedBitmap.collectAsStateWithLifecycle()
    val selectedModel by viewModel.selectedModel.collectAsStateWithLifecycle()
    val selectedPersona by viewModel.selectedPersona.collectAsStateWithLifecycle()
    val enableGoogleSearch by viewModel.enableGoogleSearch.collectAsStateWithLifecycle()
    val enableGoogleMaps by viewModel.enableGoogleMaps.collectAsStateWithLifecycle()

    // Live Voice & Translate state
    val liveState by viewModel.liveState.collectAsStateWithLifecycle()
    val liveTranscripts by viewModel.liveTranscripts.collectAsStateWithLifecycle()
    val liveMode by viewModel.liveMode.collectAsStateWithLifecycle()
    val liveVoice by viewModel.liveVoice.collectAsStateWithLifecycle()
    val sourceLang by viewModel.sourceLanguage.collectAsStateWithLifecycle()
    val targetLang by viewModel.targetLanguage.collectAsStateWithLifecycle()
    val quickTranslation by viewModel.quickTranslation.collectAsStateWithLifecycle()
    val isQuickTranslating by viewModel.isQuickTranslating.collectAsStateWithLifecycle()

    // Docs & Search state
    val selectedDoc by viewModel.selectedDoc.collectAsStateWithLifecycle()
    val docSummary by viewModel.docSummary.collectAsStateWithLifecycle()
    val docStructuredJson by viewModel.docStructuredJson.collectAsStateWithLifecycle()
    val isAnalyzingDoc by viewModel.isAnalyzingDoc.collectAsStateWithLifecycle()
    val docError by viewModel.docError.collectAsStateWithLifecycle()
    val savedDocs by viewModel.savedDocs.collectAsStateWithLifecycle()
    val knowledgeItems by viewModel.knowledgeItems.collectAsStateWithLifecycle()
    val semanticHits by viewModel.semanticHits.collectAsStateWithLifecycle()
    val isSearchingKnowledge by viewModel.isSearchingKnowledge.collectAsStateWithLifecycle()
    val searchError by viewModel.searchError.collectAsStateWithLifecycle()

    // Maps, Layers, Image Studio, SQL Vault state
    val selectedLocation by viewModel.selectedLocation.collectAsStateWithLifecycle()
    val mapsResponseText by viewModel.mapsResponseText.collectAsStateWithLifecycle()
    val mapsPlaces by viewModel.mapsPlaces.collectAsStateWithLifecycle()
    val isQueryingMaps by viewModel.isQueryingMaps.collectAsStateWithLifecycle()
    val mapsError by viewModel.mapsError.collectAsStateWithLifecycle()
    val savedPlaces by viewModel.savedPlaces.collectAsStateWithLifecycle()
    val svgDocument by viewModel.svgDocument.collectAsStateWithLifecycle()
    val svgTitle by viewModel.svgTitle.collectAsStateWithLifecycle()
    val isGeneratingSvg by viewModel.isGeneratingSvg.collectAsStateWithLifecycle()
    val svgError by viewModel.svgError.collectAsStateWithLifecycle()
    val savedSvgProjects by viewModel.savedSvgProjects.collectAsStateWithLifecycle()
    val imageStudioState by viewModel.imageStudioState.collectAsStateWithLifecycle()
    val imageRefBitmap by viewModel.imageReferenceBitmap.collectAsStateWithLifecycle()
    val vaultSummary by viewModel.vaultSummary.collectAsStateWithLifecycle()

    var inputText by rememberSaveable { mutableStateOf("") }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.attachImageFromUri(context, uri) { err ->
                scope.launch { snackbarHostState.showSnackbar(err) }
            }
        }
    }

    LaunchedEffect(turns.size, streamState, selectedTab) {
        if (selectedTab == 0) {
            val total = turns.size + if (streamState is AiStreamState.Streaming || streamState is AiStreamState.Loading) 1 else 0
            if (total > 0) {
                listState.animateScrollToItem(total - 1)
            }
        }
    }

    val isBusy = streamState is AiStreamState.Loading || streamState is AiStreamState.Streaming

    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("ai_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.gemini_ai_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isGuestSession) "Gemini AI Studio · Guest Mode" else "Gemini AI Studio · SQL Sync",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    if (selectedTab == 0 && turns.isNotEmpty()) {
                        IconButton(
                            onClick = viewModel::clearConversation,
                            modifier = Modifier.testTag("ai_clear_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear AI chat",
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SimSignalPill(
                        simState = simState,
                        onClick = onOpenSimOptimizer,
                    )
                    if (isGuestSession) {
                        AssistChip(
                            onClick = onUpgradeFromGuest,
                            label = { Text("Connect Google to Call") },
                            modifier = Modifier.testTag("ai_guest_upgrade_chip"),
                        )
                    } else {
                        Text(
                            text = "${vaultSummary.knowledgeCount} SQL records",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 12.dp,
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    listOf("Chatbot", "Live Voice", "Docs & Search", "Maps & Studio").forEachIndexed { index, label ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(label) },
                            modifier = Modifier.testTag("ai_studio_tab_$index"),
                        )
                    }
                }

                when (selectedTab) {
                    0 -> {
                        // Model, Role & Grounding Strip
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                GeminiChatModel.entries.forEach { m ->
                                    FilterChip(
                                        selected = selectedModel == m,
                                        onClick = { viewModel.selectModel(m) },
                                        label = { Text(m.displayName, style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FilterChip(
                                    selected = enableGoogleSearch,
                                    onClick = { viewModel.toggleGoogleSearch(!enableGoogleSearch) },
                                    leadingIcon = { Icon(Icons.Default.Public, null, Modifier.size(14.dp)) },
                                    label = { Text("Google Search", style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("toggle_google_search"),
                                )
                                FilterChip(
                                    selected = enableGoogleMaps,
                                    onClick = { viewModel.toggleGoogleMaps(!enableGoogleMaps) },
                                    leadingIcon = { Icon(Icons.Default.Map, null, Modifier.size(14.dp)) },
                                    label = { Text("Google Maps", style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("toggle_google_maps"),
                                )
                                GeminiPersona.entries.forEach { persona ->
                                    FilterChip(
                                        selected = selectedPersona == persona,
                                        onClick = { viewModel.selectPersona(persona) },
                                        label = { Text(persona.label, style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }
                        }

                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("ai_chat_list"),
                        ) {
                            if (turns.isEmpty() && streamState is AiStreamState.Idle) {
                                item {
                                    Card(
                                        shape = RoundedCornerShape(24.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(18.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Text(
                                                text = "Ask Chatting Bot AI Anything",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "Switch Gemini models, assign roles, ground answers with Google Search or Google Maps, and save history in Room SQL.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                val starters = listOf(
                                                    "Write a catchy Instagram Reel caption",
                                                    "Check today's top tech news (enable Search)",
                                                    "Find best coffee shops near me (enable Maps)",
                                                    "Tips for clear voice calls on SIM data",
                                                )
                                                starters.forEach { starter ->
                                                    AssistChip(
                                                        onClick = { viewModel.sendPrompt(starter) },
                                                        label = { Text(starter) },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            items(turns, key = { it.id }) { turn ->
                                AiMessageBubble(
                                    turn = turn,
                                    onOpenUrl = { url ->
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }.onFailure {
                                            scope.launch { snackbarHostState.showSnackbar("No browser available to open link.") }
                                        }
                                    },
                                    onOpenSearchEntryHtml = { html -> searchEntryDialogHtml = html },
                                )
                            }

                            when (val s = streamState) {
                                is AiStreamState.Loading -> {
                                    item {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(18.dp),
                                            tonalElevation = 1.dp,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                                Text("Thinking (${selectedModel.displayName})...", style = MaterialTheme.typography.bodyMedium)
                                            }
                                        }
                                    }
                                }
                                is AiStreamState.Streaming -> {
                                    item {
                                        AiMessageBubble(
                                            turn = AiChatTurn(
                                                id = "streaming",
                                                isUser = false,
                                                text = s.partialText + " ▌",
                                                modelId = selectedModel.modelId,
                                            ),
                                            onOpenUrl = {},
                                            onOpenSearchEntryHtml = {},
                                        )
                                    }
                                }
                                is AiStreamState.Error -> {
                                    item {
                                        Surface(
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Text(
                                                    text = s.message,
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Button(
                                                    onClick = viewModel::retryLastTurn,
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                ) {
                                                    Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Retry")
                                                }
                                            }
                                        }
                                    }
                                }
                                AiStreamState.Idle -> Unit
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 3.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (attachedBitmap != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Image(
                                            bitmap = attachedBitmap!!.asImageBitmap(),
                                            contentDescription = "Attached photo for AI",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(RoundedCornerShape(12.dp)),
                                        )
                                        Text(
                                            text = "Photo attached for Gemini analysis",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(onClick = viewModel::clearAttachment) {
                                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_remove_photo))
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    IconButton(
                                        enabled = !isBusy,
                                        onClick = {
                                            pickPhotoLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            )
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("ai_attach_photo_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PhotoLibrary,
                                            contentDescription = stringResource(R.string.cd_pick_gallery),
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }

                                    OutlinedTextField(
                                        value = inputText,
                                        onValueChange = { if (it.length <= 2000) inputText = it },
                                        placeholder = { Text("Ask ${selectedModel.displayName}...") },
                                        maxLines = 4,
                                        shape = RoundedCornerShape(22.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("ai_prompt_input"),
                                    )

                                    FilledIconButton(
                                        enabled = !isBusy && (inputText.isNotBlank() || attachedBitmap != null),
                                        onClick = {
                                            val prompt = inputText
                                            inputText = ""
                                            viewModel.sendPrompt(prompt)
                                        },
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                        ),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("ai_send_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = stringResource(R.string.cd_send_message),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> AiStudioLiveTab(
                        liveState = liveState,
                        transcripts = liveTranscripts,
                        liveMode = liveMode,
                        selectedVoice = liveVoice,
                        sourceLanguage = sourceLang,
                        targetLanguage = targetLang,
                        quickTranslation = quickTranslation,
                        isQuickTranslating = isQuickTranslating,
                        onSelectMode = viewModel::setLiveMode,
                        onSelectVoice = viewModel::setLiveVoice,
                        onSelectSourceLanguage = viewModel::setSourceLanguage,
                        onSelectTargetLanguage = viewModel::setTargetLanguage,
                        onStartLive = viewModel::startLiveAudioSession,
                        onStopLive = viewModel::stopLiveAudioSession,
                        onSendNudge = viewModel::sendLiveTextNudge,
                        onClearTranscripts = viewModel::clearLiveTranscripts,
                        onRunQuickTranslate = viewModel::runQuickTextTranslation,
                        onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                    )

                    2 -> AiStudioDocsSearchTab(
                        selectedDoc = selectedDoc,
                        docSummary = docSummary,
                        docStructuredJson = docStructuredJson,
                        isAnalyzingDoc = isAnalyzingDoc,
                        docError = docError,
                        savedDocs = savedDocs,
                        knowledgeItems = knowledgeItems,
                        semanticHits = semanticHits,
                        isSearchingKnowledge = isSearchingKnowledge,
                        searchError = searchError,
                        onPickDocumentUri = { uri -> viewModel.loadDocumentUri(context, uri) },
                        onAnalyzeDoc = viewModel::analyzeSelectedDocument,
                        onDeleteSavedDoc = viewModel::deleteSavedDocument,
                        onRunSemanticSearch = viewModel::runSemanticSearch,
                        onAddKnowledgeItem = viewModel::addKnowledgeEntry,
                        onDeleteKnowledgeItem = viewModel::deleteKnowledgeEntry,
                    )

                    3 -> AiStudioMapsLayersTab(
                        selectedLocation = selectedLocation,
                        mapsResponseText = mapsResponseText,
                        mapsPlaces = mapsPlaces,
                        isQueryingMaps = isQueryingMaps,
                        mapsError = mapsError,
                        savedPlaces = savedPlaces,
                        svgDocument = svgDocument,
                        svgTitle = svgTitle,
                        isGeneratingSvg = isGeneratingSvg,
                        svgError = svgError,
                        savedSvgProjects = savedSvgProjects,
                        imageStudioState = imageStudioState,
                        imageReferenceBitmap = imageRefBitmap,
                        vaultSummary = vaultSummary,
                        onSelectLocation = viewModel::selectMapLocation,
                        onQueryMaps = viewModel::queryGoogleMaps,
                        onSavePlace = viewModel::savePlaceToSql,
                        onDeleteSavedPlace = viewModel::deleteSavedPlace,
                        onGenerateSvg = viewModel::generateSvgLayers,
                        onLoadSavedSvg = viewModel::loadSavedSvgProject,
                        onDeleteSavedSvg = viewModel::deleteSavedSvgProject,
                        onToggleSvgVisibility = viewModel::toggleSvgLayerVisibility,
                        onTintSvgLayer = viewModel::updateSvgLayerTint,
                        onMoveSvgLayer = viewModel::moveSvgLayer,
                        onUpdateSvgText = viewModel::updateSvgLayerText,
                        onPickImageRef = { uri ->
                            viewModel.attachImageReferenceForStudio(context, uri) { err ->
                                scope.launch { snackbarHostState.showSnackbar(err) }
                            }
                        },
                        onClearImageRef = viewModel::clearStudioReferenceImage,
                        onGenerateImage = viewModel::generateOrEditStudioImage,
                        onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                    )
                }
            }
        }
    }

    searchEntryDialogHtml?.let { html ->
        AlertDialog(
            onDismissRequest = { searchEntryDialogHtml = null },
            title = { Text("Google Search Suggestions") },
            text = {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = false
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): Boolean {
                                    val url = request?.url ?: return false
                                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, url)) }
                                    return true
                                }
                            }
                            loadDataWithBaseURL("https://www.google.com", html, "text/html", "UTF-8", null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                )
            },
            confirmButton = {
                TextButton(onClick = { searchEntryDialogHtml = null }) { Text("Close") }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiMessageBubble(
    turn: AiChatTurn,
    onOpenUrl: (String) -> Unit,
    onOpenSearchEntryHtml: (String) -> Unit,
) {
    val alignment = if (turn.isUser) Alignment.End else Alignment.Start
    val bubbleColor = if (turn.isUser) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surface
    }
    val contentColor = if (turn.isUser) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment,
    ) {
        Surface(
            color = bubbleColor,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (turn.isUser) 18.dp else 4.dp,
                bottomEnd = if (turn.isUser) 4.dp else 18.dp,
            ),
            tonalElevation = if (turn.isUser) 0.dp else 1.dp,
            modifier = Modifier.widthIn(max = 340.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!turn.isUser) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = GeminiChatModel.fromId(turn.modelId).displayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (turn.imageBitmap != null) {
                    Image(
                        bitmap = turn.imageBitmap.asImageBitmap(),
                        contentDescription = "Prompt attachment",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                }
                Text(
                    text = turn.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor,
                )

                if (turn.webSources.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        turn.webSources.take(5).forEach { src ->
                            AssistChip(
                                onClick = { onOpenUrl(src.uri) },
                                leadingIcon = { Icon(Icons.Default.OpenInNew, null, Modifier.size(14.dp)) },
                                label = { Text(src.title.take(28), style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }

                if (turn.searchEntryHtml.isNotBlank()) {
                    AssistChip(
                        onClick = { onOpenSearchEntryHtml(turn.searchEntryHtml) },
                        leadingIcon = { Icon(Icons.Default.Public, null, Modifier.size(14.dp)) },
                        label = { Text("Google Search Suggestions", style = MaterialTheme.typography.labelSmall) },
                    )
                }

                if (turn.mapSources.isNotEmpty()) {
                    Text(
                        text = "Google Maps",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Normal,
                        fontSize = 13.sp,
                        maxLines = 1,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        turn.mapSources.take(5).forEach { place ->
                            AssistChip(
                                onClick = { if (place.uri.isNotBlank()) onOpenUrl(place.uri) },
                                leadingIcon = { Icon(Icons.Default.Map, null, Modifier.size(14.dp)) },
                                label = { Text(place.title.take(28), style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }
            }
        }
    }
}
