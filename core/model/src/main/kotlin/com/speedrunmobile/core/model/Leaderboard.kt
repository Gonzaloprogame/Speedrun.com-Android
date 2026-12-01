package com.speedrunmobile.core.model

import kotlinx.serialization.Serializable

/** Filters accepted by `GET /leaderboards/...`. Values map variable ID -> value ID. */
@Serializable
data class LeaderboardQuery(
    val gameId: String,
    val categoryId: String,
    val levelId: String? = null,
    val top: Int? = null,
    val platformId: String? = null,
    val regionId: String? = null,
    val emulators: Boolean? = null,
    val videoOnly: Boolean = false,
    val timing: TimingMethod? = null,
    val date: String? = null,
    val variableValues: Map<String, String> = emptyMap(),
) {
    /** Stable cache key independent of map ordering. */
    fun cacheKey(): String = buildString {
        append("lb:").append(gameId).append('/').append(categoryId).append('/').append(levelId)
        append("?top=").append(top).append("&p=").append(platformId).append("&r=").append(regionId)
        append("&e=").append(emulators).append("&v=").append(videoOnly).append("&t=").append(timing)
        append("&d=").append(date)
        variableValues.toSortedMap().forEach { (k, v) -> append("&var-").append(k).append('=').append(v) }
    }
}

@Serializable
data class Leaderboard(
    val weblink: String,
    val gameId: String,
    val categoryId: String,
    val levelId: String?,
    val timing: TimingMethod,
    val entries: List<LeaderboardEntry>,
    val players: Map<String, Player>,
    val platforms: Map<String, Platform>,
    val regions: Map<String, Region>,
    val variables: List<Variable>,
    val appliedValues: Map<String, String>,
    /** Present when the request embedded them (e.g. game/category records). */
    val category: Category? = null,
    val level: Level? = null,
    val game: GameSummary? = null,
)

@Serializable
data class LeaderboardEntry(val place: Int, val run: Run)
