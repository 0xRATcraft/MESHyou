package ru.ratcraft.meshyou.data.repository

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

internal fun JsonElement?.asObjOrNull(): JsonObject? = this as? JsonObject
internal fun JsonElement?.asArrOrNull(): JsonArray? = this as? JsonArray
internal fun JsonElement?.asPrimOrNull(): JsonPrimitive? = this as? JsonPrimitive

internal fun JsonElement?.strOrNull(): String? {
    if (this == null || this is JsonNull) return null
    val p = this as? JsonPrimitive ?: return null
    return p.content
}

internal fun JsonObject.str(key: String): String? = this[key].strOrNull()
internal fun JsonObject.longVal(key: String): Long? = (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.longOrNull
internal fun JsonObject.intVal(key: String): Int? = (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.intOrNull
internal fun JsonObject.doubleVal(key: String): Double? = (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.doubleOrNull
internal fun JsonObject.boolVal(key: String): Boolean? = (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.booleanOrNull
internal fun JsonObject.arr(key: String): JsonArray? = this[key] as? JsonArray
internal fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
