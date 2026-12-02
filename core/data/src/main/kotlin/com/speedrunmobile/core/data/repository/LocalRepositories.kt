package com.speedrunmobile.core.data.repository

import androidx.room.withTransaction
import com.speedrunmobile.core.common.WallClock
import com.speedrunmobile.core.database.SpeedrunDatabase
import com.speedrunmobile.core.database.dao.AlertDao
import com.speedrunmobile.core.database.dao.ChallengeDao
import com.speedrunmobile.core.database.dao.FavoriteDao
import com.speedrunmobile.core.database.dao.HistoryDao
import com.speedrunmobile.core.database.dao.RaceDao
import com.speedrunmobile.core.database.dao.SplitsDao
import com.speedrunmobile.core.database.dao.TimerSessionDao
import com.speedrunmobile.core.database.entity.AttemptEntity
import com.speedrunmobile.core.database.entity.AttemptSegmentEntity
import com.speedrunmobile.core.database.entity.AttemptWithSegments
import com.speedrunmobile.core.database.entity.ChallengeEntity
import com.speedrunmobile.core.database.entity.FavoriteEntity
import com.speedrunmobile.core.database.entity.HistoryEntity
import com.speedrunmobile.core.database.entity.LocalAlertEntity
import com.speedrunmobile.core.database.entity.RaceEntity
import com.speedrunmobile.core.database.entity.RaceParticipantEntity
import com.speedrunmobile.core.database.entity.RaceWithParticipants
import com.speedrunmobile.core.database.entity.SegmentEntity
import com.speedrunmobile.core.database.entity.SplitSetEntity
import com.speedrunmobile.core.database.entity.SplitSetWithSegments
import com.speedrunmobile.core.database.entity.TimerSessionEntity
import com.speedrunmobile.core.datastore.PreferencesDataSource
import com.speedrunmobile.core.domain.repository.AlertRepository
import com.speedrunmobile.core.domain.repository.ChallengeRepository
import com.speedrunmobile.core.domain.repository.FavoritesRepository
import com.speedrunmobile.core.domain.repository.HistoryRepository
import com.speedrunmobile.core.domain.repository.PreferencesRepository
import com.speedrunmobile.core.domain.repository.RaceRepository
import com.speedrunmobile.core.domain.repository.SplitsRepository
import com.speedrunmobile.core.domain.repository.TimerSessionRepository
import com.speedrunmobile.core.domain.timer.PersistedTimerSession
import com.speedrunmobile.core.domain.timer.TimerPhase
import com.speedrunmobile.core.domain.timer.TimerState
import com.speedrunmobile.core.model.AlertType
import com.speedrunmobile.core.model.AppLanguage
import com.speedrunmobile.core.model.Attempt
import com.speedrunmobile.core.model.AttemptSegmentTime
import com.speedrunmobile.core.model.Challenge
import com.speedrunmobile.core.model.Favorite
import com.speedrunmobile.core.model.FavoriteType
import com.speedrunmobile.core.model.HistoryItem
import com.speedrunmobile.core.model.HistoryType
import com.speedrunmobile.core.model.LocalAlert
import com.speedrunmobile.core.model.Race
import com.speedrunmobile.core.model.RaceMode
import com.speedrunmobile.core.model.RaceParticipant
import com.speedrunmobile.core.model.Segment
import com.speedrunmobile.core.model.SplitSet
import com.speedrunmobile.core.model.ThemeMode
import com.speedrunmobile.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

// ---------- Favourites & history ----------

private fun FavoriteEntity.toModel() = Favorite(
    type = FavoriteType.valueOf(type), targetId = targetId, title = title, subtitle = subtitle,
    imageUrl = imageUrl, gameId = gameId, levelId = levelId, followed = followed, createdAtMillis = createdAtMillis,
)

@Singleton
class FavoritesRepositoryImpl @Inject constructor(private val dao: FavoriteDao) : FavoritesRepository {
    override fun observeAll() = dao.observeAll().map { list -> list.mapNotNull { runCatching { it.toModel() }.getOrNull() } }
    override fun observeByType(type: FavoriteType) = dao.observeByType(type.name).map { l -> l.map { it.toModel() } }
    override fun observeIsFavorite(type: FavoriteType, targetId: String) = dao.observeExists(type.name, targetId)
    override suspend fun add(favorite: Favorite) = dao.upsert(
        FavoriteEntity(
            favorite.type.name, favorite.targetId, favorite.title.take(120), favorite.subtitle?.take(160),
            favorite.imageUrl, favorite.gameId, favorite.levelId, favorite.followed, favorite.createdAtMillis,
        ),
    )
    override suspend fun remove(type: FavoriteType, targetId: String) = dao.delete(type.name, targetId)
    override suspend fun setFollowed(type: FavoriteType, targetId: String, followed: Boolean) = dao.setFollowed(type.name, targetId, followed)
    override suspend fun getFollowed(): List<Favorite> = dao.getFollowed().map { it.toModel() }
}

@Singleton
class HistoryRepositoryImpl @Inject constructor(private val dao: HistoryDao) : HistoryRepository {
    override fun observeRecent(limit: Int): Flow<List<HistoryItem>> = dao.observeRecent(limit).map { list ->
        list.mapNotNull { e ->
            runCatching {
                HistoryItem(HistoryType.valueOf(e.type), e.targetId, e.title, e.subtitle, e.imageUrl, e.gameId, e.extraId, e.viewedAtMillis)
            }.getOrNull()
        }
    }

    override suspend fun record(item: HistoryItem) {
        dao.upsert(
            HistoryEntity(item.type.name, item.targetId, item.title.take(120), item.subtitle?.take(160), item.imageUrl, item.gameId, item.extraId, item.viewedAtMillis),
        )
        dao.trim(MAX_HISTORY)
    }

    override suspend fun clear() = dao.clear()

    private companion object { const val MAX_HISTORY = 200 }
}

@Singleton
class PreferencesRepositoryImpl @Inject constructor(private val source: PreferencesDataSource) : PreferencesRepository {
    override val preferences: Flow<UserPreferences> = source.preferences
    override suspend fun setThemeMode(mode: ThemeMode) { source.setTheme(mode) }
    override suspend fun setLanguage(language: AppLanguage) { source.setLanguage(language) }
    override suspend fun setNotificationsEnabled(enabled: Boolean) { source.setNotifications(enabled) }
    override suspend fun setCheckIntervalHours(hours: Int) { source.setInterval(hours) }
    override suspend fun setWifiOnlySync(enabled: Boolean) { source.setWifiOnly(enabled) }
    override suspend fun setTimerShowMillis(enabled: Boolean) { source.setTimerMillis(enabled) }
    override suspend fun setTimerKeepScreenOn(enabled: Boolean) { source.setKeepScreenOn(enabled) }
    override suspend fun setTimerHaptics(enabled: Boolean) { source.setHaptics(enabled) }
    override suspend fun setInAppVideo(enabled: Boolean) { source.setInAppVideo(enabled) }
    override suspend fun setTimerHardwareKeys(enabled: Boolean) { source.setHardwareKeys(enabled) }
    override suspend fun setLinkedUser(id: String?, name: String?) { source.setLinkedUser(id, name) }
    override suspend fun setOnboardingCompleted(done: Boolean) { source.setOnboardingCompleted(done) }
}

// ---------- Splits ----------

internal fun SplitSetWithSegments.toModel() = SplitSet(
    id = set.id, name = set.name, gameName = set.gameName, categoryName = set.categoryName,
    gameId = set.gameId, categoryId = set.categoryId, offsetNanos = set.offsetNanos,
    attemptCount = set.attemptCount,
    segments = segments.sortedBy { it.position }.map { Segment(it.id, it.name, it.position, it.pbSplitNanos, it.bestSegmentNanos) },
    createdAtMillis = set.createdAtMillis, updatedAtMillis = set.updatedAtMillis,
)

internal fun AttemptWithSegments.toModel() = Attempt(
    id = attempt.id, splitSetId = attempt.splitSetId, startedAtMillis = attempt.startedAtMillis,
    endedAtMillis = attempt.endedAtMillis, finished = attempt.finished, realTimeNanos = attempt.realTimeNanos,
    pausedNanos = attempt.pausedNanos,
    segmentTimes = segments.sortedBy { it.segmentIndex }.map { AttemptSegmentTime(it.segmentId, it.segmentIndex, it.segmentNanos, it.splitNanos) },
    wasPersonalBest = attempt.wasPersonalBest,
)

@Singleton
class SplitsRepositoryImpl @Inject constructor(
    private val db: SpeedrunDatabase,
    private val dao: SplitsDao,
) : SplitsRepository {
    override fun observeSplitSets() = dao.observeAll().map { l -> l.map { it.toModel() } }
    override fun observeSplitSet(id: Long) = dao.observe(id).map { it?.toModel() }
    override suspend fun getSplitSet(id: Long) = dao.get(id)?.toModel()

    override suspend fun save(splitSet: SplitSet): Long = db.withTransaction { saveInternal(splitSet) }

    /** Returns the set id; segment ids of new segments are assigned by Room. */
    private suspend fun saveInternal(splitSet: SplitSet): Long {
        val entity = SplitSetEntity(
            id = splitSet.id, name = splitSet.name.take(80), gameName = splitSet.gameName.take(120),
            categoryName = splitSet.categoryName.take(120), gameId = splitSet.gameId, categoryId = splitSet.categoryId,
            offsetNanos = splitSet.offsetNanos, attemptCount = splitSet.attemptCount,
            createdAtMillis = splitSet.createdAtMillis, updatedAtMillis = splitSet.updatedAtMillis,
        )
        val setId = if (splitSet.id == 0L) dao.insertSet(entity) else { dao.upsertSet(entity); splitSet.id }
        val keptIds = splitSet.segments.mapIndexed { index, seg ->
            val e = SegmentEntity(seg.id, setId, index, seg.name.take(80), seg.pbSplitNanos, seg.bestSegmentNanos)
            if (seg.id == 0L) dao.insertSegment(e) else { dao.upsertSegments(listOf(e)); seg.id }
        }
        dao.deleteSegmentsExcept(setId, keptIds.ifEmpty { listOf(-1L) })
        return setId
    }

    override suspend fun delete(id: Long) = dao.deleteSet(id)
    override fun observeAttempts(splitSetId: Long) = dao.observeAttempts(splitSetId).map { l -> l.map { it.toModel() } }
    override suspend fun getAttempts(splitSetId: Long) = dao.getAttempts(splitSetId).map { it.toModel() }

    override suspend fun recordAttempt(attempt: Attempt, updatedSet: SplitSet): Long = db.withTransaction {
        saveInternal(updatedSet)
        insertAttempt(attempt, updatedSet.id, updatedSet.segments.map { it.id })
    }

    private suspend fun insertAttempt(attempt: Attempt, setId: Long, segmentIds: List<Long>): Long {
        val id = dao.insertAttempt(
            AttemptEntity(0, setId, attempt.startedAtMillis, attempt.endedAtMillis, attempt.finished, attempt.realTimeNanos, attempt.pausedNanos, attempt.wasPersonalBest),
        )
        dao.insertAttemptSegments(
            attempt.segmentTimes.map {
                AttemptSegmentEntity(id, it.segmentIndex, segmentIds.getOrNull(it.segmentIndex) ?: it.segmentId, it.segmentNanos, it.splitNanos)
            },
        )
        return id
    }

    override suspend fun import(splitSet: SplitSet, attempts: List<Attempt>): Long = db.withTransaction {
        val setId = saveInternal(splitSet.copy(id = 0, segments = splitSet.segments.map { it.copy(id = 0) }))
        val segmentIds = dao.get(setId)!!.segments.sortedBy { it.position }.map { it.id }
        attempts.forEach { insertAttempt(it, setId, segmentIds) }
        setId
    }
}

// ---------- Timer session ----------

@Serializable
private data class TimerStateSnapshot(
    val segmentCount: Int, val phase: String, val offsetNanos: Long, val startNanos: Long,
    val pauseStartedNanos: Long?, val pausedTotalNanos: Long, val splits: List<Long?>,
    val finishedNanos: Long?, val startedAtWallMillis: Long?,
)

@Singleton
class TimerSessionRepositoryImpl @Inject constructor(
    private val dao: TimerSessionDao,
    private val json: Json,
) : TimerSessionRepository {
    override suspend fun save(session: PersistedTimerSession) {
        val s = session.state
        val snapshot = TimerStateSnapshot(
            s.segmentCount, s.phase.name, s.offsetNanos, s.startNanos, s.pauseStartedNanos,
            s.pausedTotalNanos, s.splits, s.finishedNanos, s.startedAtWallMillis,
        )
        dao.put(
            TimerSessionEntity(0, session.splitSetId, json.encodeToString(TimerStateSnapshot.serializer(), snapshot), session.savedAtMonotonicNanos, session.wallMinusMonotonicMillis),
        )
    }

    override suspend fun load(): PersistedTimerSession? {
        val e = dao.get() ?: return null
        val snap = runCatching { json.decodeFromString(TimerStateSnapshot.serializer(), e.stateJson) }.getOrNull() ?: return null
        val state = runCatching {
            TimerState(
                segmentCount = snap.segmentCount, phase = TimerPhase.valueOf(snap.phase), offsetNanos = snap.offsetNanos,
                startNanos = snap.startNanos, pauseStartedNanos = snap.pauseStartedNanos, pausedTotalNanos = snap.pausedTotalNanos,
                splits = snap.splits, finishedNanos = snap.finishedNanos, startedAtWallMillis = snap.startedAtWallMillis,
            )
        }.getOrNull() ?: return null
        return PersistedTimerSession(e.splitSetId, state, e.savedAtMonotonicNanos, e.wallMinusMonotonicMillis)
    }

    override suspend fun clear() = dao.clear()
}

// ---------- Competitions ----------

private fun ChallengeEntity.toModel() = Challenge(id, title, splitSetId, gameName, categoryName, targetNanos, deadlineMillis, createdAtMillis, completedAtMillis, bestAttemptNanos)

@Singleton
class ChallengeRepositoryImpl @Inject constructor(private val dao: ChallengeDao) : ChallengeRepository {
    override fun observeChallenges() = dao.observeAll().map { l -> l.map { it.toModel() } }
    override suspend fun save(challenge: Challenge): Long {
        val c = challenge
        val result = dao.upsert(ChallengeEntity(c.id, c.title.take(80), c.splitSetId, c.gameName.take(120), c.categoryName.take(120), c.targetNanos, c.deadlineMillis, c.createdAtMillis, c.completedAtMillis, c.bestAttemptNanos))
        return if (c.id != 0L) c.id else result
    }
    override suspend fun delete(id: Long) = dao.delete(id)
    override suspend fun getActiveForSplitSet(splitSetId: Long) = dao.activeForSet(splitSetId).map { it.toModel() }
}

private const val SEPARATOR = '\u001F'

private fun RaceWithParticipants.toModel() = Race(
    id = race.id, name = race.name,
    mode = runCatching { RaceMode.valueOf(race.mode) }.getOrDefault(RaceMode.COMPETITIVE),
    startedAtMillis = race.startedAtMillis,
    segmentNames = race.segmentNames.split(SEPARATOR).filter { it.isNotEmpty() },
    participants = participants.sortedBy { it.slot }.map { p ->
        RaceParticipant(
            p.slot, p.name, p.finalNanos,
            if (p.splitNanos.isEmpty()) emptyList() else p.splitNanos.split(',').map { it.toLongOrNull() },
            p.forfeited, p.place,
        )
    },
)

@Singleton
class RaceRepositoryImpl @Inject constructor(private val db: SpeedrunDatabase, private val dao: RaceDao) : RaceRepository {
    override fun observeRaces() = dao.observeAll().map { l -> l.map { it.toModel() } }
    override fun observeRace(id: Long) = dao.observe(id).map { it?.toModel() }
    override suspend fun save(race: Race): Long = db.withTransaction {
        val id = dao.insertRace(RaceEntity(0, race.name.take(80), race.mode.name, race.startedAtMillis, race.segmentNames.joinToString(SEPARATOR.toString()) { it.replace(SEPARATOR, ' ') }))
        dao.insertParticipants(
            race.participants.map {
                RaceParticipantEntity(id, it.slot, it.name.take(40), it.finalNanos, it.splitNanos.joinToString(",") { v -> v?.toString().orEmpty() }, it.forfeited, it.place)
            },
        )
        id
    }
    override suspend fun delete(id: Long) = dao.delete(id)
}

// ---------- Local alerts ----------

@Singleton
class AlertRepositoryImpl @Inject constructor(private val dao: AlertDao, private val clock: WallClock) : AlertRepository {
    override fun observeAlerts(): Flow<List<LocalAlert>> = dao.observeAll().map { l ->
        l.map { LocalAlert(it.id, runCatching { AlertType.valueOf(it.type) }.getOrDefault(AlertType.GAME_UPDATE), it.title, it.body, it.createdAtMillis, it.read, it.runId, it.gameId, it.categoryId, it.userId) }
    }
    override fun observeUnreadCount() = dao.observeUnread()
    override suspend fun add(type: AlertType, title: String, body: String, runId: String?, gameId: String?, categoryId: String?, userId: String?): Long =
        dao.insert(LocalAlertEntity(0, type.name, title, body, clock.nowMillis(), false, runId, gameId, categoryId, userId))
    override suspend fun markAllRead() = dao.markAllRead()
    override suspend fun clear() = dao.clear()
}
