package com.bookclub.app.core.auth.pendingmutations

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant

/** Android's protected-storage adapter for the shared pending-mutation journal contract. */
class AndroidPendingMutationJournal(
    private val dataStore: PendingMutationJournalDataStore? = null,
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
            }?.mutationID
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
        createdAt: Instant,
    ) {
        if (!intent.isJournalable || accountID.isBlank() || mutationID.isBlank()) return
        synchronized(lock) {
            val index = entries.indexOfLast { entry ->
                entry.matches(intent, accountID) &&
                    entry.mutationID == mutationID &&
                    entry.phase.isRecoverable
            }
            if (index >= 0) {
                entries[index] = entries[index].copy(phase = PendingMutationPhase.Pending)
            } else {
                entries += PendingMutationJournalEntry(
                    accountID = accountID,
                    operation = normalizedOperation(intent.operation),
                    target = intent.target,
                    payload = intent.payload,
                    mutationID = mutationID,
                    createdAtEpochMillis = createdAt.toEpochMilli(),
                    phase = PendingMutationPhase.Pending,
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
                entry.matches(intent, accountID) && entry.mutationID == mutationID
            }
            if (index < 0) return
            entries[index] = entries[index].copy(phase = phase)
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
        createdAt: Instant,
    ) {
        if (!intent.isJournalable || accountID.isBlank() || newMutationID.isBlank()) return
        synchronized(lock) {
            val oldIndex = entries.indexOfLast { entry ->
                entry.matches(intent, accountID) && entry.phase.isRecoverable
            }
            if (oldIndex >= 0) {
                entries[oldIndex] = entries[oldIndex].copy(phase = PendingMutationPhase.Expired)
            }
            entries += PendingMutationJournalEntry(
                accountID = accountID,
                operation = normalizedOperation(intent.operation),
                target = intent.target,
                payload = intent.payload,
                mutationID = newMutationID,
                createdAtEpochMillis = createdAt.toEpochMilli(),
                phase = PendingMutationPhase.Pending,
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
            entries[index] = entries[index].copy(phase = PendingMutationPhase.Expired)
            persistLocked()
        }
    }

    override fun expiredIntents(accountID: String): List<PendingMutationRecovery> {
        if (accountID.isBlank()) return emptyList()
        val now = nowEpochMillis()
        return synchronized(lock) {
            entries.asSequence()
                .filter { it.accountID == accountID && it.phase.isRecoverable }
                .filter { now - it.createdAtEpochMillis > MAX_AGE_MILLIS }
                .map { it.toRecovery(phase = PendingMutationPhase.Expired) }
                .toList()
        }
    }

    override fun recoverableIntents(accountID: String): List<PendingMutationRecovery> {
        if (accountID.isBlank()) return emptyList()
        val now = nowEpochMillis()
        return synchronized(lock) {
            entries.asSequence()
                .filter { it.accountID == accountID && it.phase.isRecoverable }
                .filter { now - it.createdAtEpochMillis <= MAX_AGE_MILLIS }
                .map { it.toRecovery() }
                .toList()
        }
    }

    override fun allIntents(accountID: String): List<PendingMutationRecovery> {
        if (accountID.isBlank()) return emptyList()
        return synchronized(lock) {
            entries.asSequence()
                .filter { it.accountID == accountID }
                .map { it.toRecovery() }
                .toList()
        }
    }

    override fun clear(accountID: String) {
        if (accountID.isBlank()) return
        synchronized(lock) {
            entries = entries.filterNot { it.accountID == accountID }.toMutableList()
            persistLocked()
        }
    }

    private fun readStoredEntries(): MutableList<PendingMutationJournalEntry> {
        val encoded = dataStore?.read()?.toString(Charsets.UTF_8) ?: return mutableListOf()
        return runCatching {
            val root = json.parseToJsonElement(encoded).jsonObject
            // The previous Android writer defaulted version to 3. Its Json encoder omitted
            // default-valued fields, so those valid version-3 documents have no version key.
            // Version 2 retained only digests and cannot safely reconstruct retry payloads.
            val storedVersion = root["version"]?.jsonPrimitive?.int ?: JOURNAL_VERSION
            require(storedVersion == JOURNAL_VERSION)
            root["entries"]?.jsonArray.orEmpty().mapNotNull { element ->
                runCatching {
                    json.decodeFromJsonElement<PendingMutationJournalEntry>(element)
                        .let { entry -> entry.copy(operation = normalizedOperation(entry.operation)) }
                }.getOrNull()
            }.filter { it.isValid() }.toMutableList()
        }.getOrElse {
            dataStore?.delete()
            mutableListOf()
        }
    }

    private fun persistLocked() {
        entries = trimEntries(entries).toMutableList()
        val store = dataStore ?: return
        runCatching {
            store.write(
                json.encodeToString(
                    PendingMutationJournalDocument(
                        version = JOURNAL_VERSION,
                        entries = entries,
                    ),
                ).toByteArray(Charsets.UTF_8),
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
                            it.accountID == entry.accountID &&
                            it.operation in CORRECTION_REPLACEMENT_OPERATIONS &&
                            it.target == bookID
                    }
                    newestReplacement == null || newestReplacement.phase !in setOf(
                        PendingMutationPhase.Pending,
                        PendingMutationPhase.Retryable,
                        PendingMutationPhase.Expired,
                    )
                }
            }
            if (index < 0) break
            val candidate = retained[index]
            val bookID = candidate.correctionBookID()
            if (bookID == null) {
                retained.removeAt(index)
            } else {
                retained.removeAll { it.accountID == candidate.accountID && it.correctionBookID() == bookID }
            }
        }
        return retained
    }

    private fun PendingMutationJournalEntry.isValid(): Boolean =
        accountID.isNotBlank() && operation.isNotBlank() && target.isNotBlank() &&
            mutationID.isNotBlank() && createdAtEpochMillis > 0

    private fun PendingMutationJournalEntry.matches(
        intent: PendingMutationIntentDescriptor,
        accountID: String,
    ): Boolean = this.accountID == accountID && operation == normalizedOperation(intent.operation) &&
        target == intent.target && payload == intent.payload

    private fun PendingMutationJournalEntry.toRecovery(
        phase: PendingMutationPhase? = null,
    ): PendingMutationRecovery = PendingMutationRecovery(
        accountID = accountID,
        operation = operation,
        target = target,
        payload = payload,
        mutationID = mutationID,
        createdAt = Instant.ofEpochMilli(createdAtEpochMillis),
        phase = phase ?: this.phase,
    )

    private fun PendingMutationJournalEntry.correctionBookID(): String? = when (operation) {
        in CORRECTION_REPLACEMENT_OPERATIONS -> target
        "reading.correction.delete" -> payload
        else -> null
    }

    private val PendingMutationPhase.isRecoverable: Boolean
        get() = this == PendingMutationPhase.Pending || this == PendingMutationPhase.Retryable

    private val PendingMutationPhase.isEvictableTerminal: Boolean
        get() = this == PendingMutationPhase.Completed ||
            this == PendingMutationPhase.Abandoned ||
            this == PendingMutationPhase.Expired

    private val PendingMutationIntentDescriptor.isJournalable: Boolean
        get() = classification == PendingMutationFieldClassification.Safe

    private companion object {
        const val DEFAULT_MAX_ENTRIES = 64
        const val JOURNAL_VERSION = 3
        const val MAX_AGE_MILLIS = 3 * 24 * 60 * 60 * 1000L
        val CORRECTION_REPLACEMENT_OPERATIONS = setOf(
            "reading.correction.create",
            "reading.correction.start",
        )
    }
}

/** Persists the canonical iOS operation while reading Android's previous acknowledgement key. */
private fun normalizedOperation(operation: String): String =
    if (operation == "badge.seen") "badge.markSeen" else operation
