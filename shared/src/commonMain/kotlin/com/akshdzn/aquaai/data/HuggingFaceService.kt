package com.akshdzn.aquaai.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path
import okio.buffer

@Serializable
private data class HfModelDto(
    val id: String = "",
    val modelId: String? = null,
    val downloads: Long = 0,
    val siblings: List<HfSiblingDto> = emptyList(),
)

@Serializable
private data class HfSiblingDto(
    val rfilename: String = "",
)

/**
 * Queries HuggingFace Hub over HTTPS using Ktor and writes downloaded GGUF models to disk with Okio.
 */
class HuggingFaceService {

    private val client = HttpClient {
        followRedirects = true
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                }
            )
        }
    }

    suspend fun searchGgufModels(query: String): List<AiModelInfo> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        val results: List<HfModelDto> = client.get("https://huggingface.co/api/models") {
            parameter("search", trimmed)
            parameter("filter", "gguf")
            parameter("sort", "downloads")
            parameter("direction", "-1")
            parameter("limit", "15")
            parameter("expand[]", "siblings")
        }.body()

        results.mapNotNull { dto ->
            val repoId = dto.modelId?.takeIf { it.isNotBlank() } ?: dto.id
            if (repoId.isBlank()) return@mapNotNull null

            val ggufFiles = dto.siblings
                .map { it.rfilename }
                .filter { it.endsWith(".gguf", ignoreCase = true) }

            val chosenFile = ggufFiles.firstOrNull { it.contains("Q4_K_M", ignoreCase = true) }
                ?: ggufFiles.firstOrNull { it.contains("Q4_K_S", ignoreCase = true) }
                ?: ggufFiles.firstOrNull { it.contains("Q4_0", ignoreCase = true) }
                ?: ggufFiles.firstOrNull()
                ?: return@mapNotNull null

            val displayName = repoId.substringAfterLast('/')
                .removeSuffix("-GGUF")
                .removeSuffix("-gguf")
                .replace('-', ' ')

            AiModelInfo(
                id = repoId,
                name = displayName,
                sizeLabel = "GGUF",
                description = "$repoId • ${formatDownloads(dto.downloads)} downloads",
                downloadUrl = "https://huggingface.co/$repoId/resolve/main/$chosenFile",
                fileName = chosenFile.substringAfterLast('/'),
                localPath = null,
                isRecommended = false,
                isInstalled = false,
            )
        }
    }

    suspend fun downloadModel(
        model: AiModelInfo,
        modelsDir: Path,
        onProgress: (Float) -> Unit,
    ): Path = withContext(Dispatchers.IO) {
        FileSystem.SYSTEM.createDirectories(modelsDir)
        val tmpPath = modelsDir / "${model.fileName}.tmp"
        val finalPath = modelsDir / model.fileName

        if (FileSystem.SYSTEM.exists(tmpPath)) {
            FileSystem.SYSTEM.delete(tmpPath)
        }

        try {
            client.prepareGet(model.downloadUrl).execute { response ->
                if (!response.status.isSuccess()) {
                    error("Download failed (${response.status.value}) for ${model.name}")
                }
                val totalBytes = response.contentLength() ?: -1L
                val channel = response.bodyAsChannel()
                val buffer = ByteArray(64 * 1024)
                var downloaded = 0L

                FileSystem.SYSTEM.sink(tmpPath).buffer().use { sink ->
                    while (true) {
                        val read = channel.readAvailable(buffer, 0, buffer.size)
                        if (read == -1) break
                        if (read > 0) {
                            sink.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                    sink.flush()
                }
            }

            if (FileSystem.SYSTEM.exists(finalPath)) {
                FileSystem.SYSTEM.delete(finalPath)
            }
            FileSystem.SYSTEM.atomicMove(tmpPath, finalPath)
            onProgress(1f)
            finalPath
        } catch (t: Throwable) {
            runCatching {
                if (FileSystem.SYSTEM.exists(tmpPath)) {
                    FileSystem.SYSTEM.delete(tmpPath)
                }
            }
            throw t
        }
    }

    private fun formatDownloads(count: Long): String = when {
        count >= 1_000_000 -> "${count / 1_000_000}M"
        count >= 1_000 -> "${count / 1_000}K"
        else -> count.toString()
    }
}
