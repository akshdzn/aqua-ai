package com.akshdzn.aquaai

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.akshdzn.aquaai.components.AquaTheme
import com.akshdzn.aquaai.data.AppSettings
import com.akshdzn.aquaai.data.AquaRepository
import com.akshdzn.aquaai.data.ChatMessage
import com.akshdzn.aquaai.data.DatabaseDriverFactory
import com.akshdzn.aquaai.data.HuggingFaceService
import com.akshdzn.aquaai.data.LlamaInferenceEngine
import com.akshdzn.aquaai.db.AquaDatabase
import com.akshdzn.aquaai.settings.SettingsDatabase
import com.akshdzn.aquaai.screens.ChatScreen
import com.akshdzn.aquaai.screens.HomeScreen
import com.akshdzn.aquaai.screens.ModelManagerScreen
import com.akshdzn.aquaai.screens.SettingsScreen

sealed interface AquaRoute {
    data object Home : AquaRoute
    data class Chat(val chatId: Long) : AquaRoute
    data object ModelManager : AquaRoute
    data object Settings : AquaRoute
}

@Composable
@Preview
fun App(driverFactory: DatabaseDriverFactory? = null) {
    val repository = remember(driverFactory) {
        driverFactory?.let {
            AquaRepository(
                db = AquaDatabase(it.createDriver()),
                settingsDb = SettingsDatabase(it.createSettingsDriver()),
                modelsDir = it.modelsDirectory(),
            )
        }
    }
    val huggingFaceService = remember { HuggingFaceService() }
    val inferenceEngine = remember { LlamaInferenceEngine() }

    val settingsState = repository?.settings?.collectAsState()
    val settings = settingsState?.value ?: AppSettings()

    val backStack = remember { mutableStateListOf<AquaRoute>(AquaRoute.Home) }
    val currentRoute = backStack.lastOrNull() ?: AquaRoute.Home

    fun navigateTo(route: AquaRoute) {
        backStack.add(route)
    }

    fun popBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    AquaTheme(darkTheme = settings.darkMode) {
        if (repository == null || driverFactory == null) {
            HomeScreen(
                chats = emptyList(),
                onOpenChat = {},
                onNewChat = {},
                onDeleteChat = {},
                onOpenSettings = { navigateTo(AquaRoute.Settings) },
            )
            return@AquaTheme
        }

        val chats by repository.chats.collectAsState()
        val installedModels by repository.installedModels.collectAsState()
        val recommendedModels by repository.recommendedModels.collectAsState()
        val modelsDir = remember(driverFactory) { driverFactory.modelsDirectory() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AquaTheme.colors.background),
        ) {
            AnimatedContent(
                targetState = currentRoute,
                transitionSpec = {
                    fadeIn(tween(140)) togetherWith fadeOut(tween(140))
                },
                label = "aquaRouteTransition",
            ) { route ->
            when (route) {
                AquaRoute.Home -> HomeScreen(
                    chats = chats,
                    onOpenChat = { chatId -> navigateTo(AquaRoute.Chat(chatId)) },
                    onNewChat = {
                        val newChatId = repository.createChat()
                        navigateTo(AquaRoute.Chat(newChatId))
                    },
                    onDeleteChat = { chatId -> repository.deleteChat(chatId) },
                    onOpenSettings = { navigateTo(AquaRoute.Settings) },
                )

                is AquaRoute.Chat -> {
                    val chat = repository.getChat(route.chatId)
                    if (chat == null) {
                        popBack()
                    } else {
                        val messages = remember(chats, route.chatId) {
                            repository.getMessages(route.chatId)
                        }
                        ChatScreen(
                            chat = chat,
                            messages = messages,
                            installedModels = installedModels,
                            inferenceEngine = inferenceEngine,
                            onBack = { popBack() },
                            onNewChat = {
                                val newChatId = repository.createChat(chat.modelId)
                                backStack[backStack.lastIndex] = AquaRoute.Chat(newChatId)
                            },
                            onSelectModel = { model ->
                                repository.updateChatModel(chat.id, model.id)
                            },
                            onOpenModelManager = { navigateTo(AquaRoute.ModelManager) },
                            onSaveUserMessage = { userText ->
                                repository.addMessage(chat.id, ChatMessage.ROLE_USER, userText)
                            },
                            onSaveAssistantMessage = { assistantText ->
                                repository.addMessage(chat.id, ChatMessage.ROLE_ASSISTANT, assistantText)
                            },
                        )
                    }
                }

                AquaRoute.ModelManager -> ModelManagerScreen(
                    installedModels = installedModels,
                    recommendedModels = recommendedModels,
                    modelsDir = modelsDir,
                    huggingFaceService = huggingFaceService,
                    onInstallComplete = { model, localPath ->
                        repository.markModelInstalled(model, localPath)
                    },
                    onUninstallModel = { model ->
                        repository.uninstallModel(model)
                    },
                    onBack = { popBack() },
                )

                AquaRoute.Settings -> SettingsScreen(
                    darkTheme = settings.darkMode,
                    onDarkThemeChange = { repository.updateSettings(darkMode = it) },
                    webSearchEnabled = settings.webSearchEnabled,
                    onWebSearchChange = { repository.updateSettings(webSearchEnabled = it) },
                    reasoningIndex = settings.reasoningIndex,
                    onReasoningChange = { repository.updateSettings(reasoningIndex = it) },
                    installedModelCount = installedModels.size,
                    onOpenModelManager = { navigateTo(AquaRoute.ModelManager) },
                    onBack = { popBack() },
                )
            }
            }
        }
    }
}
