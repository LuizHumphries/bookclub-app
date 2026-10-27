package com.bookclub.app.feature.userbook.services

import com.bookclub.app.core.product.reactions.PageReactionContentInput
import com.bookclub.app.core.product.reactions.PageReactionVisibility
import com.bookclub.app.feature.reactions.models.APIPageReaction

internal suspend fun UserBookService.listUserBookReactions(
    userBookId: String,
    pageLimit: Int = 1_000,
): List<APIPageReaction> = reactionRequests.listUserBookReactions(userBookId, pageLimit)

internal suspend fun UserBookService.listUserBookPageReactions(
    userBookId: String,
    page: Long,
    pageLimit: Int = 100,
): List<APIPageReaction> = reactionRequests.listUserBookPageReactions(userBookId, page, pageLimit)

internal suspend fun UserBookService.createUserBookPageReaction(
    userBookId: String,
    page: Long,
    pageEnd: Long? = null,
    content: PageReactionContentInput,
    visibility: PageReactionVisibility,
    clubBookIDs: List<String> = emptyList(),
    mutationID: String,
) = reactionRequests.createUserBookPageReaction(
    userBookId = userBookId,
    bookPage = page,
    content = content,
    visibility = visibility,
    clubBookIds = clubBookIDs,
    bookPageEnd = pageEnd,
    clientMutationId = mutationID,
)

internal suspend fun UserBookService.updateUserBookPageReaction(
    userBookId: String,
    page: Long,
    reactionID: String,
    content: PageReactionContentInput? = null,
    visibility: PageReactionVisibility? = null,
    clubBookIDs: List<String>? = null,
    mutationID: String,
) = reactionRequests.updateOwner(
    userBookId = userBookId,
    bookPage = page,
    reactionId = reactionID,
    content = content,
    visibility = visibility,
    clubBookIds = clubBookIDs,
    clientMutationId = mutationID,
)

internal suspend fun UserBookService.deleteUserBookPageReaction(
    userBookId: String,
    page: Long,
    reactionID: String,
    mutationID: String,
) = reactionRequests.deleteOwner(userBookId, page, reactionID, mutationID)
