package com.speedrunmobile.feature.profile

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
class ProfileScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun profileNotLinked() {
        val account = io.mockk.mockk<com.speedrunmobile.core.domain.repository.AccountRepository> {
            io.mockk.every { hasApiKey } returns kotlinx.coroutines.flow.flowOf(false)
        }
        val vm = ProfileViewModel(account, io.mockk.mockk(), FakeFavoritesRepository(), FakeHistoryRepository())
        compose.setContent { SpeedrunTheme { ProfileScreen(Nav(), vm) } }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Favorites").fetchSemanticsNodes().isNotEmpty() }
        capture("profile")
    }
    private fun capture(name: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        java.io.File("build/outputs/screenshots").apply { mkdirs() }.resolve("$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }
}
