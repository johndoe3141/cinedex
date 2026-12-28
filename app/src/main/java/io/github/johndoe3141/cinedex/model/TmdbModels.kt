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
 * Curated TMDB discovery feeds shown on the Search screen when the search bar is empty.
 */
enum class BrowseFeed {
    TRENDING,
    POPULAR,
    TOP_RATED,
    NOW_PLAYING,
    UPCOMING,
    AIRING_TODAY,
    ON_THE_AIR;

    companion object {
        fun availableFor(filter: SearchFilter): List<BrowseFeed> = when (filter) {
            SearchFilter.ALL -> listOf(TRENDING, POPULAR, TOP_RATED)
            SearchFilter.MOVIES -> listOf(TRENDING, POPULAR, TOP_RATED, NOW_PLAYING, UPCOMING)
            SearchFilter.TV_SHOWS -> listOf(TRENDING, POPULAR, TOP_RATED, AIRING_TODAY, ON_THE_AIR)
            SearchFilter.PEOPLE -> listOf(TRENDING, POPULAR)
        }
    }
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
 * A user review from TMDB (read-only via TMDB API).
 */
data class ReviewItem(
    val id: String,
    val author: String,
    val username: String? = null,
    val avatarUrl: String? = null,
    val rating: Double? = null,
    val content: String,
    val createdDate: String? = null,
    val url: String? = null
)

/**
 * A single page of TMDB reviews for a Movie or TV Show.
 */
data class PagedReviewsResult(
    val page: Int,
    val totalPages: Int,
    val totalResults: Int,
    val items: List<ReviewItem>
) {
    val hasMorePages: Boolean
        get() = page < totalPages
}

/**
 * A YouTube trailer, teaser, or featurette returned by TMDB's videos endpoint.
 */
data class VideoItem(
    val id: String,
    val key: String,
    val name: String,
    val type: String,
    val official: Boolean = false
) {
    val youtubeUrl: String
        get() = "https://www.youtube.com/watch?v=$key"

    val thumbnailUrl: String
        get() = "https://img.youtube.com/vi/$key/hqdefault.jpg"
}

/**
 * Lightweight franchise/collection reference attached to a Movie (e.g., "Dune Collection").
 */
data class CollectionSummary(
    val id: Int,
    val name: String,
    val posterUrl: String? = null,
    val backdropUrl: String? = null
)

/**
 * Full details of a TMDB Movie Collection, including all movies in the franchise.
 */
data class CollectionDetail(
    val id: Int,
    val name: String,
    val overview: String,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val parts: List<SearchResultItem>
)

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
    val certification: String? = null,
    val rating: Double,
    val genres: List<String>,
    val overview: String,
    val cast: List<CreditItem>,
    val crew: List<CreditItem>,
    val seasons: List<SeasonSummary> = emptyList(),
    val watchProviders: WatchProvidersInfo? = null,
    val reviewsPreview: List<ReviewItem> = emptyList(),
    val totalReviewCount: Int = 0,
    val recommendations: List<SearchResultItem> = emptyList(),
    val videos: List<VideoItem> = emptyList(),
    val collection: CollectionSummary? = null,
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
    val isFavorite: Boolean = false,
    val userRating: Double? = null
)

/**
 * Category for items displayed on the signed-in user's Ratings tab.
 */
enum class RatedItemType {
    MOVIE,
    TV,
    EPISODE
}

/**
 * A Movie, TV Show, or TV Episode rated by the signed-in TMDB user.
 */
data class RatedItem(
    val id: Int,
    val type: RatedItemType,
    val title: String,
    val subtitle: String,
    val userRating: Double,
    val tmdbRating: Double? = null,
    val imageUrl: String? = null,
    val tvId: Int? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null
)
