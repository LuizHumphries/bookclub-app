package com.bookclub.app.app

import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.clubs.PastReadImportDraft

internal fun badgeSeenIntent(id: String): MutationIntent =
    MutationIntent.safe("badge.seen", id)

internal fun pastReadCreateIntent(
    clubId: String,
    source: String,
    externalId: String,
    draft: PastReadImportDraft,
): MutationIntent = MutationIntent.safe(
    operation = "club.book.pastRead",
    target = clubId,
    payload = listOf(
        source,
        externalId,
        draft.memberCompletionSelection,
        draft.notReadMembershipIds.distinct().sorted().joinToString(","),
        draft.readOn?.let { "${it.wireValue}:${it.precision.wireValue}" }.orEmpty(),
        draft.rereadMembershipIds.distinct().sorted().joinToString(","),
    ).joinToString("|"),
)

internal fun pastReadReviewIntent(clubId: String, clubBookId: String, outcome: String): MutationIntent =
    MutationIntent.safe("club.pastReadReview.resolve", pastReadReviewKey(clubId, clubBookId), outcome)

internal fun confirmPastReadImportIntent(clubId: String, readingRecordId: String): MutationIntent =
    MutationIntent.safe("club.pastReadReview.confirmImport", pastReadReviewKey(clubId, readingRecordId))

internal fun pastReadReviewKey(clubId: String, itemId: String): String = "$clubId:$itemId"

internal fun AppRoute.clubIdOrNull(): String? = when (this) {
    is AppRoute.Club -> clubId
    is AppRoute.SharedReading -> clubId
    is AppRoute.ClubBook -> clubId
    is AppRoute.ClubMembers -> clubId
    is AppRoute.ClubInvitations -> clubId
    is AppRoute.ClubOwnershipTransfer -> clubId
    is AppRoute.Reactions -> route.clubId
    else -> null
}

internal fun BookclubUiState.isShowingUserBook(userBookId: String): Boolean = when (val route = detailRoute) {
    is AppRoute.PersonalBook -> route.userBookId == userBookId
    is AppRoute.Reactions -> route.route.userBookId == userBookId
    is AppRoute.BookDetails -> route.userBookId == userBookId
    else -> false
}

internal sealed interface ClubBookSearchRequestDecision {
    data object Start : ClubBookSearchRequestDecision
    data object InFlight : ClubBookSearchRequestDecision
    data class Cached(val items: List<BookSearchItem>) : ClubBookSearchRequestDecision
}

/**
 * Community ratings change whenever any reader rates, so a cached answer is only
 * reusable briefly; after that the term is searched again.
 */
internal class ClubBookSearchRequestGate(
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val lifetimeMillis: Long = CACHE_LIFETIME_MILLIS,
) {
    private class CachedResults(val items: List<BookSearchItem>, val storedAtMillis: Long)

    private val cache = mutableMapOf<String, CachedResults>()
    private var inFlightQuery: String? = null

    fun begin(query: String): ClubBookSearchRequestDecision {
        if (inFlightQuery == query) return ClubBookSearchRequestDecision.InFlight

        val cached = cache[query]
        if (cached != null) {
            if (nowMillis() - cached.storedAtMillis < lifetimeMillis) {
                inFlightQuery = null
                return ClubBookSearchRequestDecision.Cached(cached.items)
            }
            cache.remove(query)
        }

        inFlightQuery = query
        return ClubBookSearchRequestDecision.Start
    }

    fun complete(query: String, items: List<BookSearchItem>): Boolean {
        if (inFlightQuery != query) return false
        cache[query] = CachedResults(items, nowMillis())
        inFlightQuery = null
        return true
    }

    fun fail(query: String): Boolean {
        if (inFlightQuery != query) return false
        inFlightQuery = null
        return true
    }

    fun cancel() {
        inFlightQuery = null
    }

    companion object {
        const val CACHE_LIFETIME_MILLIS = 60_000L
    }
}

internal fun ClubsUiState.resetBookPicker(): ClubsUiState = copy(
    bookPickerTerm = "",
    bookPickerResults = emptyList(),
    bookPickerIsSearching = false,
    bookPickerHasSearched = false,
    bookPickerAddingId = null,
    bookPickerError = null,
)

internal fun Club.toSettingsDraft(): ClubSettingsDraft = ClubSettingsDraft(
    clubId = id,
    name = visibleName.orEmpty(),
    description = visibleDescription.orEmpty(),
    nameWasEdited = false,
    descriptionWasEdited = false,
    avatarPreset = visibleAvatarPreset,
    avatarPresetWasEdited = false,
    allowsReadingImport = allowsReadingImport,
    readingMode = readingMode,
    sharedReadingDurationDays = sharedReadingDurationDays,
    lateJoinPolicy = lateJoinPolicy,
)

internal fun SearchUiState.item(withID: String): BookSearchItem? =
    results.firstOrNull { it.id == withID }
        ?: authorBooks.results.firstOrNull { it.id == withID }

/** Maps stable Club API codes to product copy keys; unrelated failures stay generic. */
internal fun clubErrorKey(error: Throwable?, fallbackKey: String): String {
    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
        ?.code
        ?.rawValue
    return when (code) {
        "CLUB_CAPACITY_REACHED" -> "clubEnterFailed"
        "USER_CLUB_LIMIT_REACHED" -> "clubLimitReachedNotice"
        "INVITATION_ALREADY_ACCEPTED" -> "clubInvitationAlreadyAcceptedNotice"
        "INVITATION_EXPIRED" -> "clubInvitationExpiredNotice"
        "INVITATION_REVOKED" -> "clubInvitationAlreadyRevokedNotice"
        "CLUB_CLOSED" -> "clubClosedNotice"
        "CLUB_BOOK_LIMIT_REACHED" -> "clubBookCapacity"
        "CLUB_BOOK_IN_USE" -> "clubBookInUseBody"
        "MEMBERSHIP_NOT_FOUND", "MEMBERSHIP_NOT_ACTIVE" -> "clubMemberActionFailed"
        "FORBIDDEN" -> "clubLifecycleAccessChanged"
        else -> fallbackKey
    }
}

internal fun isUserClubLimitReached(error: Throwable?): Boolean {
    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
        ?.code
        ?.rawValue
    return code == "USER_CLUB_LIMIT_REACHED"
}

internal fun clubBookAddErrorKey(error: Throwable): String {
    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
        ?.code
        ?.rawValue
    return if (code == "CLUB_BOOK_LIMIT_REACHED") "clubBookFull" else "clubBookAddFailed"
}

/** Uses localized code copy for a round transition; server text stays diagnostic. */
internal fun sharedReadingUpdateErrorMessage(
    error: Throwable,
    language: ProductLanguage,
    copy: ProductCopy,
    fallback: String,
): String {
    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
        ?.code
        ?.rawValue
    return copy.apiErrorMessage(code, language, fallback)
}
