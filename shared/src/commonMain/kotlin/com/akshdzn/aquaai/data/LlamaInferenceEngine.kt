package com.akshdzn.aquaai.data

import com.llamatik.core.platform.GenStream
import com.llamatik.core.platform.LlamaBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * On-device llama.cpp inference engine backed by Llamatik's [LlamaBridge].
 */
class LlamaInferenceEngine {

    private var loadedModelPath: String? = null

    suspend fun generateReply(
        modelPath: String,
        messages: List<ChatMessage>,
        onToken: (String) -> Unit,
    ): String = withContext(Dispatchers.IO) {
        if (loadedModelPath != modelPath) {
            if (loadedModelPath != null) {
                runCatching { LlamaBridge.shutdown() }
            }
            val loaded = LlamaBridge.initGenerateModel(modelPath)
            if (!loaded) {
                error("Failed to load GGUF model at $modelPath")
            }
            loadedModelPath = modelPath
        }

        val prompt = formatChatPrompt(messages)
        val fullResponse = StringBuilder()

        suspendCancellableCoroutine { continuation ->
            LlamaBridge.generateStream(
                prompt = prompt,
                callback = object : GenStream {
                    override fun onDelta(text: String) {
                        if (continuation.isActive) {
                            fullResponse.append(text)
                            onToken(fullResponse.toString())
                        }
                    }

                    override fun onComplete() {
                        if (continuation.isActive) {
                            continuation.resume(fullResponse.toString().trim())
                        }
                    }

                    override fun onError(message: String) {
                        if (continuation.isActive) {
                            continuation.resumeWithException(IllegalStateException(message))
                        }
                    }
                },
            )
        }
    }

    private fun formatChatPrompt(messages: List<ChatMessage>): String {
        return buildString {
            append("<|im_start|>system\nYou are AquaAI, a concise and helpful on-device assistant.<|im_end|>\n")
            messages.takeLast(8).forEach { msg ->
                val role = if (msg.isUser) "user" else "assistant"
                append("<|im_start|>$role\n${msg.content}<|im_end|>\n")
            }
            append("<|im_start|>assistant\n")
        }
    }
}
