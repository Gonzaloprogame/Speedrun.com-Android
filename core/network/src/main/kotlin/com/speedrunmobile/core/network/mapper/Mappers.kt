package com.speedrunmobile.core.network.mapper

import com.speedrunmobile.core.common.TimeFormat
import com.speedrunmobile.core.model.Category
import com.speedrunmobile.core.model.CategoryType
import com.speedrunmobile.core.model.Game
import com.speedrunmobile.core.model.GameSummary
import com.speedrunmobile.core.model.Leaderboard
import com.speedrunmobile.core.model.LeaderboardEntry
import com.speedrunmobile.core.model.Level
import com.speedrunmobile.core.model.NameStyle
import com.speedrunmobile.core.model.NamedRef
import com.speedrunmobile.core.model.Page
import com.speedrunmobile.core.model.Platform
import com.speedrunmobile.core.model.Player
import com.speedrunmobile.core.model.PlayerRef
import com.speedrunmobile.core.model.RankedRun
import com.speedrunmobile.core.model.Region
import com.speedrunmobile.core.model.Ruleset
import com.speedrunmobile.core.model.Run
import com.speedrunmobile.core.model.RunDetail
import com.speedrunmobile.core.model.RunStatus
import com.speedrunmobile.core.model.RunStatusType
import com.speedrunmobile.core.model.RunTimes
import com.speedrunmobile.core.model.Series
import com.speedrunmobile.core.model.SrcNotification
import com.speedrunmobile.core.model.TimingMethod
import com.speedrunmobile.core.model.User
import com.speedrunmobile.core.model.Variable
import com.speedrunmobile.core.model.VariableScope
import com.speedrunmobile.core.model.VariableValue
import com.speedrunmobile.core.network.NetworkJson
import com.speedrunmobile.core.network.dto.AssetDto
import com.speedrunmobile.core.network.dto.CategoryDto
import com.speedrunmobile.core.network.dto.Embeds
import com.speedrunmobile.core.network.dto.GameDto
import com.speedrunmobile.core.network.dto.LeaderboardDto
import com.speedrunmobile.core.network.dto.LevelDto
import com.speedrunmobile.core.network.dto.LinkDto
import com.speedrunmobile.core.network.dto.NotificationDto
import com.speedrunmobile.core.network.dto.PagedEnvelope
import com.speedrunmobile.core.network.dto.PersonalBestDto
import com.speedrunmobile.core.network.dto.PlatformDto
import com.speedrunmobile.core.network.dto.RegionDto
import com.speedrunmobile.core.network.dto.RulesetDto
import com.speedrunmobile.core.network.dto.RunDto
import com.speedrunmobile.core.network.dto.SeriesDto
import com.speedrunmobile.core.network.dto.UserDto
import com.speedrunmobile.core.network.dto.VariableDto
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

private fun Map<String, AssetDto?>.cover(): String? =
    (this["cover-large"] ?: this["cover-medium"] ?: this["cover-small"])?.uri

private fun List<LinkDto>.lastSegmentOf(rel: String): String? =
    firstOrNull { it.rel == rel }?.uri?.substringAfterLast('/')?.substringBefore('?')

fun RulesetDto.toModel() = Ruleset(
    showMilliseconds = showMilliseconds,
    requireVerification = requireVerification,
    requireVideo = requireVideo,
    runTimes = runTimes.mapNotNull(TimingMethod::fromApi),
    defaultTime = TimingMethod.fromApi(defaultTime) ?: TimingMethod.REALTIME,
    emulatorsAllowed = emulatorsAllowed,
)

fun GameDto.toSummary() = GameSummary(
    id = id,
    name = names.international.ifBlank { abbreviation ?: id },
    abbreviation = abbreviation,
    weblink = weblink,
    coverUrl = assets.cover(),
    releaseYear = released ?: releaseDate?.take(4)?.toIntOrNull(),
)

fun GameDto.toModel(): Game {
    val categoriesList = Embeds.many(categories, CategoryDto.serializer()).map { it.toModel(gameId = id) }
    return Game(
        id = id,
        name = names.international.ifBlank { abbreviation ?: id },
        japaneseName = names.japanese,
        abbreviation = abbreviation,
        weblink = weblink,
        releaseDate = releaseDate,
        releaseYear = released ?: releaseDate?.take(4)?.toIntOrNull(),
        created = created,
        ruleset = ruleset?.toModel() ?: Ruleset(),
        platforms = Embeds.many(platforms, PlatformDto.serializer()).map { NamedRef(it.id, it.name) },
        regions = Embeds.many(regions, RegionDto.serializer()).map { NamedRef(it.id, it.name) },
        platformIds = Embeds.ids(platforms),
        regionIds = Embeds.ids(regions),
        moderators = Embeds.stringMap(moderators),
        coverUrl = assets.cover(),
        iconUrl = assets["icon"]?.uri,
        discordUrl = discord?.takeIf { it.isNotBlank() },
        categories = categoriesList,
        levels = Embeds.many(levels, LevelDto.serializer()).map { it.toModel() },
        variables = Embeds.many(variables, VariableDto.serializer()).map { it.toModel() },
        seriesIds = links.filter { it.rel == "series" }.mapNotNull { it.uri?.substringAfterLast('/') },
    )
}

fun CategoryDto.toModel(gameId: String? = null) = Category(
    id = id,
    name = name,
    weblink = weblink,
    type = if (type == "per-level") CategoryType.PER_LEVEL else CategoryType.PER_GAME,
    rules = rules?.takeIf { it.isNotBlank() },
    playersType = players?.type,
    playersValue = players?.value,
    miscellaneous = miscellaneous,
    gameId = gameId ?: links.lastSegmentOf("game"),
)

fun LevelDto.toModel() = Level(id, name, weblink, rules?.takeIf { it.isNotBlank() })

fun VariableDto.toModel() = Variable(
    id = id,
    name = name,
    categoryId = category,
    scope = when (scope.type) {
        "full-game" -> VariableScope.FULL_GAME
        "all-levels" -> VariableScope.ALL_LEVELS
        "single-level" -> VariableScope.SINGLE_LEVEL
        else -> VariableScope.GLOBAL
    },
    scopeLevelId = scope.level,
    mandatory = mandatory,
    userDefined = userDefined,
    obsoletes = obsoletes,
    values = values.values.map { (vid, v) ->
        VariableValue(vid, v.label, v.rules?.takeIf { it.isNotBlank() }, v.flags?.miscellaneous ?: false)
    },
    defaultValueId = values.default,
    isSubcategory = isSubcategory,
)

fun PlatformDto.toModel() = Platform(id, name, released)
fun RegionDto.toModel() = Region(id, name)

fun SeriesDto.toModel() = Series(
    id = id,
    name = names.international.ifBlank { abbreviation ?: id },
    abbreviation = abbreviation,
    weblink = weblink,
    coverUrl = assets.cover(),
)

fun UserDto.toModel(): User {
    val style = nameStyle
    return User(
        id = id,
        name = names.international.ifBlank { id },
        japaneseName = names.japanese,
        weblink = weblink,
        role = role,
        signup = signup,
        countryCode = location?.country?.code,
        countryName = location?.country?.names?.international,
        regionName = location?.region?.names?.international,
        pronouns = pronouns?.takeIf { it.isNotBlank() },
        iconUrl = assets?.icon?.uri,
        imageUrl = assets?.image?.uri,
        nameStyle = style?.let {
            NameStyle(
                colorFromLight = (it.colorFrom ?: it.color)?.light,
                colorFromDark = (it.colorFrom ?: it.color)?.dark,
                colorToLight = (it.colorTo ?: it.color)?.light,
                colorToDark = (it.colorTo ?: it.color)?.dark,
            )
        },
        twitchUrl = twitch?.uri,
        youtubeUrl = youtube?.uri,
        twitterUrl = twitter?.uri,
    )
}

/** Decodes embedded players: users carry `rel = "user"`, guests `rel = "guest"` with a name. */
fun decodePlayers(element: JsonElement?): List<Player> = Embeds.objects(element).mapNotNull { obj ->
    when (obj["rel"]?.jsonPrimitive?.contentOrNull) {
        "guest" -> obj["name"]?.jsonPrimitive?.contentOrNull?.let { Player.Guest(it) }
        else -> if (obj.containsKey("names")) {
            runCatching { NetworkJson.json.decodeFromJsonElement(UserDto.serializer(), obj) }.getOrNull()
                ?.let { Player.Registered(it.toModel()) }
        } else null
    }
}

private fun decodePlayerRefs(element: JsonElement?): List<PlayerRef> = Embeds.objects(element).mapNotNull { obj: JsonObject ->
    val rel = obj["rel"]?.jsonPrimitive?.contentOrNull
    if (rel == "guest") {
        obj["name"]?.jsonPrimitive?.contentOrNull?.let { PlayerRef.GuestRef(it) }
    } else {
        val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
        val name = (obj["names"] as? JsonObject)?.get("international")?.jsonPrimitive?.contentOrNull
        PlayerRef.UserRef(id, name)
    }
}

private fun Double.toMillisOrNull(): Long? = if (this > 0.0) TimeFormat.secondsToMillis(this) else null

fun RunDto.toModel(): Run = Run(
    id = id,
    weblink = weblink,
    gameId = Embeds.id(game).orEmpty(),
    categoryId = Embeds.id(category).orEmpty(),
    levelId = Embeds.id(level),
    players = decodePlayerRefs(players),
    date = date,
    submitted = submitted,
    times = RunTimes(
        primaryMillis = TimeFormat.secondsToMillis(times.primaryT),
        realtimeMillis = times.realtimeT.toMillisOrNull(),
        realtimeNoLoadsMillis = times.realtimeNoLoadsT.toMillisOrNull(),
        ingameMillis = times.ingameT.toMillisOrNull(),
    ),
    platformId = system.platform ?: Embeds.id(platform),
    regionId = system.region ?: Embeds.id(region),
    emulated = system.emulated,
    status = RunStatus(
        type = when (status.status) {
            "verified" -> RunStatusType.VERIFIED
            "rejected" -> RunStatusType.REJECTED
            else -> RunStatusType.NEW
        },
        examinerId = status.examiner,
        verifyDate = status.verifyDate,
        reason = status.reason,
    ),
    videoLinks = videos?.links.orEmpty().mapNotNull { it.uri?.trim() }.filter { it.startsWith("http") },
    videoText = videos?.text,
    comment = comment?.takeIf { it.isNotBlank() },
    splitsUrl = splits?.uri,
    values = values,
)

fun RunDto.toDetail(): RunDetail {
    val gameDto = Embeds.one(game, GameDto.serializer())
    return RunDetail(
        run = toModel(),
        game = gameDto?.toSummary(),
        gameRuleset = gameDto?.ruleset?.toModel(),
        category = Embeds.one(category, CategoryDto.serializer())?.toModel(),
        level = Embeds.one(level, LevelDto.serializer())?.toModel(),
        players = decodePlayers(players),
        platform = Embeds.one(platform, PlatformDto.serializer())?.toModel(),
        region = Embeds.one(region, RegionDto.serializer())?.toModel(),
    )
}

fun PersonalBestDto.toModel(): RankedRun {
    val gameDto = Embeds.one(game, GameDto.serializer())
    return RankedRun(
        place = place,
        run = run.toModel(),
        game = gameDto?.toSummary(),
        gameRuleset = gameDto?.ruleset?.toModel(),
        category = Embeds.one(category, CategoryDto.serializer())?.toModel(),
        level = Embeds.one(level, LevelDto.serializer())?.toModel(),
    )
}

fun LeaderboardDto.toModel(): Leaderboard {
    val players = decodePlayers(this.players)
        .filterIsInstance<Player.Registered>()
        .associateBy { it.user.id }
    return Leaderboard(
        weblink = weblink,
        gameId = Embeds.id(game).orEmpty(),
        categoryId = Embeds.id(category).orEmpty(),
        levelId = Embeds.id(level),
        timing = TimingMethod.fromApi(timing) ?: TimingMethod.REALTIME,
        entries = runs.map { LeaderboardEntry(it.place, it.run.toModel()) },
        players = players,
        platforms = Embeds.many(platforms, PlatformDto.serializer()).associate { it.id to it.toModel() },
        regions = Embeds.many(regions, RegionDto.serializer()).associate { it.id to it.toModel() },
        variables = Embeds.many(variables, VariableDto.serializer()).map { it.toModel() },
        appliedValues = values,
        category = Embeds.one(category, CategoryDto.serializer())?.toModel(),
        level = Embeds.one(level, LevelDto.serializer())?.toModel(),
        game = Embeds.one(game, GameDto.serializer())?.toSummary(),
    )
}

fun NotificationDto.toModel() = SrcNotification(
    id = id,
    created = created,
    read = status == "read",
    text = text,
    itemType = item?.rel,
    itemUri = item?.uri,
    runId = links.firstOrNull { it.rel == "run" }?.uri?.substringAfterLast('/'),
    gameId = links.firstOrNull { it.rel == "game" }?.uri?.substringAfterLast('/'),
)

fun <D, M> PagedEnvelope<D>.toPage(offset: Int, transform: (D) -> M): Page<M> = Page(
    items = data.map(transform),
    offset = offset,
    hasNext = pagination?.hasNext ?: false,
)
