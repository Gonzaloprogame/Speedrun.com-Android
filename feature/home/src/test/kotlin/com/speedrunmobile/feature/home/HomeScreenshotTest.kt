package com.speedrunmobile.feature.home

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.model.Favorite
import com.speedrunmobile.core.model.FavoriteType
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.testing.FakeAlertRepository
import com.speedrunmobile.core.testing.FakeFavoritesRepository
import com.speedrunmobile.core.testing.FakeGameRepository
import com.speedrunmobile.core.testing.FakeHistoryRepository
import com.speedrunmobile.core.testing.FakeLeaderboardRepository
import com.speedrunmobile.core.testing.FakeRunRepository
import com.speedrunmobile.core.testing.SampleData
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private class Nav : AppNavigator {
    override fun navigate(route: Any) {}
    override fun back() {}
    override fun openExternal(url: String) {}
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h1500dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun vm(): HomeViewModel {
        val games = FakeGameRepository(mapOf("sm64" to SampleData.game)).apply {
            records = listOf(SampleData.leaderboard(), SampleData.leaderboard().copy(categoryId = "c120", category = SampleData.categories[0]))
        }
        val favorites = FakeFavoritesRepository()
        runBlocking {
            favorites.add(Favorite(FavoriteType.GAME, "celeste", "Celeste", "2018", null, "celeste", null, true, 0))
            favorites.add(Favorite(FavoriteType.GAME, "hk", "Hollow Knight", "2017", null, "hk", null, false, 1))
        }
        val alerts = FakeAlertRepository()
        runBlocking { alerts.add(com.speedrunmobile.core.model.AlertType.NEW_RECORD, "SM64", "x", null, null, null, null) }
        return HomeViewModel(FakeRunRepository(), games, FakeLeaderboardRepository { SampleData.leaderboard() }, favorites, FakeHistoryRepository(), alerts)
    }

    @Test fun homeDark() = shot("home_dark", dark = true)
    @Test fun homeLight() = shot("home_light", dark = false)

    private fun shot(name: String, dark: Boolean) {
        val vm = vm()
        compose.setContent { SpeedrunTheme(darkTheme = dark) { HomeScreen(Nav(), vm) } }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Recently verified runs").fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        File("build/outputs/screenshots").apply { mkdirs() }.resolve("$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
