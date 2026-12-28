package io.github.johndoe3141.cinedex.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Declarative HTTP interface for TMDB v4 endpoints (User Authentication & Custom Lists).
 *
 * Auth header rule in TMDB v4:
 * - Auth endpoints (`/4/auth/request_token`, `/4/auth/access_token`) use the APP's Read Access Token (attached automatically by OkHttp).
 * - Account & List endpoints use the USER's access_token passed via @Header("Authorization").
 */
interface TmdbV4ApiService {

    // --- Authentication ---

    @POST("auth/request_token")
    suspend fun createRequestToken(
        @Body body: TmdbRequestTokenBodyDto
    ): TmdbRequestTokenResponseDto

    @POST("auth/access_token")
    suspend fun createAccessToken(
        @Body body: TmdbAccessTokenBodyDto
    ): TmdbAccessTokenResponseDto

    // Retrofit requires @HTTP(..., hasBody = true) for DELETE requests that carry a JSON body.
    @HTTP(method = "DELETE", path = "auth/access_token", hasBody = true)
    suspend fun deleteAccessToken(
        @Body body: TmdbRevokeTokenBodyDto
    ): TmdbRequestTokenResponseDto

    // --- Custom Lists ---

    @GET("account/{accountId}/lists")
    suspend fun getAccountLists(
        @Header("Authorization") userBearerHeader: String,
        @Path("accountId") accountId: String,
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbV4ListDto>

    @GET("list/{listId}")
    suspend fun getListDetail(
        @Header("Authorization") userBearerHeader: String,
        @Path("listId") listId: Int,
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbV4ListDetailDto

    @POST("list")
    suspend fun createList(
        @Header("Authorization") userBearerHeader: String,
        @Body body: TmdbCreateListBodyDto
    ): TmdbCreateListResponseDto

    @PUT("list/{listId}")
    suspend fun updateList(
        @Header("Authorization") userBearerHeader: String,
        @Path("listId") listId: Int,
        @Body body: TmdbUpdateListBodyDto
    ): TmdbV4StatusResponseDto

    @DELETE("list/{listId}")
    suspend fun deleteList(
        @Header("Authorization") userBearerHeader: String,
        @Path("listId") listId: Int
    ): TmdbV4StatusResponseDto

    @POST("list/{listId}/items")
    suspend fun addItemsToList(
        @Header("Authorization") userBearerHeader: String,
        @Path("listId") listId: Int,
        @Body body: TmdbListItemsBodyDto
    ): TmdbV4StatusResponseDto

    @HTTP(method = "DELETE", path = "list/{listId}/items", hasBody = true)
    suspend fun removeItemsFromList(
        @Header("Authorization") userBearerHeader: String,
        @Path("listId") listId: Int,
        @Body body: TmdbListItemsBodyDto
    ): TmdbV4StatusResponseDto

    // --- Personalized Account Recommendations (based on user's Favorites & Ratings) ---

    @GET("account/{accountId}/movie/recommendations")
    suspend fun getRecommendedMovies(
        @Header("Authorization") userBearerHeader: String,
        @Path("accountId") accountId: String,
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>

    @GET("account/{accountId}/tv/recommendations")
    suspend fun getRecommendedTv(
        @Header("Authorization") userBearerHeader: String,
        @Path("accountId") accountId: String,
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbPagedResponseDto<TmdbSearchResultDto>
}
