package com.bookclub.app.core.product.accountexport

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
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
)

@Serializable
data class AccountExportStatusResponse(
    val request: AccountExportRequest? = null,
)

@Serializable
private data class CreateAccountExportBody(
    val format: String,
    val clientMutationId: String,
)

interface AccountExportApi {
    suspend fun getAccountExportStatus(): AccountExportStatusResponse
    suspend fun requestAccountExport(format: String, mutationId: String = UUID.randomUUID().toString()): AccountExportStatusResponse
}

internal class AccountExportRepository(private val client: ApiClient) : AccountExportApi {
    override suspend fun getAccountExportStatus(): AccountExportStatusResponse =
        client.executeDecoded(
            operation = OperationId.GET_ACCOUNT_DATA_EXPORT,
            requiredResponseFields = setOf("request"),
        )

    override suspend fun requestAccountExport(
        format: String,
        mutationId: String,
    ): AccountExportStatusResponse {
        require(format == "csv" || format == "json")
        require(runCatching { UUID.fromString(mutationId) }.isSuccess)
        return client.executeDecoded(
            operation = OperationId.REQUEST_ACCOUNT_DATA_EXPORT,
            jsonBody = client.json.encodeToString(CreateAccountExportBody(format, mutationId)),
            requiredResponseFields = setOf("request"),
        )
    }
}
