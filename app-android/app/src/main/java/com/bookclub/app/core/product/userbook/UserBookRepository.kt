package com.bookclub.app.core.product.userbook

import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.core.network.executeEmpty
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.ProductPaging
import com.bookclub.app.core.product.ProductRepository.Companion.MAX_PAGES
import com.bookclub.app.core.product.ProductRepository.Companion.ProgressHistoryPageSize
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.feature.userbook.models.APIProgressHistory
import com.bookclub.app.feature.userbook.models.ReadingTransition
import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.body
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.mutationBody
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.settings.ProgressHistorySort
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal class UserBookRepository(
    private val client: ApiClient,
    private val paging: ProductPaging,
) : UserBookApi {
    override suspend fun listUserBooks(pageLimit: Int): List<APIUserBook> = paging.allPages(
        operation = OperationId.LIST_USER_BOOKS,
        pageLimit = pageLimit,
        itemIdentity = APIUserBook::id,
    )

    override suspend fun listReadingRecords(pageLimit: Int): List<APIReadingRecord> = paging.allPages(
        operation = OperationId.LIST_READING_RECORDS,
        pageLimit = pageLimit,
        itemIdentity = APIReadingRecord::id,
    )

    override suspend fun getUserBook(id: String): APIUserBook = client.executeDecoded(
        OperationId.GET_USER_BOOK,
        pathParameters = mapOf("userBookId" to id),
    )

    override suspend fun addUserBook(source: String, externalId: String, mutationId: String): APIUserBook =
        client.executeDecoded(
            OperationId.CREATE_USER_BOOK,
            jsonBody = body(
                "source" to JsonPrimitive(source),
                "externalId" to JsonPrimitive(externalId),
                "clientMutationId" to JsonPrimitive(mutationId),
            ),
        )

    override suspend fun updateUserBook(
        id: String,
        rating: Double?,
        includeRating: Boolean,
        plannedYear: Int?,
        includePlannedYear: Boolean,
        mutationId: String,
    ): APIUserBook {
        val request = buildJsonObject {
            put("clientMutationId", mutationId)
            if (includeRating) put("rating", rating?.let(::JsonPrimitive) ?: JsonNull)
            if (includePlannedYear) put("plannedYear", plannedYear?.let(::JsonPrimitive) ?: JsonNull)
        }
        return client.executeDecoded(
            OperationId.UPDATE_USER_BOOK,
            pathParameters = mapOf("userBookId" to id),
            jsonBody = request.toString(),
        )
    }

    override suspend fun deleteUserBook(id: String, mutationId: String): Unit = client.executeEmpty(
        OperationId.DELETE_USER_BOOK,
        pathParameters = mapOf("userBookId" to id),
        jsonBody = mutationBody(mutationId),
    )

    override suspend fun createReadingRecord(id: String, mutationId: String): APIReadingRecord =
        client.executeDecoded(
            OperationId.CREATE_READING_RECORD,
            pathParameters = mapOf("userBookId" to id),
            jsonBody = body(
                "entryMode" to JsonPrimitive("live"),
                "clientMutationId" to JsonPrimitive(mutationId),
            ),
        )

    override suspend fun recordProgress(
        recordId: String,
        page: Long,
        mutationId: String,
        readAt: PartialDate?,
    ): APIReadingRecord = client.executeDecoded(
        OperationId.RECORD_READING_PROGRESS,
        pathParameters = mapOf("readingRecordId" to recordId),
        jsonBody = buildJsonObject {
            put("page", page)
            readAt?.let {
                put("readAt", it.wireValue)
                put("readAtPrecision", it.precision.wireValue)
            }
            put("clientMutationId", mutationId)
        }.toString(),
    )

    override suspend fun progressHistory(
        recordId: String,
        order: ProgressHistorySort,
        page: Int,
        limit: Int,
    ): APIProgressHistory = client.executeDecoded(
        OperationId.GET_READING_RECORD,
        pathParameters = mapOf("readingRecordId" to recordId),
        queryParameters = listOf(
            "page" to page.toString(),
            "limit" to limit.toString(),
            "order" to order.wireValue,
        ),
    )

    override suspend fun transitionReading(
        recordId: String,
        transition: ReadingTransition,
        mutationId: String,
    ): APIReadingRecord = client.executeDecoded(
        transition.operation,
        pathParameters = mapOf("readingRecordId" to recordId),
        jsonBody = mutationBody(mutationId),
    )

    override suspend fun deleteReadingRecord(recordId: String, mutationId: String): Unit =
        client.executeEmpty(
            OperationId.DELETE_READING_RECORD,
            pathParameters = mapOf("readingRecordId" to recordId),
            jsonBody = mutationBody(mutationId),
        )

    override suspend fun confirmImportedReadingRecord(
        readingRecordId: String,
        mutationId: String,
    ): APIReadingRecord = client.executeDecoded(
        OperationId.CONFIRM_IMPORTED_READING_RECORD,
        pathParameters = mapOf("readingRecordId" to readingRecordId),
        jsonBody = mutationBody(mutationId),
    )
}
