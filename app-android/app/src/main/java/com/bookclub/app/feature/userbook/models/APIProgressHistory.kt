package com.bookclub.app.feature.userbook.models

import com.bookclub.app.core.product.PartialDate
import kotlinx.serialization.Serializable

@Serializable
data class APIProgressEntry(
    val id: String,
    val page: Long,
    val recordedAt: String,
    val readAt: String?,
    val readAtPrecision: String,
) {
    val readDate: PartialDate?
        get() = PartialDate.parse(readAt, readAtPrecision)
}

/** The Progress Entries of a Reading Record. The record's own fields are not returned here. */
@Serializable
data class APIProgressHistory(
    val progressEntries: List<APIProgressEntry>,
    val hasMoreProgress: Boolean,
)
