package com.speedrunmobile.core.domain.timer

import com.speedrunmobile.core.model.Segment

enum class Comparison { PERSONAL_BEST, BEST_SEGMENTS }

/** UI-ready row for a segment in the running timer. */
data class SegmentRow(
    val index: Int,
    val name: String,
    /** Cumulative comparison time for this split (PB split or sum of best). */
    val comparisonSplitNanos: Long?,
    /** Cumulative time achieved in this attempt, null if not reached or skipped. */
    val splitNanos: Long?,
    val segmentNanos: Long?,
    /** splitNanos - comparisonSplitNanos (negative = ahead). */
    val deltaNanos: Long?,
    val isGold: Boolean,
    val isCurrent: Boolean,
    val isSkipped: Boolean,
    /** Delta shown live on the current segment once we are behind the comparison. */
    val liveDeltaNanos: Long?,
)

data class TimerSummary(
    val rows: List<SegmentRow>,
    val currentTimeNanos: Long,
    val currentSegmentNanos: Long,
    val previousSegmentDeltaNanos: Long?,
    val pbNanos: Long?,
    val sumOfBestNanos: Long?,
    /** Time at last split + best segments for the remaining segments. */
    val bestPossibleNanos: Long?,
    /** Live projection: current pace vs. PB at the last completed split. */
    val currentPaceNanos: Long?,
)

object SplitComparator {

    fun comparisonSplits(segments: List<Segment>, comparison: Comparison): List<Long?> = when (comparison) {
        Comparison.PERSONAL_BEST -> segments.map { it.pbSplitNanos }
        Comparison.BEST_SEGMENTS -> {
            var acc: Long? = 0L
            segments.map { s ->
                acc = if (acc != null && s.bestSegmentNanos != null) acc!! + s.bestSegmentNanos!! else null
                acc
            }
        }
    }

    /** Duration of segment [index] given cumulative splits. Null if this or the previous split was skipped. */
    fun segmentTime(splits: List<Long?>, index: Int): Long? {
        val current = splits.getOrNull(index) ?: return null
        if (index == 0) return current
        val previous = splits[index - 1] ?: return null
        return current - previous
    }

    fun summarize(
        segments: List<Segment>,
        state: TimerState,
        nowNanos: Long,
        comparison: Comparison = Comparison.PERSONAL_BEST,
    ): TimerSummary {
        val comparisonSplits = comparisonSplits(segments, comparison)
        val current = TimerEngine.currentTime(state, nowNanos)
        val currentIndex = state.currentSegmentIndex
        val lastSplit = state.splits.lastOrNull { it != null }
        val lastSplitIndex = state.splits.indexOfLast { it != null }
        val currentSegment = current - (lastSplit ?: 0L)

        val rows = segments.mapIndexed { i, seg ->
            val split = state.splits.getOrNull(i)
            val reached = i < state.splits.size
            val segTime = segmentTime(state.splits, i)
            val cmp = comparisonSplits.getOrNull(i)
            val isCurrent = i == currentIndex && state.isActive
            val live = if (isCurrent && cmp != null && current > cmp) current - cmp else null
            SegmentRow(
                index = i,
                name = seg.name,
                comparisonSplitNanos = cmp,
                splitNanos = split,
                segmentNanos = segTime,
                deltaNanos = if (split != null && cmp != null) split - cmp else null,
                isGold = segTime != null && (seg.bestSegmentNanos == null || segTime < seg.bestSegmentNanos!!),
                isCurrent = isCurrent,
                isSkipped = reached && split == null,
                liveDeltaNanos = live,
            )
        }

        val previousDelta = state.splits.lastIndex.takeIf { it >= 0 }?.let { last ->
            val now = rows.getOrNull(last)?.deltaNanos ?: return@let null
            val before = (last - 1).takeIf { it >= 0 }?.let { rows[it].deltaNanos } ?: 0L
            now - before
        }

        val remainingBest = segments.drop(lastSplitIndex + 1).map { it.bestSegmentNanos }
        val bestPossible = if (remainingBest.all { it != null }) {
            (lastSplit ?: 0L) + remainingBest.sumOf { it!! }
        } else null

        val pb = segments.lastOrNull()?.pbSplitNanos
        val pace = if (lastSplitIndex >= 0) {
            val d = rows[lastSplitIndex].deltaNanos
            if (d != null && pb != null) pb + d else null
        } else null

        val sob = if (segments.all { it.bestSegmentNanos != null }) segments.sumOf { it.bestSegmentNanos!! } else null

        return TimerSummary(
            rows = rows,
            currentTimeNanos = current,
            currentSegmentNanos = currentSegment,
            previousSegmentDeltaNanos = previousDelta,
            pbNanos = pb,
            sumOfBestNanos = sob,
            bestPossibleNanos = bestPossible,
            currentPaceNanos = pace,
        )
    }
}
