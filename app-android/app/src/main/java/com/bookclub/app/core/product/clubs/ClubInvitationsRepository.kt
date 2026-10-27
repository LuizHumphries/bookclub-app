package com.bookclub.app.core.product.clubs

import com.bookclub.app.feature.badges.models.*

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.core.product.ProductPaginationException
import com.bookclub.app.core.product.ProductPaging
import com.bookclub.app.core.product.ProductRepository.Companion.MAX_PAGES
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.mutationBody
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*

internal class ClubInvitationsRepository(
    private val client: ApiClient,
    private val paging: ProductPaging,
) : ClubInvitationsApi {
    override suspend fun createInvitation(clubId: String, mutationId: String): IssuedClubInvitation =
        client.executeDecoded(
            OperationId.CREATE_CLUB_INVITATION,
            pathParameters = mapOf("clubId" to clubId),
            jsonBody = mutationBody(mutationId),
        )

    override suspend fun listInvitations(clubId: String, pageLimit: Int): List<ClubInvitation> {
        require(pageLimit > 0) { "pageLimit must be positive" }
        val maximumPages = pageLimit.coerceAtMost(MAX_PAGES)
        val invitations = mutableListOf<ClubInvitation>()
        val seenItemIdentities = mutableSetOf<String>()
        var page = 1
        var response: ClubInvitationsResponse
        do {
            response = client.executeDecoded(
                OperationId.LIST_CLUB_INVITATIONS,
                pathParameters = mapOf("clubId" to clubId),
                queryParameters = listOf("page" to page.toString(), "limit" to "100"),
            )
            if (response.page != page) {
                throw ProductPaginationException("listClubInvitations returned page ${response.page}; expected $page")
            }
            paging.validatePageProgress(
                "listClubInvitations",
                page,
                response.invitations,
                seenItemIdentities,
                ClubInvitation::id,
            )
            invitations += response.invitations
            if (response.hasNextPage && response.invitations.isEmpty()) {
                throw ProductPaginationException("listClubInvitations returned an empty page with hasNextPage=true")
            }
            if (response.hasNextPage && page == maximumPages) {
                throw ProductPaginationException("listClubInvitations exceeded the $MAX_PAGES page safety limit")
            }
            page += 1
        } while (response.hasNextPage && page <= maximumPages)
        return invitations
    }

    override suspend fun revokeInvitation(
        clubId: String,
        invitationId: String,
        mutationId: String,
    ): ClubInvitation = client.executeDecoded(
        OperationId.REVOKE_CLUB_INVITATION,
        pathParameters = mapOf("clubId" to clubId, "invitationId" to invitationId),
        jsonBody = mutationBody(mutationId),
    )

    override suspend fun acceptInvitation(token: String, mutationId: String): Club = client.executeDecoded(
        OperationId.ACCEPT_CLUB_INVITATION,
        pathParameters = mapOf("token" to token),
        jsonBody = mutationBody(mutationId),
    )
}
