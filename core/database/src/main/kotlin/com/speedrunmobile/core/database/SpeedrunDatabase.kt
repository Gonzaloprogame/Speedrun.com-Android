package com.speedrunmobile.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.speedrunmobile.core.database.dao.AlertDao
import com.speedrunmobile.core.database.dao.CacheDao
import com.speedrunmobile.core.database.dao.ChallengeDao
import com.speedrunmobile.core.database.dao.FavoriteDao
import com.speedrunmobile.core.database.dao.HistoryDao
import com.speedrunmobile.core.database.dao.RaceDao
import com.speedrunmobile.core.database.dao.SplitsDao
import com.speedrunmobile.core.database.dao.TimerSessionDao
import com.speedrunmobile.core.database.dao.TrackingDao
import com.speedrunmobile.core.database.entity.AttemptEntity
import com.speedrunmobile.core.database.entity.AttemptSegmentEntity
import com.speedrunmobile.core.database.entity.CachedResponseEntity
import com.speedrunmobile.core.database.entity.ChallengeEntity
import com.speedrunmobile.core.database.entity.FavoriteEntity
import com.speedrunmobile.core.database.entity.HistoryEntity
import com.speedrunmobile.core.database.entity.LocalAlertEntity
import com.speedrunmobile.core.database.entity.RaceEntity
import com.speedrunmobile.core.database.entity.RaceParticipantEntity
import com.speedrunmobile.core.database.entity.SegmentEntity
import com.speedrunmobile.core.database.entity.SplitSetEntity
import com.speedrunmobile.core.database.entity.TimerSessionEntity
import com.speedrunmobile.core.database.entity.TrackingStateEntity

@Database(
    entities = [
        CachedResponseEntity::class,
        FavoriteEntity::class,
        TrackingStateEntity::class,
        HistoryEntity::class,
        SplitSetEntity::class,
        SegmentEntity::class,
        AttemptEntity::class,
        AttemptSegmentEntity::class,
        TimerSessionEntity::class,
        ChallengeEntity::class,
        RaceEntity::class,
        RaceParticipantEntity::class,
        LocalAlertEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class SpeedrunDatabase : RoomDatabase() {
    abstract fun cacheDao(): CacheDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun trackingDao(): TrackingDao
    abstract fun historyDao(): HistoryDao
    abstract fun splitsDao(): SplitsDao
    abstract fun timerSessionDao(): TimerSessionDao
    abstract fun challengeDao(): ChallengeDao
    abstract fun raceDao(): RaceDao
    abstract fun alertDao(): AlertDao
}
