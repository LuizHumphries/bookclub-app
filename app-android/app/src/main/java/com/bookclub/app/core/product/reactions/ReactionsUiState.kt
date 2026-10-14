package com.bookclub.app.core.product.reactions

/**
 * The server-owned PageReaction feed is kept beside the legacy annotation projection.  Keeping
 * the two inputs separate until presentation lets a restricted PageReaction fail closed while
 * preserving every legacy annotation row.
 */
data class ReactionsUiState(
    val ownerRows: Map<String, List<APIUserBookPageReaction>> = emptyMap(),
    val firstReactionCelebratedUserBookIds: Set<String> = emptySet(),
    val clubRows: Map<String, List<APIClubBookPageReaction>> = emptyMap(),
    val ownerLoadingIds: Set<String> = emptySet(),
    val clubLoadingKeys: Set<String> = emptySet(),
    val ownerErrors: Map<String, String> = emptyMap(),
    val clubErrors: Map<String, String> = emptyMap(),
    val mutatingKeys: Set<String> = emptySet(),
    val mutationErrors: Map<String, String> = emptyMap(),
    val audienceOptionsLoadedIds: Set<String> = emptySet(),
    val audienceOptionsErrors: Map<String, String> = emptyMap(),
)

internal fun shouldCelebrateFirstReaction(
    hasPersonalBook: Boolean,
    ownerAnnotationsLoaded: Boolean,
    ownerPageReactionsLoaded: Boolean,
    hasExistingReaction: Boolean,
    alreadyCelebrated: Boolean,
): Boolean = hasPersonalBook &&
    ownerAnnotationsLoaded &&
    ownerPageReactionsLoaded &&
    !hasExistingReaction &&
    !alreadyCelebrated
