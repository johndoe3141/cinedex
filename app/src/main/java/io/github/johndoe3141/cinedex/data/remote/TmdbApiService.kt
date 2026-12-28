package io.github.johndoe3141.cinedex.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Declarative HTTP interface for TMDB v3 endpoints.
 */
interface TmdbApiService {

    // --- Trending & Curated Browse Feeds (shown when the search bar is empty) ---

    @GET("trending/{mediaType}/week")
    suspend fun getTrending(
        @Path("mediaType") mediaType: String,
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @GET("movie/popular")
    suspend fun getPopularMovies(
        @Query("language") language: String = "en-US",
        @Query("region") region: String? = null,
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @GET("movie/top_rated")
    suspend fun getTopRatedMovies(
        @Query("language") language: String = "en-US",
        @Query("region") region: String? = null,
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @GET("movie/now_playing")
    suspend fun getNowPlayingMovies(
        @Query("language") language: String = "en-US",
        @Query("region") region: String? = null,
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @GET("movie/upcoming")
    suspend fun getUpcomingMovies(
        @Query("language") language: String = "en-US",
        @Query("region") region: String? = null,
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @GET("tv/popular")
    suspend fun getPopularTv(
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @GET("tv/top_rated")
    suspend fun getTopRatedTv(
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @GET("tv/airing_today")
    suspend fun getAiringTodayTv(
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @GET("tv/on_the_air")
    suspend fun getOnTheAirTv(
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @GET("person/popular")
    suspend fun getPopularPeople(
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    // --- Search ---

    @GET("search/multi")
    suspend fun searchMulti(
        @Query("query") query: String,
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @GET("search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("language") language: String = "en-US",
        @Query("region") region: String? = null,
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @GET("search/tv")
    suspend fun searchTv(
        @Query("query") query: String,
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @GET("search/person")
    suspend fun searchPeople(
        @Query("query") query: String,
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    // --- Details ---

    @GET("movie/{movieId}")
    suspend fun getMovieDetail(
        @Path("movieId") movieId: Int,
        @Query("append_to_response") appendToResponse: String = "credits,watch/providers,reviews,recommendations,videos,release_dates",
        @Query("include_video_language") includeVideoLanguage: String = "en,null",
        @Query("language") language: String = "en-US"
    ): TmdbMovieDetailDto

    // Uses aggregate_credits so multi-season TV shows include full cast & crew across every season
    @GET("tv/{tvId}")
    suspend fun getTvDetail(
        @Path("tvId") tvId: Int,
        @Query("append_to_response") appendToResponse: String = "aggregate_credits,watch/providers,reviews,recommendations,videos,content_ratings",
        @Query("include_video_language") includeVideoLanguage: String = "en,null",
        @Query("language") language: String = "en-US"
    ): TmdbTvDetailDto

    @GET("collection/{collectionId}")
    suspend fun getCollectionDetail(
        @Path("collectionId") collectionId: Int,
        @Query("language") language: String = "en-US"
    ): TmdbCollectionDetailDto

    @GET("movie/{movieId}/reviews")
    suspend fun getMovieReviews(
        @Path("movieId") movieId: Int,
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbReviewDto>

    @GET("tv/{tvId}/reviews")
    suspend fun getTvReviews(
        @Path("tvId") tvId: Int,
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbReviewDto>

    @GET("tv/{tvId}/season/{seasonNumber}")
    suspend fun getSeasonDetail(
        @Path("tvId") tvId: Int,
        @Path("seasonNumber") seasonNumber: Int,
        @Query("language") language: String = "en-US"
    ): TmdbSeasonDetailDto

    @GET("tv/{tvId}/season/{seasonNumber}/episode/{episodeNumber}")
    suspend fun getEpisodeDetail(
        @Path("tvId") tvId: Int,
        @Path("seasonNumber") seasonNumber: Int,
        @Path("episodeNumber") episodeNumber: Int,
        @Query("append_to_response") appendToResponse: String = "credits",
        @Query("language") language: String = "en-US"
    ): TmdbEpisodeDetailDto

    @GET("person/{personId}")
    suspend fun getPersonDetail(
        @Path("personId") personId: Int,
        @Query("append_to_response") appendToResponse: String = "combined_credits",
        @Query("language") language: String = "en-US"
    ): TmdbPersonDetailDto

    // --- Account Helpers (converting a v4 user token into v3 session to read @username) ---

    @POST("authentication/session/convert/4")
    suspend fun convertV4AccessToken(
        @Body body: TmdbV3SessionConvertBodyDto
    ): TmdbV3SessionConvertResponseDto

    @GET("account")
    suspend fun getAccountDetails(
        @Query("session_id") sessionId: String
    ): TmdbAccountDetailsDto

    // --- Watchlist & Account States (v3 user session, no-cache so mutations reflect immediately) ---

    @Headers("Cache-Control: no-cache")
    @GET("account/{accountId}/watchlist/movies")
    suspend fun getWatchlistMovies(
        @Path("accountId") accountId: Int,
        @Query("session_id") sessionId: String,
        @Query("language") language: String = "en-US",
        @Query("sort_by") sortBy: String = "created_at.desc",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @Headers("Cache-Control: no-cache")
    @GET("account/{accountId}/watchlist/tv")
    suspend fun getWatchlistTv(
        @Path("accountId") accountId: Int,
        @Query("session_id") sessionId: String,
        @Query("language") language: String = "en-US",
        @Query("sort_by") sortBy: String = "created_at.desc",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @Headers("Cache-Control: no-cache")
    @GET("account/{accountId}/favorite/movies")
    suspend fun getFavoriteMovies(
        @Path("accountId") accountId: Int,
        @Query("session_id") sessionId: String,
        @Query("language") language: String = "en-US",
        @Query("sort_by") sortBy: String = "created_at.desc",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @Headers("Cache-Control: no-cache")
    @GET("account/{accountId}/favorite/tv")
    suspend fun getFavoriteTv(
        @Path("accountId") accountId: Int,
        @Query("session_id") sessionId: String,
        @Query("language") language: String = "en-US",
        @Query("sort_by") sortBy: String = "created_at.desc",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @Headers("Cache-Control: no-cache")
    @GET("account/{accountId}/rated/movies")
    suspend fun getRatedMovies(
        @Path("accountId") accountId: Int,
        @Query("session_id") sessionId: String,
        @Query("language") language: String = "en-US",
        @Query("sort_by") sortBy: String = "created_at.desc",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @Headers("Cache-Control: no-cache")
    @GET("account/{accountId}/rated/tv")
    suspend fun getRatedTv(
        @Path("accountId") accountId: Int,
        @Query("session_id") sessionId: String,
        @Query("language") language: String = "en-US",
        @Query("sort_by") sortBy: String = "created_at.desc",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @Headers("Cache-Control: no-cache")
    @GET("account/{accountId}/rated/tv/episodes")
    suspend fun getRatedEpisodes(
        @Path("accountId") accountId: Int,
        @Query("session_id") sessionId: String,
        @Query("language") language: String = "en-US",
        @Query("sort_by") sortBy: String = "created_at.desc",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbRatedEpisodeDto>

    @Headers("Cache-Control: no-cache")
    @GET("movie/{movieId}/account_states")
    suspend fun getMovieAccountStates(
        @Path("movieId") movieId: Int,
        @Query("session_id") sessionId: String
    ): TmdbAccountStatesDto

    @Headers("Cache-Control: no-cache")
    @GET("tv/{tvId}/account_states")
    suspend fun getTvAccountStates(
        @Path("tvId") tvId: Int,
        @Query("session_id") sessionId: String
    ): TmdbAccountStatesDto

    @Headers("Cache-Control: no-cache")
    @GET("tv/{tvId}/season/{seasonNumber}/episode/{episodeNumber}/account_states")
    suspend fun getEpisodeAccountStates(
        @Path("tvId") tvId: Int,
        @Path("seasonNumber") seasonNumber: Int,
        @Path("episodeNumber") episodeNumber: Int,
        @Query("session_id") sessionId: String
    ): TmdbAccountStatesDto

    @POST("account/{accountId}/watchlist")
    suspend fun setWatchlistStatus(
        @Path("accountId") accountId: Int,
        @Query("session_id") sessionId: String,
        @Body body: TmdbWatchlistBodyDto
    ): TmdbV4StatusResponseDto

    @POST("account/{accountId}/favorite")
    suspend fun setFavoriteStatus(
        @Path("accountId") accountId: Int,
        @Query("session_id") sessionId: String,
        @Body body: TmdbFavoriteBodyDto
    ): TmdbV4StatusResponseDto

    // --- Ratings (Movies, TV Shows, and Episodes) ---

    @POST("movie/{movieId}/rating")
    suspend fun rateMovie(
        @Path("movieId") movieId: Int,
        @Query("session_id") sessionId: String,
        @Body body: TmdbRatingBodyDto
    ): TmdbV4StatusResponseDto

    @DELETE("movie/{movieId}/rating")
    suspend fun deleteMovieRating(
        @Path("movieId") movieId: Int,
        @Query("session_id") sessionId: String
    ): TmdbV4StatusResponseDto

    @POST("tv/{tvId}/rating")
    suspend fun rateTv(
        @Path("tvId") tvId: Int,
        @Query("session_id") sessionId: String,
        @Body body: TmdbRatingBodyDto
    ): TmdbV4StatusResponseDto

    @DELETE("tv/{tvId}/rating")
    suspend fun deleteTvRating(
        @Path("tvId") tvId: Int,
        @Query("session_id") sessionId: String
    ): TmdbV4StatusResponseDto

    @POST("tv/{tvId}/season/{seasonNumber}/episode/{episodeNumber}/rating")
    suspend fun rateEpisode(
        @Path("tvId") tvId: Int,
        @Path("seasonNumber") seasonNumber: Int,
        @Path("episodeNumber") episodeNumber: Int,
        @Query("session_id") sessionId: String,
        @Body body: TmdbRatingBodyDto
    ): TmdbV4StatusResponseDto

    @DELETE("tv/{tvId}/season/{seasonNumber}/episode/{episodeNumber}/rating")
    suspend fun deleteEpisodeRating(
        @Path("tvId") tvId: Int,
        @Path("seasonNumber") seasonNumber: Int,
        @Path("episodeNumber") episodeNumber: Int,
        @Query("session_id") sessionId: String
    ): TmdbV4StatusResponseDto

    // --- Configuration (full official TMDB translation languages & countries) ---

    @GET("configuration/primary_translations")
    suspend fun getPrimaryTranslations(): List<String>

    @GET("configuration/countries")
    suspend fun getCountries(
        @Query("language") language: String = "en-US"
    ): List<TmdbCountryDto>
}
