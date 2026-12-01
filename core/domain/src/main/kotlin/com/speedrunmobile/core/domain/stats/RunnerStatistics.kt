package com.speedrunmobile.core.domain.stats

import com.speedrunmobile.core.model.LeaderboardEntry
import com.speedrunmobile.core.model.PlayerRef
import com.speedrunmobile.core.model.RankedRun
import com.speedrunmobile.core.model.TimingMethod

/** Aggregates derived from a runner's official personal bests (speedrun.com data). */
data class RunnerStats(
    val personalBests: Int,
    val worldRecords: Int,
    val podiums: Int,
    val games: Int,
    val fullGameRuns: Int,
    val levelRuns: Int,
    val averagePlace: Double?,
)

object RunnerStatistics {
    fun fromPersonalBests(pbs: List<RankedRun>): RunnerStats = RunnerStats(
        personalBests = pbs.size,
        worldRecords = pbs.count { it.place == 1 },
        podiums = pbs.count { it.place in 1..3 },
        games = pbs.map { it.run.gameId }.distinct().size,
        fullGameRuns = pbs.count { it.run.levelId == null },
        levelRuns = pbs.count { it.run.levelId != null },
        averagePlace = pbs.filter { it.place > 0 }.map { it.place }.takeIf { it.isNotEmpty() }?.average(),
    )
}

data class RunnerComparison(
    val a: LeaderboardEntry,
    val b: LeaderboardEntry,
    /** a - b in milliseconds for the leaderboard's timing method. */
    val diffMillis: Long?,
    val placeDiff: Int,
    val percentSlower: Double?,
)

object LeaderboardComparison {
    fun compare(a: LeaderboardEntry, b: LeaderboardEntry, timing: TimingMethod): RunnerComparison {
        val ta = a.run.times.forMethod(timing) ?: a.run.times.primaryMillis
        val tb = b.run.times.forMethod(timing) ?: b.run.times.primaryMillis
        val diff = ta - tb
        return RunnerComparison(
            a = a, b = b, diffMillis = diff, placeDiff = a.place - b.place,
            percentSlower = if (tb > 0) diff.toDouble() / tb * 100.0 else null,
        )
    }

    fun playerIds(entry: LeaderboardEntry): List<String> =
        entry.run.players.mapNotNull { (it as? PlayerRef.UserRef)?.id }
}
