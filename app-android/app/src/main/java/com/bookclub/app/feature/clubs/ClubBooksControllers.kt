package com.bookclub.app.feature.clubs

import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.ProductRepository
import kotlinx.coroutines.Job

/** Composition root for the Club book controllers; no controller calls another one. */
internal class ClubBooksControllers(
    store: SessionStore,
    productRepository: ProductRepository,
    copy: ProductCopy,
    mutationIntents: MutationIntentStore,
    helpers: SessionHelpers,
    host: ClubBooksHost,
) {
    private val pickerFence = ClubBookPickerFence()
    val books = ClubBooksController(store, productRepository, copy, mutationIntents, pickerFence, helpers, host)
    val pastRead = ClubPastReadController(store, productRepository, copy, mutationIntents, pickerFence, helpers, host)
    var clubBookSearchJob: Job? by books::clubBookSearchJob
    var clubBookSearchGeneration: Long by books::clubBookSearchGeneration
    var bookPickerMutationGeneration: Long by pickerFence::bookPickerMutationGeneration
    var bookPickerMutationIntent: MutationIntent? by pickerFence::bookPickerMutationIntent
    val clubBookSearchGate get() = books.clubBookSearchGate
}
