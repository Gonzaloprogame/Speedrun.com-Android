package com.speedrunmobile.core.domain.stats

import com.speedrunmobile.core.domain.S
import com.speedrunmobile.core.model.Challenge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChallengeEvaluatorTest {
    private val base = Challenge(1, "Sub 30", null, "Game", "Any%", 30 * S, deadlineMillis = 1_000, createdAtMillis = 0, completedAtMillis = null, bestAttemptNanos = null)

    @Test fun completesWhenTargetMetBeforeDeadline() {
        val c = ChallengeEvaluator.applyResult(base, 29 * S, 500)
        assertEquals(500L, c.completedAtMillis)
        assertEquals(1f, ChallengeEvaluator.progress(c))
    }

    @Test fun doesNotCompleteAfterDeadlineButKeepsBest() {
        val c = ChallengeEvaluator.applyResult(base, 29 * S, 2_000)
        assertNull(c.completedAtMillis)
        assertEquals(29 * S, c.bestAttemptNanos)
        assertTrue(ChallengeEvaluator.isExpired(c, 2_000))
    }

    @Test fun keepsBestTimeAndProgress() {
        var c = ChallengeEvaluator.applyResult(base, 45 * S, 10)
        c = ChallengeEvaluator.applyResult(c, 50 * S, 20)
        assertEquals(45 * S, c.bestAttemptNanos)
        assertNull(c.completedAtMillis)
        assertEquals(0.5f, ChallengeEvaluator.progress(c, referenceNanos = 60 * S), 0.001f)
    }
}
