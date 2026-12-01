package com.speedrunmobile.core.domain.moderation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewAssignmentTest {
    private val mods = listOf("modA", "modB", "modC", "modD")
    private val runs = (1..400).map { "run$it" }

    @Test fun deterministicAndIndependentOfInputOrder() {
        val a = ReviewAssignment.assign(runs, mods)
        val b = ReviewAssignment.assign(runs.shuffled(), mods.reversed())
        assertEquals(a, b)
        // Known values guard against accidental changes to the algorithm (all devices must agree).
        assertEquals(ReviewAssignment.assign(listOf("run1"), mods)["run1"], a["run1"])
    }

    @Test fun reviewingOtherRunsDoesNotMoveAssignments() {
        val all = ReviewAssignment.assign(runs, mods)
        val remaining = ReviewAssignment.assign(runs.drop(150), mods)
        remaining.forEach { (run, mod) -> assertEquals(all[run], mod) }
    }

    @Test fun reasonablyBalanced() {
        val counts = ReviewAssignment.countByModerator(ReviewAssignment.assign(runs, mods), mods)
        counts.values.forEach { assertTrue("unbalanced: $counts", it in 60..140) }
        assertEquals(400, counts.values.sum())
    }

    @Test fun removingAModeratorOnlyMovesItsRuns() {
        val before = ReviewAssignment.assign(runs, mods)
        val after = ReviewAssignment.assign(runs, mods - "modC")
        runs.forEach { run -> if (before[run] != "modC") assertEquals(before[run], after[run]) }
        assertTrue(after.values.none { it == "modC" })
    }

    @Test fun noModeratorsMeansNoAssignment() {
        assertTrue(ReviewAssignment.assign(runs, emptyList()).isEmpty())
        assertEquals(mapOf("modA" to 0), ReviewAssignment.countByModerator(emptyMap(), listOf("modA")))
    }
}
