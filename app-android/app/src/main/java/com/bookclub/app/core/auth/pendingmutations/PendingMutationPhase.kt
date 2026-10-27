package com.bookclub.app.core.auth.pendingmutations

import kotlinx.serialization.Serializable

@Serializable
enum class PendingMutationPhase { Pending, Retryable, Completed, Abandoned, Expired }
