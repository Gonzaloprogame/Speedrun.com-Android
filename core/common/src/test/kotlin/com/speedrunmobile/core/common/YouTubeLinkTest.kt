package com.speedrunmobile.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeLinkTest {
    private val id = "dQw4w9WgXcQ"

    @Test fun recognisesCommonShapes() {
        listOf(
            "https://www.youtube.com/watch?v=$id",
            "https://youtube.com/watch?feature=share&v=$id",
            "http://m.youtube.com/watch?v=$id",
            "https://youtu.be/$id",
            "https://www.youtube.com/shorts/$id",
            "https://www.youtube.com/live/$id?si=abc",
            "https://www.youtube.com/embed/$id",
            "https://www.youtube-nocookie.com/embed/$id",
            "https://music.youtube.com/watch?v=$id",
            "  https://youtu.be/$id  ",
        ).forEach { assertEquals(it, YouTubeVideo(id), YouTubeLink.parse(it)) }
    }

    @Test fun readsStartOffsets() {
        assertEquals(90, YouTubeLink.parse("https://youtu.be/$id?t=90")!!.startSeconds)
        assertEquals(90, YouTubeLink.parse("https://youtu.be/$id?t=90s")!!.startSeconds)
        assertEquals(3723, YouTubeLink.parse("https://www.youtube.com/watch?v=$id&t=1h2m3s")!!.startSeconds)
        assertEquals(75, YouTubeLink.parse("https://www.youtube.com/watch?v=$id&t=1m15s")!!.startSeconds)
        assertEquals(42, YouTubeLink.parse("https://www.youtube.com/embed/$id?start=42")!!.startSeconds)
        assertEquals(30, YouTubeLink.parse("https://www.youtube.com/watch?v=$id#t=30")!!.startSeconds)
        assertEquals(0, YouTubeLink.parse("https://youtu.be/$id?t=abc")!!.startSeconds)
    }

    @Test fun rejectsOtherLinks() {
        listOf(
            null, "", "not a url", "https://www.twitch.tv/videos/123456789", "https://www.youtube.com/channel/UCxyz",
            "https://www.youtube.com/watch?v=short", "https://evil.com/watch?v=$id", "https://youtube.com.evil.com/watch?v=$id",
            "javascript:alert(1)", "ftp://youtu.be/$id", "https://www.youtube.com/playlist?list=PL123",
        ).forEach { assertNull(it, YouTubeLink.parse(it)) }
    }
}
