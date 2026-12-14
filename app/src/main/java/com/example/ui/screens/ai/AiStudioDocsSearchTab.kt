package com.example.ui.screens.ai

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DocumentExtractor
import com.example.data.ExtractedDocumentPayload
import com.example.data.SemanticMatchHit
import com.example.data.sql.AnalyzedDocEntity
import com.example.data.sql.KnowledgeItemEntity

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiStudioDocsSearchTab(
    selectedDoc: ExtractedDocumentPayload?,
    docSummary: String,
    docStructuredJson: String,
    isAnalyzingDoc: Boolean,
    docError: String?,
    savedDocs: List<AnalyzedDocEntity>,
    knowledgeItems: List<KnowledgeItemEntity>,
    semanticHits: List<SemanticMatchHit>,
    isSearchingKnowledge: Boolean,
    searchError: String?,
    onPickDocumentUri: (android.net.Uri) -> Unit,
    onAnalyzeDoc: (String, Boolean) -> Unit,
    onDeleteSavedDoc: (String) -> Unit,
    onRunSemanticSearch: (String) -> Unit,
    onAddKnowledgeItem: (String, String, String, String) -> Unit,
    onDeleteKnowledgeItem: (String) -> Unit,
) {
    val context = LocalContext.current
    var subMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Docs, 1 = Smart Search
    var docQuestion by rememberSaveable { mutableStateOf("") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showAddKnowledgeDialog by remember { mutableStateOf(false) }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onPickDocumentUri(uri)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = subMode == 0,
                    onClick = { subMode = 0 },
                    leadingIcon = { Icon(Icons.Default.Description, null, Modifier.size(16.dp)) },
                    label = { Text("Analyze Docs & Files") },
                    modifier = Modifier.weight(1f).testTag("subtab_docs"),
                )
                FilterChip(
                    selected = subMode == 1,
                    onClick = { subMode = 1 },
                    leadingIcon = { Icon(Icons.Default.Search, null, Modifier.size(16.dp)) },
                    label = { Text("Smart Search (${knowledgeItems.size})") },
                    modifier = Modifier.weight(1f).testTag("subtab_search"),
                )
            }
        }

        if (subMode == 0) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Upload PDF, Word (.docx), Excel (.xlsx), PowerPoint (.pptx), or Text",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Button(
                            onClick = { openDocLauncher.launch(DocumentExtractor.supportedMimeTypes) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_doc_button"),
                        ) {
                            Icon(Icons.Default.UploadFile, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Choose Document or File")
                        }

                        if (selectedDoc != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = selectedDoc.fileName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "${selectedDoc.mimeType} · ${selectedDoc.byteSize / 1024} KB",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = docQuestion,
                                onValueChange = { docQuestion = it },
                                placeholder = { Text("Ask a question or leave blank for summary...") },
                                modifier = Modifier.fillMaxWidth(),
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    enabled = !isAnalyzingDoc,
                                    onClick = {
                                        onAnalyzeDoc(
                                            docQuestion.ifBlank { "Summarize the main findings, key numbers, and conclusions." },
                                            false,
                                        )
                                    },
                                ) {
                                    Text(if (docQuestion.isBlank()) "Summarize" else "Ask Gemini")
                                }
                                OutlinedButton(
                                    enabled = !isAnalyzingDoc,
                                    onClick = {
                                        onAnalyzeDoc(
                                            "Extract structured summary, key points, action items, and named entities.",
                                            true,
                                        )
                                    },
                                ) {
                                    Text("Extract JSON")
                                }
                            }
                        }

                        if (isAnalyzingDoc) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Analyzing file with Gemini 4 Hydrogen...", style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        if (!docError.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = docError,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        if (docSummary.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = docSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        if (docStructuredJson.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Structured JSON Output",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = docStructuredJson,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (savedDocs.isNotEmpty()) {
                item {
                    Text(
                        text = "Saved in Room SQLite (${savedDocs.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                items(savedDocs, key = { it.id }) { doc ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.fileName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = doc.extractedSummary.take(180),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onDeleteSavedDoc(doc.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete saved document")
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Semantic SQL Search & Match",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            TextButton(onClick = { showAddKnowledgeDialog = true }) {
                                Icon(Icons.Default.Add, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Note")
                            }
                        }
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search by concept or intent (e.g. 'improve call voice')...") },
                            modifier = Modifier.fillMaxWidth().testTag("smart_search_input"),
                        )
                        Button(
                            enabled = !isSearchingKnowledge && searchQuery.isNotBlank(),
                            onClick = { onRunSemanticSearch(searchQuery) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("smart_search_button"),
                        ) {
                            Icon(Icons.Default.AutoAwesome, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isSearchingKnowledge) "Matching Meaning..." else "Smart Match with Gemini")
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf("clear HD calls", "Instagram token sync", "guest sign in", "live interpreter").forEach { chip ->
                                AssistChip(
                                    onClick = {
                                        searchQuery = chip
                                        onRunSemanticSearch(chip)
                                    },
                                    label = { Text(chip) },
                                )
                            }
                        }

                        if (!searchError.isNullOrBlank()) {
                            Text(
                                text = searchError,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }

            if (semanticHits.isNotEmpty()) {
                item {
                    Text(
                        text = "Top Semantic Matches",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                items(semanticHits, key = { it.item.id }) { hit ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(hit.item.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = "${hit.score}% match",
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = hit.reason,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = hit.item.body,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "SQL Knowledge Catalog (${knowledgeItems.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            items(knowledgeItems, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${item.title} · ${item.category}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = item.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onDeleteKnowledgeItem(item.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete knowledge item")
                        }
                    }
                }
            }
        }
    }

    if (showAddKnowledgeDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Note") }
        var body by remember { mutableStateOf("") }
        var tags by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddKnowledgeDialog = false },
            title = { Text("Add to SQL Knowledge Index") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") })
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Details") }, minLines = 3)
                    OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (comma separated)") })
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank() && body.isNotBlank(),
                    onClick = {
                        onAddKnowledgeItem(title, category, body, tags)
                        showAddKnowledgeDialog = false
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddKnowledgeDialog = false }) { Text("Cancel") }
            },
        )
    }
}
