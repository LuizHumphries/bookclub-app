package com.bookclub.app.core.network

/**
 * Typed feature boundary on top of [ApiClient]. The operation registry deliberately
 * remains the only place that decides which status codes and body shapes are valid.
 */
class ApiCallException(val failure: ApiFailure) : Exception()

suspend inline fun <reified T> ApiClient.executeDecoded(
    operation: OperationId,
    pathParameters: Map<String, String> = emptyMap(),
    queryParameters: List<Pair<String, String>> = emptyList(),
    jsonBody: String? = null,
    authenticated: Boolean = true,
): T = when (
    val result = execute(
        operation = operation,
        pathParameters = pathParameters,
        queryParameters = queryParameters,
        jsonBody = jsonBody,
        authenticated = authenticated,
    )
) {
    is ApiResult.Success -> runCatching { json.decodeFromString<T>(result.body) }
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
