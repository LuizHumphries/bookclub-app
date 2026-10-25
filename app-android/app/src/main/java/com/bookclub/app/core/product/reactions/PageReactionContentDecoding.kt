package com.bookclub.app.core.product.reactions

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

internal fun decodePageReactionContent(element: JsonElement): PageReactionContent {
    val objectValue = element as? JsonObject
        ?: throw SerializationException("PageReaction content must be an object")
    return when (objectValue["kind"]?.jsonPrimitive?.content) {
        "text" -> PageReactionContent.Text(
            objectValue.requiredString("text"),
            (objectValue["emoji"] as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull,
        )
        "emoji" -> PageReactionContent.Emoji(objectValue.requiredString("emoji"))
        else -> throw SerializationException("Unknown PageReaction content kind")
    }
}

private fun JsonObject.requiredString(name: String): String =
    this[name]?.takeUnless { it is JsonNull }?.jsonPrimitive?.content
        ?: throw SerializationException("PageReaction content field $name is required")

private fun JsonObject.optionalString(name: String): String? =
    this[name]?.takeUnless { it is JsonNull }?.jsonPrimitive?.content

internal fun PageReactionContent.toJsonElement(): JsonObject = when (this) {
    is PageReactionContent.Text -> buildJsonObject {
        put("kind", "text")
        put("text", value)
        emoji?.let { put("emoji", it) }
    }
    is PageReactionContent.Emoji -> buildJsonObject {
        put("kind", "emoji")
        put("emoji", value)
    }
}

internal fun PageReactionContentInput.toJsonElement(): JsonObject = when (this) {
    is PageReactionContentInput.Text -> buildJsonObject {
        put("kind", "text")
        put("text", value)
        emoji?.let { put("emoji", it) }
    }
    is PageReactionContentInput.Emoji -> buildJsonObject {
        put("kind", "emoji")
        put("emoji", value)
    }
}
