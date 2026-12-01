package com.speedrunmobile.core.common

/** Wall-clock time source (epoch millis). Injected so tests can control time. */
fun interface WallClock {
    fun nowMillis(): Long
}

/**
 * Monotonic, high-resolution time source in nanoseconds. On Android this is backed by
 * `SystemClock.elapsedRealtimeNanos()`, which keeps counting during deep sleep and is not
 * affected by wall-clock changes. Never use it to compute dates.
 */
fun interface MonotonicClock {
    fun nowNanos(): Long
}

object SystemWallClock : WallClock {
    override fun nowMillis(): Long = System.currentTimeMillis()
}
