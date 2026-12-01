package com.speedrunmobile.core.network

import com.speedrunmobile.core.network.dto.CategoryDto
import com.speedrunmobile.core.network.dto.DataEnvelope
import com.speedrunmobile.core.network.dto.GameDto
import com.speedrunmobile.core.network.dto.LeaderboardDto
import com.speedrunmobile.core.network.dto.NotificationDto
import com.speedrunmobile.core.network.dto.PagedEnvelope
import com.speedrunmobile.core.network.dto.PersonalBestDto
import com.speedrunmobile.core.network.dto.PlatformDto
import com.speedrunmobile.core.network.dto.RegionDto
import com.speedrunmobile.core.network.dto.RunDto
import com.speedrunmobile.core.network.dto.RunStatusUpdateDto
import com.speedrunmobile.core.network.dto.SeriesDto
import com.speedrunmobile.core.network.dto.UserDto
import com.speedrunmobile.core.network.dto.VariableDto
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap

/**
 * speedrun.com REST API v1 — only documented, read endpoints are declared here.
 * Base URL: https://www.speedrun.com/api/v1/
 */
interface SpeedrunApi {

    @GET("games")
    suspend fun games(@QueryMap params: Map<String, String>): PagedEnvelope<GameDto>

    @GET("games/{id}")
    suspend fun game(@Path("id") id: String, @Query("embed") embed: String? = null): DataEnvelope<GameDto>

    @GET("games/{id}/records")
    suspend fun gameRecords(@Path("id") id: String, @QueryMap params: Map<String, String>): PagedEnvelope<LeaderboardDto>

    @GET("categories/{id}")
    suspend fun category(@Path("id") id: String, @Query("embed") embed: String? = null): DataEnvelope<CategoryDto>

    @GET("categories/{id}/variables")
    suspend fun categoryVariables(@Path("id") id: String): DataEnvelope<List<VariableDto>>

    @GET("categories/{id}/records")
    suspend fun categoryRecords(@Path("id") id: String, @QueryMap params: Map<String, String>): PagedEnvelope<LeaderboardDto>

    @GET("leaderboards/{game}/category/{category}")
    suspend fun fullGameLeaderboard(
        @Path("game") game: String,
        @Path("category") category: String,
        @QueryMap params: Map<String, String>,
    ): DataEnvelope<LeaderboardDto>

    @GET("leaderboards/{game}/level/{level}/{category}")
    suspend fun levelLeaderboard(
        @Path("game") game: String,
        @Path("level") level: String,
        @Path("category") category: String,
        @QueryMap params: Map<String, String>,
    ): DataEnvelope<LeaderboardDto>

    @GET("runs")
    suspend fun runs(@QueryMap params: Map<String, String>): PagedEnvelope<RunDto>

    @GET("runs/{id}")
    suspend fun run(@Path("id") id: String, @Query("embed") embed: String? = null): DataEnvelope<RunDto>

    @GET("users")
    suspend fun users(@QueryMap params: Map<String, String>): PagedEnvelope<UserDto>

    @GET("users/{id}")
    suspend fun user(@Path("id") id: String): DataEnvelope<UserDto>

    @GET("users/{id}/personal-bests")
    suspend fun personalBests(@Path("id") id: String, @Query("embed") embed: String? = null): DataEnvelope<List<PersonalBestDto>>

    @GET("platforms")
    suspend fun platforms(@Query("max") max: Int = 200, @Query("offset") offset: Int = 0, @Query("orderby") orderBy: String = "name"): PagedEnvelope<PlatformDto>

    @GET("regions")
    suspend fun regions(@Query("max") max: Int = 200): PagedEnvelope<RegionDto>

    @GET("series")
    suspend fun series(@QueryMap params: Map<String, String>): PagedEnvelope<SeriesDto>

    @GET("series/{id}")
    suspend fun seriesById(@Path("id") id: String): DataEnvelope<SeriesDto>

    @GET("series/{id}/games")
    suspend fun seriesGames(@Path("id") id: String, @QueryMap params: Map<String, String>): PagedEnvelope<GameDto>

    /** Authenticated: uses the stored key (injected by [com.speedrunmobile.core.network.interceptor.ApiKeyInterceptor]). */
    @Headers("${ApiHeaders.REQUIRES_AUTH}: true")
    @GET("profile")
    suspend fun profile(): DataEnvelope<UserDto>

    /** Authenticated with an explicit, not-yet-stored key (used to validate a key before saving it). */
    @GET("profile")
    suspend fun profileWithKey(@Header(ApiHeaders.API_KEY) apiKey: String): DataEnvelope<UserDto>

    /**
     * Moderators only: verifies or rejects a run. Returns the raw response so any 2xx counts as
     * success; errors (400 validation, 403 not a moderator) are mapped by the repository.
     */
    @Headers("${ApiHeaders.REQUIRES_AUTH}: true")
    @PUT("runs/{id}/status")
    suspend fun updateRunStatus(@Path("id") id: String, @Body body: RunStatusUpdateDto): Response<ResponseBody>

    @Headers("${ApiHeaders.REQUIRES_AUTH}: true")
    @GET("notifications")
    suspend fun notifications(@QueryMap params: Map<String, String>): PagedEnvelope<NotificationDto>
}

object ApiHeaders {
    const val API_KEY = "X-API-Key"
    /** Internal marker header, stripped before the request leaves the device. */
    const val REQUIRES_AUTH = "X-SM-Requires-Auth"
}
