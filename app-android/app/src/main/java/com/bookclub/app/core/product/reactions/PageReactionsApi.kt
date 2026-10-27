package com.bookclub.app.core.product.reactions

import com.bookclub.app.feature.reactions.models.APIPageReaction

import com.bookclub.app.core.product.ProductRepository.Companion.MAX_PAGES
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*

interface PageReactionsApi {
    suspend fun listUserBookPageReactions(
        userBookId: String,
        pageLimit: Int = MAX_PAGES,
    ): List<APIPageReaction>

    suspend fun listClubBookPageReactions(
        clubId: String,
        clubBookId: String,
        pageLimit: Int = MAX_PAGES,
    ): List<APIPageReaction>

    suspend fun createUserBookPageReaction(
        userBookId: String,
        bookPage: Long,
        bookPageEnd: Long? = null,
        content: PageReactionContentInput,
        visibility: PageReactionVisibility,
        clubBookIds: List<String> = emptyList(),
        mutationId: String,
    ): APIPageReaction

    suspend fun createClubBookPageReaction(
        clubId: String,
        clubBookId: String,
        bookPage: Long,
        bookPageEnd: Long? = null,
        content: PageReactionContentInput,
        visibility: PageReactionVisibility = PageReactionVisibility.Club,
        clubBookIds: List<String>? = null,
        mutationId: String,
    ): APIPageReaction

    suspend fun updateUserBookPageReactionAudience(
        userBookId: String,
        bookPage: Long,
        reactionId: String,
        visibility: PageReactionVisibility,
        clubBookIds: List<String> = emptyList(),
        mutationId: String,
    ): APIPageReaction

    suspend fun updateUserBookPageReaction(
        userBookId: String,
        bookPage: Long,
        reactionId: String,
        content: PageReactionContentInput? = null,
        visibility: PageReactionVisibility? = null,
        clubBookIds: List<String>? = null,
        mutationId: String,
    ): APIPageReaction

    suspend fun updateClubBookPageReactionAudience(
        clubId: String,
        clubBookId: String,
        bookPage: Long,
        reactionId: String,
        visibility: PageReactionVisibility,
        clubBookIds: List<String> = emptyList(),
        mutationId: String,
    ): APIPageReaction

    suspend fun deleteUserBookPageReaction(
        userBookId: String,
        bookPage: Long,
        reactionId: String,
        mutationId: String,
    ): Unit

    suspend fun deleteClubBookPageReaction(
        clubId: String,
        clubBookId: String,
        bookPage: Long,
        reactionId: String,
        mutationId: String,
    ): Unit
}
