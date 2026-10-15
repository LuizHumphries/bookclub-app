package com.bookclub.app.feature.sharedreading.models

import com.bookclub.app.core.product.clubs.ClubBook

internal fun sharedReadingPollCandidates(books: List<ClubBook>): List<ClubBook> =
    books.filter { it.state == "available" }.distinctBy(ClubBook::id).take(4)
