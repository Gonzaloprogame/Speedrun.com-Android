package com.speedrunmobile.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeFormatTest {
    @Test fun secondsToMillisDoesNotDrift() {
        assertEquals(81_543L, TimeFormat.secondsToMillis(81.543))
        assertEquals(2_771_000L, TimeFormat.secondsToMillis(2771.0))
    }

    @Test fun formatMillisWithAndWithoutHours() {
        assertEquals("46:11", TimeFormat.formatMillis(2_771_000, showMillis = false))
        assertEquals("1:21.543", TimeFormat.formatMillis(81_543, showMillis = true))
        assertEquals("1:02:03", TimeFormat.formatMillis(3_723_000, showMillis = false))
        assertEquals("0:05.000", TimeFormat.formatMillis(5_000, showMillis = true))
    }

    @Test fun formatTimer() {
        assertEquals("0.00", TimeFormat.formatTimer(0))
        assertEquals("12.34", TimeFormat.formatTimer(12_345_000_000))
        assertEquals("1:02.34", TimeFormat.formatTimer(62_345_000_000))
        assertEquals("1:00:00.00", TimeFormat.formatTimer(3_600_000_000_000))
        assertEquals("12.345", TimeFormat.formatTimer(12_345_000_000, decimals = 3))
    }

    @Test fun formatDelta() {
        assertEquals("+1.2", TimeFormat.formatDelta(1_234_000_000))
        assertEquals("-0.4", TimeFormat.formatDelta(-400_000_000))
    }

    @Test fun parseToNanos() {
        assertEquals(45_500_000_000L, TimeFormat.parseToNanos("45.5"))
        assertEquals(123_000_000_000L, TimeFormat.parseToNanos("2:03"))
        assertEquals(3_723_450_000_000L, TimeFormat.parseToNanos("1:02:03.45"))
        assertNull(TimeFormat.parseToNanos("1:75"))
        assertNull(TimeFormat.parseToNanos("abc"))
        assertNull(TimeFormat.parseToNanos("1:2:3:4"))
        assertNull(TimeFormat.parseToNanos(""))
    }

    @Test fun apiKeyValidation() {
        assertTrue(InputValidation.isValidApiKey("r0hbq2qq84hf9t47jdvmeh4gl"))
        assertFalse(InputValidation.isValidApiKey("short"))
        assertFalse(InputValidation.isValidApiKey("has spaces in it"))
        assertFalse(InputValidation.isValidApiKey("drop;table"))
    }
}
