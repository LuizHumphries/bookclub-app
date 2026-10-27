package com.bookclub.app.feature.search.models

import kotlinx.serialization.Serializable

@Serializable
data class BookSearchPage(val items: List<BookSearchItem>, val page: Int, val hasNextPage: Boolean)
