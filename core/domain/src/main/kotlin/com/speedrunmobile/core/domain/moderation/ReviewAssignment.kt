package com.speedrunmobile.core.domain.moderation

/**
 * Suggested split of pending runs among a game's moderators.
 *
 * speedrun.com API v1 does not expose run assignments, so Speedrun Mobile computes one with
 * rendezvous (highest-random-weight) hashing: each run goes to the moderator whose
 * `hash(runId, moderatorId)` is highest. Properties:
 * - deterministic: every device with the same moderator list computes the same assignment
 *   (no server needed); the hash is FNV-1a over UTF-8, independent of platform `hashCode`;
 * - stable: verifying other runs never moves a run to someone else;
 * - minimal disruption: adding/removing a moderator only moves the runs that must move.
 *
 * It is a coordination aid, never an official speedrun.com assignment.
 */
object ReviewAssignment {

    /** Returns runId -> moderatorId. Empty when there are no moderators. */
    fun assign(runIds: Collection<String>, moderatorIds: Collection<String>): Map<String, String> {
        val mods = moderatorIds.filter { it.isNotBlank() }.distinct().sorted()
        if (mods.isEmpty()) return emptyMap()
        return runIds.associateWith { run -> mods.maxWith(compareBy<String> { weight(run, it) }.thenBy { it }) }
    }

    /** Number of assigned runs per moderator (moderators with none are included with 0). */
    fun countByModerator(assignment: Map<String, String>, moderatorIds: Collection<String>): Map<String, Int> {
        val counts = moderatorIds.associateWith { 0 }.toMutableMap()
        assignment.values.forEach { counts[it] = (counts[it] ?: 0) + 1 }
        return counts
    }

    internal fun weight(runId: String, moderatorId: String): Long = fnv1a64("$runId:$moderatorId")

    private fun fnv1a64(text: String): Long {
        var hash = -0x340d631b7bdddcdbL // 0xcbf29ce484222325 offset basis
        for (b in text.encodeToByteArray()) {
            hash = hash xor (b.toLong() and 0xff)
            hash *= 0x100000001b3L // FNV prime
        }
        // Final avalanche so close inputs spread well.
        hash = hash xor (hash ushr 33)
        hash *= -0xae502812aa7333L
        hash = hash xor (hash ushr 33)
        return hash
    }
}
