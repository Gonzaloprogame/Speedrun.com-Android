package com.speedrunmobile.feature.timer

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.domain.timer.TimerPhase
import com.speedrunmobile.core.model.Segment
import com.speedrunmobile.core.model.SplitSet
import com.speedrunmobile.core.model.UserPreferences
import com.speedrunmobile.core.testing.FakeChallengeRepository
import com.speedrunmobile.core.testing.FakeMonotonicClock
import com.speedrunmobile.core.testing.FakePreferencesRepository
import com.speedrunmobile.core.testing.FakeSplitsRepository
import com.speedrunmobile.core.testing.FakeTimerSessionRepository
import com.speedrunmobile.core.testing.FakeWallClock
import com.speedrunmobile.core.ui.input.HardwareKeyDispatcher
import com.speedrunmobile.core.ui.input.TimerKeyAction
import com.speedrunmobile.core.ui.input.TimerKeyMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-w411dp-h891dp-xxhdpi")
class TimerKeysAndVideoTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val s = 1_000_000_000L
    private val clock = FakeMonotonicClock()
    private val splits = FakeSplitsRepository()

    private fun vm(prefs: UserPreferences = UserPreferences(), extra: Map<String, Any?> = emptyMap()): TimerViewModel {
        val id = runBlocking {
            splits.save(SplitSet(0, "Any%", "Game", "Any%", null, null, 0, 0, listOf(Segment(0, "A", 0, 60 * s, 58 * s), Segment(0, "B", 1, 120 * s, 55 * s)), 0, 0))
        }
        return TimerViewModel(
            SavedStateHandle(mapOf<String, Any?>("splitSetId" to id) + extra), splits, FakeTimerSessionRepository(), FakeChallengeRepository(),
            clock, FakeWallClock(), FakePreferencesRepository(prefs), CoroutineScope(Dispatchers.Unconfined),
        )
    }

    private fun down(code: Int, repeat: Int = 0) = KeyEvent(0, 0, KeyEvent.ACTION_DOWN, code, repeat)
    private fun up(code: Int) = KeyEvent(KeyEvent.ACTION_UP, code)

    @Test fun keyMapCoversPhoneRemotesAndKeyboards() {
        listOf(KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_HEADSETHOOK, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_PAGE_DOWN)
            .forEach { assertEquals(TimerKeyAction.SPLIT, TimerKeyMap.actionFor(it)) }
        assertEquals(TimerKeyAction.UNDO, TimerKeyMap.actionFor(KeyEvent.KEYCODE_VOLUME_DOWN))
        assertNull(TimerKeyMap.actionFor(KeyEvent.KEYCODE_A))
        val actions = mutableListOf<TimerKeyAction>()
        assertTrue(TimerKeyMap.handle(down(KeyEvent.KEYCODE_VOLUME_UP)) { actions += it })
        assertTrue("auto-repeat is consumed but ignored", TimerKeyMap.handle(down(KeyEvent.KEYCODE_VOLUME_UP, repeat = 1)) { actions += it })
        assertTrue("key up is consumed so the volume does not change", TimerKeyMap.handle(up(KeyEvent.KEYCODE_VOLUME_UP)) { actions += it })
        assertFalse(TimerKeyMap.handle(down(KeyEvent.KEYCODE_A)) { actions += it })
        assertEquals(listOf(TimerKeyAction.SPLIT), actions)
    }

    @Test fun volumeKeysDriveTheTimerOnlyWhenEnabled() {
        val vm = vm(UserPreferences(timerHardwareKeys = true))
        compose.setContent { SpeedrunTheme { TimerScreen(NoopNavigator(), vm) } }
        compose.waitUntil(5_000) { vm.ready.value }
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("🎮 Vol+ / Enter: split · Vol−: undo").assertExists()

        assertTrue(HardwareKeyDispatcher.dispatch(down(KeyEvent.KEYCODE_VOLUME_UP)))
        HardwareKeyDispatcher.dispatch(up(KeyEvent.KEYCODE_VOLUME_UP))
        assertEquals(TimerPhase.RUNNING, vm.state.value.phase)
        clock.advanceSeconds(59.0)
        HardwareKeyDispatcher.dispatch(down(KeyEvent.KEYCODE_HEADSETHOOK))
        assertEquals(1, vm.state.value.splits.size)
        HardwareKeyDispatcher.dispatch(down(KeyEvent.KEYCODE_VOLUME_DOWN))
        assertEquals(0, vm.state.value.splits.size)
    }

    @Test fun disabledKeysAreLeftToTheSystem() {
        val vm = vm(UserPreferences(timerHardwareKeys = false))
        compose.setContent { SpeedrunTheme { TimerScreen(NoopNavigator(), vm) } }
        compose.waitUntil(5_000) { vm.ready.value }
        assertFalse(HardwareKeyDispatcher.dispatch(down(KeyEvent.KEYCODE_VOLUME_UP)))
        assertEquals(TimerPhase.NOT_STARTED, vm.state.value.phase)
    }

    @Test fun referenceVideoFloatsOverTheTimerAndCanBeClosed() {
        val vm = vm(extra = mapOf("videoUrl" to "https://youtu.be/dQw4w9WgXcQ?t=30"))
        compose.setContent { SpeedrunTheme { TimerScreen(NoopNavigator(), vm) } }
        compose.waitUntil(5_000) { vm.ready.value }
        compose.onNodeWithText("Reference video").assertExists()
        compose.onNodeWithContentDescription("Close video").performClick()
        compose.waitForIdle()
        assertNull(vm.referenceVideo.value)
        compose.onNodeWithText("Reference video").assertDoesNotExist()
    }
}
