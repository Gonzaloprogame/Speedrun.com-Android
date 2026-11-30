package com.speedrunmobile.core.domain.stats

import com.speedrunmobile.core.domain.S
import com.speedrunmobile.core.domain.splitSet
import com.speedrunmobile.core.model.Attempt
import com.speedrunmobile.core.model.AttemptSegmentTime
import org.junit.Assert.assertEquals
import org.junit.Test

class SplitStatisticsTest {
    private val set = splitSet(Triple("A", 10 * S, 9 * S), Triple("B", 30 * S, 19 * S))

    private fun attempt(start: Long, a: Long?, b: Long?): Attempt {
        val split1 = a
        val split2 = if (a != null && b != null) a + b else null
        return Attempt(0, 1, start, start + 100, split2 != null, split2, 0,
            listOf(AttemptSegmentTime(1, 0, a, split1), AttemptSegmentTime(2, 1, b, split2)), false)
    }

    @Test fun computesPbHistoryAndSegmentStats() {
        val attempts = listOf(
            attempt(1, 12 * S, 22 * S), // 34 (PB #1)
            attempt(2, 10 * S, null),   // reset on B
            attempt(3, 11 * S, 20 * S), // 31 (PB #2)
            attempt(4, 13 * S, 25 * S), // 38
        )
        val stats = SplitStatistics.compute(set, attempts)
        assertEquals(4, stats.totalAttempts)
        assertEquals(3, stats.finishedAttempts)
        assertEquals(listOf(34 * S, 31 * S), stats.pbHistory.map { it.timeNanos })
        assertEquals(listOf(1, 3), stats.pbHistory.map { it.attemptNumber })
        assertEquals(4, stats.segments[0].samples)
        assertEquals(1, stats.segments[1].resets)
        assertEquals(11_500_000_000L, stats.segments[0].medianNanos)
        assertEquals(9 * S, stats.segments[0].bestNanos)
        assertEquals(400L, stats.totalPlaytimeMillis)
    }

    @Test fun compareAttemptsDiffsPerSegment() {
        val rows = SplitStatistics.compareAttempts(set, attempt(1, 12 * S, 22 * S), attempt(2, 10 * S, 25 * S))
        assertEquals(listOf(2 * S, -3 * S), rows.map { it.diffNanos })
    }
}
