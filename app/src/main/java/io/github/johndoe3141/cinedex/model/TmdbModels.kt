package io.github.johndoe3141.cinedex.model

/**
 * The three primary entity types supported by TMDB's multi-search API.
 */
enum class MediaType(val label: String) {
    MOVIE("Movie"),
    TV("TV Show"),
    PERSON("Person")
}

/**
 * Filter chips shown on the Search screen.
 */
enum class SearchFilter(val label: String) {
    ALL("All"),
    MOVIES("Movies"),
    TV_SHOWS("TV Shows"),
    PEOPLE("People")
}

/**
 * A lightweight summary item returned by search or trending (movies, TV shows, or people).
 */
data class SearchResultItem(
    val id: Int,
    val mediaType: MediaType,
    val title: String,
    val subtitle: String,
    val rating: Double? = null,
    val overview: String = "",
    val imageUrl: String? = null
)

/**
 * Summary of a single TV season shown on TitleDetailScreen.
 */
data class SeasonSummary(
    val id: Int,
    val seasonNumber: Int,
    val name: String,
    val episodeCount: Int,
    val airYear: String?,
    val posterUrl: String? = null,
    val overview: String = "",
    val rating: Double? = null
)

/**
 * Full details for a single TV season, including its full episode list.
 */
data class SeasonDetail(
    val id: Int,
    val seasonNumber: Int,
    val name: String,
    val overview: String,
    val airDate: String?,
    val posterUrl: String? = null,
    val episodes: List<EpisodeItem>
)

/**
 * A single episode summary inside a TV season list.
 */
data class EpisodeItem(
    val id: Int,
    val episodeNumber: Int,
    val name: String,
    val overview: String,
    val airDate: String?,
    val runtimeMinutes: Int?,
    val rating: Double?,
    val stillUrl: String? = null,
    val guestStars: List<CreditItem> = emptyList()
)

/**
 * Full details for a single TV episode, displayed on EpisodeDetailScreen.
 */
data class EpisodeDetail(
    val id: Int,
    val tvId: Int,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val name: String,
    val overview: String,
    val airDate: String?,
    val runtimeMinutes: Int?,
    val rating: Double,
    val voteCount: Int,
    val stillUrl: String? = null,
    val cast: List<CreditItem>,
    val crew: List<CreditItem>
)

/**
 * A single page of search or trending results with pagination metadata.
 */
data class PagedSearchResult(
    val page: Int,
    val totalPages: Int,
    val items: List<SearchResultItem>
) {
    val hasMorePages: Boolean
        get() = page < totalPages
}

/**
 * A streaming, rental, or purchase provider (e.g. Netflix, Apple TV, Prime Video).
 */
data class WatchProviderItem(
    val id: Int,
    val name: String,
    val logoUrl: String?
)

/**
 * Region-specific streaming availability powered by TMDB / JustWatch.
 */
data class WatchProvidersInfo(
    val regionCode: String,
    val justWatchLink: String?,
    val stream: List<WatchProviderItem> = emptyList(),
    val rent: List<WatchProviderItem> = emptyList(),
    val buy: List<WatchProviderItem> = emptyList()
) {
    val hasAnyProviders: Boolean
        get() = stream.isNotEmpty() || rent.isNotEmpty() || buy.isNotEmpty()
}

/**
 * Full details for a Movie or TV Show, displayed on TitleDetailScreen.
 */
data class TitleDetail(
    val id: Int,
    val mediaType: MediaType,
    val title: String,
    val tagline: String,
    val releaseYear: String,
    val runtimeOrSeasons: String,
    val rating: Double,
    val genres: List<String>,
    val overview: String,
    val cast: List<CreditItem>,
    val crew: List<CreditItem>,
    val seasons: List<SeasonSummary> = emptyList(),
    val watchProviders: WatchProvidersInfo? = null,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val voteCount: Int = 0,
    val status: String = ""
)

/**
 * Full cast and crew payload for a Movie or TV Show, displayed on FullCreditsScreen.
 */
data class TitleCredits(
    val title: String,
    val cast: List<CreditItem>,
    val crew: List<CreditItem>
)

/**
 * Full details for a cast or crew member, displayed on PersonDetailScreen and PersonCreditsScreen.
 */
data class PersonDetail(
    val id: Int,
    val name: String,
    val knownForDepartment: String,
    val birthday: String,
    val placeOfBirth: String,
    val biography: String,
    val knownForCredits: List<CreditItem>,
    val allCastCredits: List<CreditItem> = emptyList(),
    val allCrewCredits: List<CreditItem> = emptyList(),
    val profileUrl: String? = null,
    val deathday: String? = null
)

/**
 * A single credit row (either a person's role in a title, or a title in a person's filmography).
 */
data class CreditItem(
    val id: Int,
    val mediaType: MediaType,
    val name: String,
    val role: String,
    val department: String? = null,
    val imageUrl: String? = null,
    val year: String? = null,
    val episodeCount: Int? = null
)

/**
 * A custom list owned by a signed-in TMDB user (TMDB v4 Lists API).
 */
data class UserList(
    val id: Int,
    val name: String,
    val description: String,
    val itemCount: Int,
    val isPublic: Boolean
)

/**
 * Full details of a custom TMDB v4 list, including the movies & TV shows inside it.
 */
data class UserListDetail(
    val id: Int,
    val name: String,
    val description: String,
    val isPublic: Boolean,
    val totalItems: Int,
    val items: List<SearchResultItem>
)

/**
 * Represents whether the user has linked their TMDB account yet.
 */
sealed interface AuthState {
    data object SignedOut : AuthState
    data class SignedIn(
        val username: String,
        val accountId: String
    ) : AuthState
}

/**
 * Signed-in user's personal state for a Movie, TV Show, or Episode
 * (whether it's on their TMDB Watchlist and their personal 0.5–10.0 rating, if any).
 */
data class MediaAccountState(
    val isInWatchlist: Boolean = false,
    val userRating: Double? = null
)
