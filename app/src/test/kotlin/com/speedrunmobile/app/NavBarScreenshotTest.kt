package com.speedrunmobile.app

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.speedrunmobile.app.ui.FloatingNavBar
import com.speedrunmobile.app.ui.NavItem
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h300dp-xxhdpi", application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NavBarScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun floatingNavBar() {
        compose.setContent {
            SpeedrunTheme {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    FloatingNavBar(
                        listOf(
                            NavItem("Home", Icons.Outlined.Home, Icons.Outlined.Home, false) {},
                            NavItem("Games", Icons.Outlined.SportsEsports, Icons.Outlined.SportsEsports, false) {},
                            NavItem("Leaderboards", Icons.Outlined.Leaderboard, Icons.Rounded.Leaderboard, true) {},
                            NavItem("Timer", Icons.Outlined.Timer, Icons.Outlined.Timer, false) {},
                            NavItem("Profile", Icons.Outlined.Person, Icons.Outlined.Person, false) {},
                        ),
                        Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        File("build/outputs/screenshots").apply { mkdirs() }.resolve("navbar.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }
}
