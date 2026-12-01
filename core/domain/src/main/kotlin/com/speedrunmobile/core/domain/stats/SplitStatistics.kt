package com.speedrunmobile.core.domain.stats

import com.speedrunmobile.core.model.Attempt
import com.speedrunmobile.core.model.SplitSet
import kotlin.math.sqrt

data class PbPoint(val attemptNumber: Int, val dateMillis: Long, val timeNanos: Long)

data class SegmentStats(
    val index: Int,
    val name: String,
    val samples: Int,
    val bestNanos: Long?,
    val averageNanos: Long?,
    val medianNanos: Long?,
    val stdDevNanos: Long?,
    /** 0..1, 1 = perfectly consistent. Derived from the coefficient of variation. */
    val consistency: Double?,
    /** Attempts that were reset while on this segment. */
    val resets: Int,
    /** Average time lost vs. the gold (average - best). */
    val possibleTimeSaveNanos: Long?,
)

data class SplitSetStats(
    val totalAttempts: Int,
    val finishedAttempts: Int,
    val completionRate: Double,
    val pbNanos: Long?,
    val sumOfBestNanos: Long?,
    val averageFinishedNanos: Long?,
    val totalPlaytimeMillis: Long,
    val pbHistory: List<PbPoint>,
    val finishedTimes: List<PbPoint>,
    val segments: List<SegmentStats>,
)

data class AttemptComparisonRow(val name: String, val aNanos: Long?, val bNanos: Long?, val diffNanos: Long?)

/**
 * Statistics calculated locally from timer attempts. They are never mixed with official
 * speedrun.com data; the UI labels them as local.
 */
object SplitStatistics {

    fun compute(set: SplitSet, attempts: List<Attempt>): SplitSetStats {
        val ordered = attempts.sortedBy { it.startedAtMillis }
        val finished = ordered.filter { it.finished && it.realTimeNanos != null }

        val pbHistory = mutableListOf<PbPoint>()
        val finishedTimes = mutableListOf<PbPoint>()
        var best: Long? = null
        ordered.forEachIndexed { i, a ->
            val t = a.realTimeNanos
            if (a.finished && t != null) {
                finishedTimes += PbPoint(i + 1, a.startedAtMillis, t)
                if (best == null || t < best!!) {
                    best = t
                    pbHistory += PbPoint(i + 1, a.startedAtMillis, t)
                }
            }
        }

        val segmentStats = set.segments.mapIndexed { index, seg ->
            val samples = ordered.mapNotNull { a ->
                a.segmentTimes.firstOrNull { it.segmentId == seg.id || (it.segmentId == 0L && it.segmentIndex == index) }?.segmentNanos
            }.filter { it > 0 }
            val resets = ordered.count { a -> !a.finished && lastReachedIndex(a) + 1 == index }
            val avg = samples.takeIf { it.isNotEmpty() }?.average()
            val std = if (samples.size >= 2 && avg != null) {
                sqrt(samples.sumOf { (it - avg) * (it - avg) } / (samples.size - 1))
            } else null
            val bestSample = listOfNotNull(seg.bestSegmentNanos, samples.minOrNull()).minOrNull()
            SegmentStats(
                index = index,
                name = seg.name,
                samples = samples.size,
                bestNanos = bestSample,
                averageNanos = avg?.toLong(),
                medianNanos = median(samples),
                stdDevNanos = std?.toLong(),
                consistency = if (std != null && avg != null && avg > 0) (1.0 - (std / avg)).coerceIn(0.0, 1.0) else null,
                resets = resets,
                possibleTimeSaveNanos = if (avg != null && bestSample != null) (avg.toLong() - bestSample).coerceAtLeast(0) else null,
            )
        }

        val playtime = ordered.sumOf { a -> ((a.endedAtMillis ?: a.startedAtMillis) - a.startedAtMillis).coerceAtLeast(0) }

        return SplitSetStats(
            totalAttempts = maxOf(set.attemptCount, ordered.size),
            finishedAttempts = finished.size,
            completionRate = if (ordered.isEmpty()) 0.0 else finished.size.toDouble() / ordered.size,
            pbNanos = set.pbNanos ?: best,
            sumOfBestNanos = set.sumOfBestNanos,
            averageFinishedNanos = finished.mapNotNull { it.realTimeNanos }.takeIf { it.isNotEmpty() }?.average()?.toLong(),
            totalPlaytimeMillis = playtime,
            pbHistory = pbHistory,
            finishedTimes = finishedTimes,
            segments = segmentStats,
        )
    }

    fun compareAttempts(set: SplitSet, a: Attempt, b: Attempt): List<AttemptComparisonRow> =
        set.segments.mapIndexed { i, seg ->
            val at = a.segmentTimes.firstOrNull { it.segmentId == seg.id }?.segmentNanos ?: a.segmentTimes.getOrNull(i)?.segmentNanos
            val bt = b.segmentTimes.firstOrNull { it.segmentId == seg.id }?.segmentNanos ?: b.segmentTimes.getOrNull(i)?.segmentNanos
            AttemptComparisonRow(seg.name, at, bt, if (at != null && bt != null) at - bt else null)
        }

    private fun lastReachedIndex(a: Attempt): Int = a.segmentTimes.indexOfLast { it.splitNanos != null }

    private fun median(values: List<Long>): Long? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 0) (sorted[mid - 1] + sorted[mid]) / 2 else sorted[mid]
    }
}
