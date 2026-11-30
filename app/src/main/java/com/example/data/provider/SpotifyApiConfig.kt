package com.example.data.provider

import com.example.BuildConfig

/**
 * Single central app-wide configuration for music catalog API endpoints and credentials.
 *
 * Production Architecture:
 * - Set `MUSIC_PROXY_BASE_URL` in AI Studio Secrets to route all Spotify catalog requests
 *   through your own HTTPS backend proxy (so zero Spotify secrets are embedded in the APK).
 * - For prototype/dev builds without a backend proxy, `SPOTIFY_CLIENT_ID` and
 *   `SPOTIFY_CLIENT_SECRET` are injected via BuildConfig from AI Studio's Secrets panel.
 * - Never hardcoded in Kotlin source or exposed in Settings UI.
 */
object SpotifyApiConfig {
    const val TOKEN_URL: String = "https://accounts.spotify.com/api/token"
    const val DIRECT_API_BASE_URL: String = "https://api.spotify.com/v1"
    const val DEFAULT_MARKET: String = "IN"

    val proxyBaseUrl: String
        get() = BuildConfig.MUSIC_PROXY_BASE_URL.trim().trimEnd('/').takeIf {
            it.startsWith("https://", ignoreCase = true) && !it.contains("YOUR_", ignoreCase = true)
        }.orEmpty()

    val useBackendProxy: Boolean
        get() = proxyBaseUrl.isNotBlank()

    val apiBaseUrl: String
        get() = if (useBackendProxy) proxyBaseUrl else DIRECT_API_BASE_URL

    val clientId: String
        get() = BuildConfig.SPOTIFY_CLIENT_ID.trim().takeUnless {
            it.isBlank() || it.startsWith("YOUR_", ignoreCase = true)
        }.orEmpty()

    val clientSecret: String
        get() = BuildConfig.SPOTIFY_CLIENT_SECRET.trim().takeUnless {
            it.isBlank() || it.startsWith("YOUR_", ignoreCase = true)
        }.orEmpty()

    val hasConfiguredCredentials: Boolean
        get() = useBackendProxy || (clientId.isNotBlank() && clientSecret.isNotBlank())
}
