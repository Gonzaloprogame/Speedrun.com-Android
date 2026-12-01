package com.speedrunmobile.core.network.dto

import com.speedrunmobile.core.network.NetworkJson
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Decodes fields that are either a plain ID (or list of IDs) or an embedded resource wrapped in
 * `{ "data": ... }`. Embedding an empty resource (e.g. `level` for a full-game run) yields
 * `{ "data": [] }`, which is treated as absent.
 */
object Embeds {

    fun id(element: JsonElement?): String? = when (element) {
        null, JsonNull -> null
        is JsonPrimitive -> element.contentOrNull
        is JsonObject -> (element["data"] as? JsonObject)?.get("id")?.jsonPrimitive?.contentOrNull
        else -> null
    }

    fun ids(element: JsonElement?): List<String> = when (element) {
        is JsonArray -> element.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        is JsonObject -> (element["data"] as? JsonArray)?.mapNotNull {
            (it as? JsonObject)?.get("id")?.jsonPrimitive?.contentOrNull
        }.orEmpty()
        else -> emptyList()
    }

    fun <T> one(element: JsonElement?, serializer: KSerializer<T>): T? {
        val data = (element as? JsonObject)?.get("data") as? JsonObject ?: return null
        return runCatching { NetworkJson.json.decodeFromJsonElement(serializer, data) }.getOrNull()
    }

    fun <T> many(element: JsonElement?, serializer: KSerializer<T>): List<T> {
        val data = (element as? JsonObject)?.get("data") as? JsonArray ?: return emptyList()
        return data.mapNotNull { runCatching { NetworkJson.json.decodeFromJsonElement(serializer, it) }.getOrNull() }
    }

    /** Raw objects of an embedded list (used when items are heterogeneous, e.g. users and guests). */
    fun objects(element: JsonElement?): List<JsonObject> = when (element) {
        is JsonObject -> (element["data"] as? JsonArray)?.filterIsInstance<JsonObject>().orEmpty()
        is JsonArray -> element.filterIsInstance<JsonObject>()
        else -> emptyList()
    }

    /** `moderators` is a map of user ID -> role unless embedded. */
    fun stringMap(element: JsonElement?): Map<String, String> {
        val obj = element as? JsonObject ?: return emptyMap()
        if (obj.containsKey("data")) return emptyMap()
        return obj.mapNotNull { (k, v) -> (v as? JsonPrimitive)?.contentOrNull?.let { k to it } }.toMap()
    }
}
