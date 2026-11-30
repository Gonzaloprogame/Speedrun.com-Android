package com.speedrunmobile.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented smoke test (device or emulator required):
 *   ./gradlew :app:connectedDebugAndroidTest
 * Navigates through the five top-level destinations of the bottom bar.
 */
@RunWith(AndroidJUnit4::class)
class AppSmokeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun bottomNavigationReachesAllTopLevelScreens() {
        compose.onNodeWithText("Speedrun Mobile").assertIsDisplayed()
        listOf("Games", "Leaderboards", "Timer", "Profile", "Home").forEach { label ->
            compose.onAllNodesWithText(label)[0].performClick()
            compose.waitForIdle()
        }
    }
}
