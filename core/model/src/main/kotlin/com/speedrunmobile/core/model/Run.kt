package com.speedrunmobile.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class RunStatusType { NEW, VERIFIED, REJECTED }

@Serializable
data class RunStatus(
    val type: RunStatusType,
    val examinerId: String?,
    val verifyDate: String?,
    val reason: String?,
)

/** All times are stored in milliseconds; null means "not provided for this run". */
@Serializable
data class RunTimes(
    val primaryMillis: Long,
    val realtimeMillis: Long?,
    val realtimeNoLoadsMillis: Long?,
    val ingameMillis: Long?,
) {
    fun forMethod(method: TimingMethod): Long? = when (method) {
        TimingMethod.REALTIME -> realtimeMillis
        TimingMethod.REALTIME_NO_LOADS -> realtimeNoLoadsMillis
        TimingMethod.INGAME -> ingameMillis
    }
}

/** A participant of a run: either a registered user or a guest (name only). */
@Serializable
sealed interface PlayerRef {
    val displayName: String?

    @Serializable
    data class UserRef(val id: String, override val displayName: String? = null) : PlayerRef

    @Serializable
    data class GuestRef(val name: String) : PlayerRef {
        override val displayName: String get() = name
    }
}

@Serializable
data class Run(
    val id: String,
    val weblink: String,
    val gameId: String,
    val categoryId: String,
    val levelId: String?,
    val players: List<PlayerRef>,
    val date: String?,
    val submitted: String?,
    val times: RunTimes,
    val platformId: String?,
    val regionId: String?,
    val emulated: Boolean,
    val status: RunStatus,
    val videoLinks: List<String>,
    val videoText: String?,
    val comment: String?,
    val splitsUrl: String?,
    val values: Map<String, String>,
)

/** A run together with resolved related resources (when they were embedded). */
@Serializable
data class RunDetail(
    val run: Run,
    val game: GameSummary?,
    val gameRuleset: Ruleset?,
    val category: Category?,
    val level: Level?,
    val players: List<Player>,
    val platform: Platform?,
    val region: Region?,
    val examiner: User? = null,
    val variables: List<Variable> = emptyList(),
)

@Serializable
data class RankedRun(
    val place: Int,
    val run: Run,
    val game: GameSummary? = null,
    val gameRuleset: Ruleset? = null,
    val category: Category? = null,
    val level: Level? = null,
)
