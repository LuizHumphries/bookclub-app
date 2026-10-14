package com.bookclub.app.feature.clubs.state

import com.bookclub.app.app.*
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.coroutines.flow.update
import com.bookclub.app.feature.clubs.state.ClubsHost

/** Writes accepted Club changes into the shared Club projections; injected into every Club controller. */
internal class ClubsProjectionWriter(
    store: SessionStore,
    helpers: SessionHelpers,
    host: ClubsHost,
) : SessionHelpers by helpers, ClubsHost by host {
    private val mutableState = store.mutableState

    internal val clubRemovalGenerations = mutableMapOf<String, Long>()

    internal val clubLoadGenerations = mutableMapOf<String, Long>()

    internal fun updateClubsState(transform: (ClubsUiState) -> ClubsUiState) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(clubs = transform(current.product.clubs))
            )
        }
    }

    internal fun setClubMutation(active: Boolean) {
        updateClubsState {
            it.copy(
                isMutating = active,
                mutationMessage = if (active) null else it.mutationMessage,
                mutationFailed = false,
                mutationErrorCode = null,
            )
        }
    }

    internal fun setClubFailure(error: Throwable?, fallbackKey: String) {
        val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
        updateClubsState {
            it.copy(
                isMutating = false,
                mutationMessage = clubError(error, mutableState.value.language, fallbackKey),
                mutationFailed = true,
                mutationErrorCode = code,
            )
        }
    }

    internal fun upsertClub(clubs: List<Club>, club: Club, front: Boolean = false): List<Club> {
        val rest = clubs.filterNot { it.id == club.id }
        if (front) return listOf(club) + rest
        val originalIndex = clubs.indexOfFirst { it.id == club.id }
        if (originalIndex < 0) return rest + club
        return rest.toMutableList().also { it.add(originalIndex.coerceAtMost(it.size), club) }
    }

    internal fun installClubProjection(club: Club) {
        mutableState.update { current ->
            val snapshot = current.product.clubs.snapshots[club.id]
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(
                        clubs = upsertClub(current.product.library.clubs, club)
                    ),
                    clubs = current.product.clubs.copy(
                        snapshots = if (snapshot == null) current.product.clubs.snapshots else
                            current.product.clubs.snapshots + (club.id to snapshot.copy(club = club)),
                        settingsImageReferences = if (club.isRestricted) {
                            current.product.clubs.settingsImageReferences - club.id
                        } else {
                            current.product.clubs.settingsImageReferences
                        }
                    )
                )
            )
        }
    }

    internal fun removeClubLocally(clubId: String) {
        if (settingsReturnClubId == clubId) settingsReturnClubId = null
        clubRemovalGenerations[clubId] = productLoadGeneration
        clubLoadGenerations[clubId] = (clubLoadGenerations[clubId] ?: 0L) + 1L
        invitationLoadGenerations[clubId] = (invitationLoadGenerations[clubId] ?: 0L) + 1L
        mutableState.update { current ->
            val retainedPath = (current.detailBackStack + listOfNotNull(current.detailRoute))
                .filterNot { it.clubIdOrNull() == clubId }
            val retainedRoute = retainedPath.lastOrNull()
            current.copy(
                detailRoute = retainedRoute,
                detailBackStack = if (retainedRoute == null) emptyList() else retainedPath.dropLast(1),
                product = current.product.copy(
                    library = current.product.library.copy(
                        clubs = current.product.library.clubs.filterNot { it.id == clubId }
                    ),
                    clubs = current.product.clubs.copy(
                        isMutating = false,
                        loadingClubIds = current.product.clubs.loadingClubIds - clubId,
                        detailErrors = current.product.clubs.detailErrors - clubId,
                        snapshots = current.product.clubs.snapshots - clubId,
                        invitationRows = current.product.clubs.invitationRows - clubId,
                        issuedInvitations = current.product.clubs.issuedInvitations - clubId,
                        sharedReadingRounds = current.product.clubs.sharedReadingRounds - clubId,
                        sharedReadingPolls = current.product.clubs.sharedReadingPolls - clubId,
                        sharedReadingLoadingClubIds =
                            current.product.clubs.sharedReadingLoadingClubIds - clubId,
                        sharedReadingErrors = current.product.clubs.sharedReadingErrors - clubId,
                        transferPreviews = current.product.clubs.transferPreviews - clubId,
                        departedClubIds = current.product.clubs.departedClubIds + clubId,
                        settingsDraft = current.product.clubs.settingsDraft?.takeIf { it.clubId != clubId },
                        settingsImageReferences = current.product.clubs.settingsImageReferences - clubId,
                        imageErrors = current.product.clubs.imageErrors - clubId,
                        mutationMessage = null,
                        mutationErrorCode = null,
                    ),
                    sheet = null,
                    sheetBackStack = emptyList(),
                )
            )
        }
    }

    /**
     * Publishes an accepted member action to the shared Club snapshot, so every screen that reads
     * it agrees whether or not a later refresh succeeds. A null [updated] means the member was
     * removed. The roster is retired from any Club load already in flight: that response was
     * requested before this action and would put the old roster back.
     */
    internal fun publishMembershipChange(clubId: String, membershipId: String, updated: ClubMembership?) {
        clubLoadGenerations[clubId] = (clubLoadGenerations[clubId] ?: 0L) + 1L
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    clubs = current.product.clubs.applyingMembershipChange(clubId, membershipId, updated),
                )
            )
        }
    }

    internal fun replaceMembership(clubId: String, membership: ClubMembership) =
        publishMembershipChange(clubId, membership.id, membership)

    internal fun replaceClubBook(
        clubId: String,
        clubBook: ClubBook,
        availableBookDelta: Int = 0,
    ) {
        mutableState.update { current ->
            val snapshot = current.product.clubs.snapshots[clubId] ?: return@update current
            val wasAlreadyPresent = snapshot.books.any { it.id == clubBook.id }
            val books = snapshot.books.map {
                if (it.id == clubBook.id) clubBook else it
            }.let { rows -> if (rows.none { it.id == clubBook.id }) rows + clubBook else rows }
            val bookPolicy = snapshot.bookPolicy?.let { policy ->
                val available = policy.availableClubBooks
                if (available == null || availableBookDelta == 0 || wasAlreadyPresent) {
                    policy
                } else {
                    val nextAvailable = (available + availableBookDelta).coerceAtLeast(0)
                    policy.copy(
                        availableClubBooks = policy.maxAvailableClubBooks
                            ?.let(nextAvailable::coerceAtMost)
                            ?: nextAvailable
                    )
                }
            }
            current.copy(
                product = current.product.copy(
                    clubs = current.product.clubs.copy(
                        snapshots = current.product.clubs.snapshots +
                            (clubId to snapshot.copy(books = books, bookPolicy = bookPolicy))
                    )
                )
            )
        }
    }
}
