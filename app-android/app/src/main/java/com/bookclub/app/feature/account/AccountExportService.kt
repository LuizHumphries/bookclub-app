package com.bookclub.app.feature.account

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

@Serializable
data class AccountExportRequest(
    val id: String,
    val format: String,
    val status: String,
    val requestedAt: String,
    val nextAllowedAt: String,
    val completedAt: String? = null,
    val failureCode: String? = null,
) {
    val nextAllowedDate: Instant? get() = runCatching { Instant.parse(nextAllowedAt) }.getOrNull()
}

@Serializable
private data class AccountExportResponse(val request: AccountExportRequest? = null)
@Serializable
private data class CreateAccountExportRequest(val format: String, val clientMutationId: String)

interface AccountExportServicing {
    suspend fun getStatus(): AccountExportRequest?
    suspend fun request(format: String, mutationID: String = UUID.randomUUID().toString()): AccountExportRequest?
}

/** Account-owned authenticated export transport; the recipient is always the server-verified account. */
class AccountExportService(private val client: ApiClient) : AccountExportServicing {
    override suspend fun getStatus(): AccountExportRequest? = client.executeDecoded<AccountExportResponse>(
        operation = OperationId.GET_ACCOUNT_DATA_EXPORT,
        requiredResponseFields = setOf("request"),
    ).request

    override suspend fun request(format: String, mutationID: String): AccountExportRequest? {
        require(format == "csv" || format == "json")
        require(runCatching { UUID.fromString(mutationID) }.isSuccess)
        return client.executeDecoded<AccountExportResponse>(
            operation = OperationId.REQUEST_ACCOUNT_DATA_EXPORT,
            jsonBody = client.json.encodeToString(CreateAccountExportRequest(format, mutationID)),
            requiredResponseFields = setOf("request"),
        ).request
    }
}
