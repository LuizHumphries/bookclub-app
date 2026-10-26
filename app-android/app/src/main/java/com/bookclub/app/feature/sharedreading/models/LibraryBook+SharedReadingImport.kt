package com.bookclub.app.feature.sharedreading.models

import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.ReadingStatus
import java.time.Instant

internal val LibraryBook.sharedReadingImportRecords: List<APIReadingRecord>
    get() = (listOfNotNull(record) + history)
        .filter { it.status in setOf(ReadingStatus.reading, ReadingStatus.paused, ReadingStatus.completed) }
        .distinctBy(APIReadingRecord::id)
        .sortedByDescending { runCatching { Instant.parse(it.updatedAt) }.getOrDefault(Instant.MIN) }
