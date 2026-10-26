package com.bookclub.app.feature.clubs.services.contract

import com.bookclub.app.core.network.*
import kotlinx.serialization.json.Json

class ClubContractService(val client: ApiClient) {
    // Swift's required-nullable decoding must survive the app-wide additive-response configuration.
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    internal val responseJson = Json(client.json) { explicitNulls = true }
}
internal suspend inline fun <reified Value> ClubContractService.decode(operation: OperationId,
    pathParameters: Map<String, String> = emptyMap(), queryParameters: List<Pair<String, String>> = emptyList(), jsonBody: String? = null): Value =
    when (val result = client.execute(operation, pathParameters, queryParameters, jsonBody, authenticated = true)) {
        is ApiResult.Success -> try { responseJson.decodeFromString<Value>(result.body) }
            catch (_: Exception) { throw ApiCallException(ApiFailure.UnexpectedBody(result.operation.wireName, result.status)) }
        is ApiResult.Failure -> throw ApiCallException(result.failure)
    }
