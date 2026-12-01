package com.speedrunmobile.feature.timer

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.model.Segment
import com.speedrunmobile.core.model.SplitSet
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.testing.FakeChallengeRepository
import com.speedrunmobile.core.testing.FakeMonotonicClock
import com.speedrunmobile.core.testing.FakePreferencesRepository
import com.speedrunmobile.core.testing.FakeSplitsRepository
import com.speedrunmobile.core.testing.FakeTimerSessionRepository
import com.speedrunmobile.core.testing.FakeWallClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private const val S = 1_000_000_000L

class NoopNavigator : AppNavigator {
    val routes = mutableListOf<Any>()
    override fun navigate(route: Any) { routes += route }
    override fun back() {}
    override fun openExternal(url: String) {}
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TimerScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val splits = FakeSplitsRepository()
    private val sessions = FakeTimerSessionRepository()
    private val challenges = FakeChallengeRepository()
    private val clock = FakeMonotonicClock()
    private val wall = FakeWallClock()

    private fun setUpVm(): Pair<TimerViewModel, Long> {
        val id = runBlocking {
            splits.save(
                SplitSet(
                    0, "SM64 16 Star", "Super Mario 64", "16 Star", null, null, 0, 12,
                    listOf(
                        Segment(0, "Bob-omb Battlefield", 0, 60 * S, 58 * S),
                        Segment(0, "Whomp's Fortress", 1, 150 * S, 85 * S),
                        Segment(0, "Bowser in the Dark World", 2, 300 * S, 145 * S),
                    ),
                    0, 0,
                ),
            )
        }
        val vm = TimerViewModel(
            SavedStateHandle(mapOf("splitSetId" to id)), splits, sessions, challenges, clock, wall,
            FakePreferencesRepository(), CoroutineScope(Dispatchers.Unconfined),
        )
        return vm to id
    }

    @Test fun fullAttemptUpdatesPbAndGolds() {
        val (vm, id) = setUpVm()
        compose.setContent { SpeedrunTheme { TimerScreen(NoopNavigator(), vm) } }
        compose.waitUntil(5_000) { vm.ready.value }
        // The running timer requests a frame every vsync; drive frames manually.
        compose.mainClock.autoAdvance = false

        compose.onNodeWithText("Start").performClick()
        frame()
        compose.onNodeWithText("Split").assertIsDisplayed()

        clock.advanceSeconds(57.0); compose.onNodeWithText("Split").performClick(); frame()   // 57 -> gold (-3s)
        clock.advanceSeconds(90.0); compose.onNodeWithText("Split").performClick(); frame()   // 147 -> segment 90 (not gold)
        clock.advanceSeconds(140.0); compose.onNodeWithText("Split").performClick(); frame()  // 287 -> gold, finished
        compose.mainClock.autoAdvance = true
        compose.onNodeWithText("Finished").assertIsDisplayed()
        compose.onAllNodesWithText("4:47.00")[0].assertIsDisplayed()

        saveScreenshot("timer_finished")

        // Session was auto-saved on every change.
        assertNotNull(sessions.session)
        assertEquals(3, sessions.session!!.state.splits.size)

        vm.reset()
        compose.waitUntil(5_000) { splits.attempts.value.isNotEmpty() }

        val updated = runBlocking { splits.getSplitSet(id)!! }
        assertEquals(287 * S, updated.pbNanos)
        assertEquals(57 * S, updated.segments[0].bestSegmentNanos)
        assertEquals(85 * S, updated.segments[1].bestSegmentNanos)
        assertEquals(140 * S, updated.segments[2].bestSegmentNanos)
        assertEquals(13, updated.attemptCount)
        assertTrue(splits.attempts.value.single().wasPersonalBest)
        compose.onNodeWithText("Start").assertIsDisplayed()
    }

    @Test fun pauseFreezesTimeAndUndoRemovesSplit() {
        val (vm, _) = setUpVm()
        compose.setContent { SpeedrunTheme { TimerScreen(NoopNavigator(), vm) } }
        compose.waitUntil(5_000) { vm.ready.value }
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Start").performClick(); frame()
        clock.advanceSeconds(10.0)
        compose.onNodeWithText("Split").performClick(); frame()
        vm.togglePause()
        clock.advanceSeconds(100.0)
        frame()
        compose.mainClock.autoAdvance = true
        compose.onNodeWithText("Resume").assertIsDisplayed()
        compose.onAllNodesWithText("10.00")[0].assertIsDisplayed()
        vm.undo()
        compose.waitForIdle()
        assertEquals(0, vm.state.value.splits.size)
        saveScreenshot("timer_paused")
    }

    private fun frame() = compose.mainClock.advanceTimeBy(50)

    /** Best-effort screenshot: draws the window into a bitmap (Robolectric native graphics). */
    private fun saveScreenshot(name: String) {
        compose.waitForIdle()
        runCatching {
            val view = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bitmap))
            val dir = File("build/outputs/screenshots").apply { mkdirs() }
            File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }.onFailure { println("Screenshot $name skipped: $it") }
    }
}
