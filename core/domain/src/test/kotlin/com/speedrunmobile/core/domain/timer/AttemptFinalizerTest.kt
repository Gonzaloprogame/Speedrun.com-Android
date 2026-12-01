package com.speedrunmobile.core.domain.timer

import com.speedrunmobile.core.domain.S
import com.speedrunmobile.core.domain.splitSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AttemptFinalizerTest {
    @Test fun firstFinishedRunBecomesPbAndGolds() {
        val set = splitSet(Triple("A", null, null), Triple("B", null, null))
        var st = TimerEngine.start(TimerState(2), 0, 1000)
        st = TimerEngine.split(st, 10 * S)
        st = TimerEngine.split(st, 30 * S)
        val r = AttemptFinalizer.finalize(set, st, 30 * S, 2000)!!
        assertTrue(r.isNewPersonalBest)
        assertEquals(2, r.newGolds)
        assertEquals(30 * S, r.updatedSet.pbNanos)
        assertEquals(20 * S, r.updatedSet.segments[1].bestSegmentNanos)
        assertEquals(1, r.updatedSet.attemptCount)
        assertEquals(1000, r.attempt.startedAtMillis)
    }

    @Test fun resetAttemptUpdatesGoldsButNotPb() {
        val set = splitSet(Triple("A", 10 * S, 10 * S), Triple("B", 30 * S, 20 * S))
        var st = TimerEngine.start(TimerState(2), 0, 0)
        st = TimerEngine.split(st, 8 * S)
        val r = AttemptFinalizer.finalize(set, st, 15 * S, 0)!!
        assertFalse(r.isNewPersonalBest)
        assertFalse(r.attempt.finished)
        assertNull(r.attempt.realTimeNanos)
        assertEquals(8 * S, r.updatedSet.segments[0].bestSegmentNanos)
        assertEquals(10 * S, r.updatedSet.segments[0].pbSplitNanos)
    }

    @Test fun slowerRunKeepsPb() {
        val set = splitSet(Triple("A", 10 * S, 10 * S), Triple("B", 30 * S, 20 * S))
        var st = TimerEngine.start(TimerState(2), 0, 0)
        st = TimerEngine.split(st, 12 * S)
        st = TimerEngine.split(st, 35 * S)
        val r = AttemptFinalizer.finalize(set, st, 35 * S, 0)!!
        assertFalse(r.isNewPersonalBest)
        assertEquals(30 * S, r.updatedSet.pbNanos)
        assertEquals(0, r.newGolds)
    }

    @Test fun notStartedProducesNothing() {
        assertNull(AttemptFinalizer.finalize(splitSet(Triple("A", null, null)), TimerState(1), 0, 0))
    }
}
