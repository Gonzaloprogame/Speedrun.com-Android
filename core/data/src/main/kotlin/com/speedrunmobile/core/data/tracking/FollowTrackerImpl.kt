package com.speedrunmobile.core.data.tracking

import com.speedrunmobile.core.common.TimeFormat
import com.speedrunmobile.core.common.WallClock
import com.speedrunmobile.core.database.dao.TrackingDao
import com.speedrunmobile.core.database.entity.TrackingStateEntity
import com.speedrunmobile.core.domain.repository.AlertRepository
import com.speedrunmobile.core.domain.repository.FavoritesRepository
import com.speedrunmobile.core.domain.repository.FollowTracker
import com.speedrunmobile.core.domain.repository.LeaderboardRepository
import com.speedrunmobile.core.domain.repository.RunFilter
import com.speedrunmobile.core.domain.repository.RunOrder
import com.speedrunmobile.core.domain.repository.RunRepository
import com.speedrunmobile.core.domain.repository.UserRepository
import com.speedrunmobile.core.model.AlertType
import com.speedrunmobile.core.model.Favorite
import com.speedrunmobile.core.model.FavoriteType
import com.speedrunmobile.core.model.LeaderboardQuery
import com.speedrunmobile.core.model.LocalAlert
import com.speedrunmobile.core.model.Player
import com.speedrunmobile.core.model.PlayerRef
import com.speedrunmobile.core.model.categoryId
import kotlinx.coroutines.flow.first
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Compares the current state of followed items with the last stored snapshot and records local
 * alerts. The first check of an item only stores a baseline (no alert). Each followed item costs
 * one request; the number of items per run is capped to respect the API rate limit.
 *
 * Alert texts are stored in English-neutral form with the item names; the notification layer
 * builds the localized title from [AlertType].
 */
@Singleton
class FollowTrackerImpl @Inject constructor(
    private val favorites: FavoritesRepository,
    private val leaderboards: LeaderboardRepository,
    private val runs: RunRepository,
    private val users: UserRepository,
    private val trackingDao: TrackingDao,
    private val alerts: AlertRepository,
    private val clock: WallClock,
    private val json: Json,
) : FollowTracker {

    override suspend fun checkForUpdates(): List<LocalAlert> {
        val followed = favorites.getFollowed().take(MAX_ITEMS_PER_CHECK)
        val created = mutableListOf<Long>()
        for (fav in followed) {
            runCatching {
                when (fav.type) {
                    FavoriteType.CATEGORY -> checkCategory(fav)?.let(created::add)
                    FavoriteType.GAME -> checkGame(fav)?.let(created::add)
                    FavoriteType.USER -> created += checkUser(fav)
                    FavoriteType.RUN -> checkRun(fav)?.let(created::add)
                }
            }
        }
        if (created.isEmpty()) return emptyList()
        return alerts.observeAlerts().first().filter { it.id in created }
    }

    private suspend fun previous(key: String) = trackingDao.get(key)?.value
    private suspend fun store(key: String, value: String) = trackingDao.put(TrackingStateEntity(key, value, clock.nowMillis()))

    /** New world record in a followed category (leaderboard top 1). */
    private suspend fun checkCategory(fav: Favorite): Long? {
        val gameId = fav.gameId ?: return null
        val lb = leaderboards.getLeaderboard(LeaderboardQuery(gameId, fav.categoryId, fav.levelId, top = 1), forceRefresh = true).data
        val wr = lb.entries.firstOrNull { it.place == 1 } ?: return null
        val key = "wr:${fav.targetId}"
        val before = previous(key)
        store(key, wr.run.id)
        if (before == null || before == wr.run.id) return null
        val holder = wr.run.players.joinToString { p ->
            when (p) {
                is PlayerRef.UserRef -> (lb.players[p.id] as? Player.Registered)?.user?.name ?: p.displayName ?: "?"
                is PlayerRef.GuestRef -> p.name
            }
        }
        return alerts.add(
            AlertType.NEW_RECORD, fav.title,
            "$holder · ${TimeFormat.formatMillis(wr.run.times.primaryMillis, true)}",
            wr.run.id, gameId, fav.categoryId, null,
        )
    }

    /** New verified runs in a followed game. */
    private suspend fun checkGame(fav: Favorite): Long? {
        val page = runs.getRuns(RunFilter(gameId = fav.targetId, status = "verified", orderBy = RunOrder.VERIFY_DATE), 0, pageSize = 20, forceRefresh = true).data
        val newest = page.items.firstOrNull() ?: return null
        val key = "game-runs:${fav.targetId}"
        val before = previous(key)
        store(key, newest.run.id)
        if (before == null || before == newest.run.id) return null
        val idx = page.items.indexOfFirst { it.run.id == before }
        val count = if (idx < 0) page.items.size else idx
        return alerts.add(AlertType.GAME_UPDATE, fav.title, "+$count", newest.run.id, fav.targetId, null, null)
    }

    /** New personal bests and place changes of a followed runner. */
    private suspend fun checkUser(fav: Favorite): List<Long> {
        val pbs = users.getPersonalBests(fav.targetId, forceRefresh = true).data
        val current = pbs.associate { "${it.run.categoryId}/${it.run.levelId}/${it.run.values.toSortedMap()}" to "${it.run.id}|${it.place}" }
        val key = "user-pbs:${fav.targetId}"
        val serializer = MapSerializer(String.serializer(), String.serializer())
        val before = previous(key)?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() }
        store(key, json.encodeToString(serializer, current))
        if (before == null) return emptyList()
        val result = mutableListOf<Long>()
        for (pb in pbs) {
            val boardKey = "${pb.run.categoryId}/${pb.run.levelId}/${pb.run.values.toSortedMap()}"
            val old = before[boardKey]
            val label = listOfNotNull(pb.game?.name, pb.category?.name, pb.level?.name).joinToString(" · ")
            when {
                old == null || old.substringBefore('|') != pb.run.id -> result += alerts.add(
                    AlertType.NEW_RUN, fav.title,
                    "$label · ${TimeFormat.formatMillis(pb.run.times.primaryMillis, true)} (#${pb.place})",
                    pb.run.id, pb.run.gameId, pb.run.categoryId, fav.targetId,
                )
                old.substringAfter('|') != pb.place.toString() -> result += alerts.add(
                    AlertType.RANKING_CHANGE, fav.title,
                    "$label · #${old.substringAfter('|')} → #${pb.place}",
                    pb.run.id, pb.run.gameId, pb.run.categoryId, fav.targetId,
                )
            }
            if (result.size >= 5) break
        }
        return result
    }

    /** Verification status changes of a followed run. */
    private suspend fun checkRun(fav: Favorite): Long? {
        val run = runs.getRun(fav.targetId, forceRefresh = true).data.run
        val key = "run-status:${fav.targetId}"
        val before = previous(key)
        store(key, run.status.type.name)
        if (before == null || before == run.status.type.name) return null
        return alerts.add(AlertType.RANKING_CHANGE, fav.title, run.status.type.name.lowercase(), run.id, run.gameId, run.categoryId, null)
    }

    private companion object { const val MAX_ITEMS_PER_CHECK = 30 }
}
