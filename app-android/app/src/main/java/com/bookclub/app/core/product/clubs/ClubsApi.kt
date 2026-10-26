package com.bookclub.app.core.product.clubs

import com.bookclub.app.feature.badges.models.*

import com.bookclub.app.core.product.MembershipMutation
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*

interface ClubsApi {
    suspend fun listClubSummaries(): List<ClubSummary>

    /** Compatibility projection for callers that only need the Club identity. */
    suspend fun listClubs(): List<Club>

    suspend fun getClub(id: String): Club

    suspend fun getClubLeaderboard(
        clubId: String,
        metric: String = "tracked_pages",
    ): ClubLeaderboard

    suspend fun createClub(
        name: String,
        description: String?,
        avatarPreset: String?,
        readingMode: String = "free_choice",
        sharedReadingDurationDays: Int = 30,
        lateJoinPolicy: String = "wait_for_next",
        allowsReadingImport: Boolean = true,
        mutationId: String = mutationId(),
    ): Club

    suspend fun updateClub(
        id: String,
        name: String? = null,
        description: String? = null,
        avatarPreset: String? = null,
        includeDescription: Boolean = false,
        includeAvatarPreset: Boolean = false,
        allowsReadingImport: Boolean? = null,
        readingMode: String? = null,
        sharedReadingDurationDays: Int? = null,
        lateJoinPolicy: String? = null,
        mutationId: String = mutationId(),
    ): Club

    suspend fun deleteClub(id: String, mutationId: String = mutationId()): Unit

    suspend fun closeClub(id: String, mutationId: String): Club

    suspend fun reopenClub(id: String, mutationId: String): Club

    suspend fun leaveClub(id: String, mutationId: String): Unit

    suspend fun listClubMemberships(id: String): ClubMembershipsResponse

    suspend fun changeMembership(
        clubId: String,
        membershipId: String,
        action: MembershipMutation,
        mutationId: String = mutationId(),
    ): ClubMembership

    suspend fun removeMembership(
        clubId: String,
        membershipId: String,
        mutationId: String = mutationId(),
    ): Unit

    suspend fun previewOwnershipTransfer(clubId: String, candidateId: String): OwnershipTransferPreview

    suspend fun transferOwnership(
        clubId: String,
        candidateId: String,
        mutationId: String,
    ): OwnershipTransferResult
}
