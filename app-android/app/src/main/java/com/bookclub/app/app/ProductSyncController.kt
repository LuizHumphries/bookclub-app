package com.bookclub.app.app

import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

internal class ProductSyncController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
    host: ProductSyncHost,
) : ProductSyncHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration

    internal fun requestMutationReconciliation(intent: MutationIntent) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    mutationReconciliation = MutationReconciliationState(
                        operation = intent.operation,
                        target = intent.target,
                        payload = intent.payload,
                    )
                )
            )
        }
    }

    /** Refreshes every authenticated product domain before retiring expired attempts. */
    fun reconcileExpiredMutation() {
        val requested = mutableState.value.product.mutationReconciliation ?: return
        val capturedSessionGeneration = sessionGeneration
        val capturedAccountId = (mutableState.value.session as? SessionState.Authenticated)?.user?.id
        mutableState.update { current ->
            current.copy(product = current.product.copy(mutationReconciliation = null))
        }
        viewModelScope.launch {
            loadProduct(force = true)
            val requestedProductLoadGeneration = productLoadGeneration
            productLoadJob?.join()
            val current = mutableState.value
            fun sessionStillMatches(): Boolean {
                val session = mutableState.value.session as? SessionState.Authenticated
                return session != null &&
                    sessionGeneration == capturedSessionGeneration &&
                    session.user.id == capturedAccountId
            }
            val sessionStillMatches = sessionStillMatches()
            val refreshStillCurrent = productLoadGeneration == requestedProductLoadGeneration &&
                !current.product.library.isLoading &&
                !current.product.clubs.isLoadingList
            val refreshSucceeded = sessionStillMatches && refreshStillCurrent &&
                !current.product.library.libraryLoadFailed &&
                !current.product.library.clubsLoadFailed
            // A sign-out or account switch during the refresh owns the new session's UI.
            // The old request must finish silently instead of reopening its alert there.
            if (!sessionStillMatches) return@launch
            val affectedDomainSucceeded = refreshSucceeded &&
                refreshExpiredMutationDomain(requested, ::sessionStillMatches)
            if (!sessionStillMatches()) return@launch
            if (affectedDomainSucceeded) {
                if (requested.operation == "reading.correction.delete" ||
                    requested.operation == "reading.correction.create"
                ) {
                    markAbsentCorrectionDeletions()
                }
                mutationIntents.retireExpired(
                    MutationIntent.safe(
                        operation = requested.operation,
                        target = requested.target,
                        payload = requested.payload,
                    )
                )
            } else if (sessionStillMatches()) {
                requestMutationReconciliation(
                    MutationIntent.safe(requested.operation, requested.target, requested.payload)
                )
            }
        }
    }

    private suspend fun refreshExpiredMutationDomain(
        intent: MutationReconciliationState,
        sessionStillMatches: () -> Boolean,
    ): Boolean {
        val operation = intent.operation
        val clubOperation = operation.startsWith("club.") || operation.startsWith("shared-reading.") ||
            operation.startsWith("invitation.")
        if (!clubOperation) return true
        val clubId = intent.target.substringBefore('/').takeIf(String::isNotBlank) ?: return false
        return runCatching {
            val snapshot = try {
                productRepository.getClubSnapshot(clubId)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if ((operation == "club.leave" || operation == "club.delete") &&
                    isMissingClubSnapshot(error)
                ) {
                    if (!sessionStillMatches()) return@runCatching false
                    removeClubLocally(clubId)
                    return@runCatching true
                }
                throw error
            }
            if (!sessionStillMatches()) return@runCatching false
            mutableState.update { current ->
                current.copy(
                    product = current.product.copy(
                        library = current.product.library.copy(
                            clubs = current.product.library.clubs
                                .filterNot { it.id == clubId } + snapshot.club
                        ),
                        clubs = current.product.clubs.copy(
                            snapshots = current.product.clubs.snapshots + (clubId to snapshot),
                        ),
                    )
                )
            }
            if (!sessionStillMatches()) return@runCatching false
            if (operation.startsWith("shared-reading.")) {
                val rounds = productRepository.listSharedReadingRounds(clubId)
                val polls = productRepository.listSharedReadingPolls(clubId)
                if (!sessionStillMatches()) return@runCatching false
                mutableState.update { current ->
                    current.copy(
                        product = current.product.copy(
                            clubs = current.product.clubs.copy(
                                sharedReadingRounds = current.product.clubs.sharedReadingRounds + (clubId to rounds),
                                sharedReadingPolls = current.product.clubs.sharedReadingPolls + (clubId to polls),
                            )
                        )
                    )
                }
            }
            if (operation.startsWith("invitation.")) {
                val invitations = productRepository.listInvitations(clubId)
                if (!sessionStillMatches()) return@runCatching false
                mutableState.update { current ->
                    current.copy(
                        product = current.product.copy(
                            clubs = current.product.clubs.copy(
                                invitationRows = current.product.clubs.invitationRows + (clubId to invitations)
                            )
                        )
                    )
                }
            }
            true
        }.getOrDefault(false)
    }

    fun loadProduct(force: Boolean = false) {
        if (!force && productHasLoaded) return
        if (productLoadJob?.isActive == true) {
            if (!force) return
            productLoadJob?.cancel()
        }
        val generation = ++productLoadGeneration
        val capturedSessionGeneration = sessionGeneration
        productLoadJob = viewModelScope.launch {
            val initial = !productHasLoaded
            mutableState.update { current ->
                current.copy(
                    product = current.product.copy(
                        library = current.product.library.copy(
                            isInitialLoad = initial,
                            isLoading = true,
                        ),
                        clubs = current.product.clubs.copy(isLoadingList = true),
                    )
                )
            }

            supervisorScope {
                val books = async { sessionRunCatching { productRepository.listUserBooks() } }
                val records = async { sessionRunCatching { productRepository.listReadingRecords() } }
                val clubs = async { sessionRunCatching { productRepository.listClubSummaries() } }
                val bookResult = books.await()
                val recordResult = records.await()
                val clubResult = clubs.await()

                if (generation == productLoadGeneration && capturedSessionGeneration == sessionGeneration) {
                    mutableState.update { current ->
                        val old = current.product.library
                        val librarySucceeded = bookResult.isSuccess && recordResult.isSuccess
                        val entries = if (librarySucceeded) {
                            preserveHydratedNotes(
                                joinLibrary(bookResult.getOrThrow(), recordResult.getOrThrow()),
                                old.entries,
                            )
                        } else {
                            old.entries
                        }
                        val nextFilter = if (initial && librarySucceeded) {
                            resolveInitialLibraryFilter(old.filter, entries)
                        } else {
                            old.filter
                        }
                        val clubProjection = clubResult.getOrNull()
                        val fetchedIds = clubProjection?.mapTo(mutableSetOf()) { it.club.id }.orEmpty()
                        val retiredDepartures = current.product.clubs.departedClubIds.filterTo(mutableSetOf()) { id ->
                            id !in fetchedIds && generation > (clubRemovalGenerations[id] ?: Long.MAX_VALUE)
                        }
                        retiredDepartures.forEach(clubRemovalGenerations::remove)
                        val departed = current.product.clubs.departedClubIds - retiredDepartures
                        val visibleSummaries = clubProjection?.filterNot { it.club.id in departed }
                        val visibleClubs = visibleSummaries?.map(ClubSummary::club)
                        current.copy(
                            product = current.product.copy(
                                library = old.copy(
                                    entries = entries,
                                    clubs = visibleClubs ?: old.clubs,
                                    isInitialLoad = false,
                                    isLoading = false,
                                    libraryLoadFailed = !librarySucceeded,
                                    clubsLoadFailed = clubResult.isFailure,
                                    filter = nextFilter,
                                    pendingCompletionCorrectionIds = pendingCompletionCorrectionBookIds(),
                                ),
                                clubs = current.product.clubs.copy(
                                    summaries = visibleSummaries?.associateBy { it.club.id }
                                        ?: current.product.clubs.summaries,
                                    isLoadingList = false,
                                    listError = if (clubResult.isFailure) {
                                        copy.text("clubsLoadFailed", current.language)
                                    } else null,
                                    departedClubIds = departed,
                                ),
                            )
                        )
                    }
                    productHasLoaded = productHasLoaded ||
                        (bookResult.isSuccess && recordResult.isSuccess && clubResult.isSuccess)
                    clubResult.getOrNull()
                        ?.map(ClubSummary::club)
                        ?.filterNot { it.id in mutableState.value.product.clubs.departedClubIds }
                        ?.forEach { loadPastReadReviews(it.id) }
                    val visibleBook = (mutableState.value.detailRoute as? AppRoute.PersonalBook)?.userBookId
                        ?.let { id -> mutableState.value.product.library.entries.firstOrNull { it.id == id } }
                    if (visibleBook != null && !visibleBook.notesLoadFailed) {
                        hydrateUserBook(visibleBook.id)
                    }
                }
            }
        }
    }

    internal var productLoadJob: Job? = null

    internal var productHasLoaded = false

    internal var productLoadGeneration = 0L

    suspend fun reloadLibraryForImport(scopeID: String, currentScope: () -> String?): Boolean {
        if (currentScope() != scopeID) return false
        loadProduct(force = true)
        val requestedGeneration = productLoadGeneration
        productLoadJob?.join()
        val current = mutableState.value.product.library
        return currentScope() == scopeID && productLoadGeneration == requestedGeneration &&
            !current.isLoading && !current.libraryLoadFailed
    }

    fun onAuthenticatedMutationSucceeded(operation: OperationId) {
        if (mutableState.value.session !is SessionState.Authenticated) return
        if (operation.pathTemplate.startsWith("/v1/clubs") || operation == OperationId.ACCEPT_CLUB_INVITATION) {
            refreshEntitlementsAfterAcceptedMutation()
        }
        if (operation.affectsBadges) loadBadges(force = true)
        if (operation.affectsBadges) refreshReadingGoal()
        if (operation.affectsStreak) {
            streakMonthCache.invalidate()
            loadStreak()
        }
    }
}
