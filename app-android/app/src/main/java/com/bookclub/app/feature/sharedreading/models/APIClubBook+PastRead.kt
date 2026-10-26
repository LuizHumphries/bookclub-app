package com.bookclub.app.feature.sharedreading.models

import com.bookclub.app.feature.clubs.models.APIClubBook

internal fun APIClubBook.asPastRead(timestamp: String?): APIClubBook = copy(
    state = "past_read", archivedAt = null, pastReadAt = timestamp, readOn = null, pastReadMembers = emptyList(),
    shelfGraceEndsAt = null, updatedAt = timestamp ?: updatedAt,
)
