package com.bookclub.app.feature.userbook.state

import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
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
import com.bookclub.app.feature.library.LibraryHost
import com.bookclub.app.feature.userbook.components.BookPageSheet
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class ReadingController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
    private val ledger: CompletionCorrectionLedger,
    helpers: SessionHelpers,
    host: LibraryHost,
) : SessionHelpers by helpers, LibraryHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope

    fun updateBookPage(userBookId: String, page: Int, finish: Boolean, readAt: PartialDate? = null) {
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        val accountID = (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return
        val capturedSessionGeneration = store.sessionGeneration
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val bounded = page.coerceIn(0, entry.pageCount.coerceAtLeast(0))
        val reusableRecord = entry.currentRecord?.takeIf {
            it.readingStatus in setOf(ReadingStatus.Reading, ReadingStatus.Paused, ReadingStatus.Unknown)
        }
        val pageAdvancesActivity = bounded > (reusableRecord?.currentPage ?: 0)
        val completionAdvancesActivity = finish && reusableRecord?.readingStatus != ReadingStatus.Completed
        val createIntent = readingCreateIntent(userBookId)
        var progressIntent: MutationIntent? = null
        var transitionIntent: MutationIntent? = null
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            var createAccepted = false
            var progressAccepted: ReadingRecord? = null
            var transitionStarted = false
            try {
                if (pageAdvancesActivity || completionAdvancesActivity) {
                    prepareReadingTimeZoneForMutation(userBookId, accountID, capturedSessionGeneration)
                }
                val startingRecord = reusableRecord ?: productRepository.createReadingRecord(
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
        val accountID = (mutableState.value.session as? SessionState.Authenticated)?.user?.id
        val capturedSessionGeneration = store.sessionGeneration
        val record = entry?.currentRecord?.takeIf { it.readingStatus == ReadingStatus.Reading }
        if (record == null || accountID == null || userBookId in mutableState.value.product.library.mutatingIds) {
            onResult(Result.failure(IllegalStateException("The book cannot take progress right now")))
            return
        }
        val intent = readingProgressIntent(record.id, page, readAt)
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            try {
                prepareReadingTimeZoneForMutation(userBookId, accountID, capturedSessionGeneration)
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
        if (ledger.recoverableCompletionCorrection(userBookId) != null) {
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
        val accountID = if (transition == ReadingTransition.Complete) {
            (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return
        } else null
        val capturedSessionGeneration = store.sessionGeneration
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val intent = readingTransitionIntent(record.id, transition.name)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                if (accountID != null) {
                    prepareReadingTimeZoneForMutation(userBookId, accountID, capturedSessionGeneration)
                }
                productRepository.transitionReading(record.id, transition, mutationId)
            }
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
        val recovered = ledger.pendingCompletionCorrections[userBookId]
            ?: ledger.recoverableCompletionCorrection(userBookId)
        if (recovered != null) {
            runCompletionCorrection(requireNotNull(recovered))
            return
        }
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        val record = entry.currentRecord?.takeIf { it.readingStatus == ReadingStatus.Completed } ?: return
        ledger.beginCompletionCorrection(userBookId, record.id)?.let(::runCompletionCorrection)
    }

    private fun runCompletionCorrection(pending: PendingCompletionCorrection) {
        ledger.pendingCompletionCorrections[pending.userBookId] = pending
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
                    ledger.pendingCompletionCorrections[pending.userBookId] = pending.copy(deletionCompleted = true)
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
                ledger.pendingCompletionCorrections.remove(pending.userBookId)
                ledger.syncPendingCompletionCorrectionState()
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
                        ledger.pendingCompletionCorrections.remove(pending.userBookId)
                    }
                }
                setLibraryError(
                    pending.userBookId,
                    error,
                    "bookCompletionCorrectionFailed",
                )
                ledger.syncPendingCompletionCorrectionState()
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

    private suspend fun prepareReadingTimeZoneForMutation(
        userBookId: String,
        accountID: String,
        capturedSessionGeneration: Long,
    ) {
        withReadingMutationCancellationCleanup(
            isCurrentSession = {
                store.sessionGeneration == capturedSessionGeneration &&
                    (mutableState.value.session as? SessionState.Authenticated)?.user?.id == accountID
            },
            clearBusyState = { setLibraryMutation(userBookId, false) },
        ) {
            store.synchronizeReadingTimeZone(accountID, capturedSessionGeneration)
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

internal suspend fun <T> withReadingMutationCancellationCleanup(
    isCurrentSession: () -> Boolean,
    clearBusyState: () -> Unit,
    block: suspend () -> T,
): T = try {
    block()
} catch (error: CancellationException) {
    if (isCurrentSession()) clearBusyState()
    throw error
}
