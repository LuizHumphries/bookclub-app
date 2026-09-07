package com.bookclub.app.core.network

import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject

/**
 * Typed feature boundary on top of [ApiClient]. The operation registry deliberately
 * remains the only place that decides which status codes and body shapes are valid.
 */
class ApiCallException(val failure: ApiFailure) : Exception()

/**
 * Decode a successful response and, when requested, preserve required-key semantics from the
 * OpenAPI response schema. This is separate from Kotlin nullability because the JSON decoder is configured
 * with `explicitNulls = false` for additive responses; a nullable field may still be required to
 * appear explicitly as either a value or JSON null.
 */
suspend inline fun <reified T> ApiClient.executeDecoded(
    operation: OperationId,
    pathParameters: Map<String, String> = emptyMap(),
    queryParameters: List<Pair<String, String>> = emptyList(),
    jsonBody: String? = null,
    authenticated: Boolean = true,
    requiredResponseFields: Set<String> = emptySet(),
): T = when (
    val result = execute(
        operation = operation,
        pathParameters = pathParameters,
        queryParameters = queryParameters,
        jsonBody = jsonBody,
        authenticated = authenticated,
    )
) {
    is ApiResult.Success -> runCatching {
        if (requiredResponseFields.isEmpty()) {
            json.decodeFromString<T>(result.body)
        } else {
            val objectBody = json.parseToJsonElement(result.body).jsonObject
            val missingFields = requiredResponseFields.filterNot { it in objectBody }
            check(missingFields.isEmpty()) {
                "Missing required response fields: ${missingFields.joinToString()}"
            }
            json.decodeFromJsonElement<T>(objectBody)
        }
    }
        .getOrElse {
            throw ApiCallException(
                ApiFailure.UnexpectedBody(result.operation.wireName, result.status)
            )
        }
    is ApiResult.Failure -> throw ApiCallException(result.failure)
}

suspend fun ApiClient.executeEmpty(
    operation: OperationId,
    pathParameters: Map<String, String> = emptyMap(),
    queryParameters: List<Pair<String, String>> = emptyList(),
    jsonBody: String? = null,
    authenticated: Boolean = true,
) {
    when (
        val result = execute(
            operation = operation,
            pathParameters = pathParameters,
            queryParameters = queryParameters,
            jsonBody = jsonBody,
            authenticated = authenticated,
        )
    ) {
        is ApiResult.Success -> Unit
        is ApiResult.Failure -> throw ApiCallException(result.failure)
    }
}
