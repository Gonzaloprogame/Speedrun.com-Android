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
    /**
     * Store screenshots: when true, every name (game, categories, levels, platforms, runners,
     * segments) is fictional, so marketing images never use third-party games or attribute
     * invented times to real people. Tests keep the default (false).
     */
    @Volatile var demo: Boolean = false

    private fun pick(real: String, fictional: String) = if (demo) fictional else real
    private val gameName get() = pick("Super Mario 64", "Pixel Quest")
    private val platformName get() = pick("Nintendo 64", "Console")

    val ruleset = Ruleset(showMilliseconds = true, requireVerification = true, requireVideo = true, runTimes = listOf(TimingMethod.REALTIME), defaultTime = TimingMethod.REALTIME, emulatorsAllowed = true)

    val platformVar get() = Variable(
        "pv", "Platform", null, VariableScope.GLOBAL, null, mandatory = true, userDefined = false, obsoletes = true,
        values = listOf(VariableValue("n64", pick("N64", "Console"), null, false), VariableValue("vc", pick("VC", "PC"), null, false), VariableValue("emu", "EMU", null, false)),
        defaultValueId = null, isSubcategory = true,
    )

    val categories get() = listOf(
        Category("c120", pick("120 Star", "100%"), "", CategoryType.PER_GAME, pick("Collect all 120 stars.", "Collect every gem and beat the game."), "exactly", 1, false, "sm64"),
        Category("c70", pick("70 Star", "Any%"), "", CategoryType.PER_GAME, pick("Beat the game with 70 stars.", "Beat the game as fast as possible."), "exactly", 1, false, "sm64"),
        Category("c16", pick("16 Star", "Low%"), "", CategoryType.PER_GAME, null, "exactly", 1, false, "sm64"),
        Category("c1", pick("1 Star", "Glitchless"), "", CategoryType.PER_GAME, null, "exactly", 1, false, "sm64"),
        Category("c0", pick("0 Star", "All Bosses"), "", CategoryType.PER_GAME, null, "exactly", 1, false, "sm64"),
        Category("cstage", "Stage RTA", "", CategoryType.PER_LEVEL, null, null, null, false, "sm64"),
    )

    val game get() = Game(
        "sm64", gameName, null, pick("sm64", "pq"), "https://www.speedrun.com/sm64", "1996-06-23", 1996, "2014-11-25T06:26:36Z", ruleset,
        listOf(NamedRef("p1", platformName), NamedRef("p2", pick("Wii Virtual Console", "PC")), NamedRef("p3", pick("Wii U Virtual Console", "Handheld"))),
        listOf(NamedRef("r1", "USA / NTSC"), NamedRef("r2", "JPN / NTSC")), listOf("p1", "p2", "p3"), listOf("r1", "r2"),
        (1..14).associate { "m$it" to "moderator" }, null, null, "https://discord.gg/x",
        categories = categories,
        levels = listOf(Level("l1", pick("Bob-omb Battlefield", "Forest Path"), "", null), Level("l2", pick("Whomp's Fortress", "Crystal Cave"), "", null)),
        variables = listOf(platformVar),
    )

    val summaries get() = listOf(
        GameSummary("sm64", gameName, "sm64", "", null, 1996),
        GameSummary("celeste", pick("Celeste", "Neon Drift"), "celeste", "", null, 2018),
        GameSummary("hk", pick("Hollow Knight", "Hollow Spire"), "hk", "", null, 2017),
        GameSummary("oot", pick("The Legend of Zelda: Ocarina of Time", "Sky Temple Saga"), "oot", "", null, 1998),
        GameSummary("mc", pick("Minecraft: Java Edition", "Blocky Worlds"), "mc", "", null, 2011),
        GameSummary("portal", pick("Portal", "Gravity Lab"), "portal", "", null, 2007),
        GameSummary("smo", pick("Super Mario Odyssey", "Star Courier"), "smo", "", null, 2017),
        GameSummary("spyro", pick("Spyro the Dragon", "Dragonfly"), "spyro", "", null, 1998),
        GameSummary("sms", pick("Super Mario Sunshine", "Sunset Isles"), "sms", "", null, 2002),
    )

    private val names get() =
        if (demo) listOf("Nova", "Kairo", "Mika", "Juno", "Rexa", "Lumi", "Taro", "Vexa", "Ari", "Zed")
        else listOf("Suigi", "Weegee", "Kanno", "Cheese", "Dowsky", "ExtremelyLongRunnerName_2026", "Taihou", "Akira", "Xiah", "Liam")
    val users get() = names.mapIndexed { i, n ->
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
        listOf("https://www.youtube.com/watch?v=dQw4w9WgXcQ"), null, pick("Pretty happy with this one, lost some time in BitFS.", "Clean run, lost a second on the last boss."), null, mapOf("pv" to "n64"),
    )

    fun leaderboard(values: Map<String, String> = mapOf("pv" to "n64")): Leaderboard {
        val base = listOf(2_771_000L, 2_775_250, 2_790_120, 2_801_000, 2_815_430, 2_830_000, 2_842_870, 2_856_000, 2_869_990, 2_880_000)
        val offset = if (values["pv"] == "emu") 95_000L else 0L
        return Leaderboard(
            "https://www.speedrun.com/sm64", "sm64", "c70", null, TimingMethod.REALTIME,
            entries = base.mapIndexed { i, t -> LeaderboardEntry(i + 1, run("r$i", i, t + offset, "202${6 - i % 5}-0${i % 9 + 1}-1${i % 9}")) },
            players = users.associate { it.id to Player.Registered(it) },
            platforms = mapOf("p1" to Platform("p1", platformName, 1996)), regions = mapOf("r1" to Region("r1", "USA / NTSC")),
            variables = listOf(platformVar), appliedValues = values,
            category = categories[1], game = game.toSummary(),
        )
    }

    fun runDetail(i: Int, gameIndex: Int = i % summaries.size) = RunDetail(
        run = run("feed$i", i % users.size, 1_000_000L + i * 731_337L, "2026-11-2${i % 9}", game = summaries[gameIndex].id, status = if (i == 2) RunStatusType.NEW else RunStatusType.VERIFIED),
        game = summaries[gameIndex], gameRuleset = ruleset,
        category = categories[i % 5], level = null, players = listOf(Player.Registered(users[i % users.size])),
        platform = Platform("p1", platformName, 1996), region = Region("r1", "USA / NTSC"),
        examiner = users[9], variables = listOf(platformVar),
    )
}

/** Extra sample data for screenshot audits. */
fun SampleData.personalBests(): List<com.speedrunmobile.core.model.RankedRun> = (0 until 8).map { i ->
    val d = runDetail(i)
    com.speedrunmobile.core.model.RankedRun(listOf(1, 2, 3, 5, 12, 40, 1, 7)[i], d.run, d.game, ruleset, d.category, null)
}

fun SampleData.splitSet(): com.speedrunmobile.core.model.SplitSet {
    val s = 1_000_000_000L
    val names = if (demo) listOf("Forest Path", "Crystal Cave", "Sky Bridge", "Lava Keep", "Final Boss")
    else listOf("Bob-omb Battlefield", "Whomp's Fortress", "Jolly Roger Bay", "Bowser in the Dark World", "Bowser in the Fire Sea and the very long segment name")
    val segs = names.zip(listOf(58L to 56L, 150L to 88L, 225L to 72L, 300L to 70L, 420L to 115L))
    return com.speedrunmobile.core.model.SplitSet(
        1, if (demo) "Pixel Quest Any%" else "SM64 16 Star (RTA)", if (demo) "Pixel Quest" else "Super Mario 64", if (demo) "Any%" else "16 Star", null, null, 0, 42,
        segs.mapIndexed { i, (n, t) -> com.speedrunmobile.core.model.Segment(i + 1L, n, i, t.first * s, t.second * s) }, 0, 0,
    )
}

fun SampleData.attempts(): List<com.speedrunmobile.core.model.Attempt> {
    val s = 1_000_000_000L
    val rnd = java.util.Random(7)
    return (0 until 30).map { a ->
        val finished = a % 4 != 1
        var cum = 0L
        val segs = (0 until 5).map { i ->
            val base = listOf(58L, 92L, 75L, 76L, 120L)[i]
            val t = (base + rnd.nextInt(10)) * s
            val reached = finished || i < 3
            if (reached) cum += t
            com.speedrunmobile.core.model.AttemptSegmentTime(i + 1L, i, if (reached) t else null, if (reached) cum else null)
        }
        com.speedrunmobile.core.model.Attempt(a + 1L, 1, 1_700_000_000_000L + a * 86_400_000L, 1_700_000_000_000L + a * 86_400_000L + 600_000, finished, if (finished) cum else null, 0, segs, false)
    }
}

fun SampleData.races(): List<com.speedrunmobile.core.model.Race> = listOf(
    com.speedrunmobile.core.model.Race(
        1, "Friday night race", com.speedrunmobile.core.model.RaceMode.COMPETITIVE, 1_764_000_000_000L, listOf("Stage 1", "Stage 2"),
        listOf(
            com.speedrunmobile.core.model.RaceParticipant(0, "Ana", 95_400_000_000L, listOf(40_000_000_000L, 95_400_000_000L), false, 1),
            com.speedrunmobile.core.model.RaceParticipant(1, "Luis", 101_200_000_000L, listOf(42_000_000_000L, 101_200_000_000L), false, 2),
            com.speedrunmobile.core.model.RaceParticipant(2, "ExtremelyLongPlayerName", null, listOf(45_000_000_000L), true, null),
        ),
    ),
)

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
