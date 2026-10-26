package com.bookclub.app.core.auth.pendingmutations

/** Android's byte-oriented counterpart to the protected pending-mutation data store. */
interface PendingMutationJournalDataStore {
    fun read(): ByteArray?
    fun write(data: ByteArray)
    fun delete()
}
