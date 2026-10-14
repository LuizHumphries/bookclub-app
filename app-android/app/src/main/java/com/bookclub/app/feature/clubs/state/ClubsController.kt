package com.bookclub.app.feature.clubs.state

import com.bookclub.app.app.*
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.bookclub.app.feature.clubs.state.ClubsHost
import com.bookclub.app.feature.clubs.state.ClubsProjectionWriter

internal class ClubsController(
    store: SessionStore,
    private val productRepository: ProductRepository,
    private val projection: ClubsProjectionWriter,
    helpers: SessionHelpers,
    host: ClubsHost,
) : SessionHelpers by helpers, ClubsHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration

    fun loadClub(clubId: String, force: Boolean = false) {
        val clubsState = mutableState.value.product.clubs
        if (clubId in clubsState.departedClubIds) return
        if (!force && (clubsState.snapshots.containsKey(clubId) || clubId in clubsState.loadingClubIds)) return
        val generation = (projection.clubLoadGenerations[clubId] ?: 0L) + 1L
        projection.clubLoadGenerations[clubId] = generation
        val capturedSessionGeneration = sessionGeneration
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    clubs = current.product.clubs.copy(
                        loadingClubIds = current.product.clubs.loadingClubIds + clubId,
                    )
                )
            )
        }
        viewModelScope.launch {
            sessionRunCatching { productRepository.getClubSnapshot(clubId) }
                .onSuccess { snapshot ->
                    mutableState.update { current ->
                        if (capturedSessionGeneration != sessionGeneration ||
                            projection.clubLoadGenerations[clubId] != generation ||
                            clubId in current.product.clubs.departedClubIds
                        ) return@update current
                        val previousClub = current.product.clubs.snapshots[clubId]?.club
                        val isNewlyRestricted = snapshot.club.isRestricted &&
                            previousClub?.isRestricted != true
                        val settingsDraft = current.product.clubs.settingsDraft
                        val nextSettingsDraft = if (isNewlyRestricted && settingsDraft?.clubId == clubId) {
                            settingsDraft.copy(
                                name = "",
                                description = "",
                                nameWasEdited = false,
                                descriptionWasEdited = false,
                            )
                        } else {
                            settingsDraft
                        }
                        current.copy(
                            product = current.product.copy(
                                library = current.product.library.copy(
                                    clubs = projection.upsertClub(current.product.library.clubs, snapshot.club)
                                ),
                                clubs = current.product.clubs.copy(
                                    snapshots = current.product.clubs.snapshots + (clubId to snapshot),
                                    loadingClubIds = current.product.clubs.loadingClubIds - clubId,
                                    detailErrors = current.product.clubs.detailErrors - clubId,
                                    acceptedMutationRefreshClubIds =
                                        current.product.clubs.acceptedMutationRefreshClubIds - clubId,
                                    settingsImageReferences = if (snapshot.club.isRestricted) {
                                        current.product.clubs.settingsImageReferences - clubId
                                    } else {
                                        current.product.clubs.settingsImageReferences
                                    },
                                    settingsDraft = nextSettingsDraft,
                                )
                            )
                        )
                    }
                    if (capturedSessionGeneration == sessionGeneration &&
                        projection.clubLoadGenerations[clubId] == generation
                    ) {
                        loadPastReadReviews(clubId)
                    }
                }
                .onFailure { error ->
                    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
                        ?.code
                        ?.rawValue
                    mutableState.update { current ->
                        if (capturedSessionGeneration != sessionGeneration ||
                            projection.clubLoadGenerations[clubId] != generation
                        ) return@update current
                        if (code == "NOT_FOUND") return@update current
                        current.copy(
                            product = current.product.copy(
                                clubs = current.product.clubs.copy(
                                    loadingClubIds = current.product.clubs.loadingClubIds - clubId,
                                    detailErrors = current.product.clubs.detailErrors +
                                        (clubId to clubError(error, current.language, "clubLoadFailed")),
                                )
                            )
                        )
                    }
                    if (capturedSessionGeneration == sessionGeneration &&
                        projection.clubLoadGenerations[clubId] == generation &&
                        code == "NOT_FOUND"
                    ) {
                        projection.removeClubLocally(clubId)
                    }
                }
        }
    }

    fun loadPastReadReviews(clubId: String, force: Boolean = false) {
        val clubs = mutableState.value.product.clubs
        if (clubId in clubs.departedClubIds) return
        val currentState = clubs.pastReadReviewStates[clubId] ?: PastReadReviewsLoadState.Idle
        if (!force && (currentState == PastReadReviewsLoadState.Loaded ||
                currentState == PastReadReviewsLoadState.Loading ||
                currentState == PastReadReviewsLoadState.Refreshing)
        ) return
        val generation = (pastReadReviewLoadGenerations[clubId] ?: 0L) + 1L
        pastReadReviewLoadGenerations[clubId] = generation
        val capturedSessionGeneration = sessionGeneration
        val hasExistingReviews = clubs.pastReadReviews[clubId].orEmpty().isNotEmpty()
        projection.updateClubsState { state ->
            state.copy(
                pastReadReviewStates = state.pastReadReviewStates + (
                    clubId to if (hasExistingReviews) {
                        PastReadReviewsLoadState.Refreshing
                    } else {
                        PastReadReviewsLoadState.Loading
                    }
                ),
            )
        }
        viewModelScope.launch {
            sessionRunCatching { productRepository.listPastReadReviews(clubId) }
                .onSuccess { reviews ->
                    projection.updateClubsState { state ->
                        if (capturedSessionGeneration != sessionGeneration ||
                            pastReadReviewLoadGenerations[clubId] != generation ||
                            clubId in state.departedClubIds
                        ) state else state.copy(
                            pastReadReviews = state.pastReadReviews + (clubId to reviews),
                            pastReadReviewStates = state.pastReadReviewStates +
                                (clubId to PastReadReviewsLoadState.Loaded),
                            pastReadReviewErrors = state.pastReadReviewErrors - clubId,
                        )
                    }
                }
                .onFailure { error ->
                    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
                        ?.code
                        ?.rawValue
                    if (code == "NOT_FOUND") {
                        if (capturedSessionGeneration == sessionGeneration &&
                            pastReadReviewLoadGenerations[clubId] == generation
                        ) {
                            projection.removeClubLocally(clubId)
                        }
                        return@onFailure
                    }
                    projection.updateClubsState { state ->
                        if (capturedSessionGeneration != sessionGeneration ||
                            pastReadReviewLoadGenerations[clubId] != generation ||
                            clubId in state.departedClubIds
                        ) state else state.copy(
                            pastReadReviewStates = state.pastReadReviewStates +
                                (clubId to PastReadReviewsLoadState.Failed),
                            pastReadReviewErrors = state.pastReadReviewErrors + (
                                clubId to clubError(error, mutableState.value.language, "clubLoadFailed")
                            ),
                        )
                    }
                }
        }
    }

    fun loadSharedClubBook(clubId: String, clubBookId: String, force: Boolean = false) {
        val key = "$clubId:$clubBookId"
        if (!force && key in mutableState.value.product.clubs.sharedLoadingKeys) return
        val generation = (sharedClubBookLoadGenerations[key] ?: 0L) + 1L
        sharedClubBookLoadGenerations[key] = generation
        val capturedSessionGeneration = sessionGeneration
        if (force) sharedClubBookJobs[key]?.cancel()
        projection.updateClubsState {
            it.copy(
                sharedLoadingKeys = it.sharedLoadingKeys + key,
                sharedErrors = it.sharedErrors - key,
            )
        }
        val job = viewModelScope.launch {
            sessionRunCatching {
                productRepository.sharedClubBook(clubId, clubBookId)
            }
                .onSuccess { rows ->
                    projection.updateClubsState {
                        if (capturedSessionGeneration != sessionGeneration ||
                            sharedClubBookLoadGenerations[key] != generation
                        ) it else it.copy(
                            sharedEntries = it.sharedEntries + (key to rows),
                            sharedLoadingKeys = it.sharedLoadingKeys - key,
                        )
                    }
                }
                .onFailure { error ->
                    projection.updateClubsState {
                        if (capturedSessionGeneration != sessionGeneration ||
                            sharedClubBookLoadGenerations[key] != generation
                        ) it else it.copy(
                            sharedLoadingKeys = it.sharedLoadingKeys - key,
                            sharedErrors = it.sharedErrors +
                                (key to clubError(error, mutableState.value.language, "clubLoadFailed")),
                        )
                    }
                }
        }
        sharedClubBookJobs[key] = job
        job.invokeOnCompletion {
            if (sharedClubBookJobs[key] === job) sharedClubBookJobs.remove(key)
        }
    }

    internal val pastReadReviewLoadGenerations = mutableMapOf<String, Long>()

    internal val sharedClubBookLoadGenerations = mutableMapOf<String, Long>()

    internal val sharedClubBookJobs = mutableMapOf<String, Job>()

    /**
     * Personal book responses update the shelf immediately. The same accepted response must
     * then converge any Club surface that is already carrying this book, including the
     * shared-reading round projection. Each loader keeps its own generation fence, so a
     * failed follow-up GET cannot undo the confirmed local mutation.
     */
    internal fun refreshClubProjectionsAfterLibraryMutation(userBookId: String) {
        val current = mutableState.value
        val entry = current.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        val matches: (CatalogBook) -> Boolean = { book ->
            (book.source == entry.book.source && book.id == entry.book.id) ||
                (book.source == entry.book.source &&
                    !book.externalId.isNullOrBlank() &&
                    book.externalId == entry.book.externalId)
        }
        val snapshotClubIds = current.product.clubs.snapshots
            .filterValues { snapshot -> snapshot.books.any { matches(it.book) } }
            .keys
        val summaryClubIds = current.product.clubs.summaries
            .filterValues { summary ->
                summary.bookConnections.any { connection ->
                    connection.bookId == entry.book.id ||
                        (!connection.externalId.isNullOrBlank() &&
                            connection.externalId == entry.book.externalId)
                }
            }
            .keys
        val clubIds = snapshotClubIds + summaryClubIds
        val sharedBookKeys = current.product.clubs.sharedEntries.keys.filter { key ->
            val separator = key.indexOf(':')
            separator > 0 && key.substring(0, separator) in clubIds
        }
        clubIds.forEach { clubId ->
            loadClub(clubId, force = true)
            if (current.product.clubs.snapshots[clubId]?.club?.readingMode == "shared_reading") {
                loadSharedReadingRounds(clubId, force = true)
            }
        }
        sharedBookKeys.forEach { key ->
            val separator = key.indexOf(':')
            if (separator > 0 && separator < key.lastIndex) {
                loadSharedClubBook(
                    clubId = key.substring(0, separator),
                    clubBookId = key.substring(separator + 1),
                    force = true,
                )
            }
        }
        // Supersede every in-flight product load after an accepted response. A stale
        // load may not replace the confirmed personal projection just because it did not
        // happen to include a Club connection in its pre-mutation snapshot.
        loadProduct(force = true)
    }
}
