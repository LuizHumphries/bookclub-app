package com.bookclub.app.feature.clubs.services.contract

import com.bookclub.app.feature.clubs.services.ClubReadingSelection

import com.bookclub.app.feature.clubs.invitations.models.APIClubInvitation
import kotlinx.serialization.Serializable

@Serializable data class APISharedReadingRoundsPage(val rounds: List<APISharedReadingRound>, val page: Int, val limit: Int, val hasNextPage: Boolean)
@Serializable data class APISharedReadingPollsPage(val polls: List<APISharedReadingPoll>, val page: Int, val limit: Int, val hasNextPage: Boolean)
@Serializable data class APIClubInvitationsPage(val invitations: List<APIClubInvitation>, val page: Int, val limit: Int, val hasNextPage: Boolean)
@Serializable data class SharedReadingPollCreateRequest(val clubBookIds: List<String>, val clientMutationId: String)
@Serializable data class SharedReadingPollVoteRequest(val clubBookId: String, val clientMutationId: String)
@Serializable data class SharedReadingRoundRequest(val clubBookId: String, val startsAt: String? = null, val durationDays: Int? = null, val clientMutationId: String)
@Serializable data class SharedReadingRoundPatchRequest(val clubBookId: String? = null, val startsAt: String? = null, val durationDays: Int? = null, val clientMutationId: String)
@Serializable data class SharedReadingExtendRequest(val days: Int, val clientMutationId: String)
enum class SharedReadingRoundAction(val rawValue: String) { Start("start"), Finalize("finalize") }
@Serializable data class PendingClubReadingSelectionRequest(val selection: String, val readingRecordId: String? = null, val clientMutationId: String)
