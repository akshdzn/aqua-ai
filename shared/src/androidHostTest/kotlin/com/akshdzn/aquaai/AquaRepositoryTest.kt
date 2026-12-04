package com.akshdzn.aquaai

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.akshdzn.aquaai.data.AquaRepository
import com.akshdzn.aquaai.data.ChatMessage
import com.akshdzn.aquaai.db.AquaDatabase
import com.akshdzn.aquaai.settings.SettingsDatabase
import okio.FileSystem
import okio.Path.Companion.toPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AquaRepositoryTest {

    private fun createRepository(): AquaRepository {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        AquaDatabase.Schema.create(driver)
        val settingsDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        SettingsDatabase.Schema.create(settingsDriver)
        return AquaRepository(
            db = AquaDatabase(driver),
            settingsDb = SettingsDatabase(settingsDriver),
        )
    }

    @Test
    fun seedsZeroInstalledAndFourRecommendedModels() {
        val repo = createRepository()
        assertTrue(repo.chats.value.isNotEmpty(), "Expected seeded chats")
        assertEquals(0, repo.installedModels.value.size, "Expected 0 installed models on first launch")
        assertEquals(4, repo.recommendedModels.value.size, "Expected 4 recommended low-param models")
    }

    @Test
    fun createsChatAndPersistsMessages() {
        val repo = createRepository()
        val chatId = repo.createChat("Qwen/Qwen2.5-0.5B-Instruct-GGUF")
        repo.addMessage(chatId, ChatMessage.ROLE_USER, "Explain SQLDelight in KMP")
        repo.addMessage(chatId, ChatMessage.ROLE_ASSISTANT, "SQLDelight generates typesafe Kotlin APIs from SQL.")

        val messages = repo.getMessages(chatId)
        assertEquals(2, messages.size)
        assertEquals("Explain SQLDelight in KMP", repo.getChat(chatId)?.title)
    }

    @Test
    fun installingModelSavesLocalPathAndMovesToInstalledList() {
        val repo = createRepository()
        val target = repo.recommendedModels.value.first()

        repo.markModelInstalled(target, "/tmp/models/${target.fileName}")

        assertEquals(1, repo.installedModels.value.size)
        assertEquals("/tmp/models/${target.fileName}", repo.installedModels.value.first().localPath)
        assertEquals(3, repo.recommendedModels.value.size)
    }

    @Test
    fun persistsSettingsAcrossReads() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        AquaDatabase.Schema.create(driver)
        val settingsDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        SettingsDatabase.Schema.create(settingsDriver)
        val db = AquaDatabase(driver)
        val settingsDb = SettingsDatabase(settingsDriver)

        val repo1 = AquaRepository(db, settingsDb)
        repo1.updateSettings(darkMode = true, webSearchEnabled = false, reasoningIndex = 2)

        val repo2 = AquaRepository(db, settingsDb)
        assertEquals(true, repo2.settings.value.darkMode)
        assertEquals(false, repo2.settings.value.webSearchEnabled)
        assertEquals(2, repo2.settings.value.reasoningIndex)
    }

    @Test
    fun syncsDownloadedModelsFromStorageDirectory() {
        val tempDir = (FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "aquaai_test_models_${System.nanoTime()}")
        FileSystem.SYSTEM.createDirectories(tempDir)
        try {
            val ggufFile = tempDir / "SmolLM2-135M-Instruct-Q4_K_M.gguf"
            FileSystem.SYSTEM.write(ggufFile) { writeUtf8("dummy gguf") }

            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            AquaDatabase.Schema.create(driver)
            val settingsDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            SettingsDatabase.Schema.create(settingsDriver)

            val repo = AquaRepository(AquaDatabase(driver), SettingsDatabase(settingsDriver), tempDir)
            assertEquals(1, repo.installedModels.value.size)
            assertEquals(ggufFile.toString(), repo.installedModels.value.first().localPath)
        } finally {
            FileSystem.SYSTEM.deleteRecursively(tempDir)
        }
    }
}
