package com.bookclub.app.feature.sharedreading.models

import com.bookclub.app.feature.clubs.models.APIClubBook

internal object SharedReadingPollSelection {
    fun candidates(books: List<APIClubBook>): List<APIClubBook> = books.filter { it.state == "available" }.distinctBy(APIClubBook::id).take(4)
}
