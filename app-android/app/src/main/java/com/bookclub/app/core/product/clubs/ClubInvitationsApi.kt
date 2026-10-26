package com.bookclub.app.core.product.clubs

import com.bookclub.app.core.product.ProductRepository.Companion.MAX_PAGES
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*

interface ClubInvitationsApi {
    suspend fun createInvitation(clubId: String, mutationId: String): IssuedClubInvitation

    suspend fun listInvitations(clubId: String, pageLimit: Int = MAX_PAGES): List<ClubInvitation>

    suspend fun revokeInvitation(
        clubId: String,
        invitationId: String,
        mutationId: String,
    ): ClubInvitation

    suspend fun acceptInvitation(token: String, mutationId: String): Club
}
