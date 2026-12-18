package com.moviebox.desktop.core.network

/**
 * Resolves TMDB API credentials from environment variables, JVM properties,
 * an optional test override, or the application's bundled default key.
 *
 * The desktop app ships with a working catalog key so browsing works out of the box.
 * Note: Any credential bundled inside a distributed desktop binary cannot be
 * treated as private; for production distribution, prefer a proxy or per-user key.
 */
class TmdbCredentialProvider(
    private val overrideKeyProvider: () -> String? = { null }
) {
    fun apiKey(): String {
        val envKey = System.getenv("TMDB_API_KEY")?.trim()?.takeIf { it.isNotEmpty() }
        if (envKey != null) return envKey

        val propKey = System.getProperty("tmdb.apiKey")?.trim()?.takeIf { it.isNotEmpty() }
        if (propKey != null) return propKey

        val overrideKey = overrideKeyProvider()?.trim()?.takeIf { it.isNotEmpty() }
        if (overrideKey != null) return overrideKey

        return DEFAULT_API_KEY
    }

    fun hasKey(): Boolean = apiKey().isNotBlank()

    companion object {
        const val DEFAULT_API_KEY = "fdd170c9d7c8db200710d267d83d1100"
    }
}
