package com.bookclub.app.core.auth.pendingmutations

/**
 * Keeps journal access bound to the authenticated account. A rebind clears the previous
 * account's recoverable identifiers and advances [epoch] so owners can discard late replies.
 */
class PendingMutationAccountScope(
    accountID: String? = null,
    private val journal: PendingMutationJournal? = null,
) {
    private var boundAccountID: String? = normalize(accountID)
    private var accountEpoch: Long = 0L

    val accountID: String?
        @Synchronized get() = boundAccountID

    val epoch: Long
        @Synchronized get() = accountEpoch

    @Synchronized
    fun bind(accountID: String?) {
        val next = normalize(accountID)
        if (next == boundAccountID) return
        boundAccountID?.let { journal?.clear(it) }
        boundAccountID = next
        accountEpoch += 1L
    }

    private companion object {
        fun normalize(accountID: String?): String? =
            accountID?.trim()?.takeIf(String::isNotEmpty)
    }
}
