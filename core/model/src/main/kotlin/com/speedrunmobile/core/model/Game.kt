package com.speedrunmobile.core.model

import kotlinx.serialization.Serializable

/** Timing methods supported by speedrun.com rulesets. */
@Serializable
enum class TimingMethod(val apiValue: String) {
    REALTIME("realtime"),
    REALTIME_NO_LOADS("realtime_noloads"),
    INGAME("ingame");

    companion object {
        fun fromApi(value: String?): TimingMethod? = entries.firstOrNull { it.apiValue == value }
    }
}

@Serializable
data class Ruleset(
    val showMilliseconds: Boolean = false,
    val requireVerification: Boolean = false,
    val requireVideo: Boolean = false,
    val runTimes: List<TimingMethod> = emptyList(),
    val defaultTime: TimingMethod = TimingMethod.REALTIME,
    val emulatorsAllowed: Boolean = false,
)

/** Light representation used in lists and search results. */
@Serializable
data class GameSummary(
    val id: String,
    val name: String,
    val abbreviation: String?,
    val weblink: String,
    val coverUrl: String? = null,
    val releaseYear: Int? = null,
)

@Serializable
data class NamedRef(val id: String, val name: String)

@Serializable
data class Game(
    val id: String,
    val name: String,
    val japaneseName: String?,
    val abbreviation: String?,
    val weblink: String,
    val releaseDate: String?,
    val releaseYear: Int?,
    val created: String?,
    val ruleset: Ruleset,
    val platforms: List<NamedRef>,
    val regions: List<NamedRef>,
    val platformIds: List<String>,
    val regionIds: List<String>,
    val moderators: Map<String, String>,
    val coverUrl: String?,
    val iconUrl: String?,
    val discordUrl: String?,
    val categories: List<Category> = emptyList(),
    val levels: List<Level> = emptyList(),
    val variables: List<Variable> = emptyList(),
    val seriesIds: List<String> = emptyList(),
) {
    fun toSummary() = GameSummary(id, name, abbreviation, weblink, coverUrl, releaseYear)
    val fullGameCategories get() = categories.filter { it.type == CategoryType.PER_GAME }
    val levelCategories get() = categories.filter { it.type == CategoryType.PER_LEVEL }
}

@Serializable
enum class CategoryType { PER_GAME, PER_LEVEL }

@Serializable
data class Category(
    val id: String,
    val name: String,
    val weblink: String,
    val type: CategoryType,
    val rules: String?,
    val playersType: String?,
    val playersValue: Int?,
    val miscellaneous: Boolean,
    val gameId: String? = null,
)

@Serializable
data class Level(
    val id: String,
    val name: String,
    val weblink: String,
    val rules: String?,
)

@Serializable
enum class VariableScope { GLOBAL, FULL_GAME, ALL_LEVELS, SINGLE_LEVEL }

@Serializable
data class VariableValue(
    val id: String,
    val label: String,
    val rules: String?,
    val miscellaneous: Boolean,
)

@Serializable
data class Variable(
    val id: String,
    val name: String,
    val categoryId: String?,
    val scope: VariableScope,
    val scopeLevelId: String?,
    val mandatory: Boolean,
    val userDefined: Boolean,
    val obsoletes: Boolean,
    val values: List<VariableValue>,
    val defaultValueId: String?,
    val isSubcategory: Boolean,
) {
    /** Whether this variable applies to the given category/level combination, per API scope rules. */
    fun appliesTo(categoryId: String, levelId: String?): Boolean {
        if (this.categoryId != null && this.categoryId != categoryId) return false
        return when (scope) {
            VariableScope.GLOBAL -> true
            VariableScope.FULL_GAME -> levelId == null
            VariableScope.ALL_LEVELS -> levelId != null
            VariableScope.SINGLE_LEVEL -> levelId != null && levelId == scopeLevelId
        }
    }
}

@Serializable
data class Series(
    val id: String,
    val name: String,
    val abbreviation: String?,
    val weblink: String,
    val coverUrl: String?,
)

@Serializable
data class Platform(val id: String, val name: String, val released: Int?)

@Serializable
data class Region(val id: String, val name: String)
