package com.speedrunmobile.core.domain.timer

enum class TimerPhase { NOT_STARTED, RUNNING, PAUSED, FINISHED }

/**
 * Immutable timer state. The timer never "ticks": it stores monotonic timestamps and derives the
 * current time on demand, so precision does not depend on the UI refresh rate, and the timer keeps
 * counting while the screen is off or the process is in the background.
 *
 * @property startNanos monotonic timestamp at which the timer would read 0 (offset already applied).
 * @property splits cumulative times of completed segments; `null` marks a skipped split.
 */
data class TimerState(
    val segmentCount: Int,
    val phase: TimerPhase = TimerPhase.NOT_STARTED,
    val offsetNanos: Long = 0L,
    val startNanos: Long = 0L,
    val pauseStartedNanos: Long? = null,
    val pausedTotalNanos: Long = 0L,
    val splits: List<Long?> = emptyList(),
    val finishedNanos: Long? = null,
    val startedAtWallMillis: Long? = null,
) {
    init {
        require(segmentCount >= 1) { "A run needs at least one segment" }
    }

    val currentSegmentIndex: Int get() = splits.size
    val isActive: Boolean get() = phase == TimerPhase.RUNNING || phase == TimerPhase.PAUSED
}

object TimerEngine {

    fun start(state: TimerState, nowNanos: Long, wallMillis: Long): TimerState {
        if (state.phase != TimerPhase.NOT_STARTED) return state
        return state.copy(
            phase = TimerPhase.RUNNING,
            // A negative offset means the timer starts below zero (countdown).
            startNanos = nowNanos - state.offsetNanos,
            pausedTotalNanos = 0L,
            pauseStartedNanos = null,
            splits = emptyList(),
            finishedNanos = null,
            startedAtWallMillis = wallMillis,
        )
    }

    /** Current timer value in nanoseconds. Pure function of the state and the clock. */
    fun currentTime(state: TimerState, nowNanos: Long): Long = when (state.phase) {
        TimerPhase.NOT_STARTED -> state.offsetNanos
        TimerPhase.FINISHED -> state.finishedNanos ?: 0L
        TimerPhase.PAUSED -> (state.pauseStartedNanos ?: nowNanos) - state.startNanos - state.pausedTotalNanos
        TimerPhase.RUNNING -> nowNanos - state.startNanos - state.pausedTotalNanos
    }

    /** Records a split. Splitting on the last segment finishes the run. Ignored while paused. */
    fun split(state: TimerState, nowNanos: Long): TimerState {
        if (state.phase != TimerPhase.RUNNING) return state
        val time = currentTime(state, nowNanos)
        if (time < 0) return state // cannot split during countdown
        val newSplits = state.splits + time
        return if (newSplits.size >= state.segmentCount) {
            state.copy(phase = TimerPhase.FINISHED, splits = newSplits, finishedNanos = time)
        } else {
            state.copy(splits = newSplits)
        }
    }

    /** Skips the current split. The last split cannot be skipped (a run must have an end time). */
    fun skip(state: TimerState): TimerState {
        if (!state.isActive) return state
        if (state.currentSegmentIndex >= state.segmentCount - 1) return state
        return state.copy(splits = state.splits + null)
    }

    /** Undoes the last split. Undoing the final split resumes a finished run. */
    fun undo(state: TimerState, nowNanos: Long): TimerState {
        if (state.splits.isEmpty()) return state
        return when (state.phase) {
            TimerPhase.FINISHED -> {
                // Resume as if the run never stopped: the finished time keeps flowing from now.
                val finished = state.finishedNanos ?: return state
                state.copy(
                    phase = TimerPhase.RUNNING,
                    splits = state.splits.dropLast(1),
                    finishedNanos = null,
                    startNanos = nowNanos - finished - state.pausedTotalNanos,
                )
            }
            TimerPhase.RUNNING, TimerPhase.PAUSED -> state.copy(splits = state.splits.dropLast(1))
            TimerPhase.NOT_STARTED -> state
        }
    }

    fun pause(state: TimerState, nowNanos: Long): TimerState {
        if (state.phase != TimerPhase.RUNNING) return state
        return state.copy(phase = TimerPhase.PAUSED, pauseStartedNanos = nowNanos)
    }

    fun resume(state: TimerState, nowNanos: Long): TimerState {
        if (state.phase != TimerPhase.PAUSED) return state
        val pausedFor = nowNanos - (state.pauseStartedNanos ?: nowNanos)
        return state.copy(
            phase = TimerPhase.RUNNING,
            pauseStartedNanos = null,
            pausedTotalNanos = state.pausedTotalNanos + pausedFor,
        )
    }

    fun reset(state: TimerState): TimerState =
        TimerState(segmentCount = state.segmentCount, offsetNanos = state.offsetNanos)

    /** Total paused time, including an ongoing pause. */
    fun pausedTime(state: TimerState, nowNanos: Long): Long =
        state.pausedTotalNanos + (state.pauseStartedNanos?.let { nowNanos - it } ?: 0L)
}

/**
 * Timer state persisted across process death. Monotonic timestamps are only valid within one boot,
 * so we store [wallMinusMonotonicMillis] (wall clock minus elapsedRealtime) at save time: if the
 * device rebooted, that value changes and the running timer is restored as paused at its last
 * known time instead of showing a wrong value.
 */
data class PersistedTimerSession(
    val splitSetId: Long?,
    val state: TimerState,
    val savedAtMonotonicNanos: Long,
    val wallMinusMonotonicMillis: Long,
)

object TimerRestorer {
    private const val BOOT_TOLERANCE_MILLIS = 5_000L

    fun restore(session: PersistedTimerSession, nowNanos: Long, wallMillis: Long): TimerState {
        val currentDelta = wallMillis - nowNanos / 1_000_000
        val sameBoot = kotlin.math.abs(currentDelta - session.wallMinusMonotonicMillis) < BOOT_TOLERANCE_MILLIS &&
            nowNanos >= session.savedAtMonotonicNanos
        if (sameBoot) return session.state
        val state = session.state
        if (!state.isActive) return state
        // Different boot: freeze the timer at the value it had when it was last saved.
        val frozen = TimerEngine.currentTime(state, session.savedAtMonotonicNanos)
        val splitsShifted = state.splits
        return state.copy(
            phase = TimerPhase.PAUSED,
            startNanos = nowNanos - frozen,
            pausedTotalNanos = 0L,
            pauseStartedNanos = nowNanos,
            splits = splitsShifted,
        )
    }
}
