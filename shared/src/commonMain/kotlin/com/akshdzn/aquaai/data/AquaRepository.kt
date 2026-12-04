package com.akshdzn.aquaai.data

import com.akshdzn.aquaai.db.AquaDatabase
import com.akshdzn.aquaai.settings.SettingsDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath

data class ChatSummary(
    val id: Long,
    val title: String,
    val modelId: String,
    val modelName: String,
    val lastMessage: String,
    val updatedAt: Long,
)

data class ChatMessage(
    val id: Long,
    val chatId: Long,
    val role: String,
    val content: String,
    val createdAt: Long,
) {
    val isUser: Boolean get() = role == ROLE_USER

    companion object {
        const val ROLE_USER = "user"
        const val ROLE_ASSISTANT = "assistant"
    }
}

data class AiModelInfo(
    val id: String,
    val name: String,
    val sizeLabel: String,
    val description: String,
    val downloadUrl: String,
    val fileName: String,
    val localPath: String? = null,
    val isRecommended: Boolean = false,
    val isInstalled: Boolean = false,
)

data class AppSettings(
    val darkMode: Boolean = false,
    val webSearchEnabled: Boolean = true,
    val reasoningIndex: Int = 1,
)

class AquaRepository(
    private val db: AquaDatabase,
    private val settingsDb: SettingsDatabase,
    private val modelsDir: Path? = null,
) {

    private val queries = db.aquaDatabaseQueries
    private val settingsQueries = settingsDb.settingsDatabaseQueries

    private val _chats = MutableStateFlow<List<ChatSummary>>(emptyList())
    val chats: StateFlow<List<ChatSummary>> = _chats.asStateFlow()

    private val _installedModels = MutableStateFlow<List<AiModelInfo>>(emptyList())
    val installedModels: StateFlow<List<AiModelInfo>> = _installedModels.asStateFlow()

    private val _recommendedModels = MutableStateFlow<List<AiModelInfo>>(emptyList())
    val recommendedModels: StateFlow<List<AiModelInfo>> = _recommendedModels.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    init {
        seedIfEmpty()
        syncModelsWithStorage()
        refreshAll()
    }

    /**
     * Reconciles SQLDelight model records with actual .gguf files in [modelsDir].
     */
    fun syncModelsWithStorage() {
        val dir = modelsDir ?: return
        if (!FileSystem.SYSTEM.exists(dir)) return

        val diskFiles = runCatching { FileSystem.SYSTEM.list(dir) }
            .getOrDefault(emptyList())
            .filter { it.name.endsWith(".gguf", ignoreCase = true) }
        val diskByName = diskFiles.associateBy { it.name }
        val dbModels = queries.selectAllModels().executeAsList()
        val knownFileNames = dbModels.map { it.file_name }.toSet()

        db.transaction {
            dbModels.forEach { row ->
                val diskFile = diskByName[row.file_name]
                val recordedExists = row.local_path?.let {
                    runCatching { FileSystem.SYSTEM.exists(it.toPath()) }.getOrDefault(false)
                } ?: false

                when {
                    diskFile != null && (row.is_installed != 1L || row.local_path != diskFile.toString()) -> {
                        queries.updateModelInstallState(
                            is_installed = 1L,
                            local_path = diskFile.toString(),
                            id = row.id,
                        )
                    }
                    diskFile == null && !recordedExists && row.is_installed == 1L -> {
                        queries.updateModelInstallState(
                            is_installed = 0L,
                            local_path = null,
                            id = row.id,
                        )
                    }
                }
            }

            // Register any .gguf files present on disk that are not yet in the DB
            diskFiles.filter { it.name !in knownFileNames }.forEach { file ->
                val sizeBytes = runCatching { FileSystem.SYSTEM.metadata(file).size ?: 0L }.getOrDefault(0L)
                val cleanName = file.name.removeSuffix(".gguf").replace('-', ' ')
                queries.upsertDiscoveredModel(
                    id = "local/${file.name}",
                    name = cleanName,
                    size_label = formatSize(sizeBytes),
                    description = "Local GGUF file in app storage",
                    download_url = "",
                    file_name = file.name,
                    local_path = file.toString(),
                    is_recommended = 0L,
                    is_installed = 1L,
                )
            }
        }
    }

    fun refreshAll() {
        _chats.value = queries.selectAllChatsWithPreview().executeAsList().map {
            ChatSummary(
                id = it.id,
                title = it.title,
                modelId = it.model_id,
                modelName = it.model_name,
                lastMessage = it.last_message,
                updatedAt = it.updated_at,
            )
        }
        _installedModels.value = queries.selectInstalledModels().executeAsList().map {
            AiModelInfo(
                id = it.id,
                name = it.name,
                sizeLabel = it.size_label,
                description = it.description,
                downloadUrl = it.download_url,
                fileName = it.file_name,
                localPath = it.local_path,
                isRecommended = it.is_recommended == 1L,
                isInstalled = it.is_installed == 1L,
            )
        }
        _recommendedModels.value = queries.selectRecommendedAvailableModels().executeAsList().map {
            AiModelInfo(
                id = it.id,
                name = it.name,
                sizeLabel = it.size_label,
                description = it.description,
                downloadUrl = it.download_url,
                fileName = it.file_name,
                localPath = it.local_path,
                isRecommended = it.is_recommended == 1L,
                isInstalled = it.is_installed == 1L,
            )
        }
        settingsQueries.selectSettings().executeAsOneOrNull()?.let { row ->
            _settings.value = AppSettings(
                darkMode = row.dark_mode == 1L,
                webSearchEnabled = row.web_search_enabled == 1L,
                reasoningIndex = row.reasoning_index.toInt(),
            )
        }
    }

    fun updateSettings(
        darkMode: Boolean = _settings.value.darkMode,
        webSearchEnabled: Boolean = _settings.value.webSearchEnabled,
        reasoningIndex: Int = _settings.value.reasoningIndex,
    ) {
        settingsQueries.upsertSettings(
            dark_mode = if (darkMode) 1L else 0L,
            web_search_enabled = if (webSearchEnabled) 1L else 0L,
            reasoning_index = reasoningIndex.toLong(),
        )
        refreshAll()
    }

    fun getChat(chatId: Long): ChatSummary? = _chats.value.firstOrNull { it.id == chatId }

    fun getMessages(chatId: Long): List<ChatMessage> {
        return queries.selectMessagesForChat(chatId).executeAsList().map {
            ChatMessage(
                id = it.id,
                chatId = it.chat_id,
                role = it.role,
                content = it.content,
                createdAt = it.created_at,
            )
        }
    }

    fun createChat(modelId: String? = null): Long {
        val resolvedModel = modelId
            ?: _installedModels.value.firstOrNull()?.id
            ?: DEFAULT_MODEL_ID
        val now = currentTimeMillis()
        var insertedId = 0L
        db.transaction {
            queries.insertChat(title = "New Chat", model_id = resolvedModel, updated_at = now)
            insertedId = queries.lastInsertRowId().executeAsOne()
        }
        refreshAll()
        return insertedId
    }

    fun addMessage(chatId: Long, role: String, content: String) {
        val now = currentTimeMillis()
        db.transaction {
            queries.insertMessage(chat_id = chatId, role = role, content = content, created_at = now)
            val existing = queries.selectChatById(chatId).executeAsOneOrNull()
            val newTitle = if (existing != null && existing.title == "New Chat" && role == ChatMessage.ROLE_USER) {
                content.trim().lineSequence().firstOrNull().orEmpty().take(42).ifBlank { "New Chat" }
            } else {
                existing?.title ?: "Chat"
            }
            queries.updateChatMeta(title = newTitle, updated_at = now, id = chatId)
        }
        refreshAll()
    }

    fun updateChatModel(chatId: Long, modelId: String) {
        queries.updateChatModel(model_id = modelId, updated_at = currentTimeMillis(), id = chatId)
        refreshAll()
    }

    fun deleteChat(chatId: Long) {
        queries.deleteChatById(chatId)
        refreshAll()
    }

    fun markModelInstalled(model: AiModelInfo, localPath: String) {
        queries.upsertDiscoveredModel(
            id = model.id,
            name = model.name,
            size_label = model.sizeLabel,
            description = model.description,
            download_url = model.downloadUrl,
            file_name = model.fileName,
            local_path = localPath,
            is_recommended = if (model.isRecommended) 1L else 0L,
            is_installed = 1L,
        )
        refreshAll()
    }

    fun uninstallModel(model: AiModelInfo) {
        model.localPath?.let { pathStr ->
            runCatching {
                val path = pathStr.toPath()
                if (FileSystem.SYSTEM.exists(path)) {
                    FileSystem.SYSTEM.delete(path)
                }
            }
        }
        queries.updateModelInstallState(is_installed = 0L, local_path = null, id = model.id)
        refreshAll()
    }

    private fun seedIfEmpty() {
        settingsQueries.insertDefaultSettings()
        val hasModels = queries.countModels().executeAsOne() > 0L
        if (!hasModels) {
            db.transaction {
                queries.insertModel(
                    id = "unsloth/SmolLM2-135M-Instruct-GGUF",
                    name = "SmolLM2 135M",
                    size_label = "~105 MB",
                    description = "Ultra-lightweight 135M model (Q4_K_M)",
                    download_url = "https://huggingface.co/unsloth/SmolLM2-135M-Instruct-GGUF/resolve/main/SmolLM2-135M-Instruct-Q4_K_M.gguf",
                    file_name = "SmolLM2-135M-Instruct-Q4_K_M.gguf",
                    local_path = null,
                    is_recommended = 1L,
                    is_installed = 0L,
                )
                queries.insertModel(
                    id = "bartowski/SmolLM2-360M-Instruct-GGUF",
                    name = "SmolLM2 360M",
                    size_label = "~270 MB",
                    description = "Compact 360M everyday assistant (Q4_K_M)",
                    download_url = "https://huggingface.co/bartowski/SmolLM2-360M-Instruct-GGUF/resolve/main/SmolLM2-360M-Instruct-Q4_K_M.gguf",
                    file_name = "SmolLM2-360M-Instruct-Q4_K_M.gguf",
                    local_path = null,
                    is_recommended = 1L,
                    is_installed = 0L,
                )
                queries.insertModel(
                    id = "Qwen/Qwen2.5-0.5B-Instruct-GGUF",
                    name = "Qwen 2.5 0.5B",
                    size_label = "~400 MB",
                    description = "Fast 0.5B multilingual & coding model (Q4_K_M)",
                    download_url = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf",
                    file_name = "qwen2.5-0.5b-instruct-q4_k_m.gguf",
                    local_path = null,
                    is_recommended = 1L,
                    is_installed = 0L,
                )
                queries.insertModel(
                    id = "unsloth/Llama-3.2-1B-Instruct-GGUF",
                    name = "Llama 3.2 1B",
                    size_label = "~808 MB",
                    description = "Balanced 1B on-device reasoning model (Q4_K_M)",
                    download_url = "https://huggingface.co/unsloth/Llama-3.2-1B-Instruct-GGUF/resolve/main/Llama-3.2-1B-Instruct-Q4_K_M.gguf",
                    file_name = "Llama-3.2-1B-Instruct-Q4_K_M.gguf",
                    local_path = null,
                    is_recommended = 1L,
                    is_installed = 0L,
                )
            }
        }

        val hasChats = queries.countChats().executeAsOne() > 0L
        if (!hasChats) {
            val base = currentTimeMillis() - 3_600_000L * 12
            db.transaction {
                queries.insertChat("Rust screenshot capture", DEFAULT_MODEL_ID, base + 3_600_000L * 10)
                val c1 = queries.lastInsertRowId().executeAsOne()
                queries.insertMessage(c1, ChatMessage.ROLE_USER, "How to take a screenshot using Rust code?", base + 3_600_000L * 10 - 10_000)
                queries.insertMessage(c1, ChatMessage.ROLE_ASSISTANT, "The easiest route is the xcap crate (cross-platform successor to screenshots). It returns an image::RgbaImage you can crop or encode directly.", base + 3_600_000L * 10)

                queries.insertChat("On-device GGUF notes", "unsloth/SmolLM2-135M-Instruct-GGUF", base + 3_600_000L * 4)
                val c2 = queries.lastInsertRowId().executeAsOne()
                queries.insertMessage(c2, ChatMessage.ROLE_USER, "Why use Q4_K_M quantization on mobile?", base + 3_600_000L * 4 - 10_000)
                queries.insertMessage(c2, ChatMessage.ROLE_ASSISTANT, "Q4_K_M compresses weights to ~4.5 bits per parameter, cutting RAM and storage dramatically while preserving most of the model's accuracy.", base + 3_600_000L * 4)
            }
        }
    }

    private fun formatSize(bytes: Long): String {
        val mb = bytes / (1024L * 1024L)
        return if (mb >= 1000L) "${mb / 1024L}.${(mb % 1024L) / 100L} GB" else "$mb MB"
    }

    companion object {
        const val DEFAULT_MODEL_ID = "Qwen/Qwen2.5-0.5B-Instruct-GGUF"
    }
}
