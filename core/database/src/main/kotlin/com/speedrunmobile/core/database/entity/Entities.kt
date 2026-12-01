package com.speedrunmobile.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Generic API response cache: serialized domain models keyed by request. */
@Entity(tableName = "cached_responses")
data class CachedResponseEntity(
    @PrimaryKey val key: String,
    val json: String,
    val fetchedAtMillis: Long,
)

@Entity(tableName = "favorites", primaryKeys = ["type", "targetId"])
data class FavoriteEntity(
    val type: String,
    val targetId: String,
    val title: String,
    val subtitle: String?,
    val imageUrl: String?,
    val gameId: String?,
    val levelId: String?,
    val followed: Boolean,
    val createdAtMillis: Long,
)

/** Last observed state of a followed item, used to detect changes between worker runs. */
@Entity(tableName = "tracking_state")
data class TrackingStateEntity(
    @PrimaryKey val key: String,
    val value: String,
    val checkedAtMillis: Long,
)

@Entity(tableName = "history", primaryKeys = ["type", "targetId"], indices = [Index("viewedAtMillis")])
data class HistoryEntity(
    val type: String,
    val targetId: String,
    val title: String,
    val subtitle: String?,
    val imageUrl: String?,
    val gameId: String?,
    val extraId: String?,
    val viewedAtMillis: Long,
)

@Entity(tableName = "split_sets")
data class SplitSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val gameName: String,
    val categoryName: String,
    val gameId: String?,
    val categoryId: String?,
    val offsetNanos: Long,
    val attemptCount: Int,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
)

@Entity(
    tableName = "segments",
    foreignKeys = [ForeignKey(SplitSetEntity::class, ["id"], ["splitSetId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("splitSetId")],
)
data class SegmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val splitSetId: Long,
    val position: Int,
    val name: String,
    val pbSplitNanos: Long?,
    val bestSegmentNanos: Long?,
)

@Entity(
    tableName = "attempts",
    foreignKeys = [ForeignKey(SplitSetEntity::class, ["id"], ["splitSetId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("splitSetId")],
)
data class AttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val splitSetId: Long,
    val startedAtMillis: Long,
    val endedAtMillis: Long?,
    val finished: Boolean,
    val realTimeNanos: Long?,
    val pausedNanos: Long,
    val wasPersonalBest: Boolean,
)

@Entity(
    tableName = "attempt_segments",
    primaryKeys = ["attemptId", "segmentIndex"],
    foreignKeys = [ForeignKey(AttemptEntity::class, ["id"], ["attemptId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("segmentId")],
)
data class AttemptSegmentEntity(
    val attemptId: Long,
    val segmentIndex: Int,
    val segmentId: Long,
    val segmentNanos: Long?,
    val splitNanos: Long?,
)

/** Single-row table holding the running timer so it survives process death. */
@Entity(tableName = "timer_session")
data class TimerSessionEntity(
    @PrimaryKey val id: Int = 0,
    val splitSetId: Long?,
    val stateJson: String,
    val savedAtMonotonicNanos: Long,
    val wallMinusMonotonicMillis: Long,
)

@Entity(tableName = "challenges")
data class ChallengeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val splitSetId: Long?,
    val gameName: String,
    val categoryName: String,
    val targetNanos: Long,
    val deadlineMillis: Long?,
    val createdAtMillis: Long,
    val completedAtMillis: Long?,
    val bestAttemptNanos: Long?,
)

@Entity(tableName = "races")
data class RaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val mode: String,
    val startedAtMillis: Long,
    /** Segment names separated by U+001F (unit separator). */
    val segmentNames: String,
)

@Entity(
    tableName = "race_participants",
    primaryKeys = ["raceId", "slot"],
    foreignKeys = [ForeignKey(RaceEntity::class, ["id"], ["raceId"], onDelete = ForeignKey.CASCADE)],
)
data class RaceParticipantEntity(
    val raceId: Long,
    val slot: Int,
    val name: String,
    val finalNanos: Long?,
    /** Comma separated cumulative split times; empty entries are skipped splits. */
    val splitNanos: String,
    val forfeited: Boolean,
    val place: Int?,
)

@Entity(tableName = "local_alerts", indices = [Index("createdAtMillis")])
data class LocalAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val title: String,
    val body: String,
    val createdAtMillis: Long,
    val read: Boolean,
    val runId: String?,
    val gameId: String?,
    val categoryId: String?,
    val userId: String?,
)
