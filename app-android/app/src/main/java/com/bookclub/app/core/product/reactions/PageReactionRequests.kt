package com.bookclub.app.core.product.reactions

data class PageReactionTarget(
    val userBookId: String? = null,
    val clubId: String? = null,
    val clubBookId: String? = null,
) {
    val isOwner: Boolean get() = !userBookId.isNullOrBlank()
    val isClub: Boolean get() = !clubId.isNullOrBlank() && !clubBookId.isNullOrBlank()
    val key: String get() = when {
        isOwner -> "user:$userBookId"
        isClub -> "club:$clubId:$clubBookId"
        else -> "invalid"
    }
}

data class PageReactionCreateRequest(
    val target: PageReactionTarget,
    val bookPage: Int,
    val bookPageEnd: Int? = null,
    val content: PageReactionContentInput,
    val visibility: PageReactionVisibility,
    val clubBookIds: List<String> = emptyList(),
)

data class PageReactionMutationRequest(
    val target: PageReactionTarget,
    /** The immutable start page used in every mutation path, including range rows. */
    val bookPage: Int,
    val reactionId: String,
)

data class PageReactionAudienceUpdateRequest(
    val target: PageReactionTarget,
    val bookPage: Int,
    val reactionId: String,
    val visibility: PageReactionVisibility,
    val clubBookIds: List<String> = emptyList(),
)

/** A viewer Hide action from a Club projection. The owner audience is resolved privately. */
data class PageReactionHideRequest(
    val target: PageReactionTarget,
    val bookPage: Int,
    val reactionId: String,
)

/** Protected media fetch input; [bookPage] remains the immutable range start. */
data class PageReactionMediaRequest(
    val target: PageReactionTarget,
    val bookPage: Int,
    val reactionId: String,
)
