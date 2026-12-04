package com.akshdzn.aquaai

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
