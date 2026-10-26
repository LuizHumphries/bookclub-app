package com.bookclub.app.core.auth.pendingmutations

import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.CredentialStore
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Android's protected-storage adapter for the shared pending-mutation journal contract. */
class AndroidPendingMutationJournal(
    private val credentialStore: CredentialStore? = null,
    private val nowEpochMillis: () -> Long = System::currentTimeMillis,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
) : PendingMutationJournal {
    private val lock = Any()
    private val json = Json { ignoreUnknownKeys = true }
    private var entries = readStoredEntries()

    init {
        require(maxEntries > 0)
    }

    override fun mutationID(intent: PendingMutationIntentDescriptor, accountID: String): String? {
        if (!intent.isJournalable || accountID.isBlank()) return null
        return synchronized(lock) {
            entries.lastOrNull { entry ->
                entry.matches(intent, accountID) &&
                    entry.phase.isRecoverable &&
                    nowEpochMillis() - entry.createdAtEpochMillis <= MAX_AGE_MILLIS
            }?.mutationId
        }
    }

    override fun latest(
        intent: PendingMutationIntentDescriptor,
        accountID: String,
    ): PendingMutationRecovery? {
        if (!intent.isJournalable || accountID.isBlank()) return null
        return synchronized(lock) {
            entries.lastOrNull { it.matches(intent, accountID) }?.toRecovery()
        }
    }

    override fun save(
        mutationID: String,
        intent: PendingMutationIntentDescriptor,
        accountID: String,
        createdAtEpochMillis: Long,
    ) {
        if (!intent.isJournalable || accountID.isBlank() || mutationID.isBlank()) return
        synchronized(lock) {
            val index = entries.indexOfLast { entry ->
                entry.matches(intent, accountID) &&
                    entry.mutationId == mutationID &&
                    entry.phase.isRecoverable
            }
            if (index >= 0) {
                entries[index] = entries[index].copy(phase = PendingMutationPhase.Pending.name)
            } else {
                entries += PendingMutationJournalEntry(
                    accountId = accountID,
                    operation = intent.operation,
                    target = intent.target,
                    payload = intent.payload,
                    mutationId = mutationID,
                    createdAtEpochMillis = createdAtEpochMillis,
                    phase = PendingMutationPhase.Pending.name,
                )
            }
            persistLocked()
        }
    }

    override fun mark(
        mutationID: String,
        intent: PendingMutationIntentDescriptor,
        accountID: String,
        phase: PendingMutationPhase,
    ) {
        if (!intent.isJournalable || accountID.isBlank() || mutationID.isBlank()) return
        synchronized(lock) {
            val index = entries.indexOfLast { entry ->
                entry.matches(intent, accountID) && entry.mutationId == mutationID
            }
            if (index < 0) return
            entries[index] = entries[index].copy(phase = phase.name)
            persistLocked()
        }
    }

    override fun isExpired(intent: PendingMutationIntentDescriptor, accountID: String): Boolean {
        if (!intent.isJournalable || accountID.isBlank()) return false
        return synchronized(lock) {
            entries.lastOrNull { entry ->
                entry.matches(intent, accountID) && entry.phase.isRecoverable
            }?.let { nowEpochMillis() - it.createdAtEpochMillis > MAX_AGE_MILLIS } ?: false
        }
    }

    override fun reconcileExpired(
        intent: PendingMutationIntentDescriptor,
        accountID: String,
        newMutationID: String,
        createdAtEpochMillis: Long,
    ) {
        if (!intent.isJournalable || accountID.isBlank() || newMutationID.isBlank()) return
        synchronized(lock) {
            val oldIndex = entries.indexOfLast { entry ->
                entry.matches(intent, accountID) && entry.phase.isRecoverable
            }
            if (oldIndex >= 0) {
                entries[oldIndex] = entries[oldIndex].copy(phase = PendingMutationPhase.Expired.name)
            }
            entries += PendingMutationJournalEntry(
                accountId = accountID,
                operation = intent.operation,
                target = intent.target,
                payload = intent.payload,
                mutationId = newMutationID,
                createdAtEpochMillis = createdAtEpochMillis,
                phase = PendingMutationPhase.Pending.name,
            )
            persistLocked()
        }
    }

    override fun retireExpired(intent: PendingMutationIntentDescriptor, accountID: String) {
        if (!intent.isJournalable || accountID.isBlank()) return
        synchronized(lock) {
            val index = entries.indexOfLast { entry ->
                entry.matches(intent, accountID) && entry.phase.isRecoverable &&
                    nowEpochMillis() - entry.createdAtEpochMillis > MAX_AGE_MILLIS
            }
            if (index < 0) return
            entries[index] = entries[index].copy(phase = PendingMutationPhase.Expired.name)
            persistLocked()
        }
    }

    override fun expiredIntents(accountID: String): List<PendingMutationRecovery> {
        if (accountID.isBlank()) return emptyList()
        val now = nowEpochMillis()
        return synchronized(lock) {
            entries.asSequence()
                .filter { it.accountId == accountID && it.phase.isRecoverable }
                .filter { now - it.createdAtEpochMillis > MAX_AGE_MILLIS }
                .mapNotNull { it.toRecovery(phase = PendingMutationPhase.Expired) }
                .toList()
        }
    }

    override fun recoverableIntents(accountID: String): List<PendingMutationRecovery> {
        if (accountID.isBlank()) return emptyList()
        val now = nowEpochMillis()
        return synchronized(lock) {
            entries.asSequence()
                .filter { it.accountId == accountID && it.phase.isRecoverable }
                .filter { now - it.createdAtEpochMillis <= MAX_AGE_MILLIS }
                .mapNotNull { it.toRecovery() }
                .toList()
        }
    }

    override fun allIntents(accountID: String): List<PendingMutationRecovery> {
        if (accountID.isBlank()) return emptyList()
        return synchronized(lock) {
            entries.asSequence()
                .filter { it.accountId == accountID }
                .mapNotNull { it.toRecovery() }
                .toList()
        }
    }

    override fun clear(accountID: String) {
        if (accountID.isBlank()) return
        synchronized(lock) {
            entries = entries.filterNot { it.accountId == accountID }.toMutableList()
            persistLocked()
        }
    }

    private fun readStoredEntries(): MutableList<PendingMutationJournalEntry> {
        val encoded = credentialStore?.read(CredentialKey.PendingMutationJournal) ?: return mutableListOf()
        return runCatching {
            val document = json.decodeFromString<PendingMutationJournalDocument>(encoded)
            // Version 2 only retained digests and cannot safely reconstruct retry payloads.
            require(document.version == JOURNAL_VERSION)
            document.entries.filter { it.isValid() }.toMutableList()
        }.getOrElse {
            credentialStore?.delete(CredentialKey.PendingMutationJournal)
            mutableListOf()
        }
    }

    private fun persistLocked() {
        entries = trimEntries(entries).toMutableList()
        val store = credentialStore ?: return
        runCatching {
            store.write(
                CredentialKey.PendingMutationJournal,
                json.encodeToString(
                    PendingMutationJournalDocument(
                        version = JOURNAL_VERSION,
                        entries = entries,
                    ),
                ),
            )
        }
    }

    /** Terminal history is evicted first; unresolved entries remain available for recovery. */
    private fun trimEntries(source: List<PendingMutationJournalEntry>): List<PendingMutationJournalEntry> {
        if (source.size <= maxEntries) return source
        val retained = source.toMutableList()
        while (retained.size > maxEntries) {
            val index = retained.indexOfFirst { entry ->
                if (!entry.phase.isEvictableTerminal) return@indexOfFirst false
                val bookID = entry.correctionBookID()
                if (bookID == null) {
                    true
                } else {
                    val newestReplacement = retained.lastOrNull {
                        it.accountId == entry.accountId &&
                            it.operation == "reading.correction.create" &&
                            it.target == bookID
                    }
                    newestReplacement == null || newestReplacement.phase !in setOf(
                        PendingMutationPhase.Pending.name,
                        PendingMutationPhase.Retryable.name,
                        PendingMutationPhase.Expired.name,
                    )
                }
            }
            if (index < 0) break
            val candidate = retained[index]
            val bookID = candidate.correctionBookID()
            if (bookID == null) {
                retained.removeAt(index)
            } else {
                retained.removeAll { it.accountId == candidate.accountId && it.correctionBookID() == bookID }
            }
        }
        return retained
    }

    private fun PendingMutationJournalEntry.isValid(): Boolean =
        accountId.isNotBlank() && operation.isNotBlank() && target.isNotBlank() &&
            mutationId.isNotBlank() && createdAtEpochMillis > 0 &&
            PendingMutationPhase.entries.any { it.name == phase }

    private fun PendingMutationJournalEntry.matches(
        intent: PendingMutationIntentDescriptor,
        accountID: String,
    ): Boolean = accountId == accountID && operation == intent.operation &&
        target == intent.target && payload == intent.payload

    private fun PendingMutationJournalEntry.toRecovery(
        phase: PendingMutationPhase? = null,
    ): PendingMutationRecovery? = runCatching {
        PendingMutationRecovery(
            accountId = accountId,
            operation = operation,
            target = target,
            payload = payload,
            mutationId = mutationId,
            createdAtEpochMillis = createdAtEpochMillis,
            phase = phase ?: PendingMutationPhase.valueOf(this.phase),
        )
    }.getOrNull()

    private fun PendingMutationJournalEntry.correctionBookID(): String? = when (operation) {
        "reading.correction.create" -> target
        "reading.correction.delete" -> payload
        else -> null
    }

    private val String.isRecoverable: Boolean
        get() = this == PendingMutationPhase.Pending.name || this == PendingMutationPhase.Retryable.name

    private val String.isEvictableTerminal: Boolean
        get() = this == PendingMutationPhase.Completed.name ||
            this == PendingMutationPhase.Abandoned.name ||
            this == PendingMutationPhase.Expired.name

    private val PendingMutationIntentDescriptor.isJournalable: Boolean
        get() = classification == PendingMutationFieldClassification.Safe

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
        val version: Int = JOURNAL_VERSION,
        val entries: List<PendingMutationJournalEntry> = emptyList(),
    )

    private companion object {
        const val DEFAULT_MAX_ENTRIES = 64
        const val JOURNAL_VERSION = 3
        const val MAX_AGE_MILLIS = 3 * 24 * 60 * 60 * 1000L
    }
}
