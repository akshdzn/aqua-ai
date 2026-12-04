package com.akshdzn.aquaai.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshdzn.aquaai.components.AquaTheme
import com.akshdzn.aquaai.components.IosAssistantBubble
import com.akshdzn.aquaai.components.IosChatInputBar
import com.akshdzn.aquaai.components.IosGlassIconButton
import com.akshdzn.aquaai.components.IosGlassPillButton
import com.akshdzn.aquaai.components.IosModelDropdownMenu
import com.akshdzn.aquaai.components.IosModelSelectorPill
import com.akshdzn.aquaai.components.IosPromptChip
import com.akshdzn.aquaai.components.IosUserBubble
import com.akshdzn.aquaai.data.AiModelInfo
import com.akshdzn.aquaai.data.ChatMessage
import com.akshdzn.aquaai.data.ChatSummary
import com.akshdzn.aquaai.data.LlamaInferenceEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    chat: ChatSummary,
    messages: List<ChatMessage>,
    installedModels: List<AiModelInfo>,
    inferenceEngine: LlamaInferenceEngine,
    onBack: () -> Unit,
    onNewChat: () -> Unit,
    onSelectModel: (AiModelInfo) -> Unit,
    onOpenModelManager: () -> Unit,
    onSaveUserMessage: (userText: String) -> Unit,
    onSaveAssistantMessage: (assistantText: String) -> Unit,
) {
    val colors = AquaTheme.colors
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var modelMenuExpanded by remember { mutableStateOf(false) }
    var isStreaming by remember { mutableStateOf(false) }
    var streamingText by remember { mutableStateOf("") }
    var inferenceError by remember { mutableStateOf<String?>(null) }
    var streamingJob by remember { mutableStateOf<Job?>(null) }
    var copiedMessageId by remember { mutableStateOf<Long?>(null) }

    val activeModel = remember(installedModels, chat.modelId) {
        installedModels.firstOrNull { it.id == chat.modelId }
            ?: installedModels.firstOrNull()
    }
    val activeModelName = activeModel?.name ?: "Download Model"

    LaunchedEffect(messages.size, isStreaming, streamingText.length) {
        val totalItems = messages.size + if (isStreaming) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    fun runInference(history: List<ChatMessage>, modelPath: String) {
        isStreaming = true
        streamingText = ""
        inferenceError = null
        streamingJob = scope.launch {
            runCatching {
                inferenceEngine.generateReply(
                    modelPath = modelPath,
                    messages = history,
                    onToken = { accumulated -> streamingText = accumulated },
                )
            }.onSuccess { finalReply ->
                val textToSave = finalReply.ifBlank { streamingText.trim() }
                if (textToSave.isNotEmpty()) {
                    onSaveAssistantMessage(textToSave)
                }
            }.onFailure { err ->
                inferenceError = err.message ?: "Inference failed"
            }
            isStreaming = false
            streamingText = ""
        }
    }

    fun sendPrompt(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || isStreaming) return
        val modelPath = activeModel?.localPath
        if (modelPath == null) {
            onOpenModelManager()
            return
        }
        inputText = ""
        onSaveUserMessage(trimmed)
        val updatedHistory = messages + ChatMessage(
            id = -1L,
            chatId = chat.id,
            role = ChatMessage.ROLE_USER,
            content = trimmed,
            createdAt = 0L,
        )
        runInference(updatedHistory, modelPath)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding()
            .imePadding(),
    ) {
        if (messages.isEmpty() && !isStreaming) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (activeModel == null) "No local model installed" else "How can I help?",
                    color = colors.label,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (activeModel == null) {
                        "Download a lightweight GGUF model to chat on-device"
                    } else {
                        "Running locally with $activeModelName"
                    },
                    color = colors.secondaryLabel,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 20.dp),
                )
                if (activeModel == null) {
                    IosGlassPillButton(
                        label = "Download Models",
                        icon = Icons.Rounded.Download,
                        onClick = onOpenModelManager,
                    )
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("Summarize notes", "Write Rust code", "Brainstorm ideas").forEach { prompt ->
                            IosPromptChip(
                                label = prompt,
                                leadingIcon = { tint ->
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(14.dp),
                                    )
                                },
                                onClick = { sendPrompt(prompt) },
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 82.dp,
                    bottom = 116.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                items(messages, key = { it.id }) { msg ->
                    if (msg.isUser) {
                        IosUserBubble(text = msg.content)
                    } else {
                        IosAssistantBubble(
                            text = msg.content,
                            copied = copiedMessageId == msg.id,
                            onCopyClick = {
                                copiedMessageId = if (copiedMessageId == msg.id) null else msg.id
                            },
                            onRegenerateClick = {
                                val modelPath = activeModel?.localPath
                                if (modelPath != null && !isStreaming) {
                                    runInference(messages, modelPath)
                                }
                            },
                        )
                    }
                }

                if (isStreaming) {
                    item(key = "streaming-indicator") {
                        IosAssistantBubble(
                            text = streamingText,
                            isStreaming = true,
                        )
                    }
                }

                if (inferenceError != null) {
                    item(key = "inference-error") {
                        Text(
                            text = inferenceError.orEmpty(),
                            color = Color(0xFFFF3B30),
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }

        // Top fade + floating Liquid Glass navbar with iOS Model Dropdown
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        0.0f to colors.background,
                        0.65f to colors.background.copy(alpha = 0.92f),
                        1.0f to Color.Transparent,
                    )
                )
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IosGlassIconButton(onClick = onBack) { tint ->
                    Icon(
                        imageVector = Icons.Rounded.ArrowBackIosNew,
                        contentDescription = "Back",
                        tint = tint,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Box {
                    IosModelSelectorPill(
                        modelName = activeModelName,
                        onClick = { modelMenuExpanded = true },
                    )
                    IosModelDropdownMenu(
                        expanded = modelMenuExpanded,
                        onDismissRequest = { modelMenuExpanded = false },
                        installedModels = installedModels,
                        selectedModelId = activeModel?.id ?: chat.modelId,
                        onSelectModel = onSelectModel,
                        onDownloadModelsClick = onOpenModelManager,
                    )
                }

                IosGlassIconButton(onClick = onNewChat) { tint ->
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "New chat",
                        tint = tint,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Bottom fade + floating borderless input bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.35f to colors.background.copy(alpha = 0.94f),
                        1.0f to colors.background,
                    )
                )
                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp),
        ) {
            IosChatInputBar(
                value = inputText,
                onValueChange = { inputText = it },
                onSend = { sendPrompt(inputText) },
                placeholder = if (activeModel == null) "Download a model first..." else "Ask a question...",
                captionLeft = "On-device llama.cpp",
                captionRight = activeModel?.sizeLabel ?: "No model",
                isGenerating = isStreaming,
                onStopGenerating = {
                    streamingJob?.cancel()
                    if (streamingText.isNotBlank()) {
                        onSaveAssistantMessage(streamingText.trim())
                    }
                    isStreaming = false
                    streamingText = ""
                },
                onAttachClick = { inputText = "Attach file or image..." },
                onMicClick = { inputText = "Voice note transcript..." },
            )
        }
    }
}
