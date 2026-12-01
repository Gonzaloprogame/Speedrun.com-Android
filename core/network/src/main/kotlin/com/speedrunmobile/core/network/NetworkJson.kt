package com.speedrunmobile.core.network

import kotlinx.serialization.json.Json

object NetworkJson {
    /** Lenient on unknown keys: the API is extended over time (it promises not to remove fields). */
    val json: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        isLenient = true
    }
}
