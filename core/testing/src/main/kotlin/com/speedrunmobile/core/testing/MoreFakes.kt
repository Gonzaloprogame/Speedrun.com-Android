package com.speedrunmobile.core.testing

import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.AppException
import com.speedrunmobile.core.common.Outcome
import com.speedrunmobile.core.common.Resource
import com.speedrunmobile.core.domain.repository.AccountRepository
import com.speedrunmobile.core.domain.repository.CacheRepository
import com.speedrunmobile.core.domain.repository.GameModerator
import com.speedrunmobile.core.domain.repository.ModeratedGame
import com.speedrunmobile.core.domain.repository.ModerationRepository
import com.speedrunmobile.core.domain.repository.RaceRepository
import com.speedrunmobile.core.domain.repository.UserRepository
import com.speedrunmobile.core.model.Page
import com.speedrunmobile.core.model.Race
import com.speedrunmobile.core.model.RankedRun
import com.speedrunmobile.core.model.RunDetail
import com.speedrunmobile.core.model.RunStatus
import com.speedrunmobile.core.model.RunStatusType
import com.speedrunmobile.core.model.SrcNotification
import com.speedrunmobile.core.model.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeUserRepository(val users: List<User> = SampleData.users) : UserRepository {
    override suspend fun searchUsers(query: String, offset: Int, forceRefresh: Boolean): Resource<Page<User>> =
        resource(Page(users.filter { it.name.contains(query, ignoreCase = true) }, offset, false))
    override suspend fun getUser(id: String, forceRefresh: Boolean): Resource<User> =
        resource(users.firstOrNull { it.id == id } ?: throw AppException(AppError.NotFound))
    override suspend fun getPersonalBests(userId: String, forceRefresh: Boolean): Resource<List<RankedRun>> = resource(SampleData.personalBests())
}

class FakeAccountRepository(linked: Boolean = false, private val me: User = SampleData.users[0]) : AccountRepository {
    private val key = MutableStateFlow(linked)
    override val hasApiKey: Flow<Boolean> = key
    override suspend fun linkWithApiKey(apiKey: String): Outcome<User> { key.value = true; return Outcome.Success(me) }
    override suspend fun unlink() { key.value = false }
    override suspend fun getProfile(forceRefresh: Boolean): Resource<User> =
        if (key.value) resource(me) else throw AppException(AppError.Unauthorized)
    override suspend fun getNotifications(offset: Int, forceRefresh: Boolean): Resource<Page<SrcNotification>> = resource(
        Page(
            listOf(
                SrcNotification("n1", "2026-11-30T10:00:00Z", false, "Your run of Super Mario 64 - 70 Star has been verified.", "run", null, "r1", "sm64"),
                SrcNotification("n2", "2026-11-28T10:00:00Z", true, "Weegee likes your post.", "post", null, null, null),
            ),
            0, false,
        ),
    )
}

class FakeCacheRepository : CacheRepository {
    override suspend fun clearCache() {}
    override suspend fun entryCount(): Int = 128
}

class FakeRaceRepository(initial: List<Race> = SampleData.races()) : RaceRepository {
    val races = MutableStateFlow(initial)
    override fun observeRaces(): Flow<List<Race>> = races
    override fun observeRace(id: Long): Flow<Race?> = races.map { l -> l.firstOrNull { it.id == id } }
    override suspend fun save(race: Race): Long { val id = races.value.size + 1L; races.update { it + race.copy(id = id) }; return id }
    override suspend fun delete(id: Long) = races.update { l -> l.filterNot { it.id == id } }
}

/** Moderation fake: two moderated games, pending runs, a team and recently reviewed runs. */
class FakeModerationRepository(
    private val myId: String = "me",
    var verifyResult: Outcome<Unit> = Outcome.Success(Unit),
) : ModerationRepository {
    val pending: List<RunDetail> = (0 until 7).map { i ->
        val d = SampleData.runDetail(i, gameIndex = 0)
        d.copy(
            run = d.run.copy(
                id = "p$i", gameId = "sm64", categoryId = SampleData.categories[i % 2].id,
                status = RunStatus(RunStatusType.NEW, null, null, null),
                submitted = "2026-11-${10 + i}T10:00:00Z", videoLinks = if (i == 3) emptyList() else d.run.videoLinks,
            ),
            category = SampleData.categories[i % 2],
        )
    }
    val verified = mutableListOf<String>()
    val rejected = mutableListOf<Pair<String, String>>()
    override suspend fun getModeratedGames(userId: String, forceRefresh: Boolean): Resource<List<ModeratedGame>> =
        resource(listOf(ModeratedGame(SampleData.summaries[0], "super-moderator"), ModeratedGame(SampleData.summaries[1], "moderator")))
    override suspend fun getPendingRuns(gameId: String, offset: Int, forceRefresh: Boolean): Resource<Page<RunDetail>> =
        resource(Page(if (gameId == "sm64") pending else emptyList(), offset, false))
    override suspend fun getModerators(gameId: String, forceRefresh: Boolean): Resource<List<GameModerator>> =
        resource(listOf(GameModerator(SampleData.users[0].copy(id = myId), "super-moderator")) + SampleData.users.subList(1, 4).map { GameModerator(it, "moderator") })
    override suspend fun getRecentlyReviewed(gameId: String, forceRefresh: Boolean): Resource<List<RunDetail>> = resource(
        listOf(
            pending[0].copy(run = pending[0].run.copy(id = "v1", status = RunStatus(RunStatusType.VERIFIED, myId, "2026-11-29T10:00:00Z", null))),
            pending[1].copy(run = pending[1].run.copy(id = "v2", status = RunStatus(RunStatusType.REJECTED, "u1", null, "Video is private"))),
            pending[2].copy(run = pending[2].run.copy(id = "v3", status = RunStatus(RunStatusType.VERIFIED, "u2", "2026-11-28T10:00:00Z", null))),
        ),
    )
    override suspend fun verifyRun(runId: String, gameId: String): Outcome<Unit> { verified += runId; return verifyResult }
    override suspend fun rejectRun(runId: String, gameId: String, reason: String): Outcome<Unit> { rejected += runId to reason; return Outcome.Success(Unit) }
}
