package com.bookclub.app.core.product

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal fun mutationBody(id: String): String = body("clientMutationId" to JsonPrimitive(id))

internal fun body(vararg values: Pair<String, JsonElement>): String =
    JsonObject(values.toMap()).toString()
