package com.bookclub.app.feature.clubs.state

import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.ProductRepository
import kotlinx.coroutines.Job
import com.bookclub.app.feature.clubs.state.ClubBookPickerFence
import com.bookclub.app.feature.clubs.state.ClubBooksController
import com.bookclub.app.feature.clubs.state.ClubBooksHost
import com.bookclub.app.feature.clubs.state.ClubPastReadController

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
