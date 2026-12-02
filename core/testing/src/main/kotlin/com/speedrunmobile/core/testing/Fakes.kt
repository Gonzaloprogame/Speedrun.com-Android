package com.speedrunmobile.core.testing

import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.AppException
import com.speedrunmobile.core.common.DataOrigin
import com.speedrunmobile.core.common.MonotonicClock
import com.speedrunmobile.core.common.Resource
import com.speedrunmobile.core.common.WallClock
import com.speedrunmobile.core.domain.repository.ChallengeRepository
import com.speedrunmobile.core.domain.repository.FavoritesRepository
import com.speedrunmobile.core.domain.repository.GameFilter
import com.speedrunmobile.core.domain.repository.GameRepository
import com.speedrunmobile.core.domain.repository.HistoryRepository
import com.speedrunmobile.core.domain.repository.LeaderboardRepository
import com.speedrunmobile.core.domain.repository.PreferencesRepository
import com.speedrunmobile.core.domain.repository.SplitsRepository
import com.speedrunmobile.core.domain.repository.TimerSessionRepository
import com.speedrunmobile.core.domain.timer.PersistedTimerSession
import com.speedrunmobile.core.model.AppLanguage
import com.speedrunmobile.core.model.Attempt
import com.speedrunmobile.core.model.Category
import com.speedrunmobile.core.model.Challenge
import com.speedrunmobile.core.model.Favorite
import com.speedrunmobile.core.model.FavoriteType
import com.speedrunmobile.core.model.Game
import com.speedrunmobile.core.model.HistoryItem
import com.speedrunmobile.core.model.Leaderboard
import com.speedrunmobile.core.model.LeaderboardQuery
import com.speedrunmobile.core.model.Page
import com.speedrunmobile.core.model.Platform
import com.speedrunmobile.core.model.Region
import com.speedrunmobile.core.model.Series
import com.speedrunmobile.core.model.SplitSet
import com.speedrunmobile.core.model.ThemeMode
import com.speedrunmobile.core.model.UserPreferences
import com.speedrunmobile.core.model.Variable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Manually advanced monotonic clock (nanoseconds). */
class FakeMonotonicClock(var now: Long = 1_000_000_000_000L) : MonotonicClock {
    override fun nowNanos(): Long = now
    fun advanceSeconds(s: Double) { now += (s * 1e9).toLong() }
}

class FakeWallClock(var now: Long = 1_700_000_000_000L) : WallClock {
    override fun nowMillis(): Long = now
}

fun <T> resource(data: T, origin: DataOrigin = DataOrigin.NETWORK, at: Long = 1_700_000_000_000L) = Resource(data, origin, at)

class FakeSplitsRepository : SplitsRepository {
    val sets = MutableStateFlow<Map<Long, SplitSet>>(emptyMap())
    val attempts = MutableStateFlow<List<Attempt>>(emptyList())
    private var nextId = 1L
    private var nextSegmentId = 100L

    override fun observeSplitSets(): Flow<List<SplitSet>> = sets.map { it.values.sortedByDescending { s -> s.updatedAtMillis } }
    override fun observeSplitSet(id: Long): Flow<SplitSet?> = sets.map { it[id] }
    override suspend fun getSplitSet(id: Long): SplitSet? = sets.value[id]
    override suspend fun save(splitSet: SplitSet): Long {
        val id = if (splitSet.id == 0L) nextId++ else splitSet.id
        val withIds = splitSet.copy(id = id, segments = splitSet.segments.mapIndexed { i, s -> s.copy(id = if (s.id == 0L) nextSegmentId++ else s.id, position = i) })
        sets.update { it + (id to withIds) }
        return id
    }
    override suspend fun delete(id: Long) = sets.update { it - id }
    override fun observeAttempts(splitSetId: Long): Flow<List<Attempt>> = attempts.map { l -> l.filter { it.splitSetId == splitSetId } }
    override suspend fun getAttempts(splitSetId: Long): List<Attempt> = attempts.value.filter { it.splitSetId == splitSetId }
    override suspend fun recordAttempt(attempt: Attempt, updatedSet: SplitSet): Long {
        save(updatedSet)
        val id = attempts.value.size + 1L
        attempts.update { it + attempt.copy(id = id, splitSetId = updatedSet.id) }
        return id
    }
    override suspend fun import(splitSet: SplitSet, attempts: List<Attempt>): Long {
        val id = save(splitSet.copy(id = 0, segments = splitSet.segments.map { it.copy(id = 0) }))
        attempts.forEach { recordAttempt(it, sets.value[id]!!) }
        return id
    }
}

class FakeTimerSessionRepository : TimerSessionRepository {
    var session: PersistedTimerSession? = null
    override suspend fun save(session: PersistedTimerSession) { this.session = session }
    override suspend fun load(): PersistedTimerSession? = session
    override suspend fun clear() { session = null }
}

class FakeChallengeRepository : ChallengeRepository {
    val challenges = MutableStateFlow<List<Challenge>>(emptyList())
    override fun observeChallenges(): Flow<List<Challenge>> = challenges
    override suspend fun save(challenge: Challenge): Long {
        val id = if (challenge.id == 0L) challenges.value.size + 1L else challenge.id
        challenges.update { list -> list.filterNot { it.id == id } + challenge.copy(id = id) }
        return id
    }
    override suspend fun delete(id: Long) = challenges.update { l -> l.filterNot { it.id == id } }
    override suspend fun getActiveForSplitSet(splitSetId: Long) = challenges.value.filter { it.splitSetId == splitSetId && it.completedAtMillis == null }
}

class FakePreferencesRepository(initial: UserPreferences = UserPreferences()) : PreferencesRepository {
    val state = MutableStateFlow(initial)
    override val preferences: Flow<UserPreferences> = state
    override suspend fun setThemeMode(mode: ThemeMode) = state.update { it.copy(themeMode = mode) }
    override suspend fun setLanguage(language: AppLanguage) = state.update { it.copy(language = language) }
    override suspend fun setNotificationsEnabled(enabled: Boolean) = state.update { it.copy(notificationsEnabled = enabled) }
    override suspend fun setCheckIntervalHours(hours: Int) = state.update { it.copy(checkIntervalHours = hours) }
    override suspend fun setWifiOnlySync(enabled: Boolean) = state.update { it.copy(wifiOnlySync = enabled) }
    override suspend fun setTimerShowMillis(enabled: Boolean) = state.update { it.copy(timerShowMillis = enabled) }
    override suspend fun setTimerKeepScreenOn(enabled: Boolean) = state.update { it.copy(timerKeepScreenOn = enabled) }
    override suspend fun setTimerHaptics(enabled: Boolean) = state.update { it.copy(timerHaptics = enabled) }
    override suspend fun setInAppVideo(enabled: Boolean) = state.update { it.copy(inAppVideo = enabled) }
    override suspend fun setTimerHardwareKeys(enabled: Boolean) = state.update { it.copy(timerHardwareKeys = enabled) }
    override suspend fun setLinkedUser(id: String?, name: String?) = state.update { it.copy(linkedUserId = id, linkedUserName = name) }
    override suspend fun setOnboardingCompleted(done: Boolean) = state.update { it.copy(onboardingCompleted = done) }
}

class FakeFavoritesRepository : FavoritesRepository {
    val favorites = MutableStateFlow<List<Favorite>>(emptyList())
    override fun observeAll(): Flow<List<Favorite>> = favorites
    override fun observeByType(type: FavoriteType): Flow<List<Favorite>> = favorites.map { l -> l.filter { it.type == type } }
    override fun observeIsFavorite(type: FavoriteType, targetId: String): Flow<Boolean> = favorites.map { l -> l.any { it.type == type && it.targetId == targetId } }
    override suspend fun add(favorite: Favorite) = favorites.update { l -> l.filterNot { it.type == favorite.type && it.targetId == favorite.targetId } + favorite }
    override suspend fun remove(type: FavoriteType, targetId: String) = favorites.update { l -> l.filterNot { it.type == type && it.targetId == targetId } }
    override suspend fun setFollowed(type: FavoriteType, targetId: String, followed: Boolean) =
        favorites.update { l -> l.map { if (it.type == type && it.targetId == targetId) it.copy(followed = followed) else it } }
    override suspend fun getFollowed(): List<Favorite> = favorites.value.filter { it.followed }
}

class FakeHistoryRepository : HistoryRepository {
    val items = MutableStateFlow<List<HistoryItem>>(emptyList())
    override fun observeRecent(limit: Int): Flow<List<HistoryItem>> = items.map { it.take(limit) }
    override suspend fun record(item: HistoryItem) = items.update { l -> listOf(item) + l.filterNot { it.type == item.type && it.targetId == item.targetId } }
    override suspend fun clear() { items.value = emptyList() }
}

/** Game repository serving fixed data; unknown IDs fail with NotFound like the real API. */
class FakeGameRepository(var games: Map<String, Game> = emptyMap()) : GameRepository {
    override suspend fun getGames(filter: GameFilter, offset: Int, forceRefresh: Boolean) =
        resource(Page((extraSummaries + games.values.map { it.toSummary() }).distinctBy { it.id }.filter { filter.name == null || it.name.contains(filter.name!!, true) }, offset, false))
    var extraSummaries: List<com.speedrunmobile.core.model.GameSummary> = emptyList()
    override suspend fun getGame(id: String, forceRefresh: Boolean): Resource<Game> = resource(games[id] ?: throw AppException(AppError.NotFound))
    var records: List<Leaderboard> = emptyList()
    override suspend fun getGameRecords(gameId: String, top: Int, forceRefresh: Boolean): Resource<List<Leaderboard>> = resource(records)
    override suspend fun getCategory(id: String, forceRefresh: Boolean): Resource<Category> =
        resource(games.values.flatMap { it.categories }.firstOrNull { it.id == id } ?: throw AppException(AppError.NotFound))
    override suspend fun getCategoryVariables(categoryId: String, forceRefresh: Boolean): Resource<List<Variable>> = resource(emptyList())
    override suspend fun getCategoryRecords(categoryId: String, forceRefresh: Boolean): Resource<List<Leaderboard>> = resource(emptyList())
    override suspend fun getPlatforms(forceRefresh: Boolean): Resource<List<Platform>> = resource(emptyList())
    override suspend fun getRegions(forceRefresh: Boolean): Resource<List<Region>> = resource(emptyList())
    override suspend fun searchSeries(query: String?, offset: Int, forceRefresh: Boolean): Resource<Page<Series>> = resource(Page(emptyList(), 0, false))
    override suspend fun getSeries(id: String, forceRefresh: Boolean): Resource<Series> = throw AppException(AppError.NotFound)
}

class FakeLeaderboardRepository(var board: (LeaderboardQuery) -> Leaderboard) : LeaderboardRepository {
    val queries = mutableListOf<LeaderboardQuery>()
    override suspend fun getLeaderboard(query: LeaderboardQuery, forceRefresh: Boolean): Resource<Leaderboard> {
        queries += query
        return resource(board(query))
    }
}


