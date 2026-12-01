package com.speedrunmobile.core.model

/**
 * A set of splits ("splits file"): the route segments plus the user's PB and best segments.
 * All durations are nanoseconds of game-independent real time measured by the local timer.
 */
data class SplitSet(
    val id: Long,
    val name: String,
    val gameName: String,
    val categoryName: String,
    val gameId: String?,
    val categoryId: String?,
    /** Timer start offset (negative = countdown before 0). */
    val offsetNanos: Long,
    val attemptCount: Int,
    val segments: List<Segment>,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
) {
    val pbNanos: Long? get() = segments.lastOrNull()?.pbSplitNanos
    val sumOfBestNanos: Long?
        get() = if (segments.isNotEmpty() && segments.all { it.bestSegmentNanos != null })
            segments.sumOf { it.bestSegmentNanos!! } else null
}

data class Segment(
    val id: Long,
    val name: String,
    val position: Int,
    /** Cumulative time at the end of this segment in the PB run. */
    val pbSplitNanos: Long?,
    /** Fastest ever duration of this segment alone ("gold"). */
    val bestSegmentNanos: Long?,
)

/** A finished or reset attempt with its per-segment results. */
data class Attempt(
    val id: Long,
    val splitSetId: Long,
    val startedAtMillis: Long,
    val endedAtMillis: Long?,
    val finished: Boolean,
    /** Final time for finished runs; null if the attempt was reset. */
    val realTimeNanos: Long?,
    val pausedNanos: Long,
    val segmentTimes: List<AttemptSegmentTime>,
    val wasPersonalBest: Boolean,
)

data class AttemptSegmentTime(
    val segmentId: Long,
    val segmentIndex: Int,
    /** Duration of this segment, null when skipped. */
    val segmentNanos: Long?,
    /** Cumulative time at the split, null when skipped. */
    val splitNanos: Long?,
)

/** Personal challenge: beat a target time, optionally tied to a split set. */
data class Challenge(
    val id: Long,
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

enum class RaceMode { COMPETITIVE, COOPERATIVE }

/** Local multiplayer race (never an official speedrun.com result). */
data class Race(
    val id: Long,
    val name: String,
    val mode: RaceMode,
    val startedAtMillis: Long,
    val segmentNames: List<String>,
    val participants: List<RaceParticipant>,
)

data class RaceParticipant(
    val slot: Int,
    val name: String,
    val finalNanos: Long?,
    val splitNanos: List<Long?>,
    val forfeited: Boolean,
    val place: Int?,
)
