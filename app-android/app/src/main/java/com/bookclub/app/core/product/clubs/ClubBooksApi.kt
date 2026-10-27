package com.bookclub.app.core.product.clubs

import com.bookclub.app.feature.badges.models.*

import com.bookclub.app.core.product.ClubBookMutation
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.ProductRepository.Companion.MAX_PAGES
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*

interface ClubBooksApi {
    suspend fun listPastReadReviews(
        clubId: String,
        pageLimit: Int = MAX_PAGES,
    ): List<PastReadReview>

    suspend fun listClubBooks(id: String, pageLimit: Int = MAX_PAGES): ClubBooksResponse

    suspend fun createClubBook(
        clubId: String,
        source: String,
        externalId: String,
        mutationId: String = mutationId(),
    ): ClubBook

    suspend fun createPastReadClubBook(
        clubId: String,
        source: String,
        externalId: String,
        mutationId: String = mutationId(),
        memberCompletionSelection: String = "all_read",
        notReadMembershipIds: List<String> = emptyList(),
        readOn: PartialDate? = null,
        rereadMembershipIds: List<String> = emptyList(),
    ): ClubBook

    suspend fun resolvePastReadReview(
        clubId: String,
        clubBookId: String,
        outcome: String,
        mutationId: String = mutationId(),
    ): PastReadReview

    suspend fun finishClubBook(
        clubId: String,
        clubBookId: String,
        mutationId: String = mutationId(),
    ): ClubBook

    suspend fun extendClubBookGrace(
        clubId: String,
        clubBookId: String,
        mutationId: String = mutationId(),
    ): ClubBook

    suspend fun mutateClubBook(
        clubId: String,
        clubBookId: String,
        mutation: ClubBookMutation,
        mutationId: String,
    ): ClubBook

    suspend fun deleteClubBook(clubId: String, clubBookId: String, mutationId: String): Unit

    suspend fun sharedClubBook(
        clubId: String,
        clubBookId: String,
    ): List<SharedClubBookEntry>

    suspend fun listClubBookAnnotations(
        clubId: String,
        clubBookId: String,
        pageLimit: Int = MAX_PAGES,
    ): List<SharedClubBookAnnotation>
}
