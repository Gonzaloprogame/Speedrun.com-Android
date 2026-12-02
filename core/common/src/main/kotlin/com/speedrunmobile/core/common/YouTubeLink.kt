package com.speedrunmobile.core.common

import java.net.URI

/** A YouTube video referenced by a run's video link, with an optional start offset. */
data class YouTubeVideo(val id: String, val startSeconds: Int = 0)

/**
 * Recognises the YouTube URL shapes found in speedrun.com run links:
 * `youtube.com/watch?v=ID`, `youtu.be/ID`, `youtube.com/shorts|live|embed|v/ID`,
 * `m.` / `music.` / `youtube-nocookie.com` hosts, and the `t` / `start` offsets
 * (`90`, `90s`, `1m30s`, `1h2m3s`). Anything else returns null and is opened externally.
 */
object YouTubeLink {
    private val ID = Regex("^[A-Za-z0-9_-]{11}$")
    private val HOSTS = setOf("youtube.com", "m.youtube.com", "music.youtube.com", "youtube-nocookie.com")
    private val PATH_PREFIXES = listOf("/shorts/", "/live/", "/embed/", "/v/")

    fun parse(url: String?): YouTubeVideo? {
        val uri = runCatching { URI(url?.trim().orEmpty()) }.getOrNull() ?: return null
        if (uri.scheme?.lowercase() !in setOf("http", "https")) return null
        val host = uri.host?.lowercase()?.removePrefix("www.") ?: return null
        val path = uri.rawPath.orEmpty()
        val query = parseQuery(uri.rawQuery) + parseQuery(uri.rawFragment) // "#t=90" also seen
        val id = when {
            host == "youtu.be" -> path.trim('/').substringBefore('/')
            host in HOSTS && path == "/watch" -> query["v"]
            host in HOSTS -> PATH_PREFIXES.firstOrNull { path.startsWith(it) }?.let { path.removePrefix(it).substringBefore('/') }
            else -> null
        } ?: return null
        if (!ID.matches(id)) return null
        val start = (query["t"] ?: query["start"] ?: query["time_continue"])?.let(::parseOffset) ?: 0
        return YouTubeVideo(id, start)
    }

    /** `90`, `90s`, `1m30s`, `1h2m3s` → seconds; invalid → 0. */
    fun parseOffset(value: String): Int {
        val v = value.trim().lowercase()
        v.toIntOrNull()?.let { return it.coerceAtLeast(0) }
        val m = Regex("^(?:(\\d+)h)?(?:(\\d+)m)?(?:(\\d+)s)?$").matchEntire(v) ?: return 0
        if (v.isEmpty()) return 0
        val (h, min, s) = m.destructured
        return (h.toIntOrNull() ?: 0) * 3600 + (min.toIntOrNull() ?: 0) * 60 + (s.toIntOrNull() ?: 0)
    }

    private fun parseQuery(raw: String?): Map<String, String> = raw.orEmpty().split('&').mapNotNull {
        val k = it.substringBefore('=', "")
        if (k.isEmpty()) null else k to java.net.URLDecoder.decode(it.substringAfter('='), Charsets.UTF_8)
    }.toMap()
}
