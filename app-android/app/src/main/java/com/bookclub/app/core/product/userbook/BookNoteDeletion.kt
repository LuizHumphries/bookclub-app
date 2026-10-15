package com.bookclub.app.core.product.userbook

/** Confirmation retains the exact text snapshot and annotation ID it was opened for. */
data class BookNoteDeletion(val index: Int, val notes: List<String>, val annotationId: String? = null) {
    fun remainingNotes(currentNotes: List<String>): List<String>? {
        if (currentNotes != notes || index !in currentNotes.indices) return null
        return currentNotes.filterIndexed { noteIndex, _ -> noteIndex != index }
    }
}
