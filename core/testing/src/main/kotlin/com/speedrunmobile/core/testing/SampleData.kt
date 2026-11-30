package com.speedrunmobile.core.testing

import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.AppException
import com.speedrunmobile.core.common.Resource
import com.speedrunmobile.core.domain.repository.AlertRepository
import com.speedrunmobile.core.domain.repository.RunFilter
import com.speedrunmobile.core.domain.repository.RunRepository
import com.speedrunmobile.core.model.AlertType
import com.speedrunmobile.core.model.Category
import com.speedrunmobile.core.model.CategoryType
import com.speedrunmobile.core.model.Game
import com.speedrunmobile.core.model.GameSummary
import com.speedrunmobile.core.model.Leaderboard
import com.speedrunmobile.core.model.LeaderboardEntry
import com.speedrunmobile.core.model.Level
import com.speedrunmobile.core.model.LocalAlert
import com.speedrunmobile.core.model.NameStyle
import com.speedrunmobile.core.model.NamedRef
import com.speedrunmobile.core.model.Page
import com.speedrunmobile.core.model.Platform
import com.speedrunmobile.core.model.Player
import com.speedrunmobile.core.model.PlayerRef
import com.speedrunmobile.core.model.Region
import com.speedrunmobile.core.model.Ruleset
import com.speedrunmobile.core.model.Run
import com.speedrunmobile.core.model.RunDetail
import com.speedrunmobile.core.model.RunStatus
import com.speedrunmobile.core.model.RunStatusType
import com.speedrunmobile.core.model.RunTimes
import com.speedrunmobile.core.model.TimingMethod
import com.speedrunmobile.core.model.User
import com.speedrunmobile.core.model.Variable
import com.speedrunmobile.core.model.VariableScope
import com.speedrunmobile.core.model.VariableValue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Realistic sample data for UI tests and screenshots (fictional runners and times). */
object SampleData {
    val ruleset = Ruleset(showMilliseconds = true, requireVerification = true, requireVideo = true, runTimes = listOf(TimingMethod.REALTIME), defaultTime = TimingMethod.REALTIME, emulatorsAllowed = true)

    val platformVar = Variable(
        "pv", "Platform", null, VariableScope.GLOBAL, null, mandatory = true, userDefined = false, obsoletes = true,
        values = listOf(VariableValue("n64", "N64", null, false), VariableValue("vc", "VC", null, false), VariableValue("emu", "EMU", null, false)),
        defaultValueId = null, isSubcategory = true,
    )

    val categories = listOf(
        Category("c120", "120 Star", "", CategoryType.PER_GAME, "Collect all 120 stars.", "exactly", 1, false, "sm64"),
        Category("c70", "70 Star", "", CategoryType.PER_GAME, "Beat the game with 70 stars.", "exactly", 1, false, "sm64"),
        Category("c16", "16 Star", "", CategoryType.PER_GAME, null, "exactly", 1, false, "sm64"),
        Category("c1", "1 Star", "", CategoryType.PER_GAME, null, "exactly", 1, false, "sm64"),
        Category("c0", "0 Star", "", CategoryType.PER_GAME, null, "exactly", 1, false, "sm64"),
        Category("cstage", "Stage RTA", "", CategoryType.PER_LEVEL, null, null, null, false, "sm64"),
    )

    val game = Game(
        "sm64", "Super Mario 64", null, "sm64", "https://www.speedrun.com/sm64", "1996-06-23", 1996, "2014-11-25T06:26:36Z", ruleset,
        listOf(NamedRef("p1", "Nintendo 64"), NamedRef("p2", "Wii Virtual Console"), NamedRef("p3", "Wii U Virtual Console")),
        listOf(NamedRef("r1", "USA / NTSC"), NamedRef("r2", "JPN / NTSC")), listOf("p1", "p2", "p3"), listOf("r1", "r2"),
        (1..14).associate { "m$it" to "moderator" }, null, null, "https://discord.gg/x",
        categories = categories,
        levels = listOf(Level("l1", "Bob-omb Battlefield", "", null), Level("l2", "Whomp's Fortress", "", null)),
        variables = listOf(platformVar),
    )

    val summaries = listOf(
        GameSummary("sm64", "Super Mario 64", "sm64", "", null, 1996),
        GameSummary("celeste", "Celeste", "celeste", "", null, 2018),
        GameSummary("hk", "Hollow Knight", "hk", "", null, 2017),
        GameSummary("oot", "The Legend of Zelda: Ocarina of Time", "oot", "", null, 1998),
        GameSummary("mc", "Minecraft: Java Edition", "mc", "", null, 2011),
        GameSummary("portal", "Portal", "portal", "", null, 2007),
        GameSummary("smo", "Super Mario Odyssey", "smo", "", null, 2017),
        GameSummary("spyro", "Spyro the Dragon", "spyro", "", null, 1998),
        GameSummary("sms", "Super Mario Sunshine", "sms", "", null, 2002),
    )

    private val names = listOf("Suigi", "Weegee", "Kanno", "Cheese", "Dowsky", "Puncayshun", "Taihou", "Akira", "Xiah", "Liam")
    val users = names.mapIndexed { i, n ->
        User(
            "u$i", n, null, "https://www.speedrun.com/users/$n", "user", "2019-05-0${i % 9 + 1}T00:00:00Z", "es", listOf("Spain", "Japan", "Canada", "USA", "France")[i % 5],
            null, if (i % 3 == 0) "He/Him" else null, null, null,
            NameStyle(listOf("#FF5FA2", "#7C5CFF", "#2FE6C0", "#FFC145")[i % 4], listOf("#FF7FB8", "#9C84FF", "#5FF0D2", "#FFD37A")[i % 4], "#3EF0CB", "#3EF0CB"),
            null, null, null,
        )
    }

    fun run(id: String, user: Int, millis: Long, date: String, game: String = "sm64", category: String = "c70", status: RunStatusType = RunStatusType.VERIFIED) = Run(
        id, "https://www.speedrun.com/run/$id", game, category, null, listOf(PlayerRef.UserRef(users[user].id, users[user].name)), date, "${date}T12:00:00Z",
        RunTimes(millis, millis, null, null), "p1", "r1", false, RunStatus(status, "u9", "${date}T18:00:00Z", null),
        listOf("https://www.youtube.com/watch?v=dQw4w9WgXcQ"), null, "Pretty happy with this one, lost some time in BitFS.", null, mapOf("pv" to "n64"),
    )

    fun leaderboard(values: Map<String, String> = mapOf("pv" to "n64")): Leaderboard {
        val base = listOf(2_771_000L, 2_775_250, 2_790_120, 2_801_000, 2_815_430, 2_830_000, 2_842_870, 2_856_000, 2_869_990, 2_880_000)
        val offset = if (values["pv"] == "emu") 95_000L else 0L
        return Leaderboard(
            "https://www.speedrun.com/sm64", "sm64", "c70", null, TimingMethod.REALTIME,
            entries = base.mapIndexed { i, t -> LeaderboardEntry(i + 1, run("r$i", i, t + offset, "202${6 - i % 5}-0${i % 9 + 1}-1${i % 9}")) },
            players = users.associate { it.id to Player.Registered(it) },
            platforms = mapOf("p1" to Platform("p1", "Nintendo 64", 1996)), regions = mapOf("r1" to Region("r1", "USA / NTSC")),
            variables = listOf(platformVar), appliedValues = values,
            category = categories[1], game = game.toSummary(),
        )
    }

    fun runDetail(i: Int, gameIndex: Int = i % summaries.size) = RunDetail(
        run = run("feed$i", i % users.size, 1_000_000L + i * 731_337L, "2026-11-2${i % 9}", game = summaries[gameIndex].id, status = if (i == 2) RunStatusType.NEW else RunStatusType.VERIFIED),
        game = summaries[gameIndex], gameRuleset = ruleset,
        category = categories[i % 5], level = null, players = listOf(Player.Registered(users[i % users.size])),
        platform = Platform("p1", "Nintendo 64", 1996), region = Region("r1", "USA / NTSC"),
        examiner = users[9], variables = listOf(platformVar),
    )
}

class FakeRunRepository(var details: List<RunDetail> = (0 until 12).map { SampleData.runDetail(it) }) : RunRepository {
    override suspend fun getRun(id: String, forceRefresh: Boolean): Resource<RunDetail> =
        resource(details.firstOrNull { it.run.id == id } ?: throw AppException(AppError.NotFound))
    override suspend fun getRuns(filter: RunFilter, offset: Int, pageSize: Int, forceRefresh: Boolean): Resource<Page<RunDetail>> =
        resource(Page(details.drop(offset).take(pageSize), offset, false))
}

class FakeAlertRepository : AlertRepository {
    val alerts = MutableStateFlow<List<LocalAlert>>(emptyList())
    override fun observeAlerts(): Flow<List<LocalAlert>> = alerts
    override fun observeUnreadCount(): Flow<Int> = alerts.map { l -> l.count { !it.read } }
    override suspend fun add(type: AlertType, title: String, body: String, runId: String?, gameId: String?, categoryId: String?, userId: String?): Long {
        val id = alerts.value.size + 1L
        alerts.update { it + LocalAlert(id, type, title, body, 0, false, runId, gameId, categoryId, userId) }
        return id
    }
    override suspend fun markAllRead() = alerts.update { l -> l.map { it.copy(read = true) } }
    override suspend fun clear() { alerts.value = emptyList() }
}
