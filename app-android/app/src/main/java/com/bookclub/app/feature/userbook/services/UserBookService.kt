package com.bookclub.app.feature.userbook.services

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.ProductPaging
import com.bookclub.app.core.product.reactions.PageReactionService
import com.bookclub.app.core.product.userbook.UserBookAnnotationsApi
import com.bookclub.app.core.product.userbook.UserBookAnnotationsRepository
import com.bookclub.app.core.product.userbook.UserBookApi
import com.bookclub.app.core.product.userbook.UserBookRepository

/** Personal-book service boundary and Android request-adapter composition. */
internal class UserBookService(
    client: ApiClient,
    private val prepareReadingTimeZone: suspend () -> Unit = {},
) {
    private val paging = ProductPaging(client)
    internal val libraryRequests: UserBookApi = UserBookRepository(client, paging)
    internal val annotationRequests: UserBookAnnotationsApi =
        UserBookAnnotationsRepository(client, paging)
    internal val reactionRequests = PageReactionService(client)

    suspend fun prepareForReadingProgress() = prepareReadingTimeZone()
}
