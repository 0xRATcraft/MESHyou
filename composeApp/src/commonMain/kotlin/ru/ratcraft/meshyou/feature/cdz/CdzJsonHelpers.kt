package ru.ratcraft.meshyou.feature.cdz

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

internal fun JsonElement?.asCdzString(default: String = ""): String {
    if (this == null || this is JsonNull) return default
    return (this as? JsonPrimitive)?.contentOrNull ?: default
}

internal fun JsonObject.optString(key: String, default: String = ""): String {
    val el = this[key] ?: return default
    if (el is JsonNull) return default
    return (el as? JsonPrimitive)?.contentOrNull ?: default
}

internal fun JsonObject.optInt(key: String, default: Int = 0): Int {
    val el = this[key] as? JsonPrimitive ?: return default
    if (el is JsonNull) return default
    return el.intOrNull ?: el.contentOrNull?.toIntOrNull() ?: default
}

internal fun JsonObject.optLong(key: String, default: Long = 0L): Long {
    val el = this[key] as? JsonPrimitive ?: return default
    if (el is JsonNull) return default
    return el.longOrNull ?: el.contentOrNull?.toLongOrNull() ?: default
}

internal fun JsonObject.optDouble(key: String, default: Double = Double.NaN): Double {
    val el = this[key] as? JsonPrimitive ?: return default
    if (el is JsonNull) return default
    return el.doubleOrNull ?: el.contentOrNull?.toDoubleOrNull() ?: default
}

internal fun JsonObject.optBoolean(key: String, default: Boolean = false): Boolean {
    val el = this[key] as? JsonPrimitive ?: return default
    if (el is JsonNull) return default
    return el.booleanOrNull ?: when (el.contentOrNull?.lowercase()) {
        "true" -> true
        "false" -> false
        else -> default
    }
}

internal fun JsonObject.optJSONObject(key: String): JsonObject? = this[key] as? JsonObject

internal fun JsonObject.optJSONArray(key: String): JsonArray? = this[key] as? JsonArray

internal fun JsonObject.has(key: String): Boolean = containsKey(key)

internal fun JsonObject.isNull(key: String): Boolean {
    val el = this[key]
    return el == null || el is JsonNull
}

internal fun JsonArray.optJSONObject(index: Int): JsonObject? =
    if (index in indices) this[index] as? JsonObject else null

internal fun JsonArray.optJSONArray(index: Int): JsonArray? =
    if (index in indices) this[index] as? JsonArray else null

internal fun JsonArray.optString(index: Int, default: String = ""): String {
    if (index !in indices) return default
    val el = this[index]
    if (el is JsonNull) return default
    return (el as? JsonPrimitive)?.contentOrNull ?: default
}

internal fun emptyJsonObject(): JsonObject = JsonObject(emptyMap())
internal fun emptyJsonArray(): JsonArray = JsonArray(emptyList())
