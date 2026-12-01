package com.speedrunmobile.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/*
 * DTOs mirror speedrun.com API v1 (https://github.com/speedruncomorg/api/tree/master/version1).
 * Fields whose shape changes when `embed` is used (a plain ID vs `{ "data": ... }`) are kept as
 * JsonElement and decoded by [Embeds] in the mappers.
 */

@Serializable
data class DataEnvelope<T>(val data: T)

@Serializable
data class PagedEnvelope<T>(val data: List<T>, val pagination: PaginationDto? = null)

@Serializable
data class PaginationDto(
    val offset: Int = 0,
    val max: Int = 20,
    val size: Int = 0,
    val links: List<LinkDto> = emptyList(),
) {
    val hasNext: Boolean get() = links.any { it.rel == "next" }
}

@Serializable
data class LinkDto(val rel: String? = null, val uri: String? = null)

@Serializable
data class NamesDto(val international: String = "", val japanese: String? = null, val twitch: String? = null)

@Serializable
data class AssetDto(val uri: String? = null, val width: Int? = null, val height: Int? = null)

@Serializable
data class RulesetDto(
    @SerialName("show-milliseconds") val showMilliseconds: Boolean = false,
    @SerialName("require-verification") val requireVerification: Boolean = false,
    @SerialName("require-video") val requireVideo: Boolean = false,
    @SerialName("run-times") val runTimes: List<String> = emptyList(),
    @SerialName("default-time") val defaultTime: String? = null,
    @SerialName("emulators-allowed") val emulatorsAllowed: Boolean = false,
)

@Serializable
data class GameDto(
    val id: String,
    val names: NamesDto = NamesDto(),
    val abbreviation: String? = null,
    val weblink: String = "",
    val discord: String? = null,
    val released: Int? = null,
    @SerialName("release-date") val releaseDate: String? = null,
    val ruleset: RulesetDto? = null,
    val platforms: JsonElement? = null,
    val regions: JsonElement? = null,
    val moderators: JsonElement? = null,
    val created: String? = null,
    val assets: Map<String, AssetDto?> = emptyMap(),
    val links: List<LinkDto> = emptyList(),
    val categories: JsonElement? = null,
    val levels: JsonElement? = null,
    val variables: JsonElement? = null,
)

@Serializable
data class PlayersCountDto(val type: String? = null, val value: Int? = null)

@Serializable
data class CategoryDto(
    val id: String,
    val name: String,
    val weblink: String = "",
    val type: String = "per-game",
    val rules: String? = null,
    val players: PlayersCountDto? = null,
    val miscellaneous: Boolean = false,
    val links: List<LinkDto> = emptyList(),
)

@Serializable
data class LevelDto(
    val id: String,
    val name: String,
    val weblink: String = "",
    val rules: String? = null,
)

@Serializable
data class VariableScopeDto(val type: String = "global", val level: String? = null)

@Serializable
data class VariableFlagsDto(val miscellaneous: Boolean? = null)

@Serializable
data class VariableValueDto(val label: String = "", val rules: String? = null, val flags: VariableFlagsDto? = null)

@Serializable
data class VariableValuesDto(
    val values: Map<String, VariableValueDto> = emptyMap(),
    val default: String? = null,
)

@Serializable
data class VariableDto(
    val id: String,
    val name: String,
    val category: String? = null,
    val scope: VariableScopeDto = VariableScopeDto(),
    val mandatory: Boolean = false,
    @SerialName("user-defined") val userDefined: Boolean = false,
    val obsoletes: Boolean = false,
    val values: VariableValuesDto = VariableValuesDto(),
    @SerialName("is-subcategory") val isSubcategory: Boolean = false,
)

@Serializable
data class VideoLinkDto(val uri: String? = null)

@Serializable
data class VideosDto(val text: String? = null, val links: List<VideoLinkDto>? = null)

@Serializable
data class RunStatusDto(
    val status: String = "new",
    val examiner: String? = null,
    @SerialName("verify-date") val verifyDate: String? = null,
    val reason: String? = null,
)

@Serializable
data class TimesDto(
    @SerialName("primary_t") val primaryT: Double = 0.0,
    @SerialName("realtime_t") val realtimeT: Double = 0.0,
    @SerialName("realtime_noloads_t") val realtimeNoLoadsT: Double = 0.0,
    @SerialName("ingame_t") val ingameT: Double = 0.0,
    val realtime: String? = null,
    @SerialName("realtime_noloads") val realtimeNoLoads: String? = null,
    val ingame: String? = null,
)

@Serializable
data class SystemDto(val platform: String? = null, val emulated: Boolean = false, val region: String? = null)

@Serializable
data class SplitsLinkDto(val rel: String? = null, val uri: String? = null)

@Serializable
data class RunDto(
    val id: String,
    val weblink: String = "",
    val game: JsonElement? = null,
    val level: JsonElement? = null,
    val category: JsonElement? = null,
    val videos: VideosDto? = null,
    val comment: String? = null,
    val status: RunStatusDto = RunStatusDto(),
    val players: JsonElement? = null,
    val date: String? = null,
    val submitted: String? = null,
    val times: TimesDto = TimesDto(),
    val system: SystemDto = SystemDto(),
    val splits: SplitsLinkDto? = null,
    val values: Map<String, String> = emptyMap(),
    /** Only present with `embed=platform` / `embed=region`. */
    val platform: JsonElement? = null,
    val region: JsonElement? = null,
)

@Serializable
data class PlaceRunDto(val place: Int = 0, val run: RunDto)

@Serializable
data class PersonalBestDto(
    val place: Int = 0,
    val run: RunDto,
    val game: JsonElement? = null,
    val category: JsonElement? = null,
    val level: JsonElement? = null,
)

@Serializable
data class LeaderboardDto(
    val weblink: String = "",
    val game: JsonElement? = null,
    val category: JsonElement? = null,
    val level: JsonElement? = null,
    val platform: String? = null,
    val region: String? = null,
    val emulators: Boolean? = null,
    @SerialName("video-only") val videoOnly: Boolean = false,
    val timing: String? = null,
    val values: Map<String, String> = emptyMap(),
    val runs: List<PlaceRunDto> = emptyList(),
    val players: JsonElement? = null,
    val regions: JsonElement? = null,
    val platforms: JsonElement? = null,
    val variables: JsonElement? = null,
)

@Serializable
data class ColorDto(val light: String? = null, val dark: String? = null)

@Serializable
data class NameStyleDto(
    val style: String? = null,
    val color: ColorDto? = null,
    @SerialName("color-from") val colorFrom: ColorDto? = null,
    @SerialName("color-to") val colorTo: ColorDto? = null,
)

@Serializable
data class LocationPartDto(val code: String? = null, val names: NamesDto? = null)

@Serializable
data class LocationDto(val country: LocationPartDto? = null, val region: LocationPartDto? = null)

@Serializable
data class UserAssetsDto(val icon: AssetDto? = null, val image: AssetDto? = null)

@Serializable
data class UserDto(
    val id: String,
    val names: NamesDto = NamesDto(),
    val pronouns: String? = null,
    val weblink: String = "",
    @SerialName("name-style") val nameStyle: NameStyleDto? = null,
    val role: String? = null,
    val signup: String? = null,
    val location: LocationDto? = null,
    val twitch: AssetDto? = null,
    val youtube: AssetDto? = null,
    val twitter: AssetDto? = null,
    val assets: UserAssetsDto? = null,
)

@Serializable
data class PlatformDto(val id: String, val name: String, val released: Int? = null)

@Serializable
data class RegionDto(val id: String, val name: String)

@Serializable
data class SeriesDto(
    val id: String,
    val names: NamesDto = NamesDto(),
    val abbreviation: String? = null,
    val weblink: String = "",
    val assets: Map<String, AssetDto?> = emptyMap(),
)

@Serializable
data class NotificationItemDto(val rel: String? = null, val uri: String? = null)

@Serializable
data class NotificationDto(
    val id: String,
    val created: String? = null,
    val status: String? = null,
    val text: String = "",
    val item: NotificationItemDto? = null,
    val links: List<LinkDto> = emptyList(),
)

/** Body of `PUT /runs/{id}/status`: `{"status": {"status": "verified"}}` or rejected + reason. */
@Serializable
data class RunStatusUpdateDto(val status: StatusChangeDto)

@Serializable
data class StatusChangeDto(val status: String, val reason: String? = null)

@Serializable
data class ApiErrorDto(val status: Int? = null, val message: String? = null, val errors: List<String>? = null)

/** Raw JSON object helper used for embedded player decoding. */
typealias RawObject = JsonObject
