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

internal const val MAX_MEDIA_BYTES = 1_000_000

internal val supportedMediaMimeTypes = setOf("image/jpeg", "image/png", "image/webp", "image/gif")

internal fun decodePageReactionContent(element: JsonElement): PageReactionContent {
    val objectValue = element as? JsonObject
        ?: throw SerializationException("PageReaction content must be an object")
    return when (objectValue["kind"]?.jsonPrimitive?.content) {
        "text" -> PageReactionContent.Text(
            objectValue.requiredString("text"),
            (objectValue["emoji"] as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull,
        )
        "emoji" -> PageReactionContent.Emoji(objectValue.requiredString("emoji"))
        "image", "gif" -> {
            val kind = if (objectValue["kind"]!!.jsonPrimitive.content == "image") {
                PageReactionContent.Media.Kind.Image
            } else {
                PageReactionContent.Media.Kind.Gif
            }
            PageReactionContent.Media(
                kind = kind,
                // iOS accepts both the protected response URL and the older dataUrl
                // projection. Keep Android tolerant of the same additive rollout shape;
                // media is still fetched through the authenticated reaction endpoint.
                mediaUrl = objectValue.optionalString("mediaUrl")
                    ?: objectValue.optionalString("dataUrl")
                    ?: throw SerializationException("PageReaction media URL is required"),
                // These fields are not needed to render a protected media projection. Older
                // persisted reactions may not carry them even though new responses do.
                mimeType = objectValue.optionalString("mimeType").orEmpty(),
                byteSize = objectValue["byteSize"]?.jsonPrimitive?.longOrNull
                    ?: 0L,
                altText = objectValue.optionalString("altText").orEmpty(),
                text = objectValue["text"]?.takeUnless { it is JsonNull }?.jsonPrimitive?.content,
            )
        }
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
    is PageReactionContent.Media -> buildJsonObject {
        put("kind", kind.wireValue)
        put("mediaUrl", mediaUrl)
        put("mimeType", mimeType)
        put("byteSize", byteSize)
        put("altText", altText)
        text?.let { put("text", it) }
    }
}

internal fun PageReactionContentInput.toJsonElement(): JsonObject = when (this) {
    is PageReactionContentInput.Text -> buildJsonObject {
        put("kind", "text")
        put("text", value)
    }
    is PageReactionContentInput.Emoji -> buildJsonObject {
        put("kind", "emoji")
        put("emoji", value)
    }
    is PageReactionContentInput.Image -> buildJsonObject {
        put("kind", "image")
        put("dataUrl", dataUrl)
        put("altText", altText)
        caption?.let { put("text", it) }
    }
    is PageReactionContentInput.Gif -> buildJsonObject {
        put("kind", "gif")
        put("dataUrl", dataUrl)
        put("altText", altText)
        caption?.let { put("text", it) }
    }
}
