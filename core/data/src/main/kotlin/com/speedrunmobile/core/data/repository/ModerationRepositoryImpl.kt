package com.speedrunmobile.core.data.repository

import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.AppException
import com.speedrunmobile.core.common.Outcome
import com.speedrunmobile.core.common.Resource
import com.speedrunmobile.core.data.cache.ResponseCache
import com.speedrunmobile.core.domain.repository.GameModerator
import com.speedrunmobile.core.domain.repository.ModeratedGame
import com.speedrunmobile.core.domain.repository.ModerationRepository
import com.speedrunmobile.core.domain.repository.RunFilter
import com.speedrunmobile.core.domain.repository.RunOrder
import com.speedrunmobile.core.domain.repository.RunRepository
import com.speedrunmobile.core.model.Page
import com.speedrunmobile.core.model.RunDetail
import com.speedrunmobile.core.network.ApiErrorMapper
import com.speedrunmobile.core.network.NetworkJson
import com.speedrunmobile.core.network.SpeedrunApi
import com.speedrunmobile.core.network.apiCall
import com.speedrunmobile.core.network.dto.ApiErrorDto
import com.speedrunmobile.core.network.dto.Embeds
import com.speedrunmobile.core.network.dto.RunStatusUpdateDto
import com.speedrunmobile.core.network.dto.StatusChangeDto
import com.speedrunmobile.core.network.dto.UserDto
import com.speedrunmobile.core.network.mapper.toModel
import com.speedrunmobile.core.network.mapper.toSummary
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.hours

@Serializable
private data class GameModeratorCache(val user: com.speedrunmobile.core.model.User, val role: String)

@Serializable
private data class ModeratedGameCache(val game: com.speedrunmobile.core.model.GameSummary, val role: String)

@Singleton
class ModerationRepositoryImpl @Inject constructor(
    private val api: SpeedrunApi,
    private val cache: ResponseCache,
    private val runs: RunRepository,
    private val keyHolder: ApiKeyHolder,
) : ModerationRepository {

    override suspend fun getModeratedGames(userId: String, forceRefresh: Boolean): Resource<List<ModeratedGame>> =
        cache.get("moderated:$userId", 1.hours, ListSerializer(ModeratedGameCache.serializer()), forceRefresh) {
            apiCall {
                // `moderator` filter is documented for GET /games; roles come from each game's map.
                api.games(mapOf("moderator" to userId, "max" to "200", "orderby" to "name.int")).data.map { dto ->
                    ModeratedGameCache(dto.toSummary(), Embeds.stringMap(dto.moderators)[userId] ?: "moderator")
                }
            }
        }.map { list -> list.map { ModeratedGame(it.game, it.role) } }

    override suspend fun getPendingRuns(gameId: String, offset: Int, forceRefresh: Boolean): Resource<Page<RunDetail>> =
        runs.getRuns(RunFilter(gameId = gameId, status = "new", orderBy = RunOrder.SUBMITTED, descending = false), offset, pageSize = 40, forceRefresh = forceRefresh)

    override suspend fun getModerators(gameId: String, forceRefresh: Boolean): Resource<List<GameModerator>> =
        cache.get("moderators:$gameId", 6.hours, ListSerializer(GameModeratorCache.serializer()), forceRefresh) {
            apiCall {
                // Embedding replaces the id->role map with full users, so the roles come from a plain read.
                val roles = Embeds.stringMap(api.game(gameId).data.moderators)
                Embeds.many(api.game(gameId, embed = "moderators").data.moderators, UserDto.serializer())
                    .map { GameModeratorCache(it.toModel(), roles[it.id] ?: "moderator") }
                    .sortedWith(compareBy<GameModeratorCache> { if (it.role == "super-moderator") 0 else 1 }.thenBy { it.user.name.lowercase() })
            }
        }.map { list -> list.map { GameModerator(it.user, it.role) } }

    override suspend fun getRecentlyReviewed(gameId: String, forceRefresh: Boolean): Resource<List<RunDetail>> {
        val verified = runs.getRuns(RunFilter(gameId = gameId, status = "verified", orderBy = RunOrder.VERIFY_DATE, descending = true), 0, pageSize = 25, forceRefresh = forceRefresh)
        val rejected = runCatching {
            runs.getRuns(RunFilter(gameId = gameId, status = "rejected", orderBy = RunOrder.SUBMITTED, descending = true), 0, pageSize = 15, forceRefresh = forceRefresh).data.items
        }.getOrDefault(emptyList())
        return verified.map { page ->
            (page.items + rejected)
                .sortedByDescending { it.run.status.verifyDate ?: it.run.submitted ?: "" }
                .take(40)
        }
    }

    override suspend fun verifyRun(runId: String, gameId: String): Outcome<Unit> =
        update(runId, gameId, StatusChangeDto("verified"))

    override suspend fun rejectRun(runId: String, gameId: String, reason: String): Outcome<Unit> {
        val clean = reason.replace(Regex("[\\p{Cntrl}&&[^\\n]]"), "").trim().take(ModerationRepository.MAX_REASON_LENGTH)
        if (clean.isBlank()) return Outcome.Failure(AppError.Validation("A reason is required to reject a run"))
        return update(runId, gameId, StatusChangeDto("rejected", clean))
    }

    /** Never retried automatically: a status change is a deliberate, one-off action. */
    private suspend fun update(runId: String, gameId: String, change: StatusChangeDto): Outcome<Unit> {
        keyHolder.ensureLoaded()
        if (keyHolder.key.value.isNullOrBlank()) return Outcome.Failure(AppError.Unauthorized)
        return try {
            val response = apiCall { api.updateRunStatus(runId, RunStatusUpdateDto(change)) }
            if (response.isSuccessful) {
                response.body()?.close()
                invalidate(runId, gameId)
                Outcome.Success(Unit)
            } else {
                val body = response.errorBody()?.string().orEmpty()
                val apiMessage = runCatching { NetworkJson.json.decodeFromString(ApiErrorDto.serializer(), body) }.getOrNull()
                    ?.let { listOfNotNull(it.message) + it.errors.orEmpty() }?.joinToString(" ")?.take(300)
                Outcome.Failure(
                    if (response.code() == 400) AppError.Validation(apiMessage ?: "HTTP 400")
                    else ApiErrorMapper.map(HttpException(response)),
                )
            }
        } catch (e: AppException) {
            Outcome.Failure(e.error)
        }
    }

    /** Verified/rejected runs change queues, run details, leaderboards, records and PBs. */
    private suspend fun invalidate(runId: String, gameId: String) {
        cache.invalidate("run:$runId")
        cache.invalidate("runs:")
        cache.invalidate("lb:$gameId/")
        cache.invalidate("records:$gameId")
        cache.invalidate("category-records:")
        cache.invalidate("pbs:")
        cache.invalidate("moderation-reviewed:$gameId")
    }
}
