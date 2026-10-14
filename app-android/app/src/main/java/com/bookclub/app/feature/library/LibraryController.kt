package com.bookclub.app.feature.library

import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.ProgressHistory
import com.bookclub.app.core.product.ReadingTransition
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.streak.ActivityDayReason
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.core.settings.ProgressHistorySort
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class LibraryController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
    helpers: SessionHelpers,
    host: LibraryHost,
) : SessionHelpers by helpers, LibraryHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration

    internal fun hydrateUserBook(userBookId: String, allowWhenNotVisible: Boolean = false) {
        val currentState = mutableState.value
        val reader = (currentState.session as? SessionState.Authenticated)?.user?.id ?: return
        val original = currentState.product.library.entries.firstOrNull { it.id == userBookId }
            ?.userBook ?: return
        if (original.annotations != null || userBookId in currentState.product.library.notesLoadingIds) return
        val capturedSessionGeneration = sessionGeneration
        mutableState.update { current ->
            current.copy(product = current.product.copy(library = current.product.library.copy(
                notesLoadingIds = current.product.library.notesLoadingIds + userBookId,
                entries = current.product.library.entries.map { entry ->
                    if (entry.id == userBookId) entry.copy(notesLoadFailed = false) else entry
                },
            )))
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.listUserBookAnnotations(userBookId)
            }
                .onSuccess { annotations ->
                    mutableState.update { current ->
                        val entry = current.product.library.entries.firstOrNull { it.id == userBookId }
                        if (capturedSessionGeneration != sessionGeneration ||
                            (current.session as? SessionState.Authenticated)?.user?.id != reader ||
                            (!allowWhenNotVisible && !current.isShowingUserBook(userBookId)) ||
                                entry?.userBook?.annotations != original.annotations) {
                            return@update current
                        }
                        current.copy(product = current.product.copy(library = current.product.library.copy(
                            notesLoadingIds = current.product.library.notesLoadingIds - userBookId,
                            entries = current.product.library.entries.map { row ->
                                if (row.id == userBookId) {
                                    row.copy(
                                        userBook = row.userBook.copy(
                                            annotations = annotations,
                                            notes = annotations.noteTexts(),
                                        ),
                                        notesLoadFailed = false,
                                    )
                                } else row
                            }
                        )))
                    }
                }
                .onFailure {
                    mutableState.update { current ->
                        val entry = current.product.library.entries.firstOrNull { it.id == userBookId }
                        if (capturedSessionGeneration != sessionGeneration ||
                            (current.session as? SessionState.Authenticated)?.user?.id != reader ||
                            (!allowWhenNotVisible && !current.isShowingUserBook(userBookId)) || entry?.userBook != original) return@update current
                        current.copy(product = current.product.copy(library = current.product.library.copy(
                            notesLoadingIds = current.product.library.notesLoadingIds - userBookId,
                            entries = current.product.library.entries.map { entry ->
                                if (entry.id == userBookId) entry.copy(notesLoadFailed = true) else entry
                            }
                        )))
                    }
                }
        }
    }

    /** Hydrates annotations before a ClubVault note editor is presented. */
    fun loadUserBookAnnotations(userBookId: String, force: Boolean = false) {
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (!force && entry.userBook.annotations != null) return
        hydrateUserBook(userBookId, allowWhenNotVisible = true)
    }

    fun setNoteEditorDraftDirty(dirty: Boolean) {
        mutableState.update { current ->
            if (current.product.noteEditorDraftDirty == dirty) current
            else current.copy(product = current.product.copy(noteEditorDraftDirty = dirty))
        }
    }

    /** Loads concrete ClubBook targets for the personal note audience checklist. */
    fun loadAnnotationAudienceOptions(userBookId: String, force: Boolean = false) {
        val current = mutableState.value
        val entry = current.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (current.product.clubs.isLoadingList && current.product.clubs.summaries.isEmpty()) return
        if (!force && userBookId in current.product.library.annotationAudienceLoadingIds) return
        if (!force && current.product.library.annotationAudienceOptions.containsKey(userBookId)) return

        val generation = (annotationAudienceLoadGenerations[userBookId] ?: 0L) + 1L
        annotationAudienceLoadGenerations[userBookId] = generation
        val capturedSessionGeneration = sessionGeneration
        mutableState.update { state ->
            state.copy(
                product = state.product.copy(
                    library = state.product.library.copy(
                        annotationAudienceLoadingIds = state.product.library.annotationAudienceLoadingIds + userBookId,
                    )
                )
            )
        }

        viewModelScope.launch {
            val summaries = mutableState.value.product.clubs.summaries.values.toList()
            val cachedSnapshots = mutableState.value.product.clubs.snapshots
            val found = mutableListOf<ClubBookAudienceOption>()
            val fetchedSnapshots = mutableMapOf<String, com.bookclub.app.core.product.clubs.ClubSnapshot>()
            var hadFailure = false

            for (summary in summaries) {
                val club = summary.club
                if (club.isRestricted || !club.isOpen || club.viewerMembership?.state != "active") continue
                val matchesSummary = summary.bookConnections.any { connection ->
                    connection.bookId == entry.book.id ||
                        (connection.externalId?.isNotBlank() == true &&
                            connection.externalId == entry.book.externalId)
                }
                if (!matchesSummary) continue

                val snapshot = cachedSnapshots[club.id] ?: runCatching {
                    productRepository.getClubSnapshot(club.id)
                }.onFailure { hadFailure = true }
                    .getOrNull()
                    ?.also { fetchedSnapshots[club.id] = it }
                    ?: continue
                val target = snapshot.books.firstOrNull { clubBook ->
                    clubBook.state == "available" &&
                        (clubBook.book.id == entry.book.id ||
                            (clubBook.book.source == entry.book.source &&
                                clubBook.book.externalId?.isNotBlank() == true &&
                                clubBook.book.externalId == entry.book.externalId))
                } ?: continue
                found += ClubBookAudienceOption(
                    clubId = club.id,
                    clubName = club.name,
                    clubBookId = target.id,
                    bookId = target.book.id,
                )
            }

            mutableState.update { state ->
                if (capturedSessionGeneration != sessionGeneration ||
                    annotationAudienceLoadGenerations[userBookId] != generation
                ) return@update state
                state.copy(
                    product = state.product.copy(
                        library = state.product.library.copy(
                            annotationAudienceOptions = state.product.library.annotationAudienceOptions +
                                (userBookId to found.sortedBy { it.clubName.lowercase() }),
                            annotationAudienceLoadingIds = state.product.library.annotationAudienceLoadingIds - userBookId,
                        ),
                        clubs = state.product.clubs.copy(
                            snapshots = state.product.clubs.snapshots + fetchedSnapshots,
                        ),
                    ),
                    reactions = state.reactions.copy(
                        audienceOptionsLoadedIds = state.reactions.audienceOptionsLoadedIds + userBookId,
                        audienceOptionsErrors = if (hadFailure) {
                            state.reactions.audienceOptionsErrors + (
                                userBookId to copy.text("reactionsLoadFailed", state.language)
                            )
                        } else {
                            state.reactions.audienceOptionsErrors - userBookId
                        },
                    ),
                )
            }
        }
    }

    private val annotationAudienceLoadGenerations = mutableMapOf<String, Long>()

    fun selectLibraryFilter(filter: LibraryFilter) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(filter = filter)
                )
            )
        }
    }

    fun setLibraryGrid(showsGrid: Boolean) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(showsGrid = showsGrid)
                )
            )
        }
    }

    fun updateBookPage(userBookId: String, page: Int, finish: Boolean, readAt: PartialDate? = null) {
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val bounded = page.coerceIn(0, entry.pageCount.coerceAtLeast(0))
        val createIntent = readingCreateIntent(userBookId)
        var progressIntent: MutationIntent? = null
        var transitionIntent: MutationIntent? = null
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            var createAccepted = false
            var progressAccepted: ReadingRecord? = null
            var transitionStarted = false
            try {
                val startingRecord = entry.currentRecord?.takeIf {
                    it.readingStatus in setOf(ReadingStatus.Reading, ReadingStatus.Paused, ReadingStatus.Unknown)
                } ?: productRepository.createReadingRecord(
                    userBookId,
                    mutationIntents.idFor(createIntent),
                ).also {
                    createAccepted = true
                    mutationIntents.complete(createIntent)
                    // Keep the first phase locally visible before the progress phase. A
                    // response-less progress request can now be retried against the same
                    // server record instead of creating another reading history row.
                    applyReadingRecord(it)
                    refreshClubProjectionsAfterLibraryMutation(userBookId)
                }
                progressIntent = readingProgressIntent(startingRecord.id, bounded, readAt)
                val progressed = productRepository.recordProgress(
                    startingRecord.id,
                    bounded,
                    mutationIntents.idFor(progressIntent),
                    readAt,
                )
                // Retire the progress intent as soon as its response is accepted. If the
                // optional Complete phase fails, a retry must continue from this confirmed
                // page rather than replaying a command that already landed.
                progressAccepted = progressed
                mutationIntents.complete(progressIntent)
                applyReadingRecord(progressed)
                refreshClubProjectionsAfterLibraryMutation(userBookId)

                var updated = progressed
                if (finish && updated.readingStatus != ReadingStatus.Completed) {
                    transitionIntent = readingTransitionIntent(updated.id, ReadingTransition.Complete.name)
                    val transitionMutationId = mutationIntents.idFor(transitionIntent)
                    transitionStarted = true
                    updated = productRepository.transitionReading(
                        updated.id,
                        ReadingTransition.Complete,
                        transitionMutationId,
                    )
                    mutationIntents.complete(transitionIntent)
                    applyReadingRecord(updated)
                    refreshClubProjectionsAfterLibraryMutation(userBookId)
                }

                mutableState.update { current ->
                    current.copy(
                        product = current.product.copy(
                            library = current.product.library.copy(
                                mutatingIds = current.product.library.mutatingIds - userBookId,
                                operationErrors = current.product.library.operationErrors - userBookId,
                            ),
                            sheet = null,
                            sheetBackStack = emptyList(),
                            toast = if (!finish || current.detailRoute is AppRoute.ClubBook) {
                                copy.text("savedToast", current.language)
                            } else current.product.toast,
                            finishCelebrationBookId = if (finish && current.detailRoute !is AppRoute.ClubBook) {
                                userBookId
                            } else current.product.finishCelebrationBookId,
                        )
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                // A confirmed phase must remain complete in the journal. In particular,
                // Complete can fail after page progress succeeded; the saved page and its
                // Club refresh are still durable and must not be retried as one transaction.
                if (!createAccepted && progressAccepted == null) {
                    mutationIntents.fail(createIntent, error)
                }
                if (progressAccepted == null) {
                    progressIntent?.let { mutationIntents.fail(it, error) }
                }
                if (transitionStarted) {
                    transitionIntent?.let { mutationIntents.fail(it, error) }
                }
                setLibraryError(userBookId, error, "bookUpdateFailed")
                // iOS closes BookPageSheet after the save task completes, then shows
                // the recoverable error on the presenting book/home/vault surface.
                mutableState.update { current ->
                    val presented = current.product.sheet
                    if (presented is ProductSheet.Page && presented.userBookId == userBookId) {
                        current.copy(
                            product = current.product.copy(
                                sheet = null,
                                sheetBackStack = emptyList(),
                            )
                        )
                    } else {
                        current
                    }
                }
            }
        }
    }

    /**
     * Logs reading for a tapped streak day. Today omits `readAt`; a past day sends its local date.
     * Reuses the progress intent journal, so a retry of the same page and day replays the same
     * clientMutationId. Resolves with the API's activity-day verdict, then refreshes the streak.
     */
    fun logStreakDay(
        userBookId: String,
        page: Int,
        readAt: PartialDate?,
        onResult: (Result<ActivityDayReason?>) -> Unit,
    ) {
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId }
        val record = entry?.currentRecord?.takeIf { it.readingStatus == ReadingStatus.Reading }
        if (record == null || userBookId in mutableState.value.product.library.mutatingIds) {
            onResult(Result.failure(IllegalStateException("The book cannot take progress right now")))
            return
        }
        val intent = readingProgressIntent(record.id, page, readAt)
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            try {
                val progressed = productRepository.recordProgress(
                    record.id, page, mutationIntents.idFor(intent), readAt,
                    // The sheet already gated the day against the profile-local today.
                    today = maxOf(readAt?.date ?: java.time.LocalDate.MIN, com.bookclub.app.core.product.PartialDate.todayLocal()),
                )
                mutationIntents.complete(intent)
                applyReadingRecord(progressed, refreshStreak = false)
                finishLibraryMutation(userBookId, null)
                // Streak refresh comes from onAuthenticatedMutationSucceeded (affectsStreak).
                onResult(Result.success(progressed.activityDayVerdict))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                mutationIntents.fail(intent, error)
                // Nothing was accepted: clear the mutating state only, no club reconciliation.
                setLibraryMutation(userBookId, false)
                onResult(Result.failure(error))
            }
        }
    }

    fun startOrResumeReading(userBookId: String) {
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        // A correction whose DELETE already landed must finish its page-zero replacement.
        // Starting a fresh pass here would create a second mutation identity and strand the
        // original Undo action.
        if (recoverableCompletionCorrection(userBookId) != null) {
            correctCompletion(userBookId)
            return
        }
        val createIntent = readingCreateIntent(userBookId)
        val transitionIntent = entry.currentRecord?.let { record ->
            if (entry.status == ReadingStatus.Paused) {
                readingTransitionIntent(record.id, ReadingTransition.Resume.name)
            } else null
        }
        val mutationId = when (entry.status) {
            ReadingStatus.Reading -> null
            ReadingStatus.Paused -> transitionIntent?.let(::mutationIdOrNull) ?: return
            else -> mutationIdOrNull(createIntent) ?: return
        }
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                when (entry.status) {
                    ReadingStatus.Reading -> entry.currentRecord
                    ReadingStatus.Paused -> productRepository.transitionReading(
                        entry.currentRecord!!.id,
                        ReadingTransition.Resume,
                        requireNotNull(mutationId),
                    )
                    else -> productRepository.createReadingRecord(
                        userBookId,
                        requireNotNull(mutationId),
                    )
                }
            }.onSuccess { record ->
                if (entry.status == ReadingStatus.Paused) {
                    transitionIntent?.let(mutationIntents::complete)
                } else if (record != null) {
                    mutationIntents.complete(createIntent)
                }
                record?.let(::applyReadingRecord)
                finishLibraryMutation(userBookId, copy.text("savedToast", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(createIntent, error)
                transitionIntent?.let { mutationIntents.fail(it, error) }
                setLibraryError(userBookId, error, "bookUpdateFailed")
            }
        }
    }

    fun transitionReading(userBookId: String, transition: ReadingTransition) {
        val record = mutableState.value.product.library.entries
            .firstOrNull { it.id == userBookId }
            ?.currentRecord ?: return
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val intent = readingTransitionIntent(record.id, transition.name)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.transitionReading(record.id, transition, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    applyReadingRecord(it, removeRecordId = if (transition == ReadingTransition.Reset) record.id else null)
                    if (transition == ReadingTransition.Complete) {
                        refreshClubProjectionsAfterLibraryMutation(userBookId)
                        mutableState.update { current ->
                            val library = current.product.library
                            current.copy(
                                product = current.product.copy(
                                    library = library.copy(
                                        mutatingIds = library.mutatingIds - userBookId,
                                        operationErrors = library.operationErrors - userBookId,
                                    ),
                                    finishCelebrationBookId = userBookId,
                                )
                            )
                        }
                    } else {
                        finishLibraryMutation(userBookId, copy.text("savedToast", mutableState.value.language))
                    }
                }
                .onFailure { error ->
                    mutationIntents.fail(intent, error)
                    setLibraryError(userBookId, error, "bookUpdateFailed")
                }
        }
    }

    fun correctCompletion(userBookId: String) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val recovered = pendingCompletionCorrections[userBookId]
            ?: recoverableCompletionCorrection(userBookId)
        if (recovered != null) {
            runCompletionCorrection(requireNotNull(recovered))
            return
        }
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        val record = entry.currentRecord?.takeIf { it.readingStatus == ReadingStatus.Completed } ?: return
        beginCompletionCorrection(userBookId, record.id)?.let(::runCompletionCorrection)
    }

    private fun beginCompletionCorrection(
        userBookId: String,
        oldRecordId: String,
    ): PendingCompletionCorrection? {
        val deletionIntent = readingCorrectionDeleteIntent(userBookId, oldRecordId)
        val replacementIntent = readingCorrectionCreateIntent(userBookId, oldRecordId)
        val existingDeletion = mutationIntents.latest(deletionIntent)
        // Persist the replacement before DELETE so process death between phases still
        // carries the old record identity needed to resume the create safely.
        val replacementMutationId = mutationIdOrNull(replacementIntent) ?: return null
        val deletionCompleted = existingDeletion?.phase == MutationPhase.Completed
        val deletionMutationId = if (deletionCompleted) {
            existingDeletion.mutationId
        } else {
            mutationIdOrNull(deletionIntent) ?: return null
        }
        return PendingCompletionCorrection(
            userBookId = userBookId,
            oldRecordId = oldRecordId,
            deletionIntent = deletionIntent,
            replacementIntent = replacementIntent,
            deletionCompleted = deletionCompleted,
        ).also {
            check(replacementMutationId.isNotBlank() && deletionMutationId.isNotBlank())
        }
    }

    private fun recoverableCompletionCorrection(
        userBookId: String,
    ): PendingCompletionCorrection? {
        val replacement = mutationIntents.allIntents()
            .asReversed()
            .firstOrNull {
                it.operation == "reading.correction.create" &&
                    it.target == userBookId &&
                    !it.payload.isNullOrBlank()
            } ?: return null
        if (replacement.phase !in setOf(MutationPhase.Pending, MutationPhase.Retryable, MutationPhase.Expired)) {
            return null
        }
        val oldRecordId = replacement.payload ?: return null
        val deletionIntent = readingCorrectionDeleteIntent(userBookId, oldRecordId)
        val deletion = mutationIntents.latest(deletionIntent) ?: return null
        if (deletion.phase !in setOf(
                MutationPhase.Pending,
                MutationPhase.Retryable,
                MutationPhase.Completed,
                MutationPhase.Expired,
            )
        ) {
            return null
        }
        return PendingCompletionCorrection(
            userBookId = userBookId,
            oldRecordId = oldRecordId,
            deletionIntent = deletionIntent,
            replacementIntent = readingCorrectionCreateIntent(userBookId, oldRecordId),
            deletionCompleted = deletion.phase == MutationPhase.Completed,
        )
    }

    private fun runCompletionCorrection(pending: PendingCompletionCorrection) {
        pendingCompletionCorrections[pending.userBookId] = pending
        setLibraryMutation(pending.userBookId, true)
        viewModelScope.launch {
            var deletionCompleted = pending.deletionCompleted
            sessionRunCatching {
                if (!deletionCompleted) {
                    productRepository.deleteReadingRecord(
                        pending.oldRecordId,
                        mutationIntents.idFor(pending.deletionIntent),
                    )
                    mutationIntents.complete(pending.deletionIntent)
                    deletionCompleted = true
                    pendingCompletionCorrections[pending.userBookId] = pending.copy(deletionCompleted = true)
                    removeReadingRecordLocally(pending.userBookId, pending.oldRecordId)
                    // DELETE is its own accepted personal mutation. If replacement
                    // creation later fails, the Club projection still needs the same
                    // post-accept refresh and the deletion must remain durable.
                    refreshClubProjectionsAfterLibraryMutation(pending.userBookId)
                }
                productRepository.createReadingRecord(
                    pending.userBookId,
                    mutationIntents.idFor(pending.replacementIntent),
                )
            }.onSuccess {
                mutationIntents.complete(pending.replacementIntent)
                pendingCompletionCorrections.remove(pending.userBookId)
                syncPendingCompletionCorrectionState()
                applyReadingRecord(it)
                finishLibraryMutation(
                    pending.userBookId,
                    copy.text("bookCompletionCorrected", mutableState.value.language),
                )
            }.onFailure { error ->
                if (error is MutationIntentExpiredException) {
                    // Expiry is awaiting authoritative refresh. Keep both phase records so
                    // the original correction can resume after reconciliation.
                } else if (deletionCompleted) {
                    // The completed deletion is durable. Keep the replacement intent even
                    // for a deterministic response so the next explicit correction can
                    // re-enter without needing a completed local record.
                    mutationIntents.retainForExplicitRetry(pending.replacementIntent)
                } else {
                    if (mutationIntents.hasAmbiguousOutcome(error)) {
                        mutationIntents.fail(pending.deletionIntent, error)
                    } else {
                        mutationIntents.abandon(pending.deletionIntent)
                        mutationIntents.abandon(pending.replacementIntent)
                        pendingCompletionCorrections.remove(pending.userBookId)
                    }
                }
                setLibraryError(
                    pending.userBookId,
                    error,
                    "bookCompletionCorrectionFailed",
                )
                syncPendingCompletionCorrectionState()
            }
        }
    }

    fun setBookRating(userBookId: String, rating: Double?) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val intent = userBookRatingIntent(userBookId, rating)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.updateUserBook(
                    id = userBookId,
                    rating = rating,
                    includeRating = true,
                    mutationId = mutationId,
                )
            }.onSuccess {
                mutationIntents.complete(intent)
                applyUserBook(it)
                finishLibraryMutation(userBookId, copy.text("savedToast", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "bookUpdateFailed")
            }
        }
    }

    fun setBookNotes(userBookId: String, notes: List<String>) {
        setBookNotesAudience(userBookId, notes, UserBookAnnotationAudience.AllClubs)
    }

    fun setBookNotesAudience(
        userBookId: String,
        notes: List<String>,
        audience: UserBookAnnotationAudience,
        sharedWithCommunity: Boolean = false,
    ) {
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId }
        if (entry?.userBook?.annotations == null) return
        val current = entry.notes
        if (notes.size == current.size + 1 && notes.dropLast(1) == current) {
            addBookNote(userBookId, notes.last(), audience, sharedWithCommunity)
        }
    }

    /** A book has at most one review; the composer hides the option once one exists. */
    fun addBookReview(
        userBookId: String,
        text: String,
        audience: UserBookAnnotationAudience = UserBookAnnotationAudience.AllClubs,
        sharedWithCommunity: Boolean = false,
    ) {
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId }
        if (entry?.userBook?.annotations == null) return
        addBookNote(userBookId, text, audience, sharedWithCommunity, AnnotationKind.REVIEW)
    }

    private fun addBookNote(
        userBookId: String,
        text: String,
        audience: UserBookAnnotationAudience = UserBookAnnotationAudience.AllClubs,
        sharedWithCommunity: Boolean = false,
        kind: String = AnnotationKind.NOTE,
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || userBookId in mutableState.value.product.library.mutatingIds) return
        // A private note is never shared; the flag is dropped rather than sent and rejected.
        val shares = sharedWithCommunity && audience.visibility.isSharableWithCommunity
        val intent = userBookAnnotationCreateIntent(
            userBookId,
            trimmed,
            (if (shares) "${audience.mutationKey}:community" else audience.mutationKey) +
                if (kind == AnnotationKind.REVIEW) ":review" else "",
        )
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.createUserBookAnnotation(
                    userBookId = userBookId,
                    text = trimmed,
                    audience = audience,
                    sharedWithCommunity = shares,
                    kind = kind,
                    mutationId = mutationId,
                )
            }.onSuccess { annotation ->
                mutationIntents.complete(intent)
                applyAnnotation(userBookId, annotation)
                val audienceLabel = when (audience.visibility) {
                    com.bookclub.app.core.product.userbook.UserBookAnnotationVisibility.Private ->
                        copy.text("bookNoteAudiencePrivate", mutableState.value.language)
                    com.bookclub.app.core.product.userbook.UserBookAnnotationVisibility.Club ->
                        copy.text("bookNoteAudiencePerClub", mutableState.value.language)
                    else -> copy.text("bookNoteAudienceAllClubs", mutableState.value.language)
                }
                finishLibraryMutation(
                    userBookId,
                    copy.text(
                        "bookNoteSaved",
                        mutableState.value.language,
                        parameters = mapOf("audience" to audienceLabel),
                    ),
                )
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                if (kind == AnnotationKind.REVIEW && isReviewAlreadyExists(error)) {
                    // Another device already wrote the review: pull it in and offer to edit it.
                    sessionRunCatching { productRepository.listUserBookAnnotations(userBookId) }
                        .onSuccess { annotations -> annotations.forEach { applyAnnotation(userBookId, it) } }
                    setLibraryError(userBookId, copy.text("bookReviewExists", mutableState.value.language))
                    mutableState.update { current ->
                        val library = current.product.library
                        current.copy(product = current.product.copy(
                            library = library.copy(reviewConflictIds = library.reviewConflictIds + userBookId),
                        ))
                    }
                } else {
                    setLibraryError(userBookId, error, "bookUpdateFailed")
                    showToast("bookUpdateFailed")
                }
            }
        }
    }

    private fun isReviewAlreadyExists(error: Throwable): Boolean =
        ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
            ?.code?.rawValue == "REVIEW_ALREADY_EXISTS"

    /** Replaces the text of the viewer's own review; the audience is left as saved. */
    fun updateBookReviewText(userBookId: String, annotationId: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || userBookId in mutableState.value.product.library.mutatingIds) return
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (entry.noteAnnotations.none { it.annotationId == annotationId && it.isReview }) return
        val intent = userBookAnnotationUpdateIntent(userBookId, annotationId, "text:${trimmed.hashCode()}")
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.updateUserBookAnnotation(
                    userBookId = userBookId,
                    annotationId = annotationId,
                    text = trimmed,
                    mutationId = mutationId,
                )
            }.onSuccess { updated ->
                mutationIntents.complete(intent)
                applyAnnotation(userBookId, updated)
                finishLibraryMutation(userBookId, copy.text("clubVaultReviewUpdated", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "bookNotePrivacySaveFailed")
                showToast("bookNotePrivacySaveFailed")
            }
        }
    }

    fun updateBookNoteAudience(
        userBookId: String,
        annotationId: String,
        audience: UserBookAnnotationAudience,
    ) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId }
            ?: return
        val annotation = entry.noteAnnotations.firstOrNull { it.annotationId == annotationId }
            ?: return
        val intent = userBookAnnotationUpdateIntent(userBookId, annotationId, audience.mutationKey)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.updateUserBookAnnotation(
                    userBookId = userBookId,
                    annotationId = annotationId,
                    text = com.bookclub.app.core.product.userbook.AnnotationPatch.Omit,
                    reaction = com.bookclub.app.core.product.userbook.AnnotationPatch.Omit,
                    audience = audience,
                    mutationId = mutationId,
                )
            }.onSuccess { updated ->
                mutationIntents.complete(intent)
                applyAnnotation(userBookId, updated)
                finishLibraryMutation(userBookId, copy.text("bookNotePrivacySaved", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "bookNotePrivacySaveFailed")
                showToast("bookNotePrivacySaveFailed")
            }
        }
    }

    /**
     * Applies the note audience editor in one library mutation: the audience (when changed) and the anonymous book-page flag in a single PATCH, so a failure cannot leave the privacy
     * choice half applied.
     */
    fun updateBookNoteAudienceAndSharing(
        userBookId: String,
        annotationId: String,
        audience: UserBookAnnotationAudience?,
        sharedWithCommunity: Boolean?,
    ) {
        if (audience == null && sharedWithCommunity == null) return
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (entry.noteAnnotations.none { it.annotationId == annotationId }) return
        val intent = userBookAnnotationUpdateIntent(
            userBookId,
            annotationId,
            listOfNotNull(audience?.mutationKey, sharedWithCommunity?.let { "community:$it" }).joinToString(":"),
        )
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                val updated = productRepository.updateUserBookAnnotation(
                    userBookId = userBookId,
                    annotationId = annotationId,
                    text = com.bookclub.app.core.product.userbook.AnnotationPatch.Omit,
                    reaction = com.bookclub.app.core.product.userbook.AnnotationPatch.Omit,
                    audience = audience,
                    sharedWithCommunity = sharedWithCommunity,
                    mutationId = mutationId,
                )
                mutationIntents.complete(intent)
                applyAnnotation(userBookId, updated)
            }.onSuccess {
                finishLibraryMutation(userBookId, copy.text("bookNotePrivacySaved", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "bookNotePrivacySaveFailed")
                showToast("bookNotePrivacySaveFailed")
            }
        }
    }

    /** PATCHes only the flag, so text and audience are untouched. The accepted response replaces the note. */
    fun setBookNoteSharedWithCommunity(userBookId: String, annotationId: String, shared: Boolean) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        val annotation = entry.noteAnnotations.firstOrNull { it.annotationId == annotationId } ?: return
        if (shared && !annotation.canShareWithCommunity) return
        val intent = userBookAnnotationUpdateIntent(userBookId, annotationId, "community:$shared")
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.updateUserBookAnnotation(
                    userBookId = userBookId,
                    annotationId = annotationId,
                    sharedWithCommunity = shared,
                    mutationId = mutationId,
                )
            }.onSuccess { updated ->
                mutationIntents.complete(intent)
                applyAnnotation(userBookId, updated)
                finishLibraryMutation(userBookId, null)
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "shareWithCommunityFailed")
                showToast("shareWithCommunityFailed")
            }
        }
    }

    /** Clears a stale inline error before reopening the reaction composer. */
    fun clearBookOperationError(userBookId: String) {
        mutableState.update { current ->
            val library = current.product.library
            if (userBookId !in library.operationErrors) return@update current
            current.copy(
                product = current.product.copy(
                    library = library.copy(operationErrors = library.operationErrors - userBookId),
                ),
            )
        }
    }

    /**
     * Creates a reaction annotation using only the documented annotation fields. Whole-book
     * reactions intentionally omit a record; page reactions validate the selected pass and use
     * its server-owned page-count snapshot. The intent descriptor includes every semantic input,
     * so a response-less retry reuses the same id and payload.
     */
    fun saveBookReaction(
        userBookId: String,
        reaction: ReactionKind,
        page: Int?,
        readingRecordId: String?,
        commentary: String?,
        audience: UserBookAnnotationAudience,
    ) {
        val current = mutableState.value
        if (userBookId in current.product.library.mutatingIds) return
        val entry = current.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (entry.userBook.annotations == null || reaction is ReactionKind.Unknown) {
            setLibraryError(userBookId, copy.text("reactionsSaveFailed", current.language))
            showToast("reactionsSaveFailed")
            return
        }
        val normalizedCommentary = commentary?.trim()?.takeIf(String::isNotEmpty)
        if (normalizedCommentary != null && !normalizedCommentary.hasAtMostCodePoints(AnnotationKind.NOTE_MAX_CODE_POINTS)) {
            setLibraryError(userBookId, copy.text("reactionsSaveFailed", current.language))
            showToast("reactionsSaveFailed")
            return
        }
        val selectedRecord = if (page != null) {
            if (page < 0 || readingRecordId.isNullOrBlank()) {
                null
            } else {
                (listOfNotNull(entry.currentRecord) + entry.previousReadings)
                    .firstOrNull { it.id == readingRecordId }
            }
        } else {
            null
        }
        if (page != null && (selectedRecord == null || page > selectedRecord.pageCount)) {
            setLibraryError(userBookId, copy.text("reactionsSaveFailed", current.language))
            showToast("reactionsSaveFailed")
            return
        }
        if (page == null && readingRecordId != null) {
            setLibraryError(userBookId, copy.text("reactionsSaveFailed", current.language))
            showToast("reactionsSaveFailed")
            return
        }
        val intent = userBookReactionCreateIntent(
            userBookId = userBookId,
            reaction = reaction.wireValue,
            page = page,
            readingRecordId = selectedRecord?.id,
            commentary = normalizedCommentary,
            audienceKey = audience.mutationKey,
        )
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.createUserBookAnnotation(
                    userBookId = userBookId,
                    text = normalizedCommentary,
                    reaction = reaction.wireValue,
                    audience = audience,
                    page = page,
                    readingRecordId = selectedRecord?.id,
                    mutationId = mutationId,
                )
            }.onSuccess { annotation ->
                mutationIntents.complete(intent)
                applyAnnotation(userBookId, annotation)
                finishLibraryMutation(userBookId, copy.text("reactionsSaved", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "reactionsSaveFailed")
                showToast("reactionsSaveFailed")
            }
        }
    }

    /** Removes only a saved reaction; commentary survives through reaction:null. */
    fun deleteBookReaction(userBookId: String, annotationId: String) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        val annotation = entry.noteAnnotations.firstOrNull { it.annotationId == annotationId } ?: return
        val keepsText = !annotation.text.isNullOrBlank()
        val intent = if (keepsText) {
            userBookAnnotationUpdateIntent(userBookId, annotationId, "reaction:null")
        } else {
            userBookAnnotationDeleteIntent(userBookId, annotationId)
        }
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                if (keepsText) {
                    productRepository.updateUserBookAnnotation(
                        userBookId = userBookId,
                        annotationId = annotationId,
                        text = AnnotationPatch.Omit,
                        reaction = AnnotationPatch.Null,
                        mutationId = mutationId,
                    )
                } else {
                    productRepository.deleteUserBookAnnotation(userBookId, annotationId, mutationId)
                    null
                }
            }.onSuccess { updatedOrEmpty ->
                mutationIntents.complete(intent)
                if (keepsText) {
                    updatedOrEmpty?.let { applyAnnotation(userBookId, it) }
                } else {
                    removeAnnotation(userBookId, annotationId)
                }
                finishLibraryMutation(userBookId, copy.text("reactionsDeleted", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "reactionsDeleteFailed")
                showToast("reactionsDeleteFailed")
            }
        }
    }

    /** Hides the viewer's reaction from one ClubBook using the contract-safe audience transform. */
    fun hideBookReactionFromClub(
        userBookId: String,
        annotationId: String,
        clubId: String,
        clubBookId: String,
    ) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val current = mutableState.value
        val entry = current.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        val annotation = entry.noteAnnotations.firstOrNull { it.annotationId == annotationId } ?: return
        val options = current.product.library.annotationAudienceOptions[userBookId].orEmpty()
        val audience = audienceAfterHidingFromClub(
            audience = annotation.audience,
            clubBookId = clubBookId,
            eligibleClubBookIds = options.map(ClubBookAudienceOption::clubBookId),
        ) ?: run {
            setLibraryError(userBookId, copy.text("reactionsHideFailed", current.language))
            showToast("reactionsHideFailed")
            return
        }
        val intent = userBookAnnotationUpdateIntent(userBookId, annotationId, audience.mutationKey)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.updateUserBookAnnotation(
                    userBookId = userBookId,
                    annotationId = annotationId,
                    text = AnnotationPatch.Omit,
                    reaction = AnnotationPatch.Omit,
                    audience = audience,
                    mutationId = mutationId,
                )
            }.onSuccess { updated ->
                mutationIntents.complete(intent)
                applyAnnotation(userBookId, updated)
                loadSharedClubBook(clubId, clubBookId, force = true)
                finishLibraryMutation(userBookId, copy.text("reactionsHidden", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "reactionsHideFailed")
                showToast("reactionsHideFailed")
            }
        }
    }

    fun deleteBookNote(userBookId: String, deletion: BookNoteDeletion) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId }
        if (entry?.userBook?.annotations == null) return
        val currentNotes = entry.notes
        // A review is not in the notes list, so only a note's snapshot is validated.
        val deletesReview = entry.noteAnnotations.any { it.annotationId == deletion.annotationId && it.isReview }
        if ((!deletesReview && deletion.remainingNotes(currentNotes) == null) || deletion.annotationId.isNullOrBlank()) {
            setLibraryError(userBookId, copy.text("bookNoteDeleteFailed", mutableState.value.language))
            showToast("bookNoteDeleteFailed")
            return
        }
        val annotationId = deletion.annotationId ?: return
        val intent = userBookAnnotationDeleteIntent(userBookId, annotationId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.deleteUserBookAnnotation(userBookId, annotationId, mutationId)
            }.onSuccess {
                mutationIntents.complete(intent)
                removeAnnotation(userBookId, annotationId)
                finishLibraryMutation(userBookId, copy.text("bookNoteDeleted", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "bookNoteDeleteFailed")
                showToast("bookNoteDeleteFailed")
            }
        }
    }

    fun removeBook(userBookId: String) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val intent = userBookDeleteIntent(userBookId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.deleteUserBook(userBookId, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    refreshClubProjectionsAfterLibraryMutation(userBookId)
                    mutableState.update { current ->
                        popDetail(current).copy(
                            product = current.product.copy(
                                library = current.product.library.copy(
                                    entries = current.product.library.entries.filterNot { it.id == userBookId },
                                    mutatingIds = current.product.library.mutatingIds - userBookId,
                                ),
                                sheet = null,
                                sheetBackStack = emptyList(),
                            )
                        )
                    }
                }
                .onFailure { error ->
                    mutationIntents.fail(intent, error)
                    setLibraryError(userBookId, error, "bookUpdateFailed")
                }
        }
    }

    fun deleteReading(userBookId: String, recordId: String) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val intent = readingDeleteIntent(recordId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.deleteReadingRecord(recordId, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    removeReadingRecordLocally(userBookId, recordId)
                    finishLibraryMutation(userBookId, copy.text("bookReadingDeleted", mutableState.value.language))
                    closeAllSheets()
                }
                .onFailure { error ->
                    mutationIntents.fail(intent, error)
                    setLibraryError(userBookId, error, "bookReadingDeleteFailed")
                }
        }
    }

    /** Adds the selected ClubBook to the personal shelf without starting a ClubReading.
     * Shared-reading membership is a separate server decision exposed by the round screen.
     */
    fun addClubBookToLibrary(source: String, externalId: String) {
        if (source != "google_books") return
        val normalizedExternalId = externalId.trim()
        if (normalizedExternalId.isEmpty()) return
        val library = mutableState.value.product.library
        if (library.addingExternalBookId != null) return
        if (library.entries.any {
                it.book.source == source && it.book.externalId == normalizedExternalId
            }) return

        val intent = userBookAddIntent(normalizedExternalId)
        val mutationId = mutationIdOrNull(intent) ?: return
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(
                        addingExternalBookId = normalizedExternalId,
                        externalBookAddError = null,
                    )
                )
            )
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.addUserBook(
                    externalId = normalizedExternalId,
                    mutationId = mutationId,
                )
            }.onSuccess { userBook ->
                mutationIntents.complete(intent)
                insertUserBook(userBook)
                refreshClubProjectionsAfterLibraryMutation(userBook.id)
                mutableState.update { current ->
                    current.copy(
                        product = current.product.copy(
                            library = current.product.library.copy(
                                addingExternalBookId = null,
                                externalBookAddError = null,
                            )
                        )
                    )
                }
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                mutableState.update { current ->
                    current.copy(
                        product = current.product.copy(
                            library = current.product.library.copy(
                                addingExternalBookId = null,
                                externalBookAddError = copy.apiErrorMessage(
                                    code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
                                        ?.code
                                        ?.rawValue,
                                    language = current.language,
                                    fallback = copy.text("searchAddFailed", current.language),
                                ),
                            )
                        )
                    )
                }
            }
        }
    }

    internal data class PendingCompletionCorrection(
        val userBookId: String,
        val oldRecordId: String,
        val deletionIntent: MutationIntent,
        val replacementIntent: MutationIntent,
        val deletionCompleted: Boolean,
    )

    internal val pendingCompletionCorrections = mutableMapOf<String, PendingCompletionCorrection>()

    /** A missing old record proves an ambiguous correction DELETE already took effect. */
    internal fun markAbsentCorrectionDeletions() {
        val entries = mutationIntents.allIntents()
        entries.asSequence()
            .filter {
                it.operation == "reading.correction.create" &&
                    it.phase in setOf(MutationPhase.Pending, MutationPhase.Retryable, MutationPhase.Expired)
            }
            .groupBy { it.target }
            .values
            .mapNotNull { it.lastOrNull() }
            .forEach { replacement ->
                val oldRecordId = replacement.payload ?: return@forEach
                val book = mutableState.value.product.library.entries
                    .firstOrNull { it.id == replacement.target } ?: return@forEach
                if (book.history.any { it.id == oldRecordId } || book.currentRecord?.id == oldRecordId) {
                    return@forEach
                }
                val deletion = entries.asReversed()
                    .firstOrNull {
                        it.operation == "reading.correction.delete" &&
                            it.target == oldRecordId &&
                            it.payload == replacement.target &&
                            it.phase in setOf(
                                MutationPhase.Pending,
                                MutationPhase.Retryable,
                                MutationPhase.Expired,
                            )
                    }
                deletion?.let {
                    mutationIntents.mark(it, MutationPhase.Completed)
                }
                val currentRecord = book.currentRecord
                if (currentRecord != null &&
                    currentRecord.id != oldRecordId &&
                    currentRecord.readingStatus in setOf(
                        ReadingStatus.Reading,
                        ReadingStatus.Paused,
                        ReadingStatus.Unknown,
                    )
                ) {
                    mutationIntents.mark(replacement, MutationPhase.Completed)
                    pendingCompletionCorrections.remove(replacement.target)
                } else if (deletion != null) {
                    pendingCompletionCorrections[replacement.target]?.let { pending ->
                        pendingCompletionCorrections[replacement.target] = pending.copy(deletionCompleted = true)
                    }
                }
            }
        syncPendingCompletionCorrectionState()
    }

    private fun syncPendingCompletionCorrectionState() {
        val pending = pendingCompletionCorrectionBookIds()
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(pendingCompletionCorrectionIds = pending),
                )
            )
        }
    }

    internal fun pendingCompletionCorrectionBookIds(): Set<String> {
        val intents = mutationIntents.allIntents()
        return intents.asSequence()
            .filter {
                it.operation == "reading.correction.create" &&
                    !it.payload.isNullOrBlank()
            }
            .groupBy { it.target }
            .mapNotNull { (bookID, replacements) ->
                val replacement = replacements.lastOrNull() ?: return@mapNotNull null
                if (replacement.phase !in setOf(
                        MutationPhase.Pending,
                        MutationPhase.Retryable,
                        MutationPhase.Expired,
                    )
                ) return@mapNotNull null
                val deletion = intents.asReversed().firstOrNull {
                    it.operation == "reading.correction.delete" &&
                        it.target == replacement.payload && it.payload == bookID
                }
                if (deletion?.phase !in setOf(
                        MutationPhase.Pending,
                        MutationPhase.Retryable,
                        MutationPhase.Completed,
                        MutationPhase.Expired,
                    )
                ) return@mapNotNull null
                bookID
            }
            .toSet()
    }

    internal fun joinLibrary(
        userBooks: List<UserBook>,
        records: List<ReadingRecord>,
    ): List<LibraryEntry> {
        val grouped = records.groupBy(ReadingRecord::userBookId)
        return userBooks.map { userBook ->
            val history = grouped[userBook.id].orEmpty().sortedByDescending(ReadingRecord::updatedAt)
            LibraryEntry(userBook, history.firstOrNull(), history)
        }.sortedWith(compareByDescending<LibraryEntry> { it.lastActivity })
    }

    private fun applyUserBook(userBook: UserBook) {
        mutableState.update { current ->
            val entries = current.product.library.entries.map { entry ->
                if (entry.id == userBook.id) {
                    entry.copy(
                        userBook = userBook.copy(
                            annotations = userBook.annotations ?: entry.userBook.annotations,
                            notes = userBook.notes ?: entry.userBook.notes,
                        ),
                        notesLoadFailed = false,
                    )
                } else entry
            }
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(entries = entries)
                )
            )
        }
    }

    internal fun preserveHydratedNotes(
        fresh: List<LibraryEntry>,
        previous: List<LibraryEntry>,
    ): List<LibraryEntry> = fresh.map { entry ->
        val old = previous.firstOrNull { it.id == entry.id }
        if (entry.userBook.annotations == null && old?.notesLoaded == true
        ) {
            entry.copy(userBook = entry.userBook.copy(
                notes = old.userBook.notes,
                annotations = old.userBook.annotations,
            ))
        } else {
            entry
        }
    }

    private fun applyAnnotation(userBookId: String, annotation: UserBookAnnotation) {
        mutableState.update { current ->
            val entries = current.product.library.entries.map { entry ->
                if (entry.id != userBookId) return@map entry
                // A successful PATCH/POST response is authoritative. Replace the optimistic
                // row by ID so an updated reaction/audience cannot be shadowed by the stale
                // cached copy that was already in the list.
                val annotations = (entry.userBook.annotations.orEmpty()
                    .filterNot { it.annotationId == annotation.annotationId } + annotation)
                    .sortedByDescending(UserBookAnnotation::createdAt)
                entry.copy(userBook = entry.userBook.copy(
                    annotations = annotations,
                    notes = annotations.noteTexts(),
                ))
            }
            current.copy(product = current.product.copy(library = current.product.library.copy(entries = entries)))
        }
    }

    private fun removeAnnotation(userBookId: String, annotationId: String) {
        mutableState.update { current ->
            val entries = current.product.library.entries.map { entry ->
                if (entry.id != userBookId) return@map entry
                val annotations = entry.userBook.annotations.orEmpty()
                    .filterNot { it.annotationId == annotationId }
                entry.copy(userBook = entry.userBook.copy(
                    annotations = annotations,
                    notes = annotations.noteTexts(),
                ))
            }
            current.copy(product = current.product.copy(library = current.product.library.copy(entries = entries)))
        }
    }

    internal fun insertUserBook(userBook: UserBook) {
        mutableState.update { current ->
            val existing = current.product.library.entries.firstOrNull { it.id == userBook.id }
            val entry = existing?.copy(userBook = userBook)
                ?: LibraryEntry(userBook, currentRecord = null, history = emptyList())
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(
                        entries = listOf(entry) + current.product.library.entries.filterNot { it.id == userBook.id }
                    )
                )
            )
        }
    }

    private fun applyReadingRecord(
        record: ReadingRecord,
        removeRecordId: String? = null,
        refreshStreak: Boolean = true,
    ) {
        // Every reading-advancing success path funnels through here; refresh the Home streak
        // explicitly rather than relying only on the ApiClient mutation hook. The day drawer
        // opts out because its progress request already refreshes through the hook.
        if (refreshStreak) loadStreak()
        mutableState.update { current ->
            val updated = current.product.library.entries.map { entry ->
                if (entry.id != record.userBookId) return@map entry
                val history = (entry.history.filterNot {
                    it.id == record.id || it.id == removeRecordId
                } + record).sortedByDescending(ReadingRecord::updatedAt)
                entry.copy(currentRecord = record, history = history)
            }
            val promoted = updated.firstOrNull { it.id == record.userBookId }
            val ordered = if (promoted == null) updated else listOf(promoted) + updated.filterNot { it.id == promoted.id }
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(entries = ordered)
                )
            )
        }
    }

    private fun removeReadingRecordLocally(userBookId: String, recordId: String) {
        loadStreak()
        mutableState.update { current ->
            val entries = current.product.library.entries.map { entry ->
                if (entry.id != userBookId) return@map entry
                val history = entry.history.filterNot { it.id == recordId }
                entry.copy(
                    currentRecord = if (entry.currentRecord?.id == recordId) {
                        history.maxByOrNull(ReadingRecord::updatedAt)
                    } else {
                        entry.currentRecord
                    },
                    history = history,
                )
            }
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(entries = entries)
                )
            )
        }
    }

    suspend fun loadProgressHistory(recordId: String, order: ProgressHistorySort, page: Int): ProgressHistory =
        productRepository.progressHistory(recordId, order, page)
}
