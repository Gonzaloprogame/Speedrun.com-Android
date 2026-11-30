package com.speedrunmobile.core.domain.timer

import com.speedrunmobile.core.domain.S
import com.speedrunmobile.core.model.RaceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiTimerTest {
    @Test fun competitiveStandingsHandleTiesAndForfeits() {
        var lanes = MultiTimer.startAll(MultiTimer.create(listOf("A", "B", "C", "D"), 1), 0, 0)
        lanes = MultiTimer.split(lanes, 1, 50 * S)
        lanes = MultiTimer.split(lanes, 0, 60 * S)
        lanes = MultiTimer.split(lanes, 3, 60 * S)
        lanes = MultiTimer.forfeit(lanes, 2)
        assertTrue(MultiTimer.isOver(lanes))
        val st = MultiTimer.standings(lanes, RaceMode.COMPETITIVE)
        assertEquals(listOf("B", "A", "D", "C"), st.map { it.name })
        assertEquals(listOf(1, 2, 2, null), st.map { it.place })
    }

    @Test fun cooperativeTeamTimeIsLastFinisher() {
        var lanes = MultiTimer.startAll(MultiTimer.create(listOf("A", "B"), 1), 0, 0)
        lanes = MultiTimer.split(lanes, 0, 40 * S)
        assertNull(MultiTimer.teamTime(lanes))
        lanes = MultiTimer.split(lanes, 1, 45 * S)
        assertEquals(45 * S, MultiTimer.teamTime(lanes))
        assertTrue(MultiTimer.standings(lanes, RaceMode.COOPERATIVE).all { it.place == 1 })
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsSinglePlayer() {
        MultiTimer.create(listOf("solo"), 1)
    }
}
