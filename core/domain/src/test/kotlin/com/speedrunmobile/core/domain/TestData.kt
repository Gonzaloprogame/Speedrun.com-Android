package com.speedrunmobile.core.domain

import com.speedrunmobile.core.model.Segment
import com.speedrunmobile.core.model.SplitSet

const val S = 1_000_000_000L

fun splitSet(vararg segs: Triple<String, Long?, Long?>) = SplitSet(
    id = 1, name = "Test", gameName = "Game", categoryName = "Any%", gameId = null, categoryId = null,
    offsetNanos = 0, attemptCount = 0,
    segments = segs.mapIndexed { i, (n, pb, best) -> Segment(i + 1L, n, i, pb, best) },
    createdAtMillis = 0, updatedAtMillis = 0,
)
