package com.bookclub.app.feature.clubs.services

import com.bookclub.app.feature.reactions.models.APIPageReaction
import com.bookclub.app.core.product.reactions.PageReactionContentInput
import com.bookclub.app.core.product.reactions.PageReactionService
import com.bookclub.app.core.product.reactions.PageReactionVisibility

suspend fun ClubService.listClubBookReactions(clubID: String, clubBookID: String, pageLimit: Int = 1_000): List<APIPageReaction> =
    PageReactionService(client).listClubBookReactions(clubID, clubBookID, pageLimit)

suspend fun ClubService.listClubBookPageReactions(clubID: String, clubBookID: String, page: Long, pageLimit: Int = 100): List<APIPageReaction> =
    PageReactionService(client).listClubBookPageReactions(clubID, clubBookID, page, pageLimit)

suspend fun ClubService.createClubBookPageReaction(
    clubID: String, clubBookID: String, page: Long, pageEnd: Long? = null,
    content: PageReactionContentInput, visibility: PageReactionVisibility = PageReactionVisibility.Club,
    clubBookIDs: List<String> = emptyList(), mutationID: String,
): APIPageReaction = PageReactionService(client).createClub(
    clubID, clubBookID, page, content, pageEnd, visibility,
    if (visibility == PageReactionVisibility.Club && clubBookIDs.isEmpty()) listOf(clubBookID) else clubBookIDs,
    mutationID,
)

suspend fun ClubService.updateClubBookPageReaction(
    clubID: String, clubBookID: String, page: Long, reactionID: String,
    content: PageReactionContentInput? = null, visibility: PageReactionVisibility? = null,
    clubBookIDs: List<String>? = null, mutationID: String,
): APIPageReaction {
    require(content != null || visibility != null || clubBookIDs != null)
    return PageReactionService(client).updateClub(clubID, clubBookID, page, reactionID, content, visibility, clubBookIDs, mutationID)
}

suspend fun ClubService.deleteClubBookPageReaction(clubID: String, clubBookID: String, page: Long, reactionID: String, mutationID: String) =
    PageReactionService(client).deleteClub(clubID, clubBookID, page, reactionID, mutationID)
