package com.bookclub.app.feature.libraryimport.models

import com.bookclub.app.feature.search.models.BookSearchItem
import kotlinx.serialization.Serializable

@Serializable
data class LibraryImportSnapshot(
    val id: String,
    val source: String,
    val status: String,
    val totalRows: Int,
    val processedRows: Int,
    val importedRows: Int,
    val skippedRows: Int,
    val unmatchedRows: Int,
    val failureCode: String? = null,
    val createdAt: String,
    val completedAt: String? = null,
) {
    val isProcessing: Boolean get() = status == "queued" || status == "processing"
}

@Serializable
data class LibraryImportRow(
    val id: String,
    val rowNumber: Int,
    val title: String,
    val author: String? = null,
    val isbn13: String? = null,
    val isbn10: String? = null,
    val rating: Double? = null,
    val shelf: String,
    val reason: String,
)

@Serializable
data class LibraryImportRowsPage(
    val items: List<LibraryImportRow>,
    val page: Int,
    val limit: Int,
    val hasNextPage: Boolean,
)

@Serializable
data class LibraryImportRowAction(
    val action: String,
    val source: String? = null,
    val externalId: String? = null,
) {
    companion object {
        val skip = LibraryImportRowAction(action = "skip")
        fun resolve(item: BookSearchItem) = LibraryImportRowAction(
            action = "resolve",
            source = item.source.rawValue,
            externalId = item.externalId,
        )
    }
}

