package com.bookclub.app.feature.userbook.state

import com.bookclub.app.app.*
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.coroutines.flow.update

/** Applies accepted annotation responses to the cached library entries; shared by the notes and reactions controllers. */
internal class UserBookAnnotationWriter(
    store: SessionStore,
) {
    private val mutableState = store.mutableState

    internal fun applyAnnotation(userBookId: String, annotation: UserBookAnnotation) {
        mutableState.update { current ->
            val entries = current.product.library.entries.map { entry ->
                if (entry.id != userBookId) return@map entry
                // A successful PATCH/POST response is authoritative. Replace the optimistic
                // row by ID so an updated reaction/audience cannot be shadowed by the stale
                // cached copy that was already in the list.
                val annotations = (entry.userBook.annotations.orEmpty()
                    .filterNot { it.annotationId == annotation.annotationId } + annotation)
                    .sortedByDescending(UserBookAnnotation::createdAt)
                entry.copy(userBook = entry.userBook.copy(
                    annotations = annotations,
                    notes = annotations.noteTexts(),
                ))
            }
            current.copy(product = current.product.copy(library = current.product.library.copy(entries = entries)))
        }
    }

    internal fun removeAnnotation(userBookId: String, annotationId: String) {
        mutableState.update { current ->
            val entries = current.product.library.entries.map { entry ->
                if (entry.id != userBookId) return@map entry
                val annotations = entry.userBook.annotations.orEmpty()
                    .filterNot { it.annotationId == annotationId }
                entry.copy(userBook = entry.userBook.copy(
                    annotations = annotations,
                    notes = annotations.noteTexts(),
                ))
            }
            current.copy(product = current.product.copy(library = current.product.library.copy(entries = entries)))
        }
    }
}
