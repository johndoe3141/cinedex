package io.github.johndoe3141.cinedex.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Raw JSON Data Transfer Objects (DTOs) matching TMDB's v3 HTTP responses.
 *
 * Think of @Serializable like Rust's #[derive(Deserialize)] from serde,
 * and @SerialName("poster_path") like #[serde(rename = "poster_path")].
 */

@Serializable
data class TmdbPagedResponseDto<T>(
    val page: Int = 1,
    val results: List<T> = emptyList(),
    @SerialName("total_pages") val totalPages: Int = 1,
    @SerialName("total_results") val totalResults: Int = 0
)

@Serializable
data class TmdbSearchResultDto(
    val id: Int,
    val adult: Boolean = false,
    @SerialName("media_type") val mediaType: String? = null,
    val title: String? = null,
    val name: String? = null,
    val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("profile_path") val profilePath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    val rating: Double? = null,
    @SerialName("known_for_department") val knownForDepartment: String? = null,
    @SerialName("known_for") val knownFor: List<TmdbKnownForDto> = emptyList()
)

@Serializable
data class TmdbKnownForDto(
    val adult: Boolean = false,
    val title: String? = null,
    val name: String? = null,
    @SerialName("vote_count") val voteCount: Int = 0
)

@Serializable
data class TmdbGenreDto(
    val id: Int,
    val name: String
)

@Serializable
data class TmdbMovieDetailDto(
    val id: Int,
    val title: String,
    val tagline: String? = null,
    val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    val runtime: Int? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    val status: String? = null,
    val genres: List<TmdbGenreDto> = emptyList(),
    val credits: TmdbCreditsDto? = null,
    @SerialName("watch/providers") val watchProviders: TmdbWatchProvidersResponseDto? = null,
    val reviews: TmdbPagedResponseDto<TmdbReviewDto>? = null,
    val recommendations: TmdbPagedResponseDto<TmdbSearchResultDto>? = null,
    val videos: TmdbVideosResponseDto? = null,
    @SerialName("release_dates") val releaseDates: TmdbMovieReleaseDatesResponseDto? = null,
    @SerialName("belongs_to_collection") val belongsToCollection: TmdbCollectionSummaryDto? = null
)

@Serializable
data class TmdbTvDetailDto(
    val id: Int,
    val name: String,
    val tagline: String? = null,
    val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("last_air_date") val lastAirDate: String? = null,
    @SerialName("number_of_seasons") val numberOfSeasons: Int? = null,
    @SerialName("number_of_episodes") val numberOfEpisodes: Int? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    val status: String? = null,
    val genres: List<TmdbGenreDto> = emptyList(),
    @SerialName("created_by") val createdBy: List<TmdbCreatorDto> = emptyList(),
    val seasons: List<TmdbSeasonSummaryDto> = emptyList(),
    @SerialName("aggregate_credits") val aggregateCredits: TmdbAggregateCreditsDto? = null,
    @SerialName("watch/providers") val watchProviders: TmdbWatchProvidersResponseDto? = null,
    val reviews: TmdbPagedResponseDto<TmdbReviewDto>? = null,
    val recommendations: TmdbPagedResponseDto<TmdbSearchResultDto>? = null,
    val videos: TmdbVideosResponseDto? = null,
    @SerialName("content_ratings") val contentRatings: TmdbTvContentRatingsResponseDto? = null
)

@Serializable
data class TmdbSeasonSummaryDto(
    val id: Int = 0,
    @SerialName("season_number") val seasonNumber: Int = 0,
    val name: String = "",
    @SerialName("episode_count") val episodeCount: Int = 0,
    @SerialName("air_date") val airDate: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    val overview: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null
)

@Serializable
data class TmdbSeasonDetailDto(
    val id: Int = 0,
    @SerialName("season_number") val seasonNumber: Int = 0,
    val name: String = "",
    val overview: String? = null,
    @SerialName("air_date") val airDate: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    val episodes: List<TmdbEpisodeDto> = emptyList()
)

@Serializable
data class TmdbEpisodeDto(
    val id: Int = 0,
    @SerialName("episode_number") val episodeNumber: Int = 0,
    val name: String = "",
    val overview: String? = null,
    @SerialName("air_date") val airDate: String? = null,
    val runtime: Int? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("still_path") val stillPath: String? = null,
    @SerialName("guest_stars") val guestStars: List<TmdbCastDto> = emptyList()
)

@Serializable
data class TmdbEpisodeDetailDto(
    val id: Int = 0,
    @SerialName("season_number") val seasonNumber: Int = 0,
    @SerialName("episode_number") val episodeNumber: Int = 0,
    val name: String = "",
    val overview: String? = null,
    @SerialName("air_date") val airDate: String? = null,
    val runtime: Int? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    @SerialName("still_path") val stillPath: String? = null,
    val crew: List<TmdbCrewDto> = emptyList(),
    @SerialName("guest_stars") val guestStars: List<TmdbCastDto> = emptyList(),
    val credits: TmdbEpisodeCreditsDto? = null
)

@Serializable
data class TmdbEpisodeCreditsDto(
    val cast: List<TmdbCastDto> = emptyList(),
    val crew: List<TmdbCrewDto> = emptyList(),
    @SerialName("guest_stars") val guestStars: List<TmdbCastDto> = emptyList()
)

@Serializable
data class TmdbCreatorDto(
    val id: Int,
    val name: String,
    @SerialName("profile_path") val profilePath: String? = null
)

@Serializable
data class TmdbCreditsDto(
    val cast: List<TmdbCastDto> = emptyList(),
    val crew: List<TmdbCrewDto> = emptyList()
)

@Serializable
data class TmdbCastDto(
    val id: Int,
    val name: String,
    val character: String? = null,
    @SerialName("profile_path") val profilePath: String? = null,
    val order: Int = Int.MAX_VALUE
)

@Serializable
data class TmdbCrewDto(
    val id: Int,
    val name: String,
    val job: String? = null,
    val department: String? = null,
    @SerialName("profile_path") val profilePath: String? = null
)

/**
 * TV shows use aggregate_credits so we get cast and crew across ALL seasons,
 * not just the most recent season.
 */
@Serializable
data class TmdbAggregateCreditsDto(
    val cast: List<TmdbAggregateCastDto> = emptyList(),
    val crew: List<TmdbAggregateCrewDto> = emptyList()
)

@Serializable
data class TmdbAggregateCastDto(
    val id: Int,
    val name: String,
    @SerialName("profile_path") val profilePath: String? = null,
    val roles: List<TmdbAggregateRoleDto> = emptyList(),
    @SerialName("total_episode_count") val totalEpisodeCount: Int = 0,
    val order: Int = Int.MAX_VALUE
)

@Serializable
data class TmdbAggregateRoleDto(
    val character: String? = null,
    @SerialName("episode_count") val episodeCount: Int = 0
)

@Serializable
data class TmdbAggregateCrewDto(
    val id: Int,
    val name: String,
    val department: String? = null,
    @SerialName("profile_path") val profilePath: String? = null,
    val jobs: List<TmdbAggregateJobDto> = emptyList(),
    @SerialName("total_episode_count") val totalEpisodeCount: Int = 0
)

@Serializable
data class TmdbAggregateJobDto(
    val job: String? = null,
    @SerialName("episode_count") val episodeCount: Int = 0
)

@Serializable
data class TmdbPersonDetailDto(
    val id: Int,
    val name: String,
    @SerialName("known_for_department") val knownForDepartment: String? = null,
    val birthday: String? = null,
    val deathday: String? = null,
    @SerialName("place_of_birth") val placeOfBirth: String? = null,
    val biography: String? = null,
    @SerialName("profile_path") val profilePath: String? = null,
    @SerialName("combined_credits") val combinedCredits: TmdbCombinedCreditsDto? = null
)

@Serializable
data class TmdbCombinedCreditsDto(
    val cast: List<TmdbPersonCreditDto> = emptyList(),
    val crew: List<TmdbPersonCreditDto> = emptyList()
)

@Serializable
data class TmdbPersonCreditDto(
    val id: Int,
    val adult: Boolean = false,
    @SerialName("media_type") val mediaType: String? = null,
    val title: String? = null,
    val name: String? = null,
    val character: String? = null,
    val job: String? = null,
    val department: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("episode_count") val episodeCount: Int? = null,
    val popularity: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0
)

// --- TMDB Reviews & Rated Episodes DTOs ---

@Serializable
data class TmdbReviewDto(
    val id: String,
    val author: String = "",
    @SerialName("author_details") val authorDetails: TmdbReviewAuthorDetailsDto? = null,
    val content: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    val url: String? = null
)

@Serializable
data class TmdbReviewAuthorDetailsDto(
    val name: String? = null,
    val username: String? = null,
    @SerialName("avatar_path") val avatarPath: String? = null,
    val rating: Double? = null
)

@Serializable
data class TmdbRatedEpisodeDto(
    val id: Int,
    @SerialName("show_id") val showId: Int,
    @SerialName("season_number") val seasonNumber: Int = 0,
    @SerialName("episode_number") val episodeNumber: Int = 0,
    val name: String = "",
    val overview: String? = null,
    @SerialName("air_date") val airDate: String? = null,
    @SerialName("still_path") val stillPath: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    val rating: Double = 0.0
)

// --- TMDB Videos (Trailers), Certifications & Movie Collections DTOs ---

@Serializable
data class TmdbVideosResponseDto(
    val results: List<TmdbVideoDto> = emptyList()
)

@Serializable
data class TmdbVideoDto(
    val id: String = "",
    val key: String = "",
    val name: String = "",
    val site: String = "",
    val type: String = "",
    val official: Boolean = false
)

@Serializable
data class TmdbMovieReleaseDatesResponseDto(
    val results: List<TmdbCountryReleaseDatesDto> = emptyList()
)

@Serializable
data class TmdbCountryReleaseDatesDto(
    @SerialName("iso_3166_1") val iso31661: String = "",
    @SerialName("release_dates") val releaseDates: List<TmdbReleaseDateEntryDto> = emptyList()
)

@Serializable
data class TmdbReleaseDateEntryDto(
    val certification: String = "",
    val type: Int = 0
)

@Serializable
data class TmdbTvContentRatingsResponseDto(
    val results: List<TmdbTvContentRatingDto> = emptyList()
)

@Serializable
data class TmdbTvContentRatingDto(
    @SerialName("iso_3166_1") val iso31661: String = "",
    val rating: String = ""
)

@Serializable
data class TmdbCollectionSummaryDto(
    val id: Int,
    val name: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null
)

@Serializable
data class TmdbCollectionDetailDto(
    val id: Int,
    val name: String = "",
    val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    val parts: List<TmdbSearchResultDto> = emptyList()
)

// --- TMDB v4 Auth, Account & Lists DTOs ---

@Serializable
data class TmdbRequestTokenBodyDto(
    @SerialName("redirect_to") val redirectTo: String
)

@Serializable
data class TmdbRequestTokenResponseDto(
    val success: Boolean = false,
    @SerialName("request_token") val requestToken: String? = null,
    @SerialName("status_message") val statusMessage: String? = null
)

@Serializable
data class TmdbAccessTokenBodyDto(
    @SerialName("request_token") val requestToken: String
)

@Serializable
data class TmdbAccessTokenResponseDto(
    val success: Boolean = false,
    @SerialName("access_token") val accessToken: String? = null,
    @SerialName("account_id") val accountId: String? = null,
    @SerialName("status_message") val statusMessage: String? = null
)

@Serializable
data class TmdbRevokeTokenBodyDto(
    @SerialName("access_token") val accessToken: String
)

@Serializable
data class TmdbV3SessionConvertBodyDto(
    @SerialName("access_token") val accessToken: String
)

@Serializable
data class TmdbV3SessionConvertResponseDto(
    val success: Boolean = false,
    @SerialName("session_id") val sessionId: String? = null
)

@Serializable
data class TmdbAccountDetailsDto(
    val id: Int = 0,
    val username: String = "",
    val name: String = ""
)

@Serializable
data class TmdbV4ListDto(
    val id: Int,
    val name: String = "",
    val description: String? = null,
    @SerialName("number_of_items") val numberOfItems: Int = 0,
    // TMDB v4 typically returns 1/0 (int), so JsonPrimitive handles both 1/0 and true/false safely
    @SerialName("public") val publicRaw: JsonPrimitive? = null
) {
    val isPublicFlag: Boolean
        get() = publicRaw?.content == "1" || publicRaw?.content.equals("true", ignoreCase = true)
}

@Serializable
data class TmdbV4ListDetailDto(
    val id: Int,
    val name: String = "",
    val description: String? = null,
    @SerialName("public") val publicRaw: JsonPrimitive? = null,
    @SerialName("total_results") val totalResults: Int = 0,
    val results: List<TmdbSearchResultDto> = emptyList()
) {
    val isPublicFlag: Boolean
        get() = publicRaw?.content == "1" || publicRaw?.content.equals("true", ignoreCase = true)
}

@Serializable
data class TmdbCreateListBodyDto(
    val name: String,
    val description: String,
    @SerialName("iso_639_1") val iso6391: String,
    @SerialName("iso_3166_1") val iso31661: String,
    @SerialName("public") val isPublicInt: Int
)

@Serializable
data class TmdbCreateListResponseDto(
    val success: Boolean = false,
    val id: Int? = null,
    @SerialName("status_message") val statusMessage: String? = null
)

@Serializable
data class TmdbUpdateListBodyDto(
    val name: String,
    val description: String,
    @SerialName("public") val isPublicInt: Int
)

@Serializable
data class TmdbListItemMutationDto(
    @SerialName("media_type") val mediaType: String,
    @SerialName("media_id") val mediaId: Int
)

@Serializable
data class TmdbListItemsBodyDto(
    val items: List<TmdbListItemMutationDto>
)

@Serializable
data class TmdbV4StatusResponseDto(
    val success: Boolean = false,
    @SerialName("status_message") val statusMessage: String? = null
)

// --- TMDB v3 Account States, Watchlist & Rating DTOs ---

@Serializable
data class TmdbAccountStatesDto(
    val id: Int = 0,
    val favorite: Boolean = false,
    val watchlist: Boolean = false,
    // TMDB returns `false` when unrated and `{"value": 8.5}` when rated!
    val rated: JsonElement? = null
) {
    val userRatingValue: Double?
        get() = (rated as? JsonObject)
            ?.get("value")
            ?.jsonPrimitive
            ?.doubleOrNull
            ?.takeIf { it > 0.0 }
}

@Serializable
data class TmdbWatchlistBodyDto(
    @SerialName("media_type") val mediaType: String,
    @SerialName("media_id") val mediaId: Int,
    val watchlist: Boolean
)

@Serializable
data class TmdbFavoriteBodyDto(
    @SerialName("media_type") val mediaType: String,
    @SerialName("media_id") val mediaId: Int,
    val favorite: Boolean
)

@Serializable
data class TmdbRatingBodyDto(
    val value: Double
)

// --- Watch Providers (JustWatch) & Configuration DTOs ---

@Serializable
data class TmdbWatchProvidersResponseDto(
    val results: Map<String, TmdbRegionWatchProvidersDto> = emptyMap()
)

@Serializable
data class TmdbRegionWatchProvidersDto(
    val link: String? = null,
    val flatrate: List<TmdbWatchProviderDto> = emptyList(),
    val rent: List<TmdbWatchProviderDto> = emptyList(),
    val buy: List<TmdbWatchProviderDto> = emptyList()
)

@Serializable
data class TmdbWatchProviderDto(
    @SerialName("provider_id") val providerId: Int,
    @SerialName("provider_name") val providerName: String = "",
    @SerialName("logo_path") val logoPath: String? = null,
    @SerialName("display_priority") val displayPriority: Int = Int.MAX_VALUE
)

@Serializable
data class TmdbCountryDto(
    @SerialName("iso_3166_1") val iso31661: String = "",
    @SerialName("english_name") val englishName: String = "",
    @SerialName("native_name") val nativeName: String = ""
)
