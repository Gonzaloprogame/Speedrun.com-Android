package com.speedrunmobile.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.speedrunmobile.core.database.entity.AttemptEntity
import com.speedrunmobile.core.database.entity.AttemptSegmentEntity
import com.speedrunmobile.core.database.entity.AttemptWithSegments
import com.speedrunmobile.core.database.entity.CachedResponseEntity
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
import com.speedrunmobile.core.database.entity.TrackingStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CacheDao {
    @Query("SELECT * FROM cached_responses WHERE `key` = :key")
    suspend fun get(key: String): CachedResponseEntity?

    @Upsert
    suspend fun put(entity: CachedResponseEntity)

    @Query("DELETE FROM cached_responses")
    suspend fun clear()

    @Query("DELETE FROM cached_responses WHERE fetchedAtMillis < :olderThan")
    suspend fun deleteOlderThan(olderThan: Long)

    @Query("DELETE FROM cached_responses WHERE `key` LIKE :prefix || '%'")
    suspend fun deleteByPrefix(prefix: String)

    @Query("SELECT COUNT(*) FROM cached_responses")
    suspend fun count(): Int
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM favorites WHERE type = :type ORDER BY createdAtMillis DESC")
    fun observeByType(type: String): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE type = :type AND targetId = :targetId)")
    fun observeExists(type: String, targetId: String): Flow<Boolean>

    @Upsert
    suspend fun upsert(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE type = :type AND targetId = :targetId")
    suspend fun delete(type: String, targetId: String)

    @Query("UPDATE favorites SET followed = :followed WHERE type = :type AND targetId = :targetId")
    suspend fun setFollowed(type: String, targetId: String, followed: Boolean)

    @Query("SELECT * FROM favorites WHERE followed = 1")
    suspend fun getFollowed(): List<FavoriteEntity>
}

@Dao
interface TrackingDao {
    @Query("SELECT * FROM tracking_state WHERE `key` = :key")
    suspend fun get(key: String): TrackingStateEntity?

    @Upsert
    suspend fun put(entity: TrackingStateEntity)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY viewedAtMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<HistoryEntity>>

    @Upsert
    suspend fun upsert(entity: HistoryEntity)

    @Query("DELETE FROM history WHERE rowid NOT IN (SELECT rowid FROM history ORDER BY viewedAtMillis DESC LIMIT :keep)")
    suspend fun trim(keep: Int)

    @Query("DELETE FROM history")
    suspend fun clear()
}

@Dao
interface SplitsDao {
    @Transaction
    @Query("SELECT * FROM split_sets ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<SplitSetWithSegments>>

    @Transaction
    @Query("SELECT * FROM split_sets WHERE id = :id")
    fun observe(id: Long): Flow<SplitSetWithSegments?>

    @Transaction
    @Query("SELECT * FROM split_sets WHERE id = :id")
    suspend fun get(id: Long): SplitSetWithSegments?

    @Insert
    suspend fun insertSet(entity: SplitSetEntity): Long

    @Upsert
    suspend fun upsertSet(entity: SplitSetEntity)

    @Upsert
    suspend fun upsertSegments(segments: List<SegmentEntity>): List<Long>

    @Insert
    suspend fun insertSegment(segment: SegmentEntity): Long

    @Query("DELETE FROM segments WHERE splitSetId = :setId AND id NOT IN (:keepIds)")
    suspend fun deleteSegmentsExcept(setId: Long, keepIds: List<Long>)

    @Query("DELETE FROM split_sets WHERE id = :id")
    suspend fun deleteSet(id: Long)

    @Transaction
    @Query("SELECT * FROM attempts WHERE splitSetId = :setId ORDER BY startedAtMillis ASC")
    fun observeAttempts(setId: Long): Flow<List<AttemptWithSegments>>

    @Transaction
    @Query("SELECT * FROM attempts WHERE splitSetId = :setId ORDER BY startedAtMillis ASC")
    suspend fun getAttempts(setId: Long): List<AttemptWithSegments>

    @Insert
    suspend fun insertAttempt(attempt: AttemptEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttemptSegments(segments: List<AttemptSegmentEntity>)
}

@Dao
interface TimerSessionDao {
    @Query("SELECT * FROM timer_session WHERE id = 0")
    suspend fun get(): TimerSessionEntity?

    @Upsert
    suspend fun put(entity: TimerSessionEntity)

    @Query("DELETE FROM timer_session")
    suspend fun clear()
}

@Dao
interface ChallengeDao {
    @Query("SELECT * FROM challenges ORDER BY completedAtMillis IS NOT NULL, createdAtMillis DESC")
    fun observeAll(): Flow<List<ChallengeEntity>>

    @Upsert
    suspend fun upsert(entity: ChallengeEntity): Long

    @Query("DELETE FROM challenges WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM challenges WHERE splitSetId = :setId AND completedAtMillis IS NULL")
    suspend fun activeForSet(setId: Long): List<ChallengeEntity>
}

@Dao
interface RaceDao {
    @Transaction
    @Query("SELECT * FROM races ORDER BY startedAtMillis DESC")
    fun observeAll(): Flow<List<RaceWithParticipants>>

    @Transaction
    @Query("SELECT * FROM races WHERE id = :id")
    fun observe(id: Long): Flow<RaceWithParticipants?>

    @Insert
    suspend fun insertRace(entity: RaceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParticipants(entities: List<RaceParticipantEntity>)

    @Query("DELETE FROM races WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface AlertDao {
    @Query("SELECT * FROM local_alerts ORDER BY createdAtMillis DESC LIMIT 200")
    fun observeAll(): Flow<List<LocalAlertEntity>>

    @Query("SELECT COUNT(*) FROM local_alerts WHERE read = 0")
    fun observeUnread(): Flow<Int>

    @Insert
    suspend fun insert(entity: LocalAlertEntity): Long

    @Query("UPDATE local_alerts SET read = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM local_alerts")
    suspend fun clear()
}
