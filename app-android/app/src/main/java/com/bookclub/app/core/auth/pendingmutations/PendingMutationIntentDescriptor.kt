package com.bookclub.app.core.auth.pendingmutations

/** Safe descriptors may be written to the protected journal; sensitive descriptors stay in memory. */
enum class PendingMutationFieldClassification { Safe, Sensitive }

data class PendingMutationIntentDescriptor(
    val operation: String,
    val target: String,
    val payload: String? = null,
    val classification: PendingMutationFieldClassification = PendingMutationFieldClassification.Safe,
) {
    val key: String = listOf(operation, target, payload.orEmpty()).joinToString("\u001F")

    companion object {
        /** The legacy Library command key map, kept at the persistence boundary. */
        internal fun library(key: String): PendingMutationIntentDescriptor? {
            val parts = key.split(':', limit = 3)
            if (parts.size < 2) return null
            return when (parts[0]) {
                "reading-start" -> safe("reading.start", parts[1], parts.getOrNull(2))
                "reading-progress" -> if (parts.size == 3) safe("reading.progress", parts[1], parts[2]) else null
                "reading-transition" -> if (parts.size == 3) safe("reading.transition", parts[1], parts[2]) else null
                "reading-delete" -> safe("reading.delete", parts[1])
                "user-book-rating" -> if (parts.size == 3) safe("user-book.rating", parts[1], parts[2]) else null
                "user-book-planned-year" -> if (parts.size == 3) safe("user-book.planned-year", parts[1], parts[2]) else null
                "user-book-add" -> safe("user-book.add", parts[1])
                "user-book-review-create" -> sensitive("user-book.review.create", parts[1])
                "user-book-review-update" -> sensitive("user-book.review.update", parts[1])
                "user-book-notes" -> if (parts.size == 3) sensitive("user-book.notes", parts[1], parts[2]) else null
                "user-book-annotation-create" -> if (parts.size == 3) sensitive("user-book.annotation.create", parts[1], parts[2]) else null
                "user-book-annotation-update" -> if (parts.size == 3) sensitive("user-book.annotation.update", parts[1], parts[2]) else null
                "user-book-annotation-delete" -> if (parts.size == 3) safe("user-book.annotation.delete", parts[1], parts[2]) else null
                "user-book-delete" -> safe("user-book.delete", parts[1])
                else -> null
            }
        }

        fun safe(operation: String, target: String, payload: String? = null) =
            PendingMutationIntentDescriptor(operation, target, payload)

        fun sensitive(operation: String, target: String, payload: String? = null) =
            PendingMutationIntentDescriptor(
                operation,
                target,
                payload,
                PendingMutationFieldClassification.Sensitive,
            )
    }
}

enum class PendingMutationPhase { Pending, Retryable, Completed, Abandoned, Expired }

data class PendingMutationRecovery(
    val accountId: String,
    val operation: String,
    val target: String,
    val payload: String? = null,
    val mutationId: String,
    val createdAtEpochMillis: Long,
    val phase: PendingMutationPhase,
)

class PendingMutationExpiredError(
    val operation: String,
    val target: String,
) : IllegalStateException(
    "Pending mutation $operation for $target needs explicit reconciliation before retry",
)
