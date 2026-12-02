package com.speedrunmobile.core.ui.video

import com.speedrunmobile.core.common.YouTubeVideo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerHtmlTest {
    @Test fun htmlEmbedsTheVideoWithClientIdentification() {
        val html = playerHtml(YouTubeVideo("dQw4w9WgXcQ", 42), "https://com.speedrunmobile.app")
        assertTrue(html.contains("videoId: 'dQw4w9WgXcQ'"))
        assertTrue(html.contains("start: 42"))
        assertTrue(html.contains("origin: 'https://com.speedrunmobile.app', widget_referrer: 'https://com.speedrunmobile.app'"))
        assertTrue(html.contains("playsinline: 1"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInjectedIds() {
        playerHtml(YouTubeVideo("x'); alert(1)", 0), "https://com.speedrunmobile.app")
    }

    @Test fun mapsIframeErrorCodes() {
        assertEquals(PlayerProblem.NOT_EMBEDDABLE, problemFor(101))
        assertEquals(PlayerProblem.NOT_EMBEDDABLE, problemFor(150))
        assertEquals(PlayerProblem.UNAVAILABLE, problemFor(100))
        assertEquals(PlayerProblem.OTHER, problemFor(5))
    }
}
