package com.speedrunmobile.core.data

import com.speedrunmobile.core.data.tracking.FollowTrackerImpl
import com.speedrunmobile.core.database.dao.TrackingDao
import com.speedrunmobile.core.database.entity.TrackingStateEntity
import com.speedrunmobile.core.domain.repository.AlertRepository
import com.speedrunmobile.core.domain.repository.RunRepository
import com.speedrunmobile.core.domain.repository.UserRepository
import com.speedrunmobile.core.model.AlertType
import com.speedrunmobile.core.model.Favorite
import com.speedrunmobile.core.model.FavoriteType
import com.speedrunmobile.core.model.Leaderboard
import com.speedrunmobile.core.model.LeaderboardEntry
import com.speedrunmobile.core.model.LocalAlert
import com.speedrunmobile.core.model.PlayerRef
import com.speedrunmobile.core.model.Run
import com.speedrunmobile.core.model.RunStatus
import com.speedrunmobile.core.model.RunStatusType
import com.speedrunmobile.core.model.RunTimes
import com.speedrunmobile.core.model.TimingMethod
import com.speedrunmobile.core.testing.FakeFavoritesRepository
import com.speedrunmobile.core.testing.FakeLeaderboardRepository
import com.speedrunmobile.core.testing.FakeWallClock
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FollowTrackerTest {
    private class MemTrackingDao : TrackingDao {
        val map = mutableMapOf<String, TrackingStateEntity>()
        override suspend fun get(key: String) = map[key]
        override suspend fun put(entity: TrackingStateEntity) { map[entity.key] = entity }
    }

    private class MemAlerts : AlertRepository {
        val alerts = MutableStateFlow<List<LocalAlert>>(emptyList())
        override fun observeAlerts() = alerts
        override fun observeUnreadCount() = MutableStateFlow(alerts.value.count { !it.read })
        override suspend fun add(type: AlertType, title: String, body: String, runId: String?, gameId: String?, categoryId: String?, userId: String?): Long {
            val id = alerts.value.size + 1L
            alerts.update { it + LocalAlert(id, type, title, body, 0, false, runId, gameId, categoryId, userId) }
            return id
        }
        override suspend fun markAllRead() {}
        override suspend fun clear() { alerts.value = emptyList() }
    }

    private fun run(id: String) = Run(
        id, "", "g", "c", null, listOf(PlayerRef.GuestRef("Runner")), null, null, RunTimes(60_000, 60_000, null, null),
        null, null, false, RunStatus(RunStatusType.VERIFIED, null, null, null), emptyList(), null, null, null, emptyMap(),
    )

    @Test fun firstCheckIsBaselineThenNewWorldRecordCreatesAlert() = runTest {
        var wrId = "run1"
        val favorites = FakeFavoritesRepository()
        favorites.add(Favorite(FavoriteType.CATEGORY, "c", "Game · Any%", null, null, "g", null, followed = true, createdAtMillis = 0))
        val lbRepo = FakeLeaderboardRepository { q ->
            Leaderboard("", q.gameId, q.categoryId, null, TimingMethod.REALTIME, listOf(LeaderboardEntry(1, run(wrId))), emptyMap(), emptyMap(), emptyMap(), emptyList(), emptyMap())
        }
        val alerts = MemAlerts()
        val tracker = FollowTrackerImpl(
            favorites, lbRepo, mockk<RunRepository>(), mockk<UserRepository>(), MemTrackingDao(), alerts, FakeWallClock(), Json,
        )
        assertTrue(tracker.checkForUpdates().isEmpty())
        assertTrue(tracker.checkForUpdates().isEmpty()) // unchanged
        wrId = "run2"
        val created = tracker.checkForUpdates()
        assertEquals(1, created.size)
        assertEquals(AlertType.NEW_RECORD, created.single().type)
        assertEquals("run2", created.single().runId)
        assertEquals(1, lbRepo.queries.first().top)
    }

    @Test fun unfollowedItemsAreNotChecked() = runTest {
        val favorites = FakeFavoritesRepository()
        favorites.add(Favorite(FavoriteType.CATEGORY, "c", "x", null, null, "g", null, followed = false, createdAtMillis = 0))
        val lbRepo = FakeLeaderboardRepository { error("must not be called") }
        val tracker = FollowTrackerImpl(favorites, lbRepo, mockk(), mockk(), MemTrackingDao(), MemAlerts(), FakeWallClock(), Json)
        assertTrue(tracker.checkForUpdates().isEmpty())
        assertTrue(lbRepo.queries.isEmpty())
    }
}
