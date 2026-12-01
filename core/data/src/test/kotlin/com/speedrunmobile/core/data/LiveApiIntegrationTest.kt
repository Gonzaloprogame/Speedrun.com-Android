package com.speedrunmobile.core.data

import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.AppException
import com.speedrunmobile.core.common.DataOrigin
import com.speedrunmobile.core.common.SystemWallClock
import com.speedrunmobile.core.data.cache.RequestDeduplicator
import com.speedrunmobile.core.data.cache.ResponseCache
import com.speedrunmobile.core.data.repository.GameRepositoryImpl
import com.speedrunmobile.core.data.repository.LeaderboardRepositoryImpl
import com.speedrunmobile.core.data.repository.RunRepositoryImpl
import com.speedrunmobile.core.data.repository.UserRepositoryImpl
import com.speedrunmobile.core.domain.repository.GameFilter
import com.speedrunmobile.core.domain.repository.GameOrder
import com.speedrunmobile.core.domain.repository.RunFilter
import com.speedrunmobile.core.domain.repository.RunOrder
import com.speedrunmobile.core.model.LeaderboardQuery
import com.speedrunmobile.core.model.PlayerRef
import com.speedrunmobile.core.network.NetworkJson
import com.speedrunmobile.core.network.SpeedrunApi
import com.speedrunmobile.core.network.interceptor.ApiKeyInterceptor
import com.speedrunmobile.core.network.interceptor.RateLimitInterceptor
import com.speedrunmobile.core.network.interceptor.RetryInterceptor
import com.speedrunmobile.core.network.interceptor.UserAgentInterceptor
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** End-to-end check of the real speedrun.com API through our full client stack (opt-in). */
class LiveApiIntegrationTest {
    private lateinit var games: GameRepositoryImpl
    private lateinit var leaderboards: LeaderboardRepositoryImpl
    private lateinit var users: UserRepositoryImpl
    private lateinit var runs: RunRepositoryImpl
    private lateinit var dao: FakeCacheDao
    private lateinit var api: SpeedrunApi
    private lateinit var cache: ResponseCache

    @Before fun setUp() {
        assumeTrue("Live API tests disabled (use -PliveApi=true)", System.getProperty("liveApi") == "true")
        val client = OkHttpClient.Builder()
            .addInterceptor(UserAgentInterceptor("SpeedrunMobile/1.0 (Android; integration-test)"))
            .addInterceptor(RetryInterceptor())
            .addInterceptor(RateLimitInterceptor())
            .addInterceptor(ApiKeyInterceptor { null })
            .build()
        api = Retrofit.Builder().baseUrl("https://www.speedrun.com/api/v1/").client(client)
            .addConverterFactory(NetworkJson.json.asConverterFactory("application/json".toMediaType()))
            .build().create(SpeedrunApi::class.java)
        dao = FakeCacheDao()
        cache = ResponseCache(dao, NetworkJson.json, SystemWallClock, RequestDeduplicator())
        games = GameRepositoryImpl(api, cache)
        leaderboards = LeaderboardRepositoryImpl(api, cache)
        users = UserRepositoryImpl(api, cache)
        runs = RunRepositoryImpl(api, cache, games, users)
    }

    @Test fun searchGameLeaderboardRunAndRunner() = runBlocking {
        val search = games.getGames(GameFilter(name = "super mario 64", orderBy = GameOrder.SIMILARITY), 0).data
        val sm64 = search.items.first { it.id == "o1y9wo6q" }
        assertEquals("Super Mario 64", sm64.name)

        val game = games.getGame(sm64.id)
        assertEquals(DataOrigin.NETWORK, game.origin)
        assertTrue(game.data.categories.isNotEmpty())
        // Second read is served from the cache.
        assertEquals(DataOrigin.CACHE, games.getGame(sm64.id).origin)

        val category = game.data.fullGameCategories.first { it.name.contains("70") }
        val board = leaderboards.getLeaderboard(LeaderboardQuery(game.data.id, category.id, top = 3)).data
        assertTrue(board.entries.isNotEmpty())
        assertEquals(1, board.entries.first().place)
        val wr = board.entries.first().run
        assertTrue(wr.times.primaryMillis > 0)

        val detail = runs.getRun(wr.id).data
        assertEquals(wr.id, detail.run.id)
        assertNotNull(detail.game)
        assertTrue(detail.players.isNotEmpty())

        val userId = (wr.players.first() as PlayerRef.UserRef).id
        val pbs = users.getPersonalBests(userId).data
        assertTrue(pbs.any { it.run.id == wr.id })

        val feed = runs.getRuns(RunFilter(gameId = game.data.id, status = "verified", orderBy = RunOrder.VERIFY_DATE), 0, pageSize = 5).data
        assertEquals(5, feed.items.size)
        assertTrue(feed.hasNext)

        val records = games.getGameRecords(game.data.id).data
        assertTrue(records.any { it.category != null && it.entries.isNotEmpty() })
    }

    @Test fun moderationTeamAndReviewedRunsOfARealGame() = runBlocking {
        val store = io.mockk.mockk<com.speedrunmobile.core.datastore.SecureApiKeyStore>(relaxed = true)
        val moderation = com.speedrunmobile.core.data.repository.ModerationRepositoryImpl(api, cache, runs, com.speedrunmobile.core.data.repository.ApiKeyHolder(store))
        val team = moderation.getModerators("o1y9wo6q").data
        assertTrue(team.isNotEmpty())
        assertTrue(team.all { it.role == "moderator" || it.role == "super-moderator" })
        val reviewed = moderation.getRecentlyReviewed("o1y9wo6q").data
        assertTrue(reviewed.isNotEmpty())
        assertTrue(reviewed.all { it.run.status.examinerId != null })
        val pending = moderation.getPendingRuns("o1y9wo6q", 0).data.items
        val assignment = com.speedrunmobile.core.domain.moderation.ReviewAssignment.assign(pending.map { it.run.id }, team.map { it.user.id })
        assertEquals(pending.size, assignment.size)
    }

    @Test fun unknownGameIsNotFound() = runBlocking {
        try {
            games.getGame("zzzzzzzz")
            error("expected NotFound")
        } catch (e: AppException) {
            assertEquals(AppError.NotFound, e.error)
        }
    }
}
