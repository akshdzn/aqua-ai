package com.akshdzn.aquaai.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshdzn.aquaai.components.AquaDivider
import com.akshdzn.aquaai.components.AquaGroupedSection
import com.akshdzn.aquaai.components.AquaTheme
import com.akshdzn.aquaai.components.IosGlassIconButton
import com.akshdzn.aquaai.data.AiModelInfo
import com.akshdzn.aquaai.data.HuggingFaceService
import kotlinx.coroutines.launch
import okio.Path

@Composable
fun ModelManagerScreen(
    installedModels: List<AiModelInfo>,
    recommendedModels: List<AiModelInfo>,
    modelsDir: Path,
    huggingFaceService: HuggingFaceService,
    onInstallComplete: (AiModelInfo, String) -> Unit,
    onUninstallModel: (AiModelInfo) -> Unit,
    onBack: () -> Unit,
) {
    val colors = AquaTheme.colors
    val scope = rememberCoroutineScope()
    val downloadProgress = remember { mutableStateMapOf<String, Float>() }
    var downloadError by remember { mutableStateOf<String?>(null) }

    var searchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<AiModelInfo>>(emptyList()) }
    var searchError by remember { mutableStateOf<String?>(null) }

    fun runSearch() {
        val q = searchQuery.trim()
        if (q.isEmpty() || isSearching) return
        isSearching = true
        searchError = null
        scope.launch {
            runCatching { huggingFaceService.searchGgufModels(q) }
                .onSuccess { results ->
                    val installedIds = installedModels.map { it.id }.toSet()
                    searchResults = results.filterNot { it.id in installedIds }
                }
                .onFailure { err ->
                    searchError = err.message ?: "Failed to search HuggingFace Hub"
                }
            isSearching = false
        }
    }

    fun startDownload(model: AiModelInfo) {
        if (downloadProgress.containsKey(model.id)) return
        downloadError = null
        downloadProgress[model.id] = 0f
        scope.launch {
            runCatching {
                huggingFaceService.downloadModel(
                    model = model,
                    modelsDir = modelsDir,
                    onProgress = { progress -> downloadProgress[model.id] = progress },
                )
            }.onSuccess { savedPath ->
                downloadProgress.remove(model.id)
                searchResults = searchResults.filterNot { it.id == model.id }
                onInstallComplete(model, savedPath.toString())
            }.onFailure { err ->
                downloadProgress.remove(model.id)
                downloadError = err.message ?: "Download failed for ${model.name}"
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Spacer(modifier = Modifier.height(68.dp))

            AnimatedVisibility(visible = searchActive) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(colors.pillFill)
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.secondaryLabel,
                            modifier = Modifier.size(18.dp),
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search HuggingFace GGUF...",
                                    color = colors.secondaryLabel,
                                    fontSize = 15.sp,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = TextStyle(
                                    color = colors.label,
                                    fontSize = 15.sp,
                                    fontFamily = AquaTheme.fontFamily,
                                ),
                                cursorBrush = SolidColor(colors.accent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                            )
                        }
                        if (isSearching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = colors.accent,
                            )
                        } else if (searchQuery.isNotBlank()) {
                            Text(
                                text = "Search",
                                color = colors.accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { runSearch() },
                            )
                        }
                    }

                    if (searchError != null) {
                        Text(
                            text = searchError.orEmpty(),
                            color = Color(0xFFFF3B30),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                }
            }

            if (downloadError != null) {
                Text(
                    text = downloadError.orEmpty(),
                    color = Color(0xFFFF3B30),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }

            if (searchActive && searchResults.isNotEmpty()) {
                AquaGroupedSection(
                    header = "HuggingFace Results",
                    footer = "Tap a model to download its GGUF weights via HTTPS.",
                ) {
                    searchResults.forEachIndexed { index, model ->
                        AvailableModelRow(
                            model = model,
                            progress = downloadProgress[model.id],
                            onDownloadClick = { startDownload(model) },
                        )
                        if (index < searchResults.lastIndex) {
                            AquaDivider(startIndent = 16.dp)
                        }
                    }
                }
            }

            AquaGroupedSection(
                header = "Installed Models",
                footer = "Installed models are stored locally and selectable in Chat.",
            ) {
                if (installedModels.isEmpty()) {
                    Text(
                        text = "No models downloaded yet",
                        color = colors.secondaryLabel,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(16.dp),
                    )
                } else {
                    installedModels.forEachIndexed { index, model ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = model.name,
                                        color = colors.label,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = model.sizeLabel,
                                        color = colors.tertiaryLabel,
                                        fontSize = 12.sp,
                                    )
                                }
                                Text(
                                    text = model.description,
                                    color = colors.secondaryLabel,
                                    fontSize = 12.sp,
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Installed",
                                    tint = colors.systemGreen,
                                    modifier = Modifier.size(20.dp),
                                )
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove model",
                                    tint = colors.tertiaryLabel,
                                    modifier = Modifier
                                        .size(19.dp)
                                        .clickable { onUninstallModel(model) },
                                )
                            }
                        }
                        if (index < installedModels.lastIndex) {
                            AquaDivider(startIndent = 16.dp)
                        }
                    }
                }
            }

            if (recommendedModels.isNotEmpty()) {
                AquaGroupedSection(
                    header = "Recommended Low-Param Models",
                    footer = "Compact Q4_K_M GGUF models hosted on HuggingFace Hub.",
                ) {
                    recommendedModels.forEachIndexed { index, model ->
                        AvailableModelRow(
                            model = model,
                            progress = downloadProgress[model.id],
                            onDownloadClick = { startDownload(model) },
                        )
                        if (index < recommendedModels.lastIndex) {
                            AquaDivider(startIndent = 16.dp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        // Top fade + floating Liquid Glass Back button, Title, and Search button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        0.0f to colors.background,
                        0.68f to colors.background.copy(alpha = 0.94f),
                        1.0f to Color.Transparent,
                    )
                )
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    IosGlassIconButton(onClick = onBack) { tint ->
                        Icon(
                            imageVector = Icons.Rounded.ArrowBackIosNew,
                            contentDescription = "Back",
                            tint = tint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "Model Manager",
                        color = colors.label,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                IosGlassIconButton(
                    onClick = {
                        searchActive = !searchActive
                        if (!searchActive) {
                            searchQuery = ""
                            searchResults = emptyList()
                            searchError = null
                        }
                    },
                ) { tint ->
                    Icon(
                        imageVector = if (searchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search HuggingFace Hub",
                        tint = tint,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AvailableModelRow(
    model: AiModelInfo,
    progress: Float?,
    onDownloadClick: () -> Unit,
) {
    val colors = AquaTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = progress == null, onClick = onDownloadClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = model.name,
                        color = colors.label,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = model.sizeLabel,
                        color = colors.tertiaryLabel,
                        fontSize = 12.sp,
                    )
                }
                Text(
                    text = model.description,
                    color = colors.secondaryLabel,
                    fontSize = 12.sp,
                )
            }

            if (progress != null) {
                Text(
                    text = "${(progress * 100).toInt()}%",
                    color = colors.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.pillFill),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Install ${model.name}",
                        tint = colors.accent,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }

        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = colors.accent,
                trackColor = colors.pillFill,
                strokeCap = StrokeCap.Round,
            )
        }
    }
}
