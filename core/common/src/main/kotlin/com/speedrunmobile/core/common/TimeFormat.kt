package com.speedrunmobile.core.common

import kotlin.math.abs

/**
 * Formatting helpers for speedrun times. All functions are locale-independent on purpose:
 * speedrunning uses the same `h:mm:ss.mmm` notation everywhere.
 */
object TimeFormat {
    const val NANOS_PER_MILLI = 1_000_000L
    const val NANOS_PER_SECOND = 1_000_000_000L

    /** Converts the float seconds returned by the API (`primary_t`) to milliseconds without drift. */
    fun secondsToMillis(seconds: Double): Long = Math.round(seconds * 1000.0)

    /**
     * Formats a duration in milliseconds. Hours are only shown when needed.
     * Examples: `46:11`, `1:02:03`, `1:21.543`.
     */
    fun formatMillis(millis: Long, showMillis: Boolean): String {
        val negative = millis < 0
        val total = abs(millis)
        val hours = total / 3_600_000
        val minutes = (total / 60_000) % 60
        val seconds = (total / 1000) % 60
        val ms = total % 1000
        val sb = StringBuilder()
        if (negative) sb.append('-')
        if (hours > 0) {
            sb.append(hours).append(':').append(minutes.pad2())
        } else {
            sb.append(minutes)
        }
        sb.append(':').append(seconds.pad2())
        if (showMillis) sb.append('.').append(ms.toString().padStart(3, '0'))
        return sb.toString()
    }

    /** Timer display: always shows hundredths, e.g. `0.00`, `12.34`, `1:02.34`, `1:00:00.00`. */
    fun formatTimer(nanos: Long, decimals: Int = 2): String {
        val negative = nanos < 0
        val totalMillis = abs(nanos) / NANOS_PER_MILLI
        val hours = totalMillis / 3_600_000
        val minutes = (totalMillis / 60_000) % 60
        val seconds = (totalMillis / 1000) % 60
        val fraction = when (decimals) {
            0 -> ""
            1 -> "." + ((totalMillis % 1000) / 100)
            3 -> "." + (totalMillis % 1000).toString().padStart(3, '0')
            else -> "." + ((totalMillis % 1000) / 10).toString().padStart(2, '0')
        }
        val sb = StringBuilder()
        if (negative) sb.append('-')
        when {
            hours > 0 -> sb.append(hours).append(':').append(minutes.pad2()).append(':').append(seconds.pad2())
            minutes > 0 -> sb.append(minutes).append(':').append(seconds.pad2())
            else -> sb.append(seconds)
        }
        sb.append(fraction)
        return sb.toString()
    }

    /** Signed delta for comparisons: `+1.2`, `-0.4`, `+1:03.5`. */
    fun formatDelta(nanos: Long, decimals: Int = 1): String {
        val sign = if (nanos < 0) "-" else "+"
        return sign + formatTimer(abs(nanos), decimals)
    }

    /**
     * Parses user input such as `1:02:03.45`, `2:03`, `45.5` into nanoseconds.
     * Returns null for invalid input (negative components, too many fields, non numeric).
     */
    fun parseToNanos(input: String): Long? {
        val text = input.trim()
        if (text.isEmpty()) return null
        val parts = text.split(':')
        if (parts.size > 3) return null
        val secondsPart = parts.last()
        val secParts = secondsPart.split('.')
        if (secParts.size > 2) return null
        val wholeSeconds = secParts[0].toLongOrNull() ?: return null
        val fractionNanos = if (secParts.size == 2) {
            val f = secParts[1]
            if (f.isEmpty() || f.length > 9 || f.any { !it.isDigit() }) return null
            f.padEnd(9, '0').toLong()
        } else 0L
        val minutes = if (parts.size >= 2) parts[parts.size - 2].toLongOrNull() ?: return null else 0L
        val hours = if (parts.size == 3) parts[0].toLongOrNull() ?: return null else 0L
        if (wholeSeconds < 0 || minutes < 0 || hours < 0) return null
        if (parts.size >= 2 && wholeSeconds >= 60) return null
        if (parts.size == 3 && minutes >= 60) return null
        return ((hours * 3600 + minutes * 60 + wholeSeconds) * NANOS_PER_SECOND) + fractionNanos
    }

    private fun Long.pad2(): String = toString().padStart(2, '0')
}
