package com.speedrunmobile.core.domain.repository

import com.speedrunmobile.core.common.Outcome
import com.speedrunmobile.core.common.Resource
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
import kotlinx.coroutines.flow.Flow

/** Sort orders supported by `GET /games` (see API docs). */
enum class GameOrder(val apiValue: String) {
    NAME("name.int"), RELEASED("released"), CREATED("created"), SIMILARITY("similarity")
}

data class GameFilter(
    val name: String? = null,
    val platformId: String? = null,
    val regionId: String? = null,
    val releasedYear: Int? = null,
    val seriesId: String? = null,
    val orderBy: GameOrder = GameOrder.NAME,
    val descending: Boolean = false,
)

interface GameRepository {
    suspend fun getGames(filter: GameFilter, offset: Int, forceRefresh: Boolean = false): Resource<Page<GameSummary>>
    suspend fun getGame(id: String, forceRefresh: Boolean = false): Resource<Game>
    /** World records (top 1) for every non-misc full-game category of a game. */
    suspend fun getGameRecords(gameId: String, top: Int = 1, forceRefresh: Boolean = false): Resource<List<Leaderboard>>
    suspend fun getCategory(id: String, forceRefresh: Boolean = false): Resource<Category>
    suspend fun getCategoryVariables(categoryId: String, forceRefresh: Boolean = false): Resource<List<Variable>>
    suspend fun getCategoryRecords(categoryId: String, forceRefresh: Boolean = false): Resource<List<Leaderboard>>
    suspend fun getPlatforms(forceRefresh: Boolean = false): Resource<List<Platform>>
    suspend fun getRegions(forceRefresh: Boolean = false): Resource<List<Region>>
    suspend fun searchSeries(query: String?, offset: Int, forceRefresh: Boolean = false): Resource<Page<Series>>
    suspend fun getSeries(id: String, forceRefresh: Boolean = false): Resource<Series>
}

interface LeaderboardRepository {
    suspend fun getLeaderboard(query: LeaderboardQuery, forceRefresh: Boolean = false): Resource<Leaderboard>
}

enum class RunOrder(val apiValue: String) { SUBMITTED("submitted"), VERIFY_DATE("verify-date"), DATE("date") }

data class RunFilter(
    val gameId: String? = null,
    val categoryId: String? = null,
    val levelId: String? = null,
    val userId: String? = null,
    val status: String? = null,
    val orderBy: RunOrder = RunOrder.SUBMITTED,
    val descending: Boolean = true,
)

interface RunRepository {
    suspend fun getRun(id: String, forceRefresh: Boolean = false): Resource<RunDetail>
    suspend fun getRuns(filter: RunFilter, offset: Int, pageSize: Int = 20, forceRefresh: Boolean = false): Resource<Page<RunDetail>>
}

interface UserRepository {
    suspend fun searchUsers(query: String, offset: Int, forceRefresh: Boolean = false): Resource<Page<User>>
    suspend fun getUser(id: String, forceRefresh: Boolean = false): Resource<User>
    suspend fun getPersonalBests(userId: String, forceRefresh: Boolean = false): Resource<List<RankedRun>>
}

/**
 * The only form of authentication supported by speedrun.com API v1 is a user API key sent in
 * the `X-API-Key` header. There is no OAuth: the user copies the key from their settings page.
 */
interface AccountRepository {
    /** Whether a key is stored. Collecting it loads the stored key first (survives process death). */
    val hasApiKey: Flow<Boolean>
    /** Loads the stored key at app start, so the session is already known when the UI appears. */
    suspend fun restoreSession() {}
    /** Validates the key against `GET /profile`; stores it encrypted only if valid. */
    suspend fun linkWithApiKey(apiKey: String): Outcome<User>
    /** Deletes the stored key and linked profile locally. */
    suspend fun unlink()
    suspend fun getProfile(forceRefresh: Boolean = false): Resource<User>
    suspend fun getNotifications(offset: Int, forceRefresh: Boolean = false): Resource<Page<SrcNotification>>
}

/** A moderator of a game (full public user) with their role in that game. */
data class GameModerator(val user: User, val role: String)

/** A game the linked user moderates, with their role ("moderator" or "super-moderator"). */
data class ModeratedGame(val game: GameSummary, val role: String)

/**
 * Run verification for game moderators. speedrun.com API v1 assigns moderators per game (no
 * per-category or "verifier" permissions are exposed); the server is the final authority and
 * answers 403 when the linked account cannot change a run.
 */
interface ModerationRepository {
    suspend fun getModeratedGames(userId: String, forceRefresh: Boolean = false): Resource<List<ModeratedGame>>
    /** Runs awaiting verification for a game, oldest submissions first. */
    suspend fun getPendingRuns(gameId: String, offset: Int, forceRefresh: Boolean = false): Resource<Page<RunDetail>>
    /** The game's moderation team (`GET /games/{id}?embed=moderators` + roles). */
    suspend fun getModerators(gameId: String, forceRefresh: Boolean = false): Resource<List<GameModerator>>
    /** Recently verified and rejected runs of the game; `run.status.examinerId` tells who reviewed each. */
    suspend fun getRecentlyReviewed(gameId: String, forceRefresh: Boolean = false): Resource<List<RunDetail>>
    suspend fun verifyRun(runId: String, gameId: String): Outcome<Unit>
    suspend fun rejectRun(runId: String, gameId: String, reason: String): Outcome<Unit>

    companion object {
        const val MAX_REASON_LENGTH = 1000
    }
}

interface CacheRepository {
    suspend fun clearCache()
    suspend fun entryCount(): Int
}
