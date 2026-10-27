package com.bookclub.app.core.product.userbook

import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.ProductRepository.Companion.MAX_PAGES
import com.bookclub.app.core.product.ProductRepository.Companion.ProgressHistoryPageSize
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.feature.userbook.models.APIProgressHistory
import com.bookclub.app.feature.userbook.models.ReadingTransition
import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.settings.ProgressHistorySort

interface UserBookApi {
    suspend fun listUserBooks(pageLimit: Int = MAX_PAGES): List<APIUserBook>

    suspend fun listReadingRecords(pageLimit: Int = MAX_PAGES): List<APIReadingRecord>

    suspend fun getUserBook(id: String): APIUserBook

    suspend fun addUserBook(source: String, externalId: String, mutationId: String = mutationId()): APIUserBook

    suspend fun updateUserBook(
        id: String,
        rating: Double? = null,
        includeRating: Boolean = false,
        plannedYear: Int? = null,
        includePlannedYear: Boolean = false,
        mutationId: String = mutationId(),
    ): APIUserBook

    suspend fun deleteUserBook(id: String, mutationId: String = mutationId()): Unit

    suspend fun createReadingRecord(id: String, mutationId: String = mutationId()): APIReadingRecord

    suspend fun recordProgress(
        recordId: String,
        page: Long,
        mutationId: String = mutationId(),
        readAt: PartialDate? = null,
    ): APIReadingRecord

    suspend fun progressHistory(
        recordId: String,
        order: ProgressHistorySort,
        page: Int,
        limit: Int = ProgressHistoryPageSize,
    ): APIProgressHistory

    suspend fun transitionReading(
        recordId: String,
        transition: ReadingTransition,
        mutationId: String = mutationId(),
    ): APIReadingRecord

    suspend fun deleteReadingRecord(recordId: String, mutationId: String = mutationId()): Unit

    suspend fun confirmImportedReadingRecord(
        readingRecordId: String,
        mutationId: String = mutationId(),
    ): APIReadingRecord
}
