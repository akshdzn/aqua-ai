package com.akshdzn.aquaai.data

import app.cash.sqldelight.db.SqlDriver
import okio.Path

expect class DatabaseDriverFactory {
    fun createDriver(): SqlDriver
    fun createSettingsDriver(): SqlDriver
    fun modelsDirectory(): Path
}

expect fun currentTimeMillis(): Long
