package com.bookclub.app.app

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.PageReactionContentInput
import com.bookclub.app.core.product.semanticFingerprint
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.CredentialStore
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** A descriptor is the only input accepted by the protected journal. */
enum class MutationFieldClassification { Safe, Sensitive }

data class MutationIntent(
    val operation: String,
    val target: String,
    val payload: String? = null,
    val classification: MutationFieldClassification = MutationFieldClassification.Safe,
) {
    val key: String = listOf(operation, target, payload.orEmpty()).joinToString("\u001F")

    companion object {
        fun safe(operation: String, target: String, payload: String? = null) =
            MutationIntent(operation, target, payload, MutationFieldClassification.Safe)

        fun sensitive(operation: String, target: String, payload: String? = null) =
            MutationIntent(operation, target, payload, MutationFieldClassification.Sensitive)
    }
}

enum class MutationPhase { Pending, Retryable, Completed, Abandoned, Expired }

data class PendingMutationRecovery(
    val accountId: String,
    val operation: String,
    val target: String,
    val payload: String? = null,
    val mutationId: String,
    val createdAtEpochMillis: Long,
    val phase: MutationPhase,
)

class MutationIntentExpiredException(
    val operation: String,
    val target: String,
) : IllegalStateException(
    "Pending mutation $operation for $target needs explicit reconciliation before retry",
)

@Serializable
private data class PendingMutationJournalEntry(
    val accountId: String,
    val operation: String,
    val target: String,
    val payload: String? = null,
    val mutationId: String,
    val createdAtEpochMillis: Long,
    val phase: String,
)

@Serializable
private data class PendingMutationJournalDocument(
    val version: Int = 3,
    val entries: List<PendingMutationJournalEntry> = emptyList(),
)

/**
 * Owns the idempotency key for one explicit user intent.
 *
 * A response-less request may already have committed on the server, so an explicit
 * retry replays the same key. A deterministic response ends that attempt, and dismissing
 * its UI abandons the key just like the iOS coordinators do.
 */
class MutationIntentStore(
    private val idProvider: () -> String = ProductRepository::mutationId,
    private val credentialStore: CredentialStore? = null,
    private val nowEpochMillis: () -> Long = System::currentTimeMillis,
    private val maxEntries: Int = MAX_ENTRIES,
) {
    private val pendingIds = mutableMapOf<String, String>()
    private val json = Json { ignoreUnknownKeys = true }
    private var accountId: String? = null
    var onExpired: ((MutationIntent) -> Unit)? = null

    /** Selects the authenticated account whose pending IDs this instance may reuse. */
    fun setAccount(accountId: String?) {
        val normalized = accountId?.trim()?.takeIf(String::isNotEmpty)
        if (this.accountId == normalized) return

        pendingIds.clear()
        this.accountId?.let { previousAccount ->
            writeJournal(readJournal().filterNot { it.accountId == previousAccount })
        }
        this.accountId = normalized
    }

    /** Legacy/unclassified intents remain launch-memory-only by design. */
    fun idFor(intent: String): String = pendingIds.getOrPut(intent, idProvider)

    fun idFor(intent: MutationIntent): String {
        pendingIds[intent.key]?.let { currentID ->
            if (isExpired(intent)) {
                onExpired?.invoke(intent)
                throw MutationIntentExpiredException(intent.operation, intent.target)
            }
            return currentID
        }

        val recovered = recover(intent)
        if (recovered == null && isExpired(intent)) {
            onExpired?.invoke(intent)
            throw MutationIntentExpiredException(intent.operation, intent.target)
        }
        val mutationId = recovered?.mutationId ?: idProvider()
        if (recovered == null) persist(intent, mutationId, MutationPhase.Pending)
        else persistExisting(intent, MutationPhase.Pending, mutationId)
        pendingIds[intent.key] = mutationId
        return mutationId
    }

    fun complete(intent: String) {
        pendingIds.remove(intent)
    }

    fun complete(intent: MutationIntent) {
        val mutationId = pendingIds.remove(intent.key)
        persistExisting(intent, MutationPhase.Completed, mutationId)
    }

    fun fail(intent: String, error: Throwable) {
        if (!error.hasAmbiguousOutcome()) complete(intent)
    }

    fun fail(intent: MutationIntent, error: Throwable) {
        // Expiry is a reconciliation boundary, not a server response. Preserve the
        // original journal identity until the user refreshes the affected projection.
        if (error is MutationIntentExpiredException) return
        if (error.hasAmbiguousOutcome()) {
            pendingIds[intent.key]?.let { mutationId ->
                persistExisting(intent, MutationPhase.Retryable, mutationId)
            }
        } else {
            complete(intent)
        }
    }

    /** Keeps a safe intent available for an explicit retry after a deterministic response. */
    internal fun retainForExplicitRetry(intent: MutationIntent) {
        if (intent.classification != MutationFieldClassification.Safe) return
        pendingIds[intent.key]?.let { mutationId ->
            persistExisting(intent, MutationPhase.Retryable, mutationId)
        }
    }

    fun abandon(intent: String) {
        pendingIds.remove(intent)
    }

    fun abandon(intent: MutationIntent) {
        val mutationId = pendingIds.remove(intent.key)
        persistExisting(intent, MutationPhase.Abandoned, mutationId)
    }

    fun clear() {
        pendingIds.clear()
        val currentAccount = accountId
        if (currentAccount != null) {
            writeJournal(readJournal().filterNot { it.accountId == currentAccount })
        }
        accountId = null
    }

    internal fun pendingId(intent: String): String? = pendingIds[intent]

    /** Returns the newest journal phase for an exact safe intent, including completed history. */
    internal fun latest(intent: MutationIntent): PendingMutationRecovery? {
        if (intent.classification != MutationFieldClassification.Safe) return null
        val currentAccount = accountId ?: return null
        return readJournal()
            .mapNotNull { it.toRecoveryOrNull() }
            .lastOrNull { it.accountId == currentAccount && it.matches(intent) }
    }

    internal fun hasAmbiguousOutcome(error: Throwable): Boolean = error.hasAmbiguousOutcome()

    /** Returns restart-recoverable safe intent identities, including exact safe payloads. */
    fun recoverableIntents(): List<PendingMutationRecovery> {
        val currentAccount = accountId ?: return emptyList()
        return readJournal()
            .filter { it.accountId == currentAccount }
            .mapNotNull { it.toRecoveryOrNull() }
            .filter { it.phase == MutationPhase.Pending || it.phase == MutationPhase.Retryable }
            .filter { nowEpochMillis() - it.createdAtEpochMillis <= MAX_AGE_MILLIS }
    }

    /** An expired safe intent must be explicitly acknowledged before a new ID is minted. */
    fun isExpired(intent: MutationIntent): Boolean = expiredIntent(intent) != null

    fun expiredIntents(): List<PendingMutationRecovery> {
        val currentAccount = accountId ?: return emptyList()
        return readJournal()
            .filter { it.accountId == currentAccount }
            .mapNotNull { it.toRecoveryOrNull() }
            .filter { it.phase == MutationPhase.Pending || it.phase == MutationPhase.Retryable }
            .filter { nowEpochMillis() - it.createdAtEpochMillis > MAX_AGE_MILLIS }
            .map { it.copy(phase = MutationPhase.Expired) }
    }

    internal fun allIntents(): List<PendingMutationRecovery> {
        val currentAccount = accountId ?: return emptyList()
        return readJournal()
            .filter { it.accountId == currentAccount }
            .mapNotNull { it.toRecoveryOrNull() }
    }

    /** Marks a recovered journal entry after an authoritative projection proves its effect. */
    internal fun mark(recovery: PendingMutationRecovery, phase: MutationPhase) {
        val currentAccount = accountId ?: return
        if (recovery.accountId != currentAccount) return
        val entries = readJournal().toMutableList()
        val index = entries.indexOfLast {
            it.accountId == currentAccount &&
                it.operation == recovery.operation &&
                it.target == recovery.target &&
                it.payload == recovery.payload &&
                it.mutationId == recovery.mutationId
        }
        if (index < 0) return
        entries[index] = entries[index].copy(phase = phase.name)
        writeJournal(entries)
        val key = MutationIntent.safe(recovery.operation, recovery.target, recovery.payload).key
        if (pendingIds[key] == recovery.mutationId) pendingIds.remove(key)
    }

    /** Starts a new explicit idempotency window and retains the old attempt as expired history. */
    fun reconcileExpired(intent: MutationIntent): String {
        check(intent.classification == MutationFieldClassification.Safe) {
            "Sensitive mutation intents are memory-only and do not need reconciliation"
        }
        check(isExpired(intent)) { "Mutation intent is not expired" }
        val currentAccount = accountId ?: error("An account is required to reconcile a mutation")
        val old = expiredIntent(intent) ?: error("Mutation intent is not expired")
        val entries = readJournal().toMutableList()
        val oldIndex = entries.indexOfLast {
            it.accountId == currentAccount &&
                it.operation == intent.operation &&
                it.target == intent.target &&
                it.payload == intent.payload &&
                it.mutationId == old.mutationId
        }
        if (oldIndex >= 0) entries[oldIndex] = entries[oldIndex].copy(phase = MutationPhase.Expired.name)
        val newMutationId = idProvider()
        entries += PendingMutationJournalEntry(
            accountId = currentAccount,
            operation = intent.operation,
            target = intent.target,
            payload = intent.payload,
            mutationId = newMutationId,
            createdAtEpochMillis = nowEpochMillis(),
            phase = MutationPhase.Pending.name,
        )
        writeJournal(entries)
        pendingIds[intent.key] = newMutationId
        return newMutationId
    }

    /** Retires an expired attempt after the affected domain has been refreshed. */
    fun retireExpired(intent: MutationIntent): Boolean {
        if (intent.classification != MutationFieldClassification.Safe) return false
        val currentAccount = accountId ?: return false
        val entries = readJournal().toMutableList()
        val index = entries.indexOfLast {
            it.accountId == currentAccount &&
                it.operation == intent.operation &&
                it.target == intent.target &&
                it.payload == intent.payload &&
                (it.phase == MutationPhase.Pending.name || it.phase == MutationPhase.Retryable.name) &&
                nowEpochMillis() - it.createdAtEpochMillis > MAX_AGE_MILLIS
        }
        if (index < 0) return false
        entries[index] = entries[index].copy(phase = MutationPhase.Expired.name)
        writeJournal(entries)
        pendingIds.remove(intent.key)
        return true
    }

    private fun recover(intent: MutationIntent): PendingMutationRecovery? {
        if (intent.classification != MutationFieldClassification.Safe) return null
        val currentAccount = accountId ?: return null
        return recoverableIntents().lastOrNull {
            it.accountId == currentAccount &&
                it.operation == intent.operation &&
                it.target == intent.target &&
                it.payload == intent.payload
        }
    }

    private fun expiredIntent(intent: MutationIntent): PendingMutationRecovery? {
        if (intent.classification != MutationFieldClassification.Safe) return null
        val currentAccount = accountId ?: return null
        return readJournal()
            .filter { it.accountId == currentAccount }
            .mapNotNull { it.toRecoveryOrNull() }
            .lastOrNull {
                it.operation == intent.operation &&
                    it.target == intent.target &&
                    it.payload == intent.payload &&
                    (it.phase == MutationPhase.Pending || it.phase == MutationPhase.Retryable) &&
                    nowEpochMillis() - it.createdAtEpochMillis > MAX_AGE_MILLIS
            }
    }

    private fun persist(intent: MutationIntent, mutationId: String, phase: MutationPhase) {
        if (intent.classification != MutationFieldClassification.Safe) return
        val currentAccount = accountId ?: return
        val entries = readJournal().toMutableList()
        entries += PendingMutationJournalEntry(
            accountId = currentAccount,
            operation = intent.operation,
            target = intent.target,
            payload = intent.payload,
            mutationId = mutationId,
            createdAtEpochMillis = nowEpochMillis(),
            phase = phase.name,
        )
        writeJournal(entries)
    }

    private fun persistExisting(intent: MutationIntent, phase: MutationPhase, mutationId: String?) {
        if (intent.classification != MutationFieldClassification.Safe) return
        val currentAccount = accountId ?: return
        val entries = readJournal().toMutableList()
        val index = entries.indexOfLast {
            it.accountId == currentAccount &&
                it.operation == intent.operation &&
                it.target == intent.target &&
                it.payload == intent.payload &&
                it.mutationId == mutationId
        }
        if (index < 0) return
        entries[index] = entries[index].copy(phase = phase.name)
        writeJournal(entries)
    }

    private fun readJournal(): List<PendingMutationJournalEntry> {
        val encoded = credentialStore?.read(CredentialKey.PendingMutationJournal) ?: return emptyList()
        return runCatching {
            val document = json.decodeFromString<PendingMutationJournalDocument>(encoded)
            // Version 2 stored only digests, which cannot reconstruct a safe retry payload.
            // Discard it instead of treating hash-only history as durable recovery state.
            require(document.version == 3)
            document.entries.filter {
                it.accountId.isNotBlank() && it.operation.isNotBlank() &&
                    it.target.isNotBlank() && it.mutationId.isNotBlank() &&
                    it.createdAtEpochMillis > 0 && MutationPhase.entries.any { phase -> phase.name == it.phase }
            }
        }.getOrElse {
            credentialStore.delete(CredentialKey.PendingMutationJournal)
            emptyList()
        }
    }

    private fun writeJournal(entries: List<PendingMutationJournalEntry>) {
        val store = credentialStore ?: return
        runCatching {
            store.write(
                CredentialKey.PendingMutationJournal,
                json.encodeToString(PendingMutationJournalDocument(entries = trimEntries(entries))),
            )
        }
    }

    /** A soft limit: terminal history is evicted first, while unresolved entries stay. */
    private fun trimEntries(entries: List<PendingMutationJournalEntry>): List<PendingMutationJournalEntry> {
        if (entries.size <= maxEntries) return entries
        val retained = entries.toMutableList()
        while (retained.size > maxEntries) {
            val index = retained.indexOfFirst { entry ->
                when (entry.phase) {
                    MutationPhase.Completed.name,
                    MutationPhase.Abandoned.name,
                    MutationPhase.Expired.name -> {
                        val bookId = when (entry.operation) {
                            "reading.correction.create" -> entry.target
                            "reading.correction.delete" -> entry.payload
                            else -> null
                        }
                        if (bookId == null) {
                            true
                        } else {
                            // Retain the complete correction history while its newest
                            // replacement still needs an explicit retry. Evict terminal
                            // pairs as a group so an older Expired attempt cannot revive
                            // after the newest completed tombstone is removed.
                            val newestReplacement = retained.lastOrNull {
                                it.accountId == entry.accountId &&
                                    it.operation == "reading.correction.create" &&
                                    it.target == bookId
                            }
                            newestReplacement == null || newestReplacement.phase !in setOf(
                                MutationPhase.Pending.name,
                                MutationPhase.Retryable.name,
                                MutationPhase.Expired.name,
                            )
                        }
                    }
                    else -> false
                }
            }
            if (index < 0) break
            val candidate = retained[index]
            val bookId = correctionBookId(candidate)
            if (bookId != null) {
                retained.removeAll { entry ->
                    entry.accountId == candidate.accountId && correctionBookId(entry) == bookId
                }
            } else {
                retained.removeAt(index)
            }
        }
        return retained
    }

    private fun correctionBookId(entry: PendingMutationJournalEntry): String? = when (entry.operation) {
        "reading.correction.create" -> entry.target
        "reading.correction.delete" -> entry.payload
        else -> null
    }

    private fun PendingMutationJournalEntry.toRecoveryOrNull(): PendingMutationRecovery? =
        runCatching {
            PendingMutationRecovery(
                accountId = accountId,
                operation = operation,
                target = target,
                payload = payload,
                mutationId = mutationId,
                createdAtEpochMillis = createdAtEpochMillis,
                phase = MutationPhase.valueOf(phase),
            )
        }.getOrNull()

    private fun PendingMutationRecovery.matches(intent: MutationIntent): Boolean =
        operation == intent.operation &&
            target == intent.target &&
            payload == intent.payload

    private companion object {
        const val MAX_ENTRIES = 64
        const val MAX_AGE_MILLIS = 3 * 24 * 60 * 60 * 1000L
    }
}

private fun Throwable.hasAmbiguousOutcome(): Boolean =
    this is CancellationException ||
        (this as? ApiCallException)?.failure is ApiFailure.Transport

internal fun invitationAcceptIntent(token: String) =
    MutationIntent.sensitive("invitation.accept", "invitation-token", token)
internal fun invitationIssueIntent(clubId: String) = MutationIntent.safe("invitation.issue", clubId)
internal fun invitationRevokeIntent(clubId: String, invitationId: String) =
    MutationIntent.safe("invitation.revoke", "$clubId/$invitationId")
internal fun clubCreateIntent() = MutationIntent.sensitive("club.create", "new-club")
internal fun clubLifecycleIntent(clubId: String, reopen: Boolean) =
    MutationIntent.safe("club.lifecycle", clubId, if (reopen) "reopen" else "close")
internal fun clubLeaveIntent(clubId: String) = MutationIntent.safe("club.leave", clubId)
internal fun clubReadingWithdrawalIntent(clubId: String, readingId: String) =
    MutationIntent.safe("club.reading.withdraw", "$clubId/$readingId")
internal fun clubBookMutationIntent(clubId: String, clubBookId: String, action: String) =
    MutationIntent.safe("club.book.$action", "$clubId/$clubBookId")
internal fun clubBookCreateIntent(clubId: String, externalId: String, action: String = "create") =
    MutationIntent.safe("club.book.$action", clubId, externalId)
internal fun clubTransferIntent(clubId: String, candidateId: String) =
    MutationIntent.safe("club.transfer", "$clubId/$candidateId")
internal fun userBookAddIntent(externalId: String) =
    MutationIntent.safe("user-book.add", "external-book", externalId)
internal fun userBookUpdateIntent(userBookId: String, payload: String) =
    MutationIntent.sensitive("user-book.update", userBookId, payload)
internal fun userBookAnnotationCreateIntent(
    userBookId: String,
    text: String,
    audienceKey: String = "all_clubs",
) = MutationIntent.sensitive("user-book.annotation.create", userBookId, "$audienceKey:$text")
internal fun userBookReactionCreateIntent(
    userBookId: String,
    reaction: String,
    page: Int?,
    readingRecordId: String?,
    commentary: String?,
    audienceKey: String,
) = MutationIntent.sensitive(
    "user-book.annotation.reaction.create",
    userBookId,
    listOf(
        "reaction=$reaction",
        "page=${page ?: "whole"}",
        "record=${readingRecordId.orEmpty()}",
        "commentary=${commentary.orEmpty()}",
        "audience=$audienceKey",
    ).joinToString("|"),
)

/**
 * PageReaction creates are memory-only because media data URLs are sensitive and too large for
 * the durable journal. The semantic fingerprint still includes the immutable range and caption,
 * so a response-less retry reuses its UUID only for the exact draft the reader submitted.
 */
internal fun pageReactionCreateIntent(
    target: String,
    bookPage: Int,
    bookPageEnd: Int?,
    content: PageReactionContentInput,
    visibility: String,
    clubBookIds: List<String>,
) = MutationIntent.sensitive(
    operation = "page-reaction.create",
    target = target,
    payload = listOf(
        "page=$bookPage",
        "end=${bookPageEnd ?: "single"}",
        "content=${content.semanticFingerprint()}",
        "visibility=$visibility",
        "clubBooks=${clubBookIds.distinct().sorted().joinToString(",")}",
    ).joinToString("|"),
)

internal fun pageReactionDeleteIntent(target: String, bookPage: Int, reactionId: String) =
    MutationIntent.safe("page-reaction.delete", target, "$bookPage:$reactionId")

internal fun pageReactionAudienceIntent(
    target: String,
    bookPage: Int,
    reactionId: String,
    visibility: String,
    clubBookIds: List<String>,
) = MutationIntent.safe(
    "page-reaction.audience",
    target,
    listOf(
        "page=$bookPage",
        "reaction=$reactionId",
        "visibility=$visibility",
        "clubBooks=${clubBookIds.distinct().sorted().joinToString(",")}",
    ).joinToString("|"),
)
internal fun userBookAnnotationUpdateIntent(
    userBookId: String,
    annotationId: String,
    audienceKey: String,
) = MutationIntent.sensitive("user-book.annotation.update", userBookId, "$annotationId:$audienceKey")
internal fun userBookAnnotationDeleteIntent(userBookId: String, annotationId: String) =
    MutationIntent.safe("user-book.annotation.delete", "$userBookId/$annotationId")
internal fun userBookRatingIntent(userBookId: String, rating: Double?) =
    MutationIntent.safe("user-book.rating", userBookId, rating?.toString() ?: "nil")
internal fun userBookDeleteIntent(userBookId: String) = MutationIntent.safe("user-book.delete", userBookId)
internal fun readingCreateIntent(userBookId: String) = MutationIntent.safe("reading.create", userBookId)
internal fun readingProgressIntent(recordId: String, page: Int, readAt: PartialDate? = null) =
    MutationIntent.safe(
        "reading.progress",
        recordId,
        page.toString() + readAt?.let { ":${it.wireValue}:${it.precision.wireValue}" }.orEmpty(),
    )
internal fun readingTransitionIntent(recordId: String, transition: String) =
    MutationIntent.safe("reading.transition", recordId, transition)
internal fun readingDeleteIntent(recordId: String) = MutationIntent.safe("reading.delete", recordId)
internal fun readingCorrectionDeleteIntent(userBookId: String, recordId: String) =
    MutationIntent.safe("reading.correction.delete", recordId, userBookId)
internal fun readingCorrectionCreateIntent(userBookId: String, recordId: String) =
    MutationIntent.safe("reading.correction.create", userBookId, recordId)
internal fun clubCreateMutationIntent() = MutationIntent.sensitive("club.create", "new-club")
internal fun clubDeleteIntent(clubId: String) = MutationIntent.safe("club.delete", clubId)
internal fun clubUpdateIntent(clubId: String, payload: String) =
    MutationIntent.sensitive("club.update", clubId, payload)
internal fun membershipMutationIntent(clubId: String, membershipId: String, action: String) =
    MutationIntent.safe("club.membership.$action", "$clubId/$membershipId")
internal fun clubReadingCreateIntent(clubId: String, clubBookId: String, selection: String, readingRecordId: String?) =
    MutationIntent.safe(
        "club.reading.create",
        "$clubId/$clubBookId",
        "$selection/${readingRecordId.orEmpty()}",
    )
internal fun sharedReadingRoundCreateIntent(clubId: String, clubBookId: String, startsAt: String?, durationDays: Int?) =
    MutationIntent.safe(
        "shared-reading.round.create",
        "$clubId/$clubBookId",
        "${startsAt.orEmpty()}/$durationDays",
    )
internal fun sharedReadingPollCreateIntent(clubId: String, clubBookIds: List<String>) =
    MutationIntent.safe("shared-reading.poll.create", clubId, clubBookIds.joinToString(","))
internal fun sharedReadingPollVoteIntent(clubId: String, pollId: String, clubBookId: String) =
    MutationIntent.safe("shared-reading.poll.vote", "$clubId/$pollId", clubBookId)
internal fun sharedReadingPollCancelIntent(clubId: String, pollId: String) =
    MutationIntent.safe("shared-reading.poll.cancel", "$clubId/$pollId")
internal fun sharedReadingRoundUpdateIntent(clubId: String, roundId: String, startsAt: String, durationDays: Int) =
    MutationIntent.safe("shared-reading.round.update", "$clubId/$roundId", "$startsAt/$durationDays")
internal fun sharedReadingRoundActionIntent(clubId: String, roundId: String, action: String, days: Int?) =
    MutationIntent.safe("shared-reading.round.$action", "$clubId/$roundId", days?.toString())
