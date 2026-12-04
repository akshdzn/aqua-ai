package com.akshdzn.aquaai.data

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.akshdzn.aquaai.db.AquaDatabase
import com.akshdzn.aquaai.settings.SettingsDatabase
import okio.Path
import okio.Path.Companion.toOkioPath
import java.io.File

actual class DatabaseDriverFactory(private val context: Context) {
    actual fun createDriver(): SqlDriver {
        return AndroidSqliteDriver(
            schema = AquaDatabase.Schema,
            context = context.applicationContext,
            name = "aquaai_v3.db",
        )
    }

    actual fun createSettingsDriver(): SqlDriver {
        return AndroidSqliteDriver(
            schema = SettingsDatabase.Schema,
            context = context.applicationContext,
            name = "aquaai_settings.db",
        )
    }

    actual fun modelsDirectory(): Path {
        val dir = File(context.applicationContext.filesDir, "models")
        if (!dir.exists()) dir.mkdirs()
        return dir.toOkioPath()
    }
}

actual fun currentTimeMillis(): Long = System.currentTimeMillis()
