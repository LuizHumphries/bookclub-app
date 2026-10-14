package com.bookclub.app.feature.userbook.state

import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.feature.library.LibraryHost

/** Wires the user-book controllers with their shared annotation writer and completion-correction ledger. */
internal class UserBookControllers(
    store: SessionStore,
    productRepository: ProductRepository,
    copy: ProductCopy,
    mutationIntents: MutationIntentStore,
    helpers: SessionHelpers,
    host: LibraryHost,
) {
    private val annotationWriter = UserBookAnnotationWriter(store)
    val corrections = CompletionCorrectionLedger(store, mutationIntents, helpers)
    val userBook = UserBookController(store, productRepository, copy, mutationIntents, helpers, host)
    val notes = UserBookNotesController(store, productRepository, copy, mutationIntents, annotationWriter, helpers, host)
    val reactions = UserBookReactionsController(store, productRepository, copy, mutationIntents, annotationWriter, helpers, host)
    val reading = ReadingController(store, productRepository, copy, mutationIntents, corrections, helpers, host)
}
