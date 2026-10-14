package com.bookclub.app.core.product.reactions

import com.bookclub.app.core.network.ApiBinaryResponse
import com.bookclub.app.core.product.ProductRepository.Companion.MAX_PAGES
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*

interface PageReactionsApi {
    suspend fun listUserBookPageReactions(
        userBookId: String,
        pageLimit: Int = MAX_PAGES,
    ): List<APIUserBookPageReaction>

    suspend fun listClubBookPageReactions(
        clubId: String,
        clubBookId: String,
        pageLimit: Int = MAX_PAGES,
    ): List<APIClubBookPageReaction>

    suspend fun getUserBookPageReactionMedia(
        userBookId: String,
        bookPage: Int,
        reactionId: String,
    ): ApiBinaryResponse

    suspend fun getClubBookPageReactionMedia(
        clubId: String,
        clubBookId: String,
        bookPage: Int,
        reactionId: String,
    ): ApiBinaryResponse

    suspend fun createUserBookPageReaction(
        userBookId: String,
        bookPage: Int,
        bookPageEnd: Int? = null,
        content: PageReactionContentInput,
        visibility: PageReactionVisibility,
        clubBookIds: List<String> = emptyList(),
        mutationId: String,
    ): APIUserBookPageReaction

    suspend fun createClubBookPageReaction(
        clubId: String,
        clubBookId: String,
        bookPage: Int,
        bookPageEnd: Int? = null,
        content: PageReactionContentInput,
        visibility: PageReactionVisibility = PageReactionVisibility.Club,
        clubBookIds: List<String>? = null,
        mutationId: String,
    ): APIClubBookPageReaction

    suspend fun updateUserBookPageReactionAudience(
        userBookId: String,
        bookPage: Int,
        reactionId: String,
        visibility: PageReactionVisibility,
        clubBookIds: List<String> = emptyList(),
        mutationId: String,
    ): APIUserBookPageReaction

    suspend fun updateClubBookPageReactionAudience(
        clubId: String,
        clubBookId: String,
        bookPage: Int,
        reactionId: String,
        visibility: PageReactionVisibility,
        clubBookIds: List<String> = emptyList(),
        mutationId: String,
    ): APIClubBookPageReaction

    suspend fun deleteUserBookPageReaction(
        userBookId: String,
        bookPage: Int,
        reactionId: String,
        mutationId: String,
    ): Unit

    suspend fun deleteClubBookPageReaction(
        clubId: String,
        clubBookId: String,
        bookPage: Int,
        reactionId: String,
        mutationId: String,
    ): Unit
}
