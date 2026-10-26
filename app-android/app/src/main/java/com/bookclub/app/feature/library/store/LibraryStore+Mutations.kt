package com.bookclub.app.feature.library.store

import com.bookclub.app.core.auth.pendingmutations.PendingMutationExpiredError
import com.bookclub.app.core.auth.pendingmutations.PendingMutationFieldClassification
import com.bookclub.app.core.auth.pendingmutations.PendingMutationIntentDescriptor
import com.bookclub.app.core.auth.pendingmutations.PendingMutationPhase
import com.bookclub.app.core.auth.pendingmutations.PendingMutationRecovery
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.userbook.models.ReadingStatus
import kotlinx.coroutines.CancellationException
import java.time.Instant
import java.util.UUID

fun LibraryStore.clearPendingMutationJournal() {
    pendingMutationIDs.clear()
    pendingCompletionCorrections.clear()
    activeAccountID?.let { pendingMutationJournal?.clear(it) }
}

fun LibraryStore.clearPendingCompletionCorrections() {
    pendingCompletionCorrections.clear()
}

fun LibraryStore.bindPendingMutationAccount(accountID: String?) {
    bindAccount(accountID)
}

fun LibraryStore.recoverablePendingMutations(): List<PendingMutationRecovery> =
    activeAccountID?.let { pendingMutationJournal?.recoverableIntents(it) }.orEmpty()

fun LibraryStore.hasPendingCompletionCorrection(forBookID: String): Boolean =
    forBookID in pendingCompletionCorrections || recoverableCompletionCorrection(forBookID) != null

internal fun LibraryStore.recoverableCompletionCorrection(forBookID: String): Pair<LibraryStore.PendingCompletionCorrection, String>? {
    val accountID = activeAccountID ?: return null
    val replacement = pendingMutationJournal?.allIntents(accountID)?.lastOrNull {
        it.operation in setOf("reading.correction.start", "reading.correction.create") &&
            it.target == forBookID && it.payload != null
    } ?: return null
    if (replacement.phase !in setOf(PendingMutationPhase.Pending, PendingMutationPhase.Retryable, PendingMutationPhase.Expired)) return null
    val oldRecordID = replacement.payload ?: return null
    val deletion = pendingMutationJournal?.latest(correctionDeletionIntent(forBookID, oldRecordID), accountID) ?: return null
    if (deletion.phase !in setOf(
            PendingMutationPhase.Pending,
            PendingMutationPhase.Retryable,
            PendingMutationPhase.Completed,
            PendingMutationPhase.Expired,
        )) return null
    return LibraryStore.PendingCompletionCorrection(
        bookID = forBookID,
        oldRecordID = oldRecordID,
        deletionMutationID = deletion.mutationID,
        replacementMutationID = replacement.mutationID,
        deletionCompleted = deletion.phase == PendingMutationPhase.Completed,
    ) to accountID
}

fun LibraryStore.correctionDeletionIntent(bookID: String, oldRecordID: String) =
    PendingMutationIntentDescriptor.safe("reading.correction.delete", oldRecordID, bookID)

fun LibraryStore.correctionReplacementIntent(bookID: String, oldRecordID: String): PendingMutationIntentDescriptor {
    val accountID = activeAccountID.orEmpty()
    val legacy = PendingMutationIntentDescriptor.safe("reading.correction.create", bookID, oldRecordID)
    val legacyAttempt = pendingMutationJournal?.latest(legacy, accountID)
    val operation = if (legacyAttempt?.phase in setOf(
            PendingMutationPhase.Pending,
            PendingMutationPhase.Retryable,
            PendingMutationPhase.Expired,
        )
    ) "reading.correction.create" else "reading.correction.start"
    return PendingMutationIntentDescriptor.safe(operation, bookID, oldRecordID)
}

fun LibraryStore.mutationID(forKey: String): String {
    val intent = PendingMutationIntentDescriptor.library(forKey)
    return mutationID(forKey, intent)
}

fun LibraryStore.mutationID(forIntent: PendingMutationIntentDescriptor): String =
    mutationID("descriptor:${forIntent.key}", forIntent)

private fun LibraryStore.mutationID(key: String, intent: PendingMutationIntentDescriptor?): String {
    val accountID = activeAccountID.orEmpty()
    if (intent?.classification == PendingMutationFieldClassification.Safe &&
        pendingMutationJournal?.isExpired(intent, accountID) == true) {
        updateState { it.copy(mutationReconciliationRequired = true) }
        throw PendingMutationExpiredError(intent.operation, intent.target)
    }
    pendingMutationIDs[key]?.let { return it }
    val mutationID = if (intent?.classification == PendingMutationFieldClassification.Safe) {
        pendingMutationJournal?.mutationID(intent, accountID)
    } else null
    val created = mutationID ?: UUID.randomUUID().toString()
    pendingMutationIDs[key] = created
    if (intent?.classification == PendingMutationFieldClassification.Safe) {
        pendingMutationJournal?.save(created, intent, accountID, Instant.now())
    }
    return created
}

fun LibraryStore.completeMutation(forKey: String) {
    val mutationID = pendingMutationIDs.remove(forKey) ?: return
    val intent = PendingMutationIntentDescriptor.library(forKey) ?: return
    markMutation(mutationID, intent, PendingMutationPhase.Completed)
}

fun LibraryStore.completeMutation(forIntent: PendingMutationIntentDescriptor) {
    val key = "descriptor:${forIntent.key}"
    val mutationID = pendingMutationIDs.remove(key) ?: return
    markMutation(mutationID, forIntent, PendingMutationPhase.Completed)
}

fun LibraryStore.settleFailedMutation(forKey: String, error: Throwable) {
    val mutationID = pendingMutationIDs[forKey] ?: return
    val intent = PendingMutationIntentDescriptor.library(forKey) ?: return
    val retryable = error.isAmbiguousLibraryMutation()
    markMutation(mutationID, intent, if (retryable) PendingMutationPhase.Retryable else PendingMutationPhase.Abandoned)
    if (!retryable) pendingMutationIDs.remove(forKey)
}

fun LibraryStore.settleFailedMutation(forIntent: PendingMutationIntentDescriptor, error: Throwable) {
    val key = "descriptor:${forIntent.key}"
    val mutationID = pendingMutationIDs[key] ?: return
    val retryable = error.isAmbiguousLibraryMutation()
    if (forIntent.classification == PendingMutationFieldClassification.Safe) {
        markMutation(mutationID, forIntent, if (retryable) PendingMutationPhase.Retryable else PendingMutationPhase.Abandoned)
    }
    if (!retryable) pendingMutationIDs.remove(key)
}

private fun LibraryStore.markMutation(
    mutationID: String,
    intent: PendingMutationIntentDescriptor,
    phase: PendingMutationPhase,
) {
    val accountID = activeAccountID ?: return
    if (intent.classification == PendingMutationFieldClassification.Safe) {
        pendingMutationJournal?.mark(mutationID, intent, accountID, phase)
    }
}

private fun Throwable.isAmbiguousLibraryMutation(): Boolean =
    this is CancellationException || this is java.io.IOException ||
        (this as? ApiCallException)?.failure is ApiFailure.Transport

/** A successful response invalidates a pre-mutation full-list request before refreshing. */
fun LibraryStore.acceptPersonalMutationBoundary(): Long {
    if (!hasLoaded && isLoading) {
        initialLoadRecoveryPending = true
        loadTask?.cancel()
    }
    val generation = beginReload()
    updateState { it.copy(isLoading = false) }
    return generation
}

/** Records are never optimistic: the server response is the new local authority. */
fun LibraryStore.applyAcceptedRecord(record: com.bookclub.app.feature.userbook.models.APIReadingRecord, removingRecordID: String? = null) =
    apply(record, removingRecordID)

fun LibraryStore.markMutationReconciliationComplete() =
    updateState { it.copy(mutationReconciliationRequired = false) }

fun LibraryStore.markMutationReconciliationRequired() =
    updateState { it.copy(mutationReconciliationRequired = true) }

fun LibraryStore.markCorrectionDeletionCompleted(bookID: String, oldRecordID: String, deletionMutationID: String, replacementMutationID: String) {
    pendingCompletionCorrections[bookID] = LibraryStore.PendingCompletionCorrection(
        bookID,
        oldRecordID,
        deletionMutationID,
        replacementMutationID,
        deletionCompleted = true,
    )
}

fun LibraryStore.currentRecordIsOpen(forBookID: String): Boolean =
    book(forBookID)?.record?.status in setOf(ReadingStatus.reading, ReadingStatus.paused, ReadingStatus.unknown)

fun LibraryStore.beginReloadForMutation(): Long = acceptPersonalMutationBoundary()

fun LibraryStore.removeCurrentRecord(bookID: String, recordID: String) {
    updateState { state ->
        state.copy(books = state.books.map { entry ->
            if (entry.id != bookID) entry else entry.copy(
                record = entry.record?.takeUnless { it.id == recordID },
                history = entry.history.filterNot { it.id == recordID },
            )
        })
    }
}

fun LibraryStore.expiredPendingMutations(): List<PendingMutationRecovery> =
    activeAccountID?.let { pendingMutationJournal?.expiredIntents(it) }.orEmpty()

/** Book IDs whose correction replacement still needs an explicit retry, including pre-Store journal entries. */
fun LibraryStore.pendingCompletionCorrectionBookIDs(): Set<String> {
    val accountID = activeAccountID ?: return pendingCompletionCorrections.keys.toSet()
    val recoverable = pendingMutationJournal?.allIntents(accountID).orEmpty()
        .asSequence()
        .filter { it.operation in setOf("reading.correction.start", "reading.correction.create") }
        .groupBy(PendingMutationRecovery::target)
        .mapNotNull { (bookID, attempts) ->
            val replacement = attempts.lastOrNull() ?: return@mapNotNull null
            if (replacement.phase !in setOf(
                    PendingMutationPhase.Pending,
                    PendingMutationPhase.Retryable,
                    PendingMutationPhase.Expired,
                ) || replacement.payload.isNullOrBlank()
            ) null else bookID
        }
        .toSet()
    return recoverable + pendingCompletionCorrections.keys
}

/** Reconciles an accepted correction DELETE after the authoritative shelf reload. */
fun LibraryStore.markAbsentCorrectionDeletions() {
    val accountID = activeAccountID ?: return
    val journal = pendingMutationJournal ?: return
    val all = journal.allIntents(accountID)
    val replacements = all.asSequence()
        .filter {
            it.operation in setOf("reading.correction.start", "reading.correction.create") &&
                it.phase in setOf(PendingMutationPhase.Pending, PendingMutationPhase.Retryable, PendingMutationPhase.Expired)
        }
        .groupBy(PendingMutationRecovery::target)
        .values
        .mapNotNull { it.lastOrNull() }
    replacements.forEach { replacement ->
        val oldRecordID = replacement.payload ?: return@forEach
        val current = book(replacement.target) ?: return@forEach
        if (current.history.any { it.id == oldRecordID } || current.record?.id == oldRecordID) return@forEach

        val replacementIntent = PendingMutationIntentDescriptor.safe(
            operation = replacement.operation,
            target = replacement.target,
            payload = oldRecordID,
        )
        val deletionIntent = correctionDeletionIntent(replacement.target, oldRecordID)
        val deletion = all.lastOrNull {
            it.operation == deletionIntent.operation &&
                it.target == deletionIntent.target &&
                it.payload == deletionIntent.payload
        } ?: return@forEach
        if (deletion.phase in setOf(PendingMutationPhase.Pending, PendingMutationPhase.Retryable, PendingMutationPhase.Expired)) {
            journal.mark(deletion.mutationID, deletionIntent, accountID, PendingMutationPhase.Completed)
        }
        val currentRecord = current.record
        if (currentRecord != null && currentRecord.id != oldRecordID && currentRecord.status in setOf(
                com.bookclub.app.feature.userbook.models.ReadingStatus.reading,
                com.bookclub.app.feature.userbook.models.ReadingStatus.paused,
                com.bookclub.app.feature.userbook.models.ReadingStatus.unknown,
            )
        ) {
            journal.mark(replacement.mutationID, replacementIntent, accountID, PendingMutationPhase.Completed)
            pendingCompletionCorrections.remove(replacement.target)
        } else {
            val existing = pendingCompletionCorrections[replacement.target]
            if (existing != null) pendingCompletionCorrections[replacement.target] = existing.copy(deletionCompleted = true)
        }
    }
}

