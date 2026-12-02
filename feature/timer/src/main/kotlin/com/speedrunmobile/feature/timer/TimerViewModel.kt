package com.speedrunmobile.feature.timer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.speedrunmobile.core.common.ApplicationScope
import com.speedrunmobile.core.common.MonotonicClock
import com.speedrunmobile.core.common.WallClock
import com.speedrunmobile.core.domain.repository.ChallengeRepository
import com.speedrunmobile.core.domain.repository.PreferencesRepository
import com.speedrunmobile.core.domain.repository.SplitsRepository
import com.speedrunmobile.core.domain.repository.TimerSessionRepository
import com.speedrunmobile.core.domain.stats.ChallengeEvaluator
import com.speedrunmobile.core.domain.timer.AttemptFinalizer
import com.speedrunmobile.core.domain.timer.Comparison
import com.speedrunmobile.core.domain.timer.PersistedTimerSession
import com.speedrunmobile.core.domain.timer.TimerEngine
import com.speedrunmobile.core.domain.timer.TimerPhase
import com.speedrunmobile.core.domain.timer.TimerRestorer
import com.speedrunmobile.core.domain.timer.TimerState
import com.speedrunmobile.core.model.Segment
import com.speedrunmobile.core.model.SplitSet
import com.speedrunmobile.core.model.UserPreferences
import com.speedrunmobile.core.navigation.TimerRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

/** Result shown after an attempt is saved. */
data class AttemptSaved(val isPersonalBest: Boolean, val newGolds: Int, val finished: Boolean, val challengesCompleted: Int)

/**
 * Drives the single-runner timer. All timing comes from [MonotonicClock]; the UI only *reads* the
 * clock each frame, so precision is independent of refresh rate. Every state change is persisted
 * (auto-save) so the run survives configuration changes, backgrounding and process death.
 */
@HiltViewModel
class TimerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val splits: SplitsRepository,
    private val sessions: TimerSessionRepository,
    private val challenges: ChallengeRepository,
    private val monotonic: MonotonicClock,
    private val wall: WallClock,
    private val preferences: PreferencesRepository,
    @ApplicationScope private val appScope: CoroutineScope,
) : ViewModel() {
    private val route = savedStateHandle.toRoute<TimerRoute>()
    private val requestedSetId = route.splitSetId
    private val handle = savedStateHandle

    /** YouTube link of the floating reference video (survives rotation via SavedStateHandle). */
    val referenceVideo: StateFlow<String?> = savedStateHandle.getStateFlow(KEY_REFERENCE_VIDEO, route.videoUrl)

    fun setReferenceVideo(url: String?) { handle[KEY_REFERENCE_VIDEO] = url?.trim()?.takeIf { it.isNotEmpty() } }

    fun setHardwareKeys(enabled: Boolean) = viewModelScope.launch { preferences.setTimerHardwareKeys(enabled) }

    val prefs: StateFlow<UserPreferences> = preferences.preferences.stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())
    val splitSets = splits.observeSplitSets().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _splitSet = MutableStateFlow<SplitSet?>(null)
    val splitSet: StateFlow<SplitSet?> = _splitSet.asStateFlow()

    private val _state = MutableStateFlow(TimerState(segmentCount = 1))
    val state: StateFlow<TimerState> = _state.asStateFlow()

    private val _comparison = MutableStateFlow(Comparison.PERSONAL_BEST)
    val comparison: StateFlow<Comparison> = _comparison.asStateFlow()

    private val _lastSaved = MutableStateFlow<AttemptSaved?>(null)
    val lastSaved: StateFlow<AttemptSaved?> = _lastSaved.asStateFlow()

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val mutex = Mutex()
    private val persistDispatcher = Dispatchers.IO.limitedParallelism(1)

    init {
        viewModelScope.launch { restore() }
    }

    fun now(): Long = monotonic.nowNanos()

    /** Segments used for display; a free stopwatch has a single implicit segment. */
    fun segments(): List<Segment> = _splitSet.value?.segments?.takeIf { it.isNotEmpty() } ?: listOf(Segment(0, "", 0, null, null))

    private suspend fun restore() {
        val session = sessions.load()
        val wantedId = requestedSetId.takeIf { it > 0 } ?: session?.splitSetId
        val set = wantedId?.let { splits.getSplitSet(it) }
        if (session != null && session.splitSetId == set?.id && session.state.segmentCount == (set?.segments?.size?.coerceAtLeast(1) ?: 1)) {
            _splitSet.value = set
            _state.value = TimerRestorer.restore(session, monotonic.nowNanos(), wall.nowMillis())
        } else {
            // A different split set was requested: save any running attempt of the previous one first.
            if (session != null && session.state.phase != TimerPhase.NOT_STARTED && session.splitSetId != null) {
                splits.getSplitSet(session.splitSetId!!)?.let { prev ->
                    recordAttempt(prev, TimerRestorer.restore(session, monotonic.nowNanos(), wall.nowMillis()))
                }
            }
            loadSet(set)
        }
        _ready.value = true
    }

    private fun loadSet(set: SplitSet?) {
        _splitSet.value = set
        _state.value = TimerState(segmentCount = set?.segments?.size?.coerceAtLeast(1) ?: 1, offsetNanos = set?.offsetNanos ?: 0L)
        persist()
    }

    fun selectSplitSet(id: Long?) = viewModelScope.launch {
        mutex.withLock {
            if (_state.value.phase != TimerPhase.NOT_STARTED) resetInternal()
            loadSet(id?.let { splits.getSplitSet(it) })
        }
    }

    // ---------------------------------------------------------------- actions

    /** Primary action: start when idle, split when running, resume when paused. */
    fun primary() = mutate { s, now ->
        when (s.phase) {
            TimerPhase.NOT_STARTED -> TimerEngine.start(s, now, wall.nowMillis())
            TimerPhase.RUNNING -> TimerEngine.split(s, now)
            TimerPhase.PAUSED -> TimerEngine.resume(s, now)
            TimerPhase.FINISHED -> s
        }
    }

    fun togglePause() = mutate { s, now -> if (s.phase == TimerPhase.PAUSED) TimerEngine.resume(s, now) else TimerEngine.pause(s, now) }
    fun undo() = mutate { s, now -> TimerEngine.undo(s, now) }
    fun skip() = mutate { s, _ -> TimerEngine.skip(s) }

    fun toggleComparison() {
        _comparison.value = if (_comparison.value == Comparison.PERSONAL_BEST) Comparison.BEST_SEGMENTS else Comparison.PERSONAL_BEST
    }

    /** Saves the attempt (golds, PB, history, challenges) and resets the timer. */
    fun reset() = viewModelScope.launch { mutex.withLock { resetInternal() } }

    fun dismissSaved() { _lastSaved.value = null }

    private suspend fun resetInternal() {
        val set = _splitSet.value
        val current = _state.value
        if (set != null && current.phase != TimerPhase.NOT_STARTED) {
            _lastSaved.value = recordAttempt(set, current)
            _splitSet.value = splits.getSplitSet(set.id)
        }
        _state.value = TimerEngine.reset(current).copy(offsetNanos = _splitSet.value?.offsetNanos ?: current.offsetNanos)
        persist()
    }

    private suspend fun recordAttempt(set: SplitSet, state: TimerState): AttemptSaved? {
        val now = monotonic.nowNanos()
        val wallNow = wall.nowMillis()
        val result = AttemptFinalizer.finalize(set, state, now, wallNow) ?: return null
        splits.recordAttempt(result.attempt, result.updatedSet)
        var completed = 0
        result.attempt.realTimeNanos?.let { time ->
            challenges.getActiveForSplitSet(set.id).forEach { c ->
                val updated = ChallengeEvaluator.applyResult(c, time, wallNow)
                if (updated.completedAtMillis != null) completed++
                challenges.save(updated)
            }
        }
        return AttemptSaved(result.isNewPersonalBest, result.newGolds, result.attempt.finished, completed)
    }

    private fun mutate(block: (TimerState, Long) -> TimerState) {
        // Capture the timestamp immediately, before any suspension, for maximum precision.
        val now = monotonic.nowNanos()
        val next = block(_state.value, now)
        if (next != _state.value) {
            _state.value = next
            persist()
        }
    }

    private fun persist() {
        val snapshot = _state.value
        val setId = _splitSet.value?.id
        val mono = monotonic.nowNanos()
        val session = PersistedTimerSession(setId, snapshot, mono, wall.nowMillis() - mono / 1_000_000)
        // Application scope: the write completes even if the screen is closed right after.
        // A single-lane dispatcher keeps writes in order, so the last state always wins.
        appScope.launch(persistDispatcher) { sessions.save(session) }
    }

    private companion object {
        const val KEY_REFERENCE_VIDEO = "reference_video"
    }
}
