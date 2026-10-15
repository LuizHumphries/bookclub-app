package com.bookclub.app.feature.userbook.state

import com.bookclub.app.app.*
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.coroutines.flow.update

internal data class PendingCompletionCorrection(
    val userBookId: String,
    val oldRecordId: String,
    val deletionIntent: MutationIntent,
    val replacementIntent: MutationIntent,
    val deletionCompleted: Boolean,
)

/** Bookkeeping for the two-phase completion correction (DELETE then replacement create) and its recovery. */
internal class CompletionCorrectionLedger(
    store: SessionStore,
    private val mutationIntents: MutationIntentStore,
    helpers: SessionHelpers,
) : SessionHelpers by helpers {
    private val mutableState = store.mutableState

    internal val pendingCompletionCorrections = mutableMapOf<String, PendingCompletionCorrection>()

    internal fun beginCompletionCorrection(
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

    internal fun recoverableCompletionCorrection(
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

    internal fun syncPendingCompletionCorrectionState() {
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
}
