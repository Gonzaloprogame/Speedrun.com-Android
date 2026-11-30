package com.speedrunmobile.feature.leaderboards

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.model.Category
import com.speedrunmobile.core.model.CategoryType
import com.speedrunmobile.core.model.Game
import com.speedrunmobile.core.model.Leaderboard
import com.speedrunmobile.core.model.LeaderboardEntry
import com.speedrunmobile.core.model.NameStyle
import com.speedrunmobile.core.model.NamedRef
import com.speedrunmobile.core.model.Platform
import com.speedrunmobile.core.model.Player
import com.speedrunmobile.core.model.PlayerRef
import com.speedrunmobile.core.model.Ruleset
import com.speedrunmobile.core.model.Run
import com.speedrunmobile.core.model.RunStatus
import com.speedrunmobile.core.model.RunStatusType
import com.speedrunmobile.core.model.RunTimes
import com.speedrunmobile.core.model.TimingMethod
import com.speedrunmobile.core.model.User
import com.speedrunmobile.core.model.Variable
import com.speedrunmobile.core.model.VariableScope
import com.speedrunmobile.core.model.VariableValue
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.RunRoute
import com.speedrunmobile.core.testing.FakeFavoritesRepository
import com.speedrunmobile.core.testing.FakeGameRepository
import com.speedrunmobile.core.testing.FakeHistoryRepository
import com.speedrunmobile.core.testing.FakeLeaderboardRepository
import com.speedrunmobile.core.testing.FakeWallClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private class Nav : AppNavigator {
    val routes = mutableListOf<Any>()
    override fun navigate(route: Any) { routes += route }
    override fun back() {}
    override fun openExternal(url: String) {}
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LeaderboardScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val platformVar = Variable(
        "pv", "Platform", null, VariableScope.GLOBAL, null, mandatory = true, userDefined = false, obsoletes = true,
        values = listOf(VariableValue("n64", "N64", null, false), VariableValue("emu", "EMU", null, false)),
        defaultValueId = null, isSubcategory = true,
    )
    private val game = Game(
        "sm64", "Super Mario 64", null, "sm64", "https://www.speedrun.com/sm64", "1996-06-23", 1996, null,
        Ruleset(showMilliseconds = true, runTimes = listOf(TimingMethod.REALTIME), defaultTime = TimingMethod.REALTIME),
        listOf(NamedRef("p1", "Nintendo 64")), emptyList(), listOf("p1"), emptyList(), emptyMap(), null, null, null,
        categories = listOf(Category("c70", "70 Star", "", CategoryType.PER_GAME, null, null, null, false, "sm64")),
        variables = listOf(platformVar),
    )

    private fun user(id: String, name: String) = User(id, name, null, "", "user", null, "es", "Spain", null, null, null, null,
        NameStyle("#E762B5", "#F772C5", "#3EF0CB", "#3EF0CB"), null, null, null)

    private fun run(id: String, user: String, millis: Long, date: String) = Run(
        id, "https://www.speedrun.com/run/$id", "sm64", "c70", null, listOf(PlayerRef.UserRef(user)), date, null,
        RunTimes(millis, millis, null, null), "p1", null, false, RunStatus(RunStatusType.VERIFIED, null, null, null),
        listOf("https://youtu.be/x"), null, null, null, mapOf("pv" to "n64"),
    )

    private fun board(values: Map<String, String>) = Leaderboard(
        "https://www.speedrun.com/sm64", "sm64", "c70", null, TimingMethod.REALTIME,
        entries = if (values["pv"] == "emu") listOf(LeaderboardEntry(1, run("e1", "u3", 2_900_500, "2025-01-02")))
        else listOf(
            LeaderboardEntry(1, run("r1", "u1", 2_771_000, "2026-02-17")),
            LeaderboardEntry(2, run("r2", "u2", 2_775_250, "2025-11-03")),
            LeaderboardEntry(3, run("r3", "u3", 2_790_120, "2024-06-30")),
        ),
        players = listOf(user("u1", "Suigi"), user("u2", "Weegee"), user("u3", "Kanno")).associate { it.id to Player.Registered(it) },
        platforms = mapOf("p1" to Platform("p1", "Nintendo 64", 1996)), regions = emptyMap(), variables = listOf(platformVar), appliedValues = values,
    )

    @Test fun showsBoardSwitchesSubcategoryAndCompares() {
        val lbRepo = FakeLeaderboardRepository { q -> board(q.variableValues) }
        val vm = LeaderboardViewModel(
            SavedStateHandle(mapOf("gameId" to "sm64", "categoryId" to "c70")),
            FakeGameRepository(mapOf("sm64" to game)), lbRepo, FakeFavoritesRepository(), FakeHistoryRepository(), FakeWallClock(),
        )
        val nav = Nav()
        compose.setContent { SpeedrunTheme { LeaderboardScreen(nav, vm) } }

        compose.waitUntil(5_000) { compose.onAllNodesWithText("Weegee").fetchSemanticsNodes().isNotEmpty() }
        // Default subcategory value is preselected and sent as var-<id>.
        assertEquals(mapOf("pv" to "n64"), lbRepo.queries.first().variableValues)
        compose.onNodeWithText("46:11.000").assertIsDisplayed()
        compose.onNodeWithText("46:15.250").assertIsDisplayed()
        saveScreenshot("leaderboard")

        compose.onNodeWithText("Weegee").performClick()
        assertTrue(nav.routes.last() == RunRoute("r2"))

        // Compare two runners.
        compose.onNodeWithContentDescription("Compare runners").performClick()
        compose.onNodeWithText("Suigi").performClick()
        compose.onNodeWithText("Kanno").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Comparison").fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodesWithText("+0:19.120")[0].assertIsDisplayed()
        saveScreenshot("leaderboard_compare")
        vm.clearSelection()

        // Switching the subcategory triggers a new filtered request.
        compose.onNodeWithText("EMU").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("48:20.500").fetchSemanticsNodes().isNotEmpty() }
        assertEquals(mapOf("pv" to "emu"), lbRepo.queries.last().variableValues)
    }

    private fun saveScreenshot(name: String) {
        compose.waitForIdle()
        runCatching {
            val view = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bitmap))
            val dir = File("build/outputs/screenshots").apply { mkdirs() }
            File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h1100dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LeaderboardScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun podiumBoard() {
        val vm = LeaderboardViewModel(
            SavedStateHandle(mapOf("gameId" to "sm64", "categoryId" to "c70")),
            com.speedrunmobile.core.testing.FakeGameRepository(mapOf("sm64" to com.speedrunmobile.core.testing.SampleData.game)),
            FakeLeaderboardRepository { q -> com.speedrunmobile.core.testing.SampleData.leaderboard(q.variableValues) },
            FakeFavoritesRepository(), FakeHistoryRepository(), FakeWallClock(),
        )
        compose.setContent { SpeedrunTheme { LeaderboardScreen(Nav(), vm) } }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Cheese").fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        File("build/outputs/screenshots").apply { mkdirs() }.resolve("leaderboard_podium.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
