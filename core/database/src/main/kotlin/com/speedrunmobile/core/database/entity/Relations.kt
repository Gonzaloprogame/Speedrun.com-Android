package com.speedrunmobile.core.database.entity

import androidx.room.Embedded
import androidx.room.Relation

data class SplitSetWithSegments(
    @Embedded val set: SplitSetEntity,
    @Relation(parentColumn = "id", entityColumn = "splitSetId")
    val segments: List<SegmentEntity>,
)

data class AttemptWithSegments(
    @Embedded val attempt: AttemptEntity,
    @Relation(parentColumn = "id", entityColumn = "attemptId")
    val segments: List<AttemptSegmentEntity>,
)

data class RaceWithParticipants(
    @Embedded val race: RaceEntity,
    @Relation(parentColumn = "id", entityColumn = "raceId")
    val participants: List<RaceParticipantEntity>,
)
