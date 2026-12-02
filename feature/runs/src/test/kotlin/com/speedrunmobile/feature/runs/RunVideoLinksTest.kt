package com.speedrunmobile.feature.runs

import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.ui.video.LocalInAppVideo
import com.speedrunmobile.core.ui.video.RunVideoLinks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-w411dp-h891dp-xxhdpi")
class RunVideoLinksTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val yt = "https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=1m30s"
    private val twitch = "https://www.twitch.tv/videos/123456789"
    private val opened = mutableListOf<String>()

    private fun show(links: List<String>, inApp: Boolean = true) = compose.setContent {
        CompositionLocalProvider(LocalInAppVideo provides inApp) {
            SpeedrunTheme { RunVideoLinks(links, onOpenExternal = { opened += it }, externalLabel = { "Watch video" }) }
        }
    }

    private fun webViews(): List<WebView> {
        val out = mutableListOf<WebView>()
        fun walk(v: android.view.View) {
            if (v is WebView) out += v
            if (v is android.view.ViewGroup) (0 until v.childCount).forEach { walk(v.getChildAt(it)) }
        }
        walk(compose.activity.window.decorView); return out
    }

    @Test fun youTubeLinkShowsInAppCardAndOtherLinksOpenOutside() {
        show(listOf(yt, twitch))
        compose.onNodeWithText("Watch here").assertExists()
        compose.onNodeWithText("YouTube · starts at 1:30").assertExists()
        assertTrue("nothing is loaded from YouTube before tapping play", webViews().isEmpty())
        compose.onNodeWithText("twitch.tv/videos/123456789").performClick()
        assertEquals(listOf(twitch), opened)
    }

    @Test fun tappingPlayLoadsTheOfficialPlayerIdentifiedByTheApp() {
        show(listOf(yt))
        compose.onNodeWithText("Watch here").performClick()
        compose.waitForIdle()
        val wv = webViews().single()
        val loaded = shadowOf(wv).lastLoadDataWithBaseURL
        val origin = "https://${compose.activity.packageName}"
        assertEquals("$origin/", loaded.baseUrl) // becomes the HTTP Referer YouTube requires
        assertTrue(loaded.data.contains("https://www.youtube.com/iframe_api"))
        assertTrue(loaded.data.contains("videoId: 'dQw4w9WgXcQ'"))
        assertTrue(loaded.data.contains("start: 90"))
        assertTrue(loaded.data.contains("origin: '$origin'"))
        assertTrue(wv.settings.javaScriptEnabled)
        assertEquals(false, wv.settings.allowFileAccess)
    }

    @Test fun openInYouTubeAlwaysAvailableOutsideThePlayer() {
        show(listOf(yt))
        compose.onNodeWithText("Open in YouTube").performClick()
        assertEquals(listOf(yt), opened)
    }

    @Test fun disabledInSettingsKeepsExternalButtons() {
        show(listOf(yt, twitch), inApp = false)
        compose.onAllNodesWithText("Watch here").assertCountEquals(0)
        compose.onNodeWithText("Watch video").performClick()
        assertEquals(listOf(yt), opened)
    }
}
