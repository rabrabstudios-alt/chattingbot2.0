package com.example.ui.screens.ai

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Paint
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.MapSourcePlace
import com.example.data.SvgLayerDocument
import com.example.data.SvgLayerEngine
import com.example.data.SvgShapeElement
import com.example.data.sql.SavedPlaceEntity
import com.example.data.sql.SqlVaultSummary
import com.example.data.sql.SvgLayerProjectEntity
import com.example.ui.viewmodel.AiAssistantViewModel
import com.example.ui.viewmodel.ImageStudioState
import com.example.ui.viewmodel.MapLocationPreset
import com.google.android.gms.location.LocationServices
import com.google.firebase.ai.type.AspectRatio

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiStudioMapsLayersTab(
    selectedLocation: MapLocationPreset,
    mapsResponseText: String,
    mapsPlaces: List<MapSourcePlace>,
    isQueryingMaps: Boolean,
    mapsError: String?,
    savedPlaces: List<SavedPlaceEntity>,
    svgDocument: SvgLayerDocument?,
    svgTitle: String,
    isGeneratingSvg: Boolean,
    svgError: String?,
    savedSvgProjects: List<SvgLayerProjectEntity>,
    imageStudioState: ImageStudioState,
    imageReferenceBitmap: Bitmap?,
    vaultSummary: SqlVaultSummary,
    onSelectLocation: (MapLocationPreset) -> Unit,
    onQueryMaps: (String) -> Unit,
    onSavePlace: (MapSourcePlace, String) -> Unit,
    onDeleteSavedPlace: (String) -> Unit,
    onGenerateSvg: (String) -> Unit,
    onLoadSavedSvg: (SvgLayerProjectEntity) -> Unit,
    onDeleteSavedSvg: (String) -> Unit,
    onToggleSvgVisibility: (String) -> Unit,
    onTintSvgLayer: (String, String?) -> Unit,
    onMoveSvgLayer: (String, Int) -> Unit,
    onUpdateSvgText: (String, String) -> Unit,
    onPickImageRef: (Uri) -> Unit,
    onClearImageRef: () -> Unit,
    onGenerateImage: (String, AspectRatio) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var subMode by rememberSaveable { mutableIntStateOf(0) } // 0=Maps, 1=Layers, 2=Image, 3=SQL Vault
    var mapsQuery by rememberSaveable { mutableStateOf("") }
    var svgPrompt by rememberSaveable { mutableStateOf("") }
    var imagePrompt by rememberSaveable { mutableStateOf("") }
    var selectedAspect by remember { mutableStateOf(AspectRatio.SQUARE_1x1) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            fetchLastCoarseLocation(context, onSelectLocation, onShowMessage)
        } else {
            onShowMessage("Location permission denied. Pick any city preset above.")
        }
    }

    val exportSvgLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/svg+xml"),
    ) { uri ->
        val doc = svgDocument ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(SvgLayerEngine.serializeSvg(doc).toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onShowMessage("Exported editable SVG file.")
            }.onFailure {
                onShowMessage(it.localizedMessage ?: "Unable to export SVG.")
            }
        }
    }

    val pickRefPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onPickImageRef(uri)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = subMode == 0,
                    onClick = { subMode = 0 },
                    leadingIcon = { Icon(Icons.Default.Map, null, Modifier.size(16.dp)) },
                    label = { Text("Google Maps") },
                )
                FilterChip(
                    selected = subMode == 1,
                    onClick = { subMode = 1 },
                    leadingIcon = { Icon(Icons.Default.Layers, null, Modifier.size(16.dp)) },
                    label = { Text("SVG Layers") },
                )
                FilterChip(
                    selected = subMode == 2,
                    onClick = { subMode = 2 },
                    leadingIcon = { Icon(Icons.Default.Image, null, Modifier.size(16.dp)) },
                    label = { Text("Image Gen") },
                )
                FilterChip(
                    selected = subMode == 3,
                    onClick = { subMode = 3 },
                    leadingIcon = { Icon(Icons.Default.Storage, null, Modifier.size(16.dp)) },
                    label = { Text("SQL Vault") },
                )
            }
        }

        when (subMode) {
            0 -> {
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
                                    text = "Geospatial Search (${selectedLocation.label})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                OutlinedButton(
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            fetchLastCoarseLocation(context, onSelectLocation, onShowMessage)
                                        } else {
                                            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                        }
                                    },
                                ) {
                                    Icon(Icons.Default.MyLocation, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Use GPS")
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                AiAssistantViewModel.DEFAULT_LOCATIONS.forEach { preset ->
                                    FilterChip(
                                        selected = selectedLocation.label == preset.label,
                                        onClick = { onSelectLocation(preset) },
                                        label = { Text(preset.label) },
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = mapsQuery,
                                onValueChange = { mapsQuery = it },
                                placeholder = { Text("Ask about cafes, EV chargers, parks, transit nearby...") },
                                modifier = Modifier.fillMaxWidth().testTag("maps_query_input"),
                            )
                            Button(
                                enabled = !isQueryingMaps && mapsQuery.isNotBlank(),
                                onClick = { onQueryMaps(mapsQuery) },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Icon(Icons.Default.LocationOn, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isQueryingMaps) "Searching Google Maps..." else "Ask with Google Maps")
                            }

                            if (!mapsError.isNullOrBlank()) {
                                Text(mapsError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }

                            if (mapsResponseText.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = mapsResponseText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }

                            if (mapsPlaces.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "Google Maps",
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "· ${mapsPlaces.size} places",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                mapsPlaces.forEach { place ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(place.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                                if (place.placeId.isNotBlank()) {
                                                    Text("ID: ${place.placeId}", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            IconButton(onClick = { onSavePlace(place, mapsQuery); onShowMessage("Saved to SQL Vault") }) {
                                                Icon(Icons.Default.BookmarkAdd, contentDescription = "Save place")
                                            }
                                            if (place.uri.isNotBlank()) {
                                                IconButton(
                                                    onClick = {
                                                        runCatching {
                                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(place.uri)))
                                                        }.onFailure { onShowMessage("No Maps browser available.") }
                                                    }
                                                ) {
                                                    Icon(Icons.Default.OpenInNew, contentDescription = "Open in Google Maps")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (savedPlaces.isNotEmpty()) {
                    item {
                        Text("Saved Places in SQL (${savedPlaces.size})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    }
                    items(savedPlaces, key = { it.id }) { place ->
                        Card(shape = RoundedCornerShape(14.dp)) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(place.title, fontWeight = FontWeight.SemiBold)
                                    Text(place.queryText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (place.uri.isNotBlank()) {
                                    IconButton(onClick = {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(place.uri))) }
                                    }) { Icon(Icons.Default.OpenInNew, contentDescription = "Open saved place") }
                                }
                                IconButton(onClick = { onDeleteSavedPlace(place.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete saved place")
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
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
                                text = "Editable Vector Layers Studio",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            OutlinedTextField(
                                value = svgPrompt,
                                onValueChange = { svgPrompt = it },
                                placeholder = { Text("Describe layered badge, sticker, or poster (e.g. 'mint rocket launch sticker')...") },
                                modifier = Modifier.fillMaxWidth().testTag("svg_prompt_input"),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    enabled = !isGeneratingSvg && svgPrompt.isNotBlank(),
                                    onClick = { onGenerateSvg(svgPrompt) },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Text(if (isGeneratingSvg) "Building Layers..." else "Generate Layers")
                                }
                                if (svgDocument != null) {
                                    OutlinedButton(
                                        onClick = {
                                            val safeName = svgTitle.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "layers" }
                                            exportSvgLauncher.launch("$safeName.svg")
                                        },
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(Icons.Default.Download, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(".SVG")
                                    }
                                }
                            }

                            if (!svgError.isNullOrBlank()) {
                                Text(svgError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }

                            if (svgDocument != null) {
                                SvgCanvasPreview(
                                    doc = svgDocument,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White)
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                                )
                            }
                        }
                    }
                }

                if (svgDocument != null) {
                    item {
                        Text("Layers (${svgDocument.layers.size}) — Toggle, Recolor, Reorder", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    }
                    items(svgDocument.layers, key = { it.id }) { layer ->
                        Card(shape = RoundedCornerShape(14.dp)) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onToggleSvgVisibility(layer.id) }) {
                                        Icon(
                                            if (layer.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = "Toggle layer visibility",
                                        )
                                    }
                                    Text(
                                        text = "${layer.name} (${layer.shapes.size} shapes)",
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { onMoveSvgLayer(layer.id, -1) }) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move layer back")
                                    }
                                    IconButton(onClick = { onMoveSvgLayer(layer.id, 1) }) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move layer forward")
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Tint:", style = MaterialTheme.typography.labelSmall)
                                    listOf(null, "#0FA968", "#0EA5E9", "#F97316", "#8B5CF6", "#0F242B").forEach { hex ->
                                        val swatch = hex?.let(::parseSvgColor) ?: Color.LightGray
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(swatch)
                                                .border(
                                                    width = if (layer.tintOverrideHex == hex) 2.5.dp else 1.dp,
                                                    color = if (layer.tintOverrideHex == hex) MaterialTheme.colorScheme.primary else Color.Gray,
                                                    shape = CircleShape,
                                                )
                                                .clickable { onTintSvgLayer(layer.id, hex) },
                                        )
                                    }
                                }

                                val textShape = layer.shapes.filterIsInstance<SvgShapeElement.TextShape>().firstOrNull()
                                if (textShape != null) {
                                    var editableText by remember(layer.id, textShape.text) { mutableStateOf(textShape.text) }
                                    OutlinedTextField(
                                        value = editableText,
                                        onValueChange = {
                                            editableText = it
                                            onUpdateSvgText(layer.id, it)
                                        },
                                        label = { Text("Edit Text Layer") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }

                if (savedSvgProjects.isNotEmpty()) {
                    item {
                        Text("Saved Layer Projects (${savedSvgProjects.size})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    }
                    items(savedSvgProjects, key = { it.id }) { proj ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.clickable { onLoadSavedSvg(proj) },
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(proj.title, fontWeight = FontWeight.SemiBold)
                                    Text("${proj.layerCount} layers · Tap to load", style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = { onDeleteSavedSvg(proj.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete SVG project")
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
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
                                text = "Nano Banana 2.1 Image Studio",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            OutlinedTextField(
                                value = imagePrompt,
                                onValueChange = { imagePrompt = it },
                                placeholder = { Text("Describe image to generate or edits for attached photo...") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    AspectRatio.SQUARE_1x1 to "1:1",
                                    AspectRatio.LANDSCAPE_16x9 to "16:9",
                                    AspectRatio.PORTRAIT_9x16 to "9:16",
                                    AspectRatio.LANDSCAPE_4x3 to "4:3",
                                ).forEach { (ratio, label) ->
                                    FilterChip(
                                        selected = selectedAspect == ratio,
                                        onClick = { selectedAspect = ratio },
                                        label = { Text(label) },
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        pickRefPhotoLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                ) { Text(if (imageReferenceBitmap == null) "Ref Photo" else "Change Ref") }
                                if (imageReferenceBitmap != null) {
                                    AssistChip(onClick = onClearImageRef, label = { Text("Clear Ref") })
                                }
                            }
                            Button(
                                enabled = imageStudioState !is ImageStudioState.Loading && imagePrompt.isNotBlank(),
                                onClick = { onGenerateImage(imagePrompt, selectedAspect) },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Text(
                                    if (imageReferenceBitmap != null) "Edit Photo (Nano Banana 2.1)"
                                    else "Generate Image (Nano Banana 2.1)"
                                )
                            }

                            when (imageStudioState) {
                                ImageStudioState.Idle -> Unit
                                ImageStudioState.Loading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                        Text("Generating image (typically 30–60s)...", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                is ImageStudioState.Error -> {
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = imageStudioState.message,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(10.dp),
                                        )
                                    }
                                }
                                is ImageStudioState.Success -> {
                                    Image(
                                        bitmap = imageStudioState.bitmap.asImageBitmap(),
                                        contentDescription = "Generated AI image",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp)),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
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
                                text = "On-Device Room SQLite Database",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Database: chatting_bot_studio.db (SQLite + KSP Room DAOs). Cloud multi-device sync runs via Firebase Firestore.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            SqlStatRow("ai_chat_turns", vaultSummary.chatTurnCount)
                            SqlStatRow("analyzed_documents", vaultSummary.documentCount)
                            SqlStatRow("knowledge_items", vaultSummary.knowledgeCount)
                            SqlStatRow("saved_places", vaultSummary.savedPlaceCount)
                            SqlStatRow("svg_layer_projects", vaultSummary.svgProjectCount)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SqlStatRow(tableName: String, rowCount: Int) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(tableName, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
            Text("$rowCount rows", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SvgCanvasPreview(doc: SvgLayerDocument, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val scaleX = size.width / doc.viewBoxWidth.coerceAtLeast(1f)
        val scaleY = size.height / doc.viewBoxHeight.coerceAtLeast(1f)
        val uniform = minOf(scaleX, scaleY)

        doc.layers.filter { it.visible }.forEach { layer ->
            layer.shapes.forEach { shape ->
                val alpha = (layer.opacity * shape.opacity).coerceIn(0f, 1f)
                val fill = (layer.tintOverrideHex ?: shape.fillHex)?.let(::parseSvgColor)?.copy(alpha = alpha)
                val stroke = shape.strokeHex?.let(::parseSvgColor)?.copy(alpha = alpha)

                when (shape) {
                    is SvgShapeElement.RectShape -> {
                        val tl = Offset(shape.x * scaleX, shape.y * scaleY)
                        val sz = Size(shape.width * scaleX, shape.height * scaleY)
                        val cr = CornerRadius(shape.rx * uniform, shape.rx * uniform)
                        if (fill != null) drawRoundRect(fill, tl, sz, cr)
                        if (stroke != null) drawRoundRect(stroke, tl, sz, cr, style = Stroke(shape.strokeWidth * uniform))
                    }
                    is SvgShapeElement.CircleShape -> {
                        val center = Offset(shape.cx * scaleX, shape.cy * scaleY)
                        val radius = shape.r * uniform
                        if (fill != null) drawCircle(fill, radius, center)
                        if (stroke != null) drawCircle(stroke, radius, center, style = Stroke(shape.strokeWidth * uniform))
                    }
                    is SvgShapeElement.EllipseShape -> {
                        val tl = Offset((shape.cx - shape.rx) * scaleX, (shape.cy - shape.ry) * scaleY)
                        val sz = Size(shape.rx * 2f * scaleX, shape.ry * 2f * scaleY)
                        if (fill != null) drawOval(fill, tl, sz)
                        if (stroke != null) drawOval(stroke, tl, sz, style = Stroke(shape.strokeWidth * uniform))
                    }
                    is SvgShapeElement.LineShape -> {
                        val sColor = stroke ?: fill ?: Color(0xFF0F242B)
                        drawLine(
                            color = sColor,
                            start = Offset(shape.x1 * scaleX, shape.y1 * scaleY),
                            end = Offset(shape.x2 * scaleX, shape.y2 * scaleY),
                            strokeWidth = (shape.strokeWidth * uniform).coerceAtLeast(1f),
                        )
                    }
                    is SvgShapeElement.PolygonShape -> {
                        if (shape.points.isNotEmpty()) {
                            val path = Path().apply {
                                val first = shape.points.first()
                                moveTo(first.first * scaleX, first.second * scaleY)
                                shape.points.drop(1).forEach { lineTo(it.first * scaleX, it.second * scaleY) }
                                if (shape.closed) close()
                            }
                            if (fill != null && shape.closed) drawPath(path, fill)
                            if (stroke != null) drawPath(path, stroke, style = Stroke(shape.strokeWidth * uniform))
                        }
                    }
                    is SvgShapeElement.PathShape -> {
                        val path = parseSimpleSvgPath(shape.pathData, scaleX, scaleY)
                        if (fill != null) drawPath(path, fill)
                        if (stroke != null) drawPath(path, stroke, style = Stroke((shape.strokeWidth * uniform).coerceAtLeast(1.5f)))
                    }
                    is SvgShapeElement.TextShape -> {
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = (fill ?: Color(0xFF0F242B)).toArgb()
                            textSize = (shape.fontSize * uniform).coerceAtLeast(12f)
                            textAlign = when (shape.anchor.lowercase()) {
                                "middle" -> Paint.Align.CENTER
                                "end" -> Paint.Align.RIGHT
                                else -> Paint.Align.LEFT
                            }
                        }
                        drawContext.canvas.nativeCanvas.drawText(
                            shape.text,
                            shape.x * scaleX,
                            shape.y * scaleY,
                            paint,
                        )
                    }
                }
            }
        }
    }
}

private fun parseSimpleSvgPath(d: String, sx: Float, sy: Float): Path {
    val path = Path()
    val tokens = Regex("[MmLlHhVvCcQqZz]|-?\\d+(?:\\.\\d+)?").findAll(d).map { it.value }.toList()
    var i = 0
    var cmd = 'M'
    var cx = 0f
    var cy = 0f
    while (i < tokens.size) {
        val tok = tokens[i]
        if (tok.length == 1 && tok[0].isLetter()) {
            cmd = tok[0]
            i++
            if (cmd == 'Z' || cmd == 'z') path.close()
            continue
        }
        fun nextF(): Float? = tokens.getOrNull(i)?.toFloatOrNull()?.also { i++ }
        when (cmd) {
            'M' -> {
                val x = nextF() ?: break; val y = nextF() ?: break
                cx = x; cy = y; path.moveTo(cx * sx, cy * sy); cmd = 'L'
            }
            'm' -> {
                val dx = nextF() ?: break; val dy = nextF() ?: break
                cx += dx; cy += dy; path.moveTo(cx * sx, cy * sy); cmd = 'l'
            }
            'L' -> {
                val x = nextF() ?: break; val y = nextF() ?: break
                cx = x; cy = y; path.lineTo(cx * sx, cy * sy)
            }
            'l' -> {
                val dx = nextF() ?: break; val dy = nextF() ?: break
                cx += dx; cy += dy; path.lineTo(cx * sx, cy * sy)
            }
            'H' -> { cx = nextF() ?: break; path.lineTo(cx * sx, cy * sy) }
            'h' -> { cx += nextF() ?: break; path.lineTo(cx * sx, cy * sy) }
            'V' -> { cy = nextF() ?: break; path.lineTo(cx * sx, cy * sy) }
            'v' -> { cy += nextF() ?: break; path.lineTo(cx * sx, cy * sy) }
            'Q' -> {
                val x1 = nextF() ?: break; val y1 = nextF() ?: break
                val x = nextF() ?: break; val y = nextF() ?: break
                cx = x; cy = y
                path.quadraticTo(x1 * sx, y1 * sy, cx * sx, cy * sy)
            }
            'q' -> {
                val dx1 = nextF() ?: break; val dy1 = nextF() ?: break
                val dx = nextF() ?: break; val dy = nextF() ?: break
                path.quadraticTo((cx + dx1) * sx, (cy + dy1) * sy, (cx + dx) * sx, (cy + dy) * sy)
                cx += dx; cy += dy
            }
            'C' -> {
                val x1 = nextF() ?: break; val y1 = nextF() ?: break
                val x2 = nextF() ?: break; val y2 = nextF() ?: break
                val x = nextF() ?: break; val y = nextF() ?: break
                cx = x; cy = y
                path.cubicTo(x1 * sx, y1 * sy, x2 * sx, y2 * sy, cx * sx, cy * sy)
            }
            'c' -> {
                val dx1 = nextF() ?: break; val dy1 = nextF() ?: break
                val dx2 = nextF() ?: break; val dy2 = nextF() ?: break
                val dx = nextF() ?: break; val dy = nextF() ?: break
                path.cubicTo((cx + dx1) * sx, (cy + dy1) * sy, (cx + dx2) * sx, (cy + dy2) * sy, (cx + dx) * sx, (cy + dy) * sy)
                cx += dx; cy += dy
            }
            else -> i++
        }
    }
    return path
}

private fun parseSvgColor(hex: String): Color? = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrNull()

@SuppressLint("MissingPermission")
private fun fetchLastCoarseLocation(
    context: android.content.Context,
    onSelectLocation: (MapLocationPreset) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    LocationServices.getFusedLocationProviderClient(context)
        .lastLocation
        .addOnSuccessListener { loc ->
            if (loc != null) {
                onSelectLocation(MapLocationPreset("Current GPS", loc.latitude, loc.longitude))
                onShowMessage("Centered Google Maps on your current GPS location.")
            } else {
                onShowMessage("GPS location unavailable right now; using selected city.")
            }
        }
        .addOnFailureListener {
            onShowMessage("Unable to fetch device location.")
        }
}
