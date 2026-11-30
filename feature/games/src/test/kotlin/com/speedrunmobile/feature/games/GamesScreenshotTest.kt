package com.speedrunmobile.feature.games

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.testing.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private class Nav : AppNavigator {
    override fun navigate(route: Any) {}
    override fun back() {}
    override fun openExternal(url: String) {}
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GamesScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val games = FakeGameRepository(mapOf("sm64" to SampleData.game)).apply { extraSummaries = SampleData.summaries; records = listOf(SampleData.leaderboard()) }

    @Test fun catalog() {
        val vm = GamesCatalogViewModel(games)
        compose.setContent { SpeedrunTheme { GamesCatalogScreen(Nav(), vm) } }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Celeste").fetchSemanticsNodes().isNotEmpty() }
        capture("games_catalog")
    }

    @Test fun detailOverviewAndCategories() {
        val vm = GameDetailViewModel(SavedStateHandle(mapOf("gameId" to "sm64")), games, FakeFavoritesRepository(), FakeHistoryRepository(), FakeWallClock(), FakePreferencesRepository())
        compose.setContent { SpeedrunTheme { GameDetailScreen(Nav(), vm) } }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Overview").fetchSemanticsNodes().isNotEmpty() }
        capture("game_detail")
        compose.onAllNodesWithText("Categories").fetchSemanticsNodes().size.let { compose.onAllNodesWithText("Categories")[it - 1].performClick() }
        capture("game_detail_categories")
    }
    private fun capture(name: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        java.io.File("build/outputs/screenshots").apply { mkdirs() }.resolve("$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }
}
