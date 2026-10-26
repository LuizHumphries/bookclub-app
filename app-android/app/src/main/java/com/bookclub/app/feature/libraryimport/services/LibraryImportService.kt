package com.bookclub.app.feature.libraryimport.services

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.network.ApiResult
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.feature.libraryimport.models.LibraryImportRowAction
import com.bookclub.app.feature.libraryimport.models.LibraryImportRowsPage
import com.bookclub.app.feature.libraryimport.models.LibraryImportSnapshot
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

interface LibraryImportServing {
    suspend fun upload(data: ByteArray): LibraryImportSnapshot
    suspend fun getImport(id: String): LibraryImportSnapshot
    suspend fun rows(id: String, page: Int): LibraryImportRowsPage
    suspend fun updateRow(importID: String, rowID: String, action: LibraryImportRowAction): LibraryImportSnapshot
}

/** Typed import operations; CSV bytes are passed only to the operation-bound multipart client call. */
class LibraryImportService(
    private val client: ApiClient,
    private val json: Json = client.json,
) : LibraryImportServing {
    override suspend fun upload(data: ByteArray): LibraryImportSnapshot = client.executeMultipartFile(
        operation = OperationId.CREATE_LIBRARY_IMPORT,
        filename = "goodreads.csv",
        mediaType = "text/csv",
        bytes = data,
    ).let { result ->
        when (result) {
            is ApiResult.Success -> runCatching {
                client.json.decodeFromString<LibraryImportSnapshot>(result.body)
            }.getOrElse {
                throw ApiCallException(ApiFailure.UnexpectedBody(result.operation.wireName, result.status))
            }
            is ApiResult.Failure -> throw ApiCallException(result.failure)
        }
    }

    override suspend fun getImport(id: String): LibraryImportSnapshot = client.executeDecoded(
        operation = OperationId.GET_LIBRARY_IMPORT,
        pathParameters = mapOf("id" to id),
    )

    override suspend fun rows(id: String, page: Int): LibraryImportRowsPage = client.executeDecoded(
        operation = OperationId.LIST_LIBRARY_IMPORT_ROWS,
        pathParameters = mapOf("id" to id),
        queryParameters = listOf("page" to page.toString(), "limit" to "20"),
    )

    override suspend fun updateRow(
        importID: String,
        rowID: String,
        action: LibraryImportRowAction,
    ): LibraryImportSnapshot = client.executeDecoded(
        operation = OperationId.RESOLVE_LIBRARY_IMPORT_ROW,
        pathParameters = mapOf("id" to importID, "rowId" to rowID),
        jsonBody = json.encodeToString(action),
    )
}

