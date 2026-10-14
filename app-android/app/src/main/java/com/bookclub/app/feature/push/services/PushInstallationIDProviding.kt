package com.bookclub.app.feature.push.services

interface PushInstallationIDProviding {
    val isConfigured: Boolean
    suspend fun installationId(): String
}
