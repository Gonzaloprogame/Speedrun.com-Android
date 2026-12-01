package com.speedrunmobile.feature.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.speedrunmobile.core.common.InputValidation
import com.speedrunmobile.core.common.MonotonicClock
import com.speedrunmobile.core.common.WallClock
import com.speedrunmobile.core.domain.repository.RaceRepository
import com.speedrunmobile.core.domain.repository.SplitsRepository
import com.speedrunmobile.core.domain.timer.MultiTimer
import com.speedrunmobile.core.domain.timer.RaceLane
import com.speedrunmobile.core.domain.timer.TimerPhase
import com.speedrunmobile.core.model.Race
import com.speedrunmobile.core.model.RaceMode
import com.speedrunmobile.core.model.RaceParticipant
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RaceSetup(
    val name: String = "",
    val playerNames: List<String> = listOf("", ""),
    val mode: RaceMode = RaceMode.COMPETITIVE,
    val segmentCount: Int = 1,
    val segmentNames: List<String> = emptyList(),
    val splitSetId: Long? = null,
)

@HiltViewModel
class MultiTimerViewModel @Inject constructor(
    private val races: RaceRepository,
    private val splits: SplitsRepository,
    private val monotonic: MonotonicClock,
    private val wall: WallClock,
) : ViewModel() {
    val splitSets = splits.observeSplitSets().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _setup = MutableStateFlow(RaceSetup())
    val setup: StateFlow<RaceSetup> = _setup.asStateFlow()

    private val _lanes = MutableStateFlow<List<RaceLane>?>(null)
    val lanes: StateFlow<List<RaceLane>?> = _lanes.asStateFlow()

    private val _savedRaceId = MutableStateFlow<Long?>(null)
    val savedRaceId: StateFlow<Long?> = _savedRaceId.asStateFlow()

    private var startedAtWall = 0L

    fun now() = monotonic.nowNanos()

    fun setPlayers(count: Int) = _setup.update { s ->
        val n = count.coerceIn(2, 4)
        s.copy(playerNames = List(n) { i -> s.playerNames.getOrNull(i).orEmpty() })
    }

    fun setPlayerName(i: Int, name: String) = _setup.update { s ->
        s.copy(playerNames = s.playerNames.toMutableList().also { it[i] = InputValidation.sanitizeName(name, 24) })
    }

    fun setMode(mode: RaceMode) = _setup.update { it.copy(mode = mode) }
    fun setName(name: String) = _setup.update { it.copy(name = InputValidation.sanitizeName(name, 60)) }
    fun setSegmentCount(n: Int) = _setup.update { it.copy(segmentCount = n.coerceIn(1, 50), splitSetId = null, segmentNames = emptyList()) }

    fun useSplitSet(id: Long?) = viewModelScope.launch {
        val set = id?.let { splits.getSplitSet(it) }
        _setup.update {
            if (set == null) it.copy(splitSetId = null, segmentNames = emptyList())
            else it.copy(splitSetId = set.id, segmentCount = set.segments.size.coerceAtLeast(1), segmentNames = set.segments.map { s -> s.name }, name = it.name.ifBlank { set.name })
        }
    }

    fun start(defaultName: (Int) -> String) {
        val s = _setup.value
        val names = s.playerNames.mapIndexed { i, n -> n.ifBlank { defaultName(i + 1) } }
        startedAtWall = wall.nowMillis()
        _lanes.value = MultiTimer.startAll(MultiTimer.create(names, s.segmentCount), monotonic.nowNanos(), startedAtWall)
        _savedRaceId.value = null
    }

    fun split(slot: Int) { val now = monotonic.nowNanos(); _lanes.update { it?.let { l -> MultiTimer.split(l, slot, now) } } }
    fun undo(slot: Int) { val now = monotonic.nowNanos(); _lanes.update { it?.let { l -> MultiTimer.undo(l, slot, now) } } }
    fun forfeit(slot: Int) = _lanes.update { it?.let { l -> MultiTimer.forfeit(l, slot) } }

    fun togglePauseAll() {
        val now = monotonic.nowNanos()
        _lanes.update { l ->
            l ?: return@update null
            if (l.any { it.state.phase == TimerPhase.RUNNING }) MultiTimer.pauseAll(l, now) else MultiTimer.resumeAll(l, now)
        }
    }

    fun backToSetup() { _lanes.value = null }

    fun saveResults(defaultName: String) = viewModelScope.launch {
        val l = _lanes.value ?: return@launch
        val s = _setup.value
        val standings = MultiTimer.standings(l, s.mode)
        val race = Race(
            id = 0,
            name = s.name.ifBlank { defaultName },
            mode = s.mode,
            startedAtMillis = startedAtWall,
            segmentNames = s.segmentNames,
            participants = l.map { lane ->
                RaceParticipant(
                    slot = lane.slot, name = lane.name,
                    finalNanos = lane.state.finishedNanos.takeIf { !lane.forfeited },
                    splitNanos = lane.state.splits, forfeited = lane.forfeited,
                    place = standings.firstOrNull { it.slot == lane.slot }?.place,
                )
            },
        )
        _savedRaceId.value = races.save(race)
    }
}
