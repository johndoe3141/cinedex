package io.github.johndoe3141.cinedex.data

import io.github.johndoe3141.cinedex.BuildConfig

/**
 * Central configuration for TMDB API endpoints, image URLs, auth deep links, and licensing guardrails.
 *
 * Supports two modes (configured via git-ignored local.properties):
 * 1. Proxy mode (recommended for public releases): Set TMDB_PROXY_BASE_URL (e.g., https://cinedex-api.yourdomain.com)
 *    and omit TMDB_READ_ACCESS_TOKEN so your API token never ships inside the APK.
 * 2. Direct dev mode: Set TMDB_READ_ACCESS_TOKEN directly for local testing.
 */
object TmdbConfig {
    private const val DIRECT_V3_BASE_URL = "https://api.themoviedb.org/3/"
    private const val DIRECT_V4_BASE_URL = "https://api.themoviedb.org/4/"

    // Base URL for TMDB posters, backdrops, stills, logos, and profile headshots (public CDN).
    const val IMAGE_BASE_URL = "https://image.tmdb.org/t/p/"

    // Must match the intent-filter registered in AndroidManifest.xml.
    const val AUTH_REDIRECT_URI = "cinedex://auth/callback"

    // TMDB Terms of Use require that cached TMDB data not be stored longer than 6 months.
    const val MAX_CACHE_AGE_DAYS = 180

    val proxyBaseUrl: String
        get() = BuildConfig.TMDB_PROXY_BASE_URL.trim().trimEnd('/')

    val isUsingProxy: Boolean
        get() = proxyBaseUrl.isNotBlank()

    val v3BaseUrl: String
        get() = if (isUsingProxy) "$proxyBaseUrl/3/" else DIRECT_V3_BASE_URL

    val v4BaseUrl: String
        get() = if (isUsingProxy) "$proxyBaseUrl/4/" else DIRECT_V4_BASE_URL

    val readAccessToken: String
        get() = BuildConfig.TMDB_READ_ACCESS_TOKEN

    /** True whenever either a proxy URL or a direct Read Access Token is configured. */
    val hasApiTokenConfigured: Boolean
        get() = isUsingProxy || readAccessToken.isNotBlank()

    fun posterUrl(path: String?, size: String = "w342"): String? =
        path?.takeIf { it.isNotBlank() }?.let { "$IMAGE_BASE_URL$size$it" }

    fun backdropUrl(path: String?, size: String = "w780"): String? =
        path?.takeIf { it.isNotBlank() }?.let { "$IMAGE_BASE_URL$size$it" }

    fun profileUrl(path: String?, size: String = "w185"): String? =
        path?.takeIf { it.isNotBlank() }?.let { "$IMAGE_BASE_URL$size$it" }

    fun stillUrl(path: String?, size: String = "w300"): String? =
        path?.takeIf { it.isNotBlank() }?.let { "$IMAGE_BASE_URL$size$it" }

    fun logoUrl(path: String?, size: String = "w92"): String? =
        path?.takeIf { it.isNotBlank() }?.let { "$IMAGE_BASE_URL$size$it" }

    /**
     * Resolves TMDB review author avatar paths.
     * TMDB occasionally prefixes external Gravatar URLs with a leading slash (e.g. "/https://...").
     */
    fun avatarUrl(path: String?): String? {
        val trimmed = path?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return when {
            trimmed.startsWith("/https://") || trimmed.startsWith("/http://") -> trimmed.removePrefix("/")
            trimmed.startsWith("https://") || trimmed.startsWith("http://") -> trimmed
            else -> "${IMAGE_BASE_URL}w185$trimmed"
        }
    }

    fun tmdbDiscussUrl(id: Int, isMovie: Boolean): String =
        "https://www.themoviedb.org/${if (isMovie) "movie" else "tv"}/$id/discuss"

    fun tmdbReviewsUrl(id: Int, isMovie: Boolean): String =
        "https://www.themoviedb.org/${if (isMovie) "movie" else "tv"}/$id/reviews"
}
