package com.bookclub.app.core.product.reactions

import com.bookclub.app.feature.reactions.models.APIPageReaction

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.ProductRepository.Companion.MAX_PAGES
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*

internal class PageReactionsRepository(
    private val client: ApiClient,
) : PageReactionsApi {
    /** PageReaction transport stays typed in one service while the session owns UI projection. */
    private val pageReactionService: PageReactionService by lazy { PageReactionService(client) }

    override suspend fun listUserBookPageReactions(
        userBookId: String,
        pageLimit: Int,
    ): List<APIPageReaction> = pageReactionService.listUserBookReactions(userBookId, pageLimit)

    override suspend fun listClubBookPageReactions(
        clubId: String,
        clubBookId: String,
        pageLimit: Int,
    ): List<APIPageReaction> = pageReactionService.listClubBookReactions(clubId, clubBookId, pageLimit)

    override suspend fun createUserBookPageReaction(
        userBookId: String,
        bookPage: Long,
        bookPageEnd: Long?,
        content: PageReactionContentInput,
        visibility: PageReactionVisibility,
        clubBookIds: List<String>,
        mutationId: String,
    ): APIPageReaction = pageReactionService.createOwner(
        userBookId = userBookId,
        bookPage = bookPage,
        bookPageEnd = bookPageEnd,
        content = content,
        visibility = visibility,
        clubBookIds = clubBookIds,
        clientMutationId = mutationId,
    )

    override suspend fun createClubBookPageReaction(
        clubId: String,
        clubBookId: String,
        bookPage: Long,
        bookPageEnd: Long?,
        content: PageReactionContentInput,
        visibility: PageReactionVisibility,
        clubBookIds: List<String>?,
        mutationId: String,
    ): APIPageReaction = pageReactionService.createClub(
        clubId = clubId,
        clubBookId = clubBookId,
        bookPage = bookPage,
        bookPageEnd = bookPageEnd,
        content = content,
        visibility = visibility,
        clubBookIds = clubBookIds,
        clientMutationId = mutationId,
    )

    override suspend fun updateUserBookPageReactionAudience(
        userBookId: String,
        bookPage: Long,
        reactionId: String,
        visibility: PageReactionVisibility,
        clubBookIds: List<String>,
        mutationId: String,
    ): APIPageReaction = pageReactionService.updateOwner(
        userBookId = userBookId,
        bookPage = bookPage,
        reactionId = reactionId,
        visibility = visibility,
        clubBookIds = clubBookIds,
        clientMutationId = mutationId,
    )

    override suspend fun updateUserBookPageReaction(
        userBookId: String,
        bookPage: Long,
        reactionId: String,
        content: PageReactionContentInput?,
        visibility: PageReactionVisibility?,
        clubBookIds: List<String>?,
        mutationId: String,
    ): APIPageReaction = pageReactionService.updateOwner(
        userBookId = userBookId,
        bookPage = bookPage,
        reactionId = reactionId,
        content = content,
        visibility = visibility,
        clubBookIds = clubBookIds,
        clientMutationId = mutationId,
    )

    override suspend fun updateClubBookPageReactionAudience(
        clubId: String,
        clubBookId: String,
        bookPage: Long,
        reactionId: String,
        visibility: PageReactionVisibility,
        clubBookIds: List<String>,
        mutationId: String,
    ): APIPageReaction = pageReactionService.updateClub(
        clubId = clubId,
        clubBookId = clubBookId,
        bookPage = bookPage,
        reactionId = reactionId,
        visibility = visibility,
        clubBookIds = clubBookIds,
        clientMutationId = mutationId,
    )

    override suspend fun deleteUserBookPageReaction(
        userBookId: String,
        bookPage: Long,
        reactionId: String,
        mutationId: String,
    ): Unit = pageReactionService.deleteOwner(userBookId, bookPage, reactionId, mutationId)

    override suspend fun deleteClubBookPageReaction(
        clubId: String,
        clubBookId: String,
        bookPage: Long,
        reactionId: String,
        mutationId: String,
    ): Unit = pageReactionService.deleteClub(clubId, clubBookId, bookPage, reactionId, mutationId)
}
