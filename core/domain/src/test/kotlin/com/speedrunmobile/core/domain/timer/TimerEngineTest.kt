package com.speedrunmobile.core.domain.timer

import com.speedrunmobile.core.domain.S
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimerEngineTest {
    private val base = 1_000 * S

    @Test fun runningTimeIsDerivedFromMonotonicClock() {
        val s = TimerEngine.start(TimerState(3), base, 0)
        assertEquals(TimerPhase.RUNNING, s.phase)
        assertEquals(5 * S, TimerEngine.currentTime(s, base + 5 * S))
        // Same answer regardless of how often we "look" at it: no tick accumulation.
        assertEquals(3_600 * S, TimerEngine.currentTime(s, base + 3_600 * S))
    }

    @Test fun pauseExcludesPausedDuration() {
        var s = TimerEngine.start(TimerState(2), base, 0)
        s = TimerEngine.pause(s, base + 10 * S)
        assertEquals(10 * S, TimerEngine.currentTime(s, base + 50 * S))
        s = TimerEngine.resume(s, base + 50 * S)
        assertEquals(15 * S, TimerEngine.currentTime(s, base + 55 * S))
        assertEquals(40 * S, TimerEngine.pausedTime(s, base + 55 * S))
    }

    @Test fun splittingLastSegmentFinishesRun() {
        var s = TimerEngine.start(TimerState(2), base, 0)
        s = TimerEngine.split(s, base + 10 * S)
        s = TimerEngine.split(s, base + 25 * S)
        assertEquals(TimerPhase.FINISHED, s.phase)
        assertEquals(25 * S, s.finishedNanos)
        assertEquals(25 * S, TimerEngine.currentTime(s, base + 99 * S))
    }

    @Test fun undoAfterFinishResumesWithoutLosingTime() {
        var s = TimerEngine.start(TimerState(2), base, 0)
        s = TimerEngine.split(s, base + 10 * S)
        s = TimerEngine.split(s, base + 25 * S)
        s = TimerEngine.undo(s, base + 30 * S)
        assertEquals(TimerPhase.RUNNING, s.phase)
        assertEquals(listOf<Long?>(10 * S), s.splits)
        assertEquals(26 * S, TimerEngine.currentTime(s, base + 31 * S))
    }

    @Test fun skipCannotSkipFinalSegment() {
        var s = TimerEngine.start(TimerState(2), base, 0)
        s = TimerEngine.skip(s)
        assertEquals(listOf<Long?>(null), s.splits)
        val again = TimerEngine.skip(s)
        assertEquals(s, again)
    }

    @Test fun negativeOffsetCountsDownAndBlocksSplits() {
        var s = TimerEngine.start(TimerState(1, offsetNanos = -5 * S), base, 0)
        assertEquals(-3 * S, TimerEngine.currentTime(s, base + 2 * S))
        s = TimerEngine.split(s, base + 2 * S)
        assertEquals(0, s.splits.size)
    }

    @Test fun resetKeepsConfiguration() {
        var s = TimerEngine.start(TimerState(4, offsetNanos = -S), base, 0)
        s = TimerEngine.split(s, base + 10 * S)
        val r = TimerEngine.reset(s)
        assertEquals(TimerPhase.NOT_STARTED, r.phase)
        assertEquals(4, r.segmentCount)
        assertEquals(-S, r.offsetNanos)
        assertNull(r.startedAtWallMillis)
    }

    @Test fun restoreAcrossRebootFreezesTimer() {
        val s = TimerEngine.start(TimerState(2), base, 0)
        val session = PersistedTimerSession(null, s, savedAtMonotonicNanos = base + 20 * S, wallMinusMonotonicMillis = 1_000_000)
        // After a reboot the monotonic clock restarted near 0, so the wall/monotonic delta changed.
        val now = 3 * S
        val restored = TimerRestorer.restore(session, now, wallMillis = 9_999_999_999)
        assertEquals(TimerPhase.PAUSED, restored.phase)
        assertEquals(20 * S, TimerEngine.currentTime(restored, now + 100 * S))
    }

    @Test fun restoreSameBootKeepsRunning() {
        val s = TimerEngine.start(TimerState(2), base, 0)
        val wallMinusMono = 5_000_000L
        val session = PersistedTimerSession(null, s, base + 20 * S, wallMinusMono)
        val now = base + 60 * S
        val restored = TimerRestorer.restore(session, now, wallMillis = wallMinusMono + now / 1_000_000)
        assertEquals(TimerPhase.RUNNING, restored.phase)
        assertEquals(60 * S, TimerEngine.currentTime(restored, now))
    }
}
