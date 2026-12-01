package com.speedrunmobile.core.domain.timer

import com.speedrunmobile.core.model.RaceMode

/** One lane of the local multiplayer timer. All lanes share the same start timestamp. */
data class RaceLane(
    val slot: Int,
    val name: String,
    val state: TimerState,
    val forfeited: Boolean = false,
)

data class RaceStanding(val slot: Int, val name: String, val place: Int?, val timeNanos: Long?, val forfeited: Boolean)

object MultiTimer {

    fun create(names: List<String>, segmentCount: Int): List<RaceLane> {
        require(names.size in 2..4) { "Races support 2 to 4 players" }
        return names.mapIndexed { i, n -> RaceLane(i, n, TimerState(segmentCount = segmentCount)) }
    }

    /** Starts every lane at exactly the same monotonic instant. */
    fun startAll(lanes: List<RaceLane>, nowNanos: Long, wallMillis: Long) =
        lanes.map { it.copy(state = TimerEngine.start(it.state, nowNanos, wallMillis)) }

    fun split(lanes: List<RaceLane>, slot: Int, nowNanos: Long) =
        lanes.map { if (it.slot == slot && !it.forfeited) it.copy(state = TimerEngine.split(it.state, nowNanos)) else it }

    fun undo(lanes: List<RaceLane>, slot: Int, nowNanos: Long) =
        lanes.map { if (it.slot == slot) it.copy(state = TimerEngine.undo(it.state, nowNanos)) else it }

    fun forfeit(lanes: List<RaceLane>, slot: Int) =
        lanes.map { if (it.slot == slot && it.state.phase != TimerPhase.FINISHED) it.copy(forfeited = true) else it }

    fun pauseAll(lanes: List<RaceLane>, nowNanos: Long) = lanes.map { it.copy(state = TimerEngine.pause(it.state, nowNanos)) }
    fun resumeAll(lanes: List<RaceLane>, nowNanos: Long) = lanes.map { it.copy(state = TimerEngine.resume(it.state, nowNanos)) }
    fun resetAll(lanes: List<RaceLane>) = lanes.map { it.copy(state = TimerEngine.reset(it.state), forfeited = false) }

    fun isOver(lanes: List<RaceLane>): Boolean =
        lanes.isNotEmpty() && lanes.all { it.forfeited || it.state.phase == TimerPhase.FINISHED }

    /**
     * Competitive: ranked by finish time, forfeits last. Cooperative: the team result is the time
     * of the last finisher (everyone must finish); every lane shares place 1 when the team finishes.
     */
    fun standings(lanes: List<RaceLane>, mode: RaceMode): List<RaceStanding> = when (mode) {
        RaceMode.COMPETITIVE -> {
            val finished = lanes.filter { !it.forfeited && it.state.phase == TimerPhase.FINISHED }
                .sortedBy { it.state.finishedNanos }
            val places = mutableMapOf<Int, Int>()
            var lastTime: Long? = null
            var lastPlace = 0
            finished.forEachIndexed { i, lane ->
                val t = lane.state.finishedNanos
                val place = if (t == lastTime) lastPlace else i + 1
                places[lane.slot] = place
                lastTime = t; lastPlace = place
            }
            lanes.map { RaceStanding(it.slot, it.name, places[it.slot], it.state.finishedNanos, it.forfeited) }
                .sortedWith(compareBy<RaceStanding> { it.place ?: Int.MAX_VALUE }.thenBy { it.slot })
        }
        RaceMode.COOPERATIVE -> {
            val teamDone = lanes.none { it.forfeited } && lanes.all { it.state.phase == TimerPhase.FINISHED }
            lanes.map {
                RaceStanding(it.slot, it.name, if (teamDone) 1 else null, it.state.finishedNanos, it.forfeited)
            }
        }
    }

    fun teamTime(lanes: List<RaceLane>): Long? =
        if (lanes.all { it.state.phase == TimerPhase.FINISHED && !it.forfeited }) lanes.maxOf { it.state.finishedNanos ?: 0L } else null
}
