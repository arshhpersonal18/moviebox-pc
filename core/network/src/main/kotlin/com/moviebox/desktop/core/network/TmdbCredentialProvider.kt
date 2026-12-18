package com.moviebox.desktop.core.network

/**
 * Resolves TMDB API credentials from environment variables, JVM properties,
 * or user-configured local settings. No API secrets are committed to Git.
 *
 * Note: Any credential bundled inside a distributed desktop binary cannot be
 * treated as private; for production distribution, prefer a proxy or per-user key.
 */
class TmdbCredentialProvider(
    private val persistedKeyProvider: () -> String? = { null }
) {
    fun apiKey(): String {
        val envKey = System.getenv("TMDB_API_KEY")?.trim()?.takeIf { it.isNotEmpty() }
        if (envKey != null) return envKey

        val propKey = System.getProperty("tmdb.apiKey")?.trim()?.takeIf { it.isNotEmpty() }
        if (propKey != null) return propKey

        return persistedKeyProvider()?.trim().orEmpty()
    }

    fun hasKey(): Boolean = apiKey().isNotBlank()
}
