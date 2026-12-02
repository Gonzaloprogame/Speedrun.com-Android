package com.speedrunmobile.core.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.AppException
import com.speedrunmobile.core.common.InputValidation
import com.speedrunmobile.core.common.Outcome
import com.speedrunmobile.core.common.Resource
import com.speedrunmobile.core.data.cache.CacheTtl
import com.speedrunmobile.core.data.cache.ResponseCache
import com.speedrunmobile.core.datastore.PreferencesDataSource
import com.speedrunmobile.core.domain.repository.AccountRepository
import com.speedrunmobile.core.domain.repository.CacheRepository
import com.speedrunmobile.core.domain.repository.GameFilter
import com.speedrunmobile.core.domain.repository.GameOrder
import com.speedrunmobile.core.domain.repository.GameRepository
import com.speedrunmobile.core.domain.repository.LeaderboardRepository
import com.speedrunmobile.core.domain.repository.RunFilter
import com.speedrunmobile.core.domain.repository.RunRepository
import com.speedrunmobile.core.domain.repository.UserRepository
import com.speedrunmobile.core.model.Category
import com.speedrunmobile.core.model.Game
import com.speedrunmobile.core.model.GameSummary
import com.speedrunmobile.core.model.Leaderboard
import com.speedrunmobile.core.model.LeaderboardQuery
import com.speedrunmobile.core.model.Page
import com.speedrunmobile.core.model.Platform
import com.speedrunmobile.core.model.RankedRun
import com.speedrunmobile.core.model.Region
import com.speedrunmobile.core.model.RunDetail
import com.speedrunmobile.core.model.Series
import com.speedrunmobile.core.model.SrcNotification
import com.speedrunmobile.core.model.User
import com.speedrunmobile.core.model.Variable
import com.speedrunmobile.core.network.SpeedrunApi
import com.speedrunmobile.core.network.apiCall
import com.speedrunmobile.core.network.mapper.toDetail
import com.speedrunmobile.core.network.mapper.toModel
import com.speedrunmobile.core.network.mapper.toPage
import com.speedrunmobile.core.network.mapper.toSummary
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import javax.inject.Inject
import javax.inject.Singleton

internal const val PAGE_SIZE = 40

@Singleton
class GameRepositoryImpl @Inject constructor(
    private val api: SpeedrunApi,
    private val cache: ResponseCache,
) : GameRepository {

    override suspend fun getGames(filter: GameFilter, offset: Int, forceRefresh: Boolean): Resource<Page<GameSummary>> {
        val name = filter.name?.let(InputValidation::sanitizeQuery)?.takeIf { it.isNotEmpty() }
        val params = buildMap {
            put("max", PAGE_SIZE.toString())
            put("offset", offset.toString())
            name?.let { put("name", it) }
            filter.platformId?.let { put("platform", it) }
            filter.regionId?.let { put("region", it) }
            filter.releasedYear?.let { put("released", it.toString()) }
            // `similarity` is only valid (and the default) when searching by name.
            val order = if (filter.orderBy == GameOrder.SIMILARITY && name == null) GameOrder.NAME else filter.orderBy
            if (!(name != null && order == GameOrder.SIMILARITY)) put("orderby", order.apiValue)
            put("direction", if (filter.descending) "desc" else "asc")
        }
        val key = "games:" + (filter.seriesId ?: "") + params.toSortedMap()
        return cache.get(key, CacheTtl.GAMES_LIST, Page.serializer(GameSummary.serializer()), forceRefresh) {
            apiCall {
                val env = if (filter.seriesId != null) api.seriesGames(filter.seriesId!!, params) else api.games(params)
                env.toPage(offset) { it.toSummary() }
            }
        }
    }

    override suspend fun getGame(id: String, forceRefresh: Boolean): Resource<Game> =
        cache.get("game:$id", CacheTtl.GAME_DETAIL, Game.serializer(), forceRefresh) {
            apiCall { api.game(id, embed = "categories,levels,variables,platforms,regions").data.toModel() }
        }

    override suspend fun getGameRecords(gameId: String, top: Int, forceRefresh: Boolean): Resource<List<Leaderboard>> =
        cache.get("records:$gameId:$top", CacheTtl.RECORDS, ListSerializer(Leaderboard.serializer()), forceRefresh) {
            apiCall {
                api.gameRecords(
                    gameId,
                    mapOf(
                        "top" to top.toString(), "scope" to "full-game", "miscellaneous" to "no",
                        "skip-empty" to "yes", "max" to "50", "embed" to "category,players",
                    ),
                ).data.map { it.toModel() }
            }
        }

    override suspend fun getCategory(id: String, forceRefresh: Boolean): Resource<Category> =
        cache.get("category:$id", CacheTtl.GAME_DETAIL, Category.serializer(), forceRefresh) {
            apiCall { api.category(id).data.toModel() }
        }

    override suspend fun getCategoryVariables(categoryId: String, forceRefresh: Boolean): Resource<List<Variable>> =
        cache.get("category-vars:$categoryId", CacheTtl.GAME_DETAIL, ListSerializer(Variable.serializer()), forceRefresh) {
            apiCall { api.categoryVariables(categoryId).data.map { it.toModel() } }
        }

    override suspend fun getCategoryRecords(categoryId: String, forceRefresh: Boolean): Resource<List<Leaderboard>> =
        cache.get("category-records:$categoryId", CacheTtl.RECORDS, ListSerializer(Leaderboard.serializer()), forceRefresh) {
            apiCall {
                api.categoryRecords(categoryId, mapOf("top" to "3", "skip-empty" to "yes", "max" to "50", "embed" to "level,players"))
                    .data.map { it.toModel() }
            }
        }

    override suspend fun getPlatforms(forceRefresh: Boolean): Resource<List<Platform>> =
        cache.get("platforms", CacheTtl.STATIC, ListSerializer(Platform.serializer()), forceRefresh) {
            apiCall {
                // The platform list is a few hundred entries; page through it at the max size (200).
                val all = mutableListOf<Platform>()
                var offset = 0
                do {
                    val page = api.platforms(max = 200, offset = offset)
                    all += page.data.map { it.toModel() }
                    offset += page.data.size
                } while (page.pagination?.hasNext == true && offset < 2_000)
                all
            }
        }

    override suspend fun getRegions(forceRefresh: Boolean): Resource<List<Region>> =
        cache.get("regions", CacheTtl.STATIC, ListSerializer(Region.serializer()), forceRefresh) {
            apiCall { api.regions().data.map { it.toModel() } }
        }

    override suspend fun searchSeries(query: String?, offset: Int, forceRefresh: Boolean): Resource<Page<Series>> {
        val q = query?.let(InputValidation::sanitizeQuery)?.takeIf { it.isNotEmpty() }
        val params = buildMap {
            put("max", PAGE_SIZE.toString()); put("offset", offset.toString())
            q?.let { put("name", it) }
        }
        return cache.get("series:${params.toSortedMap()}", CacheTtl.GAMES_LIST, Page.serializer(Series.serializer()), forceRefresh) {
            apiCall { api.series(params).toPage(offset) { it.toModel() } }
        }
    }

    override suspend fun getSeries(id: String, forceRefresh: Boolean): Resource<Series> =
        cache.get("series:$id", CacheTtl.GAME_DETAIL, Series.serializer(), forceRefresh) {
            apiCall { api.seriesById(id).data.toModel() }
        }
}

@Singleton
class LeaderboardRepositoryImpl @Inject constructor(
    private val api: SpeedrunApi,
    private val cache: ResponseCache,
) : LeaderboardRepository {
    override suspend fun getLeaderboard(query: LeaderboardQuery, forceRefresh: Boolean): Resource<Leaderboard> =
        cache.get(query.cacheKey(), CacheTtl.LEADERBOARD, Leaderboard.serializer(), forceRefresh) {
            val params = buildMap {
                put("embed", "players,platforms,regions,variables")
                query.top?.let { put("top", it.toString()) }
                query.platformId?.let { put("platform", it) }
                query.regionId?.let { put("region", it) }
                query.emulators?.let { put("emulators", if (it) "true" else "false") }
                if (query.videoOnly) put("video-only", "true")
                query.timing?.let { put("timing", it.apiValue) }
                query.date?.let { put("date", it) }
                query.variableValues.forEach { (variable, value) -> put("var-$variable", value) }
            }
            apiCall {
                val dto = if (query.levelId != null) {
                    api.levelLeaderboard(query.gameId, query.levelId!!, query.categoryId, params)
                } else {
                    api.fullGameLeaderboard(query.gameId, query.categoryId, params)
                }
                dto.data.toModel()
            }
        }
}

@Singleton
class RunRepositoryImpl @Inject constructor(
    private val api: SpeedrunApi,
    private val cache: ResponseCache,
    private val games: GameRepository,
    private val users: UserRepository,
) : RunRepository {

    override suspend fun getRun(id: String, forceRefresh: Boolean): Resource<RunDetail> {
        val base = cache.get("run:$id", CacheTtl.RUN_DETAIL, RunDetail.serializer(), forceRefresh) {
            apiCall { api.run(id, embed = "game,category,level,players,platform,region").data.toDetail() }
        }
        // Enrich with the examiner and the variable labels; failures here are not fatal.
        val detail = coroutineScope {
            val examiner = async {
                base.data.run.status.examinerId?.let { runCatching { users.getUser(it).data }.getOrNull() }
            }
            val variables = async {
                if (base.data.run.values.isEmpty()) emptyList()
                else runCatching { games.getCategoryVariables(base.data.run.categoryId).data }.getOrDefault(emptyList())
            }
            base.data.copy(examiner = examiner.await(), variables = variables.await())
        }
        return base.map { detail }
    }

    override suspend fun getRuns(filter: RunFilter, offset: Int, pageSize: Int, forceRefresh: Boolean): Resource<Page<RunDetail>> {
        val params = buildMap {
            put("max", pageSize.coerceIn(1, 200).toString())
            put("offset", offset.toString())
            put("embed", "game,category,level,players")
            put("orderby", filter.orderBy.apiValue)
            put("direction", if (filter.descending) "desc" else "asc")
            filter.gameId?.let { put("game", it) }
            filter.categoryId?.let { put("category", it) }
            filter.levelId?.let { put("level", it) }
            filter.userId?.let { put("user", it) }
            filter.status?.let { put("status", it) }
        }
        return cache.get("runs:${params.toSortedMap()}", CacheTtl.RUNS_FEED, Page.serializer(RunDetail.serializer()), forceRefresh) {
            apiCall { api.runs(params).toPage(offset) { it.toDetail() } }
        }
    }
}

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val api: SpeedrunApi,
    private val cache: ResponseCache,
) : UserRepository {
    override suspend fun searchUsers(query: String, offset: Int, forceRefresh: Boolean): Resource<Page<User>> {
        val q = InputValidation.sanitizeQuery(query)
        if (q.isEmpty()) throw AppException(AppError.Validation("empty query"))
        val params = mapOf("name" to q, "max" to PAGE_SIZE.toString(), "offset" to offset.toString())
        return cache.get("users:${params.toSortedMap()}", CacheTtl.USER, Page.serializer(User.serializer()), forceRefresh) {
            apiCall { api.users(params).toPage(offset) { it.toModel() } }
        }
    }

    override suspend fun getUser(id: String, forceRefresh: Boolean): Resource<User> =
        cache.get("user:$id", CacheTtl.USER, User.serializer(), forceRefresh) {
            apiCall { api.user(id).data.toModel() }
        }

    override suspend fun getPersonalBests(userId: String, forceRefresh: Boolean): Resource<List<RankedRun>> =
        cache.get("pbs:$userId", CacheTtl.PERSONAL_BESTS, ListSerializer(RankedRun.serializer()), forceRefresh) {
            apiCall { api.personalBests(userId, embed = "game,category,level").data.map { it.toModel() } }
        }
}

@Singleton
class AccountRepositoryImpl @Inject constructor(
    private val api: SpeedrunApi,
    private val cache: ResponseCache,
    private val keyHolder: ApiKeyHolder,
    private val prefs: PreferencesDataSource,
) : AccountRepository {

    // Before 1.0.3 this only mapped the in-memory key, which starts empty in every new process:
    // after Android killed the app, Profile/Settings looked signed out although the key was stored.
    override val hasApiKey: Flow<Boolean> = flow {
        keyHolder.ensureLoaded()
        emitAll(keyHolder.key.map { !it.isNullOrBlank() })
    }.distinctUntilChanged()

    override suspend fun restoreSession() {
        keyHolder.ensureLoaded()
        // The key was definitively unusable and removed: drop the stale "linked as" name too.
        if (keyHolder.isLoaded && keyHolder.key.value.isNullOrBlank()) {
            if (prefs.preferences.first().linkedUserId != null) prefs.setLinkedUser(null, null)
        }
    }

    override suspend fun linkWithApiKey(apiKey: String): Outcome<User> {
        val key = apiKey.trim()
        if (!InputValidation.isValidApiKey(key)) return Outcome.Failure(AppError.Validation("invalid key format"))
        return try {
            val user = apiCall { api.profileWithKey(key).data.toModel() }
            keyHolder.set(key)
            cache.invalidate("profile")
            cache.invalidate("notifications")
            prefs.setLinkedUser(user.id, user.name)
            Outcome.Success(user)
        } catch (e: AppException) {
            Outcome.Failure(e.error)
        }
    }

    override suspend fun unlink() {
        keyHolder.clear()
        prefs.setLinkedUser(null, null)
        cache.invalidate("profile")
        cache.invalidate("notifications")
    }

    override suspend fun getProfile(forceRefresh: Boolean): Resource<User> {
        keyHolder.ensureLoaded()
        if (keyHolder.key.value.isNullOrBlank()) throw AppException(AppError.Unauthorized)
        return cache.get("profile", CacheTtl.PROFILE, User.serializer(), forceRefresh) {
            apiCall { api.profile().data.toModel() }
        }
    }

    override suspend fun getNotifications(offset: Int, forceRefresh: Boolean): Resource<Page<SrcNotification>> {
        keyHolder.ensureLoaded()
        if (keyHolder.key.value.isNullOrBlank()) throw AppException(AppError.Unauthorized)
        val params = mapOf("max" to PAGE_SIZE.toString(), "offset" to offset.toString(), "orderby" to "created", "direction" to "desc")
        return cache.get("notifications:$offset", CacheTtl.NOTIFICATIONS, Page.serializer(SrcNotification.serializer()), forceRefresh) {
            apiCall { api.notifications(params).toPage(offset) { it.toModel() } }
        }
    }
}

@Singleton
class CacheRepositoryImpl @Inject constructor(private val cache: ResponseCache) : CacheRepository {
    override suspend fun clearCache() = cache.clear()
    override suspend fun entryCount(): Int = cache.count()
}
