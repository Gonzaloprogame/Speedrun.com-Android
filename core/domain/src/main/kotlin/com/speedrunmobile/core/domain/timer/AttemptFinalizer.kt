package com.speedrunmobile.core.domain.timer

import com.speedrunmobile.core.model.Attempt
import com.speedrunmobile.core.model.AttemptSegmentTime
import com.speedrunmobile.core.model.SplitSet

data class FinalizedAttempt(val attempt: Attempt, val updatedSet: SplitSet, val isNewPersonalBest: Boolean, val newGolds: Int)

/**
 * Turns a finished or reset timer into an [Attempt] and the updated split set:
 * - every completed segment faster than its best segment becomes the new gold;
 * - a finished run faster than the PB (or the first finished run) replaces all PB splits.
 */
object AttemptFinalizer {

    fun finalize(set: SplitSet, state: TimerState, nowNanos: Long, wallMillis: Long): FinalizedAttempt? {
        if (state.phase == TimerPhase.NOT_STARTED) return null
        val finished = state.phase == TimerPhase.FINISHED
        val finalTime = if (finished) state.finishedNanos else null
        val segmentTimes = set.segments.mapIndexed { i, seg ->
            AttemptSegmentTime(
                segmentId = seg.id,
                segmentIndex = i,
                segmentNanos = SplitComparator.segmentTime(state.splits, i),
                splitNanos = state.splits.getOrNull(i),
            )
        }
        val previousPb = set.pbNanos
        val isPb = finished && finalTime != null && (previousPb == null || finalTime < previousPb)

        var golds = 0
        val updatedSegments = set.segments.mapIndexed { i, seg ->
            val segTime = segmentTimes[i].segmentNanos
            var updated = seg
            if (segTime != null && segTime > 0 && (seg.bestSegmentNanos == null || segTime < seg.bestSegmentNanos!!)) {
                updated = updated.copy(bestSegmentNanos = segTime)
                golds++
            }
            if (isPb) updated = updated.copy(pbSplitNanos = state.splits.getOrNull(i))
            updated
        }

        val attempt = Attempt(
            id = 0,
            splitSetId = set.id,
            startedAtMillis = state.startedAtWallMillis ?: wallMillis,
            endedAtMillis = wallMillis,
            finished = finished,
            realTimeNanos = finalTime,
            pausedNanos = TimerEngine.pausedTime(state, nowNanos),
            segmentTimes = segmentTimes,
            wasPersonalBest = isPb,
        )
        val updatedSet = set.copy(
            segments = updatedSegments,
            attemptCount = set.attemptCount + 1,
            updatedAtMillis = wallMillis,
        )
        return FinalizedAttempt(attempt, updatedSet, isPb, golds)
    }
}
