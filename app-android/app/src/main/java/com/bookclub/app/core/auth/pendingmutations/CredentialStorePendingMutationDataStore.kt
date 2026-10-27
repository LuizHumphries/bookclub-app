package com.bookclub.app.core.auth.pendingmutations

import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.CredentialStore

/** Adapts the app's Android Keystore-backed credential store to the journal contract. */
class CredentialStorePendingMutationDataStore(
    private val credentialStore: CredentialStore,
) : PendingMutationJournalDataStore {
    override fun read(): ByteArray? = credentialStore.read(CredentialKey.PendingMutationJournal)
        ?.toByteArray(Charsets.UTF_8)

    override fun write(data: ByteArray) {
        credentialStore.write(CredentialKey.PendingMutationJournal, data.toString(Charsets.UTF_8))
    }

    override fun delete() = credentialStore.delete(CredentialKey.PendingMutationJournal)
}
