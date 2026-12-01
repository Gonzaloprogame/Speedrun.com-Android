package com.speedrunmobile.core.domain.timer

import com.speedrunmobile.core.domain.S
import com.speedrunmobile.core.domain.splitSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitComparatorTest {
    private val set = splitSet(
        Triple("A", 10 * S, 9 * S),
        Triple("B", 25 * S, 14 * S),
        Triple("C", 40 * S, 14 * S),
    )

    @Test fun deltasAndGolds() {
        var st = TimerEngine.start(TimerState(3), 0, 0)
        st = TimerEngine.split(st, 8 * S)   // seg 8s: gold (best 9), delta -2
        st = TimerEngine.split(st, 24 * S)  // seg 16s: not gold, delta -1
        val sum = SplitComparator.summarize(set.segments, st, 30 * S)
        assertEquals(-2 * S, sum.rows[0].deltaNanos)
        assertTrue(sum.rows[0].isGold)
        assertEquals(-1 * S, sum.rows[1].deltaNanos)
        assertFalse(sum.rows[1].isGold)
        assertEquals(1 * S, sum.previousSegmentDeltaNanos) // lost 1s on B relative to A's delta
        assertEquals(24 * S + 14 * S, sum.bestPossibleNanos)
        assertEquals(37 * S, sum.sumOfBestNanos)
        assertEquals(39 * S, sum.currentPaceNanos)
        assertTrue(sum.rows[2].isCurrent)
        assertNull(sum.rows[2].liveDeltaNanos) // 30 < 40
        val behind = SplitComparator.summarize(set.segments, st, 42 * S)
        assertEquals(2 * S, behind.rows[2].liveDeltaNanos)
    }

    @Test fun bestSegmentsComparisonIsCumulative() {
        val cmp = SplitComparator.comparisonSplits(set.segments, Comparison.BEST_SEGMENTS)
        assertEquals(listOf<Long?>(9 * S, 23 * S, 37 * S), cmp)
    }

    @Test fun skippedSplitHasNoSegmentTime() {
        var st = TimerEngine.start(TimerState(3), 0, 0)
        st = TimerEngine.skip(st)
        st = TimerEngine.split(st, 20 * S)
        val sum = SplitComparator.summarize(set.segments, st, 21 * S)
        assertTrue(sum.rows[0].isSkipped)
        assertNull(sum.rows[1].segmentNanos)
        assertEquals(-5 * S, sum.rows[1].deltaNanos)
    }
}
