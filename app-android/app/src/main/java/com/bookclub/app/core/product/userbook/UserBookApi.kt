package com.bookclub.app.core.product.userbook

import com.bookclub.app.feature.badges.models.*

import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.ProductRepository.Companion.MAX_PAGES
import com.bookclub.app.core.product.ProductRepository.Companion.ProgressHistoryPageSize
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.ProgressHistory
import com.bookclub.app.core.product.ReadingTransition
import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.streak.*
import com.bookclub.app.core.settings.ProgressHistorySort

interface UserBookApi {
    suspend fun listUserBooks(pageLimit: Int = MAX_PAGES): List<APIUserBook>

    suspend fun listReadingRecords(pageLimit: Int = MAX_PAGES): List<ReadingRecord>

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

    suspend fun createReadingRecord(id: String, mutationId: String = mutationId()): ReadingRecord

    suspend fun recordProgress(
        recordId: String,
        page: Int,
        mutationId: String = mutationId(),
        readAt: PartialDate? = null,
        // The reader's today for the future-date check; callers working in the profile time zone
        // pass their own so the device-local default cannot reject a valid profile-local day.
        today: java.time.LocalDate = PartialDate.todayLocal(),
    ): ReadingRecord

    suspend fun progressHistory(
        recordId: String,
        order: ProgressHistorySort,
        page: Int,
        limit: Int = ProgressHistoryPageSize,
    ): ProgressHistory

    suspend fun transitionReading(
        recordId: String,
        transition: ReadingTransition,
        mutationId: String = mutationId(),
    ): ReadingRecord

    suspend fun deleteReadingRecord(recordId: String, mutationId: String = mutationId()): Unit

    suspend fun confirmImportedReadingRecord(
        readingRecordId: String,
        mutationId: String = mutationId(),
    ): ReadingRecord
}
