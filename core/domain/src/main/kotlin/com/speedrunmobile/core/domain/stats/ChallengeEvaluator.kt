package com.speedrunmobile.core.domain.stats

import com.speedrunmobile.core.model.Challenge

/** Local challenge logic. Results are private goals, never official speedrun.com records. */
object ChallengeEvaluator {

    /** Applies a new finished time to a challenge: keeps the best time and completes it if the target is met in time. */
    fun applyResult(challenge: Challenge, timeNanos: Long, atMillis: Long): Challenge {
        if (timeNanos <= 0) return challenge
        val best = challenge.bestAttemptNanos?.let { minOf(it, timeNanos) } ?: timeNanos
        val beforeDeadline = challenge.deadlineMillis == null || atMillis <= challenge.deadlineMillis!!
        val completed = challenge.completedAtMillis ?: if (beforeDeadline && timeNanos <= challenge.targetNanos) atMillis else null
        return challenge.copy(bestAttemptNanos = best, completedAtMillis = completed)
    }

    /** 0..1 progress: how close the best time is to the target (1 = target reached). */
    fun progress(challenge: Challenge, referenceNanos: Long? = null): Float {
        val best = challenge.bestAttemptNanos ?: return 0f
        if (best <= challenge.targetNanos) return 1f
        val start = referenceNanos?.takeIf { it > challenge.targetNanos } ?: (challenge.targetNanos * 2)
        val p = (start - best).toDouble() / (start - challenge.targetNanos).toDouble()
        return p.coerceIn(0.0, 0.99).toFloat()
    }

    fun isExpired(challenge: Challenge, nowMillis: Long): Boolean =
        challenge.completedAtMillis == null && challenge.deadlineMillis != null && nowMillis > challenge.deadlineMillis!!
}
