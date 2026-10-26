package com.bookclub.app.core.auth.pendingmutations

class PendingMutationExpiredError(
    val operation: String,
    val target: String,
) : IllegalStateException(
    "Pending mutation $operation for $target needs explicit reconciliation before retry",
)
