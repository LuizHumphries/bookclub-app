package com.bookclub.app.feature.communitynotes.models

import com.bookclub.app.feature.clubs.services.contract.ClubContractService
import com.bookclub.app.feature.search.services.BookSearchService

data class BookCommunityServices(val notes: BookSearchService, val safety: ClubContractService)
